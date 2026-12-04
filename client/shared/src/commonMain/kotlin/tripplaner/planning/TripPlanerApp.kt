package tripplaner.planning

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import tripplaner.itinerary.Trip
import tripplaner.itinerary.TripEditor
import tripplaner.itinerary.TripPlanerTheme
import tripplaner.itinerary.sampleTrip

@Composable
fun TripPlanerApp(baseUrl: String) {
    val api = remember(baseUrl) { GuestPlanningApi(baseUrl) }
    DisposableEffect(api) { onDispose { api.close() } }
    PlanningWorkspace(onGenerate = api::generate)
}

@Composable
internal fun PlanningWorkspace(onGenerate: suspend (PlanInput) -> Trip) {
    var openedTrip by remember { mutableStateOf<OpenedTrip?>(null) }
    var showForm by remember { mutableStateOf(false) }

    fun open(trip: Trip, isSample: Boolean) {
        openedTrip = OpenedTrip(trip, isSample)
        showForm = false
    }

    TripPlanerTheme {
        Surface(Modifier.fillMaxSize()) {
            val current = openedTrip
            if (current == null) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    PlanningForm(onGenerate, onOpen = { open(it, false) }, onSample = { open(sampleTrip, true) })
                }
            } else {
                key(current) {
                    TripEditor(current.trip, current.isSample, onNewTrip = { showForm = true })
                }
                if (showForm) {
                    Dialog(onDismissRequest = { showForm = false }) {
                        Surface(
                            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            PlanningForm(
                                onGenerate,
                                onOpen = { open(it, false) },
                                onCancel = { showForm = false },
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private class OpenedTrip(val trip: Trip, val isSample: Boolean)
