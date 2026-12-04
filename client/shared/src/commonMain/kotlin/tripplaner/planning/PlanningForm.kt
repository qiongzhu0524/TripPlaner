package tripplaner.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import tripplaner.itinerary.Trip

@Composable
internal fun PlanningForm(
    onGenerate: suspend (PlanInput) -> Trip,
    onOpen: (Trip) -> Unit,
    onSample: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var destination by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()) }
    var days by remember { mutableStateOf("2") }
    var generating by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val cleanDestination = destination.trim()
    val date = LocalDate.Formats.ISO.parseOrNull(startDate.trim())?.takeIf { it.year in 1..9999 }
    val count = days.toIntOrNull()?.takeIf { it in 1..30 }

    Column(
        modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("新建行程", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            destination, { destination = it; failure = null },
            modifier = Modifier.fillMaxWidth(), label = { Text("目的地") },
            placeholder = { Text("例如：杭州") }, singleLine = true, enabled = !generating,
            isError = cleanDestination.length > 100,
            supportingText = if (cleanDestination.length > 100) ({ Text("目的地最多 100 字") }) else null,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                startDate, { startDate = it; failure = null },
                modifier = Modifier.weight(2f), label = { Text("出发日期") },
                singleLine = true, enabled = !generating, isError = date == null,
                supportingText = { Text("YYYY-MM-DD") },
            )
            OutlinedTextField(
                days, { days = it; failure = null },
                modifier = Modifier.weight(1f), label = { Text("天数") },
                singleLine = true, enabled = !generating, isError = count == null,
                supportingText = { Text("1–30 天") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
        val status = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        if (generating) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("正在生成行程…", status, style = MaterialTheme.typography.bodyMedium)
        }
        failure?.let { Text(it, status, color = MaterialTheme.colorScheme.error) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !generating && cleanDestination.length in 1..100 && date != null && count != null,
                onClick = {
                    if (!generating && date != null && count != null) {
                        generating = true
                        failure = null
                        val input = PlanInput(cleanDestination, date, count)
                        scope.launch {
                            try {
                                onOpen(onGenerate(input))
                            } catch (e: PlanningFailure) {
                                failure = e.userMessage
                            } finally {
                                generating = false
                            }
                        }
                    }
                },
            ) { Text("生成行程") }
            onSample?.let { TextButton(onClick = it, enabled = !generating) { Text("查看样例") } }
            onCancel?.let { TextButton(onClick = it) { Text("返回当前行程") } }
        }
    }
}
