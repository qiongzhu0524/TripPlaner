package tripplaner.itinerary

internal data class Trip(val destination: String, val dateRange: String, val days: List<TripDay>) {
    fun withStopTime(dayId: Int, stopId: String, time: String): Trip = changeDay(dayId) { day ->
        if (day.timeError(stopId, time) != null) return@changeDay day
        day.copy(stops = day.stops.map { if (it.id == stopId) it.copy(time = time) else it })
    }

    fun withoutStop(dayId: Int, stopId: String): Trip = changeDay(dayId) { day ->
        day.copy(
            stops = day.stops.filterNot { it.id == stopId },
            legs = day.legs.filterNot { it.from == stopId || it.to == stopId },
        )
    }

    private fun changeDay(dayId: Int, change: (TripDay) -> TripDay): Trip =
        copy(days = days.map { if (it.id == dayId) change(it) else it })
}

internal data class TripDay(
    val id: Int,
    val date: String,
    val title: String,
    val area: String?,
    val stops: List<Stop>,
    val legs: List<Leg>,
) {
    fun legBetween(from: String, to: String): Leg? = legs.firstOrNull { it.from == from && it.to == to }

    fun timeError(stopId: String, time: String): String? {
        val index = stops.indexOfFirst { it.id == stopId }
        if (index == -1) return "活动已不存在"
        if (!clockTime.matches(time)) return "请输入有效的 24 小时时间，例如 09:30"
        val previous = (index - 1 downTo 0).firstNotNullOfOrNull { stops[it].time }
        val next = (index + 1 until stops.size).firstNotNullOfOrNull { stops[it].time }
        if (previous != null && time <= previous) return "须晚于前面已安排的 $previous"
        if (next != null && time >= next) return "须早于后面已安排的 $next"
        return null
    }
}

private val clockTime = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")

internal data class Stop(
    val id: String,
    val time: String?,
    val name: String,
    val address: String?,
    val durationMinutes: Int?,
    val note: String? = null,
)

internal data class Leg(val from: String, val to: String, val mode: String?, val minutes: Int?)
