package tripplaner.itinerary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TripTest {
    @Test
    fun editingAStopKeepsTheRestOfTheTripIntact() {
        val updated = sampleTrip.withStopTime(2, "chunxi", "13:00")
        val previousDay = sampleTrip.days[1]
        val updatedDay = updated.days[1]

        assertEquals("13:00", updatedDay.stops[1].time)
        assertEquals(previousDay.stops[1], updatedDay.stops[1].copy(time = "12:45"))
        assertEquals(previousDay.stops.filterNot { it.id == "chunxi" }, updatedDay.stops.filterNot { it.id == "chunxi" })
        assertEquals(previousDay.legs, updatedDay.legs)
        assertEquals(sampleTrip.days.filterNot { it.id == 2 }, updated.days.filterNot { it.id == 2 })
    }

    @Test
    fun deletingAMiddleStopDoesNotInventAConnectingLeg() {
        val updated = sampleTrip.withoutStop(2, "chunxi")

        assertEquals(listOf("panda", "taikoo"), updated.days[1].stops.map { it.id })
        assertEquals(emptyList(), updated.days[1].legs)
        assertNull(updated.days[1].legBetween("panda", "taikoo"))
        assertEquals(sampleTrip.days.filterNot { it.id == 2 }, updated.days.filterNot { it.id == 2 })
    }

    @Test
    fun invalidTimeCannotChangeTheTrip() {
        for (invalidTime in listOf("25:00", "12:60", "9:30", "08:30", "14:31")) {
            assertNotNull(sampleTrip.days[1].timeError("chunxi", invalidTime))
            assertEquals(sampleTrip, sampleTrip.withStopTime(2, "chunxi", invalidTime))
        }
    }
}
