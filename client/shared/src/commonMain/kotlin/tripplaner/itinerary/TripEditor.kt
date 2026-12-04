package tripplaner.itinerary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import tripplaner.resources.Res
import tripplaner.resources.undo

private val editorColors = lightColorScheme(
    primary = Color(0xFF155D50),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEEE7),
    onPrimaryContainer = Color(0xFF15493E),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF3F6F5),
    onSurface = Color(0xFF182322),
    onSurfaceVariant = Color(0xFF52625F),
    outlineVariant = Color(0xFFDCE5E1),
    error = Color(0xFF9C333C),
)

private val editorTypography = Typography().let {
    it.copy(
        headlineSmall = it.headlineSmall.copy(letterSpacing = 0.sp),
        titleMedium = it.titleMedium.copy(letterSpacing = 0.sp),
        bodyLarge = it.bodyLarge.copy(letterSpacing = 0.sp),
        bodyMedium = it.bodyMedium.copy(letterSpacing = 0.sp),
        bodySmall = it.bodySmall.copy(letterSpacing = 0.sp),
        labelLarge = it.labelLarge.copy(letterSpacing = 0.sp),
    )
}

@Composable
internal fun TripPlanerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = editorColors, typography = editorTypography, content = content)
}

@Composable
internal fun TripEditor(
    initialTrip: Trip = sampleTrip,
    isSample: Boolean = true,
    onNewTrip: (() -> Unit)? = null,
) {
    var trip by remember { mutableStateOf(initialTrip) }
    var previousTrip by remember { mutableStateOf<Trip?>(null) }
    var selectedDay by remember { mutableStateOf(initialTrip.days.first().id) }
    var editingStop by remember { mutableStateOf<Stop?>(null) }
    var deletingStop by remember { mutableStateOf<Stop?>(null) }
    val day = trip.days.first { it.id == selectedDay }

    fun applyChange(updated: Trip) {
        if (updated != trip) {
            previousTrip = trip
            trip = updated
        }
    }

    TripPlanerTheme {
        Surface(Modifier.fillMaxSize()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("TripPlaner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (isSample) "样例行程 · 改动不保存" else "游客行程 · 改动不保存",
                        modifier = Modifier.weight(1f).padding(start = 16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    UndoButton(
                        enabled = previousTrip != null,
                        onClick = {
                            previousTrip?.let { trip = it }
                            previousTrip = null
                        },
                    )
                    onNewTrip?.let { TextButton(onClick = it) { Text("新建行程") } }
                }
                HorizontalDivider()
                Row(Modifier.weight(1f)) {
                    DayNavigation(trip, selectedDay, onSelectDay = { selectedDay = it })
                    Box(Modifier.fillMaxHeight().width(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    key(day.id) {
                        DayTimeline(
                            day = day,
                            onEdit = { editingStop = it },
                            onDelete = { deletingStop = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        editingStop?.let { stop ->
            EditTimeDialog(day, stop, onClose = { editingStop = null }) { time ->
                applyChange(trip.withStopTime(day.id, stop.id, time))
                editingStop = null
            }
        }
        deletingStop?.let { stop ->
            AlertDialog(
                onDismissRequest = { deletingStop = null },
                shape = RoundedCornerShape(8.dp),
                title = { Text("移除这站？") },
                text = { Text("将「${stop.name}」从第 ${day.id} 天移除，其他天不变。") },
                confirmButton = {
                    TextButton(onClick = {
                        applyChange(trip.withoutStop(day.id, stop.id))
                        deletingStop = null
                    }) { Text("移除", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { deletingStop = null }) { Text("取消") } },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UndoButton(enabled: Boolean, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text("撤销修改") } },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(painterResource(Res.drawable.undo), contentDescription = "撤销修改")
        }
    }
}

@Composable
private fun DayNavigation(trip: Trip, selectedDay: Int, onSelectDay: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography
    Column(
        modifier = Modifier.width(232.dp).fillMaxHeight().background(colors.surfaceContainer)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${trip.destination} · ${trip.days.size} 日行程", Modifier.semantics { heading() }, style = style.headlineSmall)
            Text(trip.dateRange, style = style.bodySmall, color = colors.onSurfaceVariant)
        }
        HorizontalDivider()
        Text("行程安排", style = style.labelLarge, color = colors.onSurfaceVariant)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            trip.days.forEach { day ->
                val selected = selectedDay == day.id
                val shape = RoundedCornerShape(8.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().clip(shape)
                        .then(if (selected) Modifier.background(colors.primaryContainer).border(1.dp, Color(0xFFAACEC0), shape) else Modifier)
                        .selectable(selected, role = Role.Tab, onClick = { onSelectDay(day.id) })
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(32.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (selected) colors.primary else colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${day.id}", color = if (selected) colors.onPrimary else colors.primary, fontWeight = FontWeight.Bold)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(day.date, color = colors.onSurfaceVariant, style = style.bodySmall)
                        Text(day.title, color = colors.onSurface, style = style.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditTimeDialog(day: TripDay, stop: Stop, onClose: () -> Unit, onApply: (String) -> Unit) {
    var input by remember(stop.id) { mutableStateOf(stop.time.orEmpty()) }
    val time = input.trim()
    val error = day.timeError(stop.id, time)
    AlertDialog(
        onDismissRequest = onClose,
        shape = RoundedCornerShape(8.dp),
        title = { Text("修改到达时间") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stop.name)
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("到达时间（HH:mm）") },
                    singleLine = true,
                    isError = time.isNotEmpty() && error != null,
                    supportingText = error?.takeIf { time.isNotEmpty() }?.let { { Text(it) } },
                )
            }
        },
        confirmButton = {
            Button(enabled = error == null, onClick = { onApply(time) }) { Text("应用") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("取消") } },
    )
}
