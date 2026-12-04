package tripplaner.planning

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.encodedPath
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class GuestPlanningApiTest {
    private val input = PlanInput("杭州", LocalDate(2027, 1, 31), 1)

    @Test
    fun sendsOnlyPlanningConditionsAndMapsUnknownTiming() = runTest {
        val api = GuestPlanningApi("http://localhost:8000", HttpClient(MockEngine { request ->
            assertEquals("/api/trip/guest/plan", request.url.encodedPath)
            assertEquals(
                """{"destination":"杭州","start_date":"2027-01-31","days":1}""",
                (request.body as TextContent).text,
            )
            respond(
                """{"trip_id":"test","destination":"杭州","days":[
                    {"date":"2027-01-31","title":"西湖","activities":[
                        {"id":"lake","name":"西湖","arrival_time":null}
                    ],"legs":[]}
                ]}""",
            )
        }))
        try {
            val trip = api.generate(input)
            assertEquals("杭州", trip.destination)
            assertEquals("西湖", trip.days.single().stops.single().name)
            assertNull(trip.days.single().stops.single().time)
        } finally {
            api.close()
        }
    }

    @Test
    fun disabledApiDoesNotSilentlyReturnASample() = runTest {
        val api = GuestPlanningApi("http://localhost:8000", HttpClient(MockEngine {
            respond("", status = HttpStatusCode.ServiceUnavailable)
        }))
        try {
            val failure = assertFailsWith<PlanningFailure> { api.generate(input) }
            assertEquals("后端未启用游客生成。", failure.userMessage)
        } finally {
            api.close()
        }
    }
}
