"""Generate and validate an itinerary without user memory."""

import json
import re

from app.agent.providers import create_llm_model
from app.models.itinerary import GuestPlanRequest, ItineraryDraft, ItineraryResponse
from app.services.trip_service import TripService
from app.tools.langchain_tools import create_all_tools

OUTPUT_INSTRUCTIONS = (
    "最终回复只输出一个符合以下 JSON Schema 的 JSON 对象，不要输出 Markdown 或解释。"
    "严格按请求的出发日期和天数返回每天的行程，日期用 YYYY-MM-DD。"
    "用中文填写可见文本，活动 ID 在这份行程内唯一。只填写经工具结果支持的地址及交通耗时，"
    "无法确认的信息用 null 或留空；没有对应工具结果的交通段可以省略。"
    "把需要用户确认的订票或开放时间写在活动 note 中。"
    "日期太远没有天气预报时不要推测天气。不额外输出费用或天气字段。\n"
    + json.dumps(ItineraryDraft.model_json_schema(), ensure_ascii=False)
)


async def generate_guest_itinerary(req: GuestPlanRequest) -> ItineraryResponse:
    service = TripService(llm=create_llm_model(), tools=create_all_tools(), use_memory=False)
    result = await service.plan_trip(
        user_id=None,
        destination=req.destination,
        start_date=req.start_date,
        days=req.days,
        output_instructions=OUTPUT_INSTRUCTIONS,
    )
    content = result["content"].strip()
    # Some providers wrap JSON in a code fence even when asked for a bare object.
    fence = re.fullmatch(r"```(?:json)?\s*(.*?)\s*```", content, flags=re.DOTALL | re.IGNORECASE)
    draft = ItineraryDraft.model_validate_json(fence[1] if fence else content)
    if len(draft.days) != req.days or draft.days[0].date != req.start_date:
        raise ValueError("Generated itinerary dates do not match the request")

    return ItineraryResponse(
        trip_id=result["trip_id"], destination=req.destination, days=draft.days,
    )
