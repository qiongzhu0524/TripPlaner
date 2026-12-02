from langchain_core.messages import AIMessage

from app.workflow.nodes import extract_final_output_node


def test_trip_output_extracts_text_from_responses_blocks():
    message = AIMessage(content=[
        {"type": "reasoning", "encrypted_content": "metadata"},
        {"type": "text", "text": "Visit the Forbidden City.", "phase": "final_answer"},
    ])

    result = extract_final_output_node({"messages": [message]}, {})

    assert result["final_response"] == "Visit the Forbidden City."
    assert result["usage"] is None
