package tripplaner.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension
import tripplaner.planning.TripPlanerApp

fun main() = application {
    Window(
        title = "TripPlaner",
        state = rememberWindowState(width = 1080.dp, height = 760.dp),
        onCloseRequest = ::exitApplication,
    ) {
        window.minimumSize = Dimension(750, 540)
        TripPlanerApp(System.getenv("TRIPPLANER_API_URL") ?: "http://127.0.0.1:8000")
    }
}
