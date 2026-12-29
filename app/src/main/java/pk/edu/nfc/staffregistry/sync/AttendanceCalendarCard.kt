package pk.edu.nfc.staffregistry.sync

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.edu.nfc.staffregistry.ui.theme.PrimaryNavy
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusFutureBlue
import pk.edu.nfc.staffregistry.ui.theme.StatusSyncedGreen
import java.time.LocalDate

private val CALENDAR_PRESETS = listOf(
    "cycle" to "21st–20th",
    "this_month" to "This Month",
    "last_month" to "Last Month"
)

private val WEEKDAY_HEADERS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun AttendanceCalendarCard(
    personalNo: Int,
    syncClient: PortalSyncClient,
    syncPrefs: PortalSyncPrefs,
    onOpenSyncSettings: () -> Unit,
    onOpenWebCalendar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPreset by remember(personalNo) { mutableStateOf("cycle") }
    var reloadNonce by remember(personalNo) { mutableIntStateOf(0) }
    var isLoading by remember(personalNo) { mutableStateOf(false) }
    var timeline by remember(personalNo) { mutableStateOf<RemoteStaffTimeline?>(null) }
    var errorMessage by remember(personalNo) { mutableStateOf<String?>(null) }
    var selectedDay by remember(personalNo) { mutableStateOf<RemoteTimelineDay?>(null) }

    val configured = syncPrefs.isConfigured

    LaunchedEffect(personalNo, selectedPreset, reloadNonce, configured) {
        if (!configured) {
            timeline = null
            errorMessage = null
            selectedDay = null
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        selectedDay = null
        try {
            timeline = syncClient.fetchStaffTimeline(
                personalNo = personalNo.toString(),
                preset = selectedPreset
            )
        } catch (e: Exception) {
            errorMessage = e.message ?: "Unable to load attendance calendar."
        } finally {
            isLoading = false
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = PrimaryNavy,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Attendance Calendar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val periodSub = timeline?.periodLabel ?: "Live Mon–Sun biometric record"
                        Text(
                            text = periodSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (configured) {
                    IconButton(
                        enabled = !isLoading,
                        onClick = { reloadNonce++ }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Calendar")
                    }
                }
            }

            // Preset Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CALENDAR_PRESETS.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedPreset == key,
                        onClick = { selectedPreset = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            if (!configured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Enter your Sync API Token once to view this staff member's live Mon–Sun attendance calendar directly inside the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenSyncSettings,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Configure Sync Token")
                            }
                            OutlinedButton(
                                onClick = { onOpenWebCalendar(personalNo) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Live Portal")
                            }
                        }
                    }
                }
            } else if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text("Loading attendance calendar...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCriticalRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, StatusCriticalRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "Failed to load calendar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusCriticalRed
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { reloadNonce++ },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Retry")
                            }
                            OutlinedButton(
                                onClick = onOpenSyncSettings,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Sync Settings")
                            }
                        }
                    }
                }
            } else {
                val tl = timeline
                if (tl != null) {
                    // KPI Summary Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniCalendarStat(
                            label = "Present",
                            value = tl.presentDays.toString(),
                            color = StatusSyncedGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MiniCalendarStat(
                            label = "Absent",
                            value = tl.absentDays.toString(),
                            color = StatusCriticalRed,
                            modifier = Modifier.weight(1f)
                        )
                        MiniCalendarStat(
                            label = "Attendance",
                            value = "${tl.attendancePct}%",
                            color = StatusFutureBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Legend
                    Text(
                        text = "Green = Present • Red = Absent • Blue = Holiday • Tap any day for punch times",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Mon-Sun Weekday Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WEEKDAY_HEADERS.forEach { wd ->
                            Text(
                                text = wd,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Mon-Sun Calendar Cells
                    val cells: List<RemoteTimelineDay?> = remember(tl.days) {
                        if (tl.days.isEmpty()) {
                            emptyList()
                        } else {
                            val leadBlanks = try {
                                LocalDate.parse(tl.days.first().date).dayOfWeek.value - 1
                            } catch (_: Exception) {
                                0
                            }
                            buildList {
                                repeat(leadBlanks.coerceIn(0, 6)) { add(null) }
                                addAll(tl.days)
                                val rem = size % 7
                                if (rem != 0) repeat(7 - rem) { add(null) }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        cells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { day ->
                                    if (day == null) {
                                        Spacer(modifier = Modifier.weight(1f).height(52.dp))
                                    } else {
                                        val isSelected = selectedDay?.date == day.date
                                        CalendarDayTile(
                                            day = day,
                                            isSelected = isSelected,
                                            onClick = { selectedDay = day },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selected Day Detail Box
                    selectedDay?.let { d ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${d.dateLabel} (${d.day}) — ${d.status}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (d.punchCount > 0) {
                                    Text(
                                        text = "First: ${d.firstPunch}  •  Last: ${d.lastPunch}  •  Punches: ${d.punchCount}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (d.machines.isNotBlank() && d.machines != "—") {
                                        Text(
                                            text = "Machine: ${d.machines}" + if (d.methods.isNotBlank() && d.methods != "—") " (${d.methods})" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "No biometric punches recorded on this day.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Direct Link to Web Portal Calendar (for custom date ranges / HR edits)
            OutlinedButton(
                onClick = { onOpenWebCalendar(personalNo) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Full Calendar & Custom Dates in Live Portal")
            }
        }
    }
}

@Composable
private fun MiniCalendarStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalendarDayTile(
    day: RemoteTimelineDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bgColor, fgColor, borderColor) = when (day.badge) {
        "success" -> Triple(Color(0xFFE6F7EC), Color(0xFF14532D), Color(0xFF86EFAC))
        "danger" -> Triple(Color(0xFFFEF0F0), Color(0xFF991B1B), Color(0xFFFCA5A5))
        "info" -> Triple(Color(0xFFE6F4FE), Color(0xFF0C4A6E), Color(0xFF7DD3FC))
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        )
    }

    val dayNum = day.date.takeLast(2).trimStart('0').ifEmpty { day.dateLabel.take(2) }
    val shortSub = when {
        day.status == "Present" -> day.firstPunch.ifBlank { "P" }
        day.status == "Absent" -> "A"
        day.status == "Weekend" -> "Off"
        day.status.startsWith("Holiday") -> "Hol"
        day.status == "Exited" -> "EX"
        else -> day.status.take(3)
    }

    val finalBorder = if (isSelected) PrimaryNavy else borderColor
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(borderWidth, finalBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = dayNum,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fgColor,
            maxLines = 1
        )
        Text(
            text = shortSub,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}
