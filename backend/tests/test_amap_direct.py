from unittest.mock import AsyncMock, MagicMock, patch

import pytest

from app.tools.local.amap_direct import get_transit_route


@pytest.mark.asyncio
async def test_transit_route_handles_empty_buslines():
    response = MagicMock()
    response.json.return_value = {
        "status": "1",
        "route": {"transits": [{"segments": [
            {"bus": {"buslines": []}},
            {"bus": {"type": "bus", "buslines": [{"name": "Line 1", "via_stops": 3}]}},
        ]}]},
    }
    with (
        patch("app.tools.local.amap_direct._get_api_key", new_callable=AsyncMock),
        patch("app.tools.local.amap_direct.httpx.AsyncClient") as client,
    ):
        client.return_value.__aenter__.return_value.get.return_value = response
        result = await get_transit_route("0,0", "1,1", "Test")

    assert result["segments"] == [
        {"type": "walking", "name": "", "stops": 0},
        {"type": "bus", "name": "Line 1", "stops": 3},
    ]
