import json
from datetime import date
from pathlib import Path

import pytest
from pydantic import ValidationError

from app.models.itinerary import ItineraryResponse

EXAMPLE = Path(__file__).resolve().parents[2] / "doc" / "itinerary-response.example.json"


def test_itinerary_example_round_trips_with_unknown_values():
    itinerary = ItineraryResponse.model_validate_json(EXAMPLE.read_text(encoding="utf-8"))

    assert itinerary.destination == "\u6210\u90fd"
    assert len(itinerary.days) == 3
    assert itinerary.days[0].date == date(2027, 4, 16)
    assert itinerary.days[2].activities[-1].arrival_time is None
    assert itinerary.days[2].legs[0].estimated_minutes is None
    assert ItineraryResponse.model_validate_json(itinerary.model_dump_json()) == itinerary


@pytest.mark.parametrize(
    ("path", "value", "message"),
    [
        (("days", 1, "date"), "2027-04-19", "consecutive"),
        (("days", 0, "date"), 1807833600, "valid date"),
        (("days", 0, "activities", 0, "arrival_time"), "25:00", "pattern"),
        (("days", 0, "activities", 1, "arrival_time"), "09:00", "strictly increasing"),
        (("days", 0, "activities", 1, "duration_minutes"), -1, "greater than or equal to 0"),
        (("days", 0, "legs", 0, "to_activity_id"), "wuhou", "adjacent activities"),
    ],
)
def test_itinerary_rejects_invalid_data(path, value, message):
    payload = json.loads(EXAMPLE.read_text(encoding="utf-8"))
    target = payload
    for key in path[:-1]:
        target = target[key]
    target[path[-1]] = value

    with pytest.raises(ValidationError, match=message):
        ItineraryResponse.model_validate_json(json.dumps(payload))


def test_itinerary_rejects_repeated_activity_id_across_days():
    payload = json.loads(EXAMPLE.read_text(encoding="utf-8"))
    payload["days"][2]["activities"].append({"id": "kuanzhai", "name": "Another stop"})

    with pytest.raises(ValidationError, match="IDs must be unique"):
        ItineraryResponse.model_validate_json(json.dumps(payload))
