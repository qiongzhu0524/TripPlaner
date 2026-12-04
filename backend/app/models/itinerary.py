"""Request and response models for structured itinerary generation."""

from datetime import date as Date
from itertools import pairwise
from typing import Annotated, Self

from pydantic import BaseModel, ConfigDict, Field, StringConstraints, model_validator

ArrivalTime = Annotated[str, Field(pattern=r"^(?:[01][0-9]|2[0-3]):[0-5][0-9]$")]
Minutes = Annotated[int, Field(ge=0, strict=True)]


class GuestPlanRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    destination: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=100)]
    start_date: Date
    days: int = Field(ge=1, le=30, strict=True)

    @model_validator(mode="after")
    def validate_date_range(self) -> Self:
        if (Date.max - self.start_date).days < self.days - 1:
            raise ValueError("The trip ends after the latest supported date")
        return self


class ItineraryActivity(BaseModel):
    id: str = Field(min_length=1)
    name: str = Field(min_length=1)
    arrival_time: ArrivalTime | None = None
    address: str | None = None
    duration_minutes: Minutes | None = None
    note: str | None = None


class ItineraryLeg(BaseModel):
    from_activity_id: str
    to_activity_id: str
    mode: str | None = None
    estimated_minutes: Minutes | None = None


class ItineraryDay(BaseModel):
    date: Date = Field(strict=True)
    title: str = Field(min_length=1)
    area: str | None = None
    activities: list[ItineraryActivity]
    legs: list[ItineraryLeg]

    @model_validator(mode="after")
    def validate_activity_order_and_legs(self) -> Self:
        times = [activity.arrival_time for activity in self.activities if activity.arrival_time]
        if any(before >= after for before, after in pairwise(times)):
            raise ValueError("Known arrival times must be strictly increasing")

        activity_ids = [activity.id for activity in self.activities]
        adjacent_pairs = set(pairwise(activity_ids))
        for leg in self.legs:
            pair = (leg.from_activity_id, leg.to_activity_id)
            if pair not in adjacent_pairs:
                raise ValueError("Legs must connect two adjacent activities in order, at most once")
            adjacent_pairs.remove(pair)
        return self


class ItineraryDraft(BaseModel):
    days: list[ItineraryDay] = Field(min_length=1, max_length=30)

    @model_validator(mode="after")
    def validate_dates_and_ids(self) -> Self:
        if any((after.date - before.date).days != 1 for before, after in pairwise(self.days)):
            raise ValueError("Itinerary dates must be consecutive and in order")

        activity_ids = [activity.id for day in self.days for activity in day.activities]
        if len(set(activity_ids)) != len(activity_ids):
            raise ValueError("Activity IDs must be unique within the trip")
        return self


class ItineraryResponse(ItineraryDraft):
    trip_id: str = Field(min_length=1)
    destination: str = Field(min_length=1)
