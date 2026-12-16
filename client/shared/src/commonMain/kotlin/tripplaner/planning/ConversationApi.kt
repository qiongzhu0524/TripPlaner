package tripplaner.planning

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
internal data class ConversationTurn(val role: String, val content: String)

@Serializable
private data class ExploreRequest(
    val message: String,
    val history: List<ConversationTurn>,
    @SerialName("deep_research") val deepResearch: Boolean,
)

internal class ConversationFailure(message: String) : Exception(message)

internal class ConversationApi(
    baseUrl: String,
    private val http: HttpClient = HttpClient {
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            requestTimeoutMillis = 180_000
        }
    },
) {
    private val endpoint = "${baseUrl.trimEnd('/')}/api/chat/guest/explore/stream"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun send(
        message: String,
        history: List<ConversationTurn>,
        deepResearch: Boolean,
        onText: (String) -> Unit,
        onStatus: (String?) -> Unit,
    ) {
        try {
            http.preparePost(endpoint) {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(ExploreRequest(message, history.takeLast(20), deepResearch)))
            }.execute { response ->
                if (response.status.value != 200) {
                    throw ConversationFailure("暂时无法连接旅行助手，请稍后重试。")
                }
                val channel = response.bodyAsChannel()
                val data = StringBuilder()
                while (true) {
                    val line = channel.readUTF8Line() ?: throw ConversationFailure("回复意外中断，请重试。")
                    if (line.isEmpty()) {
                        if (data.isNotEmpty()) {
                            if (handleEvent(data.toString(), onText, onStatus)) break
                            data.clear()
                        }
                    } else if (line.startsWith("data:")) {
                        if (data.isNotEmpty()) data.append('\n')
                        data.append(line.removePrefix("data:").trimStart())
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ConversationFailure) {
            throw e
        } catch (_: HttpRequestTimeoutException) {
            throw ConversationFailure("连接超时，请确认后端已启动后重试。")
        } catch (_: Exception) {
            throw ConversationFailure("连接旅行助手失败，请确认后端已启动后重试。")
        } finally {
            onStatus(null)
        }
    }

    private fun handleEvent(
        raw: String,
        onText: (String) -> Unit,
        onStatus: (String?) -> Unit,
    ): Boolean {
        val event = json.parseToJsonElement(raw).jsonObject
        val type = event["type"]?.jsonPrimitive?.content ?: return false
        val payload = event["data"]?.jsonObject ?: return false
        when (type) {
            "start" -> onStatus("正在思考…")
            "llm_response" -> payload["content"]?.jsonPrimitive?.content?.let(onText)
            "tool_result" -> {
                val tool = payload["tool"]?.jsonPrimitive?.content.orEmpty()
                onStatus(if (payload["result"]?.jsonPrimitive?.content == "Executing...") {
                    "正在使用 $tool 查询…"
                } else {
                    "已完成 $tool 查询"
                })
            }
            "done" -> {
                if (payload["success"]?.jsonPrimitive?.content != "true") {
                    throw ConversationFailure("助手未能完成回复，请重试。")
                }
                return true
            }
        }
        return false
    }

    fun close() = http.close()
}
