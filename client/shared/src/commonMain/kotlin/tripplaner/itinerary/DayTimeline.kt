package tripplaner.itinerary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun DayTimeline(day: TripDay, onEdit: (Stop) -> Unit, onDelete: (Stop) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 860.dp).fillMaxWidth().padding(horizontal = 28.dp, vertical = 24.dp)) {
            Text("第 ${day.id} 天  /  ${day.date}", color = colors.primary, style = style.labelLarge)
            Text(
                day.title,
                Modifier.padding(top = 6.dp, bottom = 4.dp).semantics { heading() },
                style = style.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            val activityCount = "${day.stops.size} 个活动"
            val summary = day.area?.let { "$it  ·  $activityCount" } ?: activityCount
            Text(summary, color = colors.onSurfaceVariant, style = style.bodyMedium)
            HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 14.dp))

            if (day.stops.isEmpty()) Text("这一天还没有安排活动。", color = colors.onSurfaceVariant)

            day.stops.forEachIndexed { index, stop ->
                StopRow(stop, onEdit = { onEdit(stop) }, onDelete = { onDelete(stop) })
                day.stops.getOrNull(index + 1)?.let { next ->
                    LegRow(day.legBetween(stop.id, next.id))
                }
            }
        }
    }
}

@Composable
private fun StopRow(stop: Stop, onEdit: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography
    val shape = RoundedCornerShape(8.dp)
    Row(verticalAlignment = Alignment.Top) {
        Row(
            modifier = Modifier.width(72.dp).padding(top = 16.dp, end = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stop.time ?: "待定", style = style.labelLarge, color = colors.primary, fontWeight = FontWeight.Bold)
            Box(Modifier.size(7.dp).background(colors.primary, CircleShape))
        }
        Column(
            modifier = Modifier.weight(1f).border(1.dp, colors.outlineVariant, shape)
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        ) {
            Text(stop.name, Modifier.semantics { heading() }, style = style.titleMedium, fontWeight = FontWeight.Bold)
            Text(stop.address ?: "地址待确认", Modifier.padding(top = 2.dp), style = style.bodyMedium, color = colors.onSurfaceVariant)
            Text(
                stop.durationMinutes?.let { "建议停留 $it 分钟" } ?: "停留时间待定",
                Modifier.padding(top = 6.dp),
                style = style.bodySmall,
                color = colors.onSurfaceVariant,
            )
            stop.note?.let {
                Text(it, Modifier.padding(top = 5.dp), style = style.bodySmall, color = Color(0xFF81521B))
            }
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = onEdit) { Text("改时间") }
                TextButton(onClick = onDelete) { Text("移除", color = colors.onSurfaceVariant) }
            }
        }
    }
}

@Composable
private fun LegRow(leg: Leg?) {
    val colors = MaterialTheme.colorScheme
    val duration = leg?.minutes?.let { "约 $it 分钟" } ?: "耗时待估算"
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 53.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(1.dp, 32.dp).background(colors.outlineVariant))
        Text(
            if (leg == null) "这段交通待估算" else leg.mode?.let { "$it · $duration" } ?: duration,
            modifier = Modifier.padding(start = 18.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}
