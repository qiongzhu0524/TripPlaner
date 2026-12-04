import json

from fastapi.testclient import TestClient
from langchain_core.language_models.fake_chat_models import FakeListChatModel

from app.config import settings
from app.main import app
from app.services import guest_planning
from app.workflow import nodes

ENDPOINT = "/api/trip/guest/plan"
REQUEST = {"destination": "  杭州  ", "start_date": "2027-01-31", "days": 2}


def test_guest_route_is_disabled_by_default(monkeypatch):
    monkeypatch.setattr(settings, "guest_planning_enabled", False)
    response = TestClient(app).post(ENDPOINT, json=REQUEST)
    assert response.status_code == 503
    assert response.json()["detail"] == "Guest planning is disabled"


def test_guest_route_rejects_identity_from_request(monkeypatch):
    monkeypatch.setattr(settings, "guest_planning_enabled", True)
    response = TestClient(app).post(ENDPOINT, json={**REQUEST, "user_id": "default"})
    assert response.status_code == 422


def test_guest_plan_runs_graph_without_accessing_memory(monkeypatch):
    class Planner(FakeListChatModel):
        def bind_tools(self, tools, **kwargs):
            return self

    def forbidden_database_access():
        raise AssertionError("Guest planning must not open a database session")

    planned_days = [
        {"date": "2027-01-31", "title": "西湖", "activities": [], "legs": []},
        {"date": "2027-02-01", "title": "老城", "activities": [], "legs": []},
    ]
    model = Planner(responses=[
        json.dumps({"days": planned_days}),
        json.dumps({"days": planned_days[:1]}),
    ])
    monkeypatch.setattr(settings, "guest_planning_enabled", True)
    monkeypatch.setattr(guest_planning, "create_llm_model", lambda: model)
    monkeypatch.setattr(guest_planning, "create_all_tools", list)
    monkeypatch.setattr(nodes, "async_session_factory", forbidden_database_access)

    with TestClient(app) as client:
        response = client.post(ENDPOINT, json=REQUEST)
        assert response.status_code == 200
        assert response.json()["destination"] == "杭州"
        assert [day["date"] for day in response.json()["days"]] == ["2027-01-31", "2027-02-01"]
        assert response.json()["trip_id"]
        invalid = client.post(ENDPOINT, json=REQUEST)
        assert invalid.status_code == 502
        assert invalid.json()["detail"] == "Could not generate an itinerary"
