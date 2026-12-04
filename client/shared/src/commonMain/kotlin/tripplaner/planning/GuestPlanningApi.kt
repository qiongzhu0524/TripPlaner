package tripplaner.planning

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import tripplaner.itinerary.Leg
import tripplaner.itinerary.Stop
import tripplaner.itinerary.Trip
import tripplaner.itinerary.TripDay

@Serializable
internal data class PlanInput(
    val destination: String,
    @SerialName("start_date") val startDate: LocalDate,
    val days: Int,
)

internal class PlanningFailure(val userMessage: String) : Exception(userMessage)

internal class GuestPlanningApi(
    baseUrl: String,
    private val http: HttpClient = HttpClient {
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            requestTimeoutMillis = 190_000
        }
    },
) {
    private val endpoint = "${baseUrl.trimEnd('/')}/api/trip/guest/plan"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generate(input: PlanInput): Trip {
        try {
            val response = http.post(endpoint) {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(input))
            }
            when (response.status.value) {
                200 -> return json.decodeFromString<ItineraryBody>(response.bodyAsText()).toTrip()
                422 -> throw PlanningFailure("旅行条件无效，请检查出发日期和天数。")
                404, 503 -> throw PlanningFailure("后端未启用游客生成。")
                504 -> throw PlanningFailure("行程生成超时，请重试。")
                else -> throw PlanningFailure("这次没能生成行程，请重试。")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PlanningFailure) {
            throw e
        } catch (_: HttpRequestTimeoutException) {
            throw PlanningFailure("连接超时，请确认后端已启动后重试。")
        } catch (_: SerializationException) {
            throw PlanningFailure("后端返回的行程格式无效，请重试。")
        } catch (_: Exception) {
            throw PlanningFailure("无法连接后端，请确认服务已启动后重试。")
        }
    }

    fun close() = http.close()
}

@Serializable
private data class ItineraryBody(
    val destination: String,
    val days: List<ItineraryDayBody>,
) {
    fun toTrip(): Trip {
        if (destination.isBlank() || days.isEmpty()) throw SerializationException("Empty itinerary")
        val first = days.first().date
        val last = days.last().date
        return Trip(
            destination,
            if (first == last) first.toString() else "$first 至 $last",
            days.mapIndexed { index, day ->
                TripDay(
                    index + 1, day.date.toString(), day.title, day.area,
                    day.activities.map { Stop(it.id, it.time, it.name, it.address, it.durationMinutes, it.note) },
                    day.legs.map { Leg(it.from, it.to, it.mode, it.minutes) },
                )
            },
        )
    }
}

@Serializable
private data class ItineraryDayBody(
    val date: LocalDate,
    val title: String,
    val area: String? = null,
    val activities: List<StopBody>,
    val legs: List<LegBody>,
)

@Serializable
private data class StopBody(
    val id: String,
    val name: String,
    @SerialName("arrival_time") val time: String? = null,
    val address: String? = null,
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    val note: String? = null,
)

@Serializable
private data class LegBody(
    @SerialName("from_activity_id") val from: String,
    @SerialName("to_activity_id") val to: String,
    val mode: String? = null,
    @SerialName("estimated_minutes") val minutes: Int? = null,
)
