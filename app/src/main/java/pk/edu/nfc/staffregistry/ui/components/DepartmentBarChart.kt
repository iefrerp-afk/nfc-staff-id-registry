package pk.edu.nfc.staffregistry.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pk.edu.nfc.staffregistry.ui.theme.PrimaryNavy
import pk.edu.nfc.staffregistry.ui.theme.SecondaryTeal
import pk.edu.nfc.staffregistry.ui.theme.StatusWarningAmber
import pk.edu.nfc.staffregistry.ui.viewmodel.DepartmentStat

@Composable
fun DepartmentBarChartCard(
    activeStats: List<DepartmentStat>,
    allStats: List<DepartmentStat>,
    onDepartmentClick: (department: String, includeLeft: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var includeLeft by remember { mutableStateOf(false) }
    val stats = if (includeLeft) allStats else activeStats
    val maxCount = (stats.maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryBarColor = PrimaryNavy
    val secondaryBarColor = SecondaryTeal
    val warnColor = StatusWarningAmber

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (includeLeft) "All Staff by Department" else "Active Staff by Department",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${stats.size} departments • Tap any bar to filter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = includeLeft,
                    onClick = { includeLeft = !includeLeft },
                    label = { Text(if (includeLeft) "Incl. Left" else "Active Only", style = MaterialTheme.typography.labelSmall) }
                )
            }

            Spacer(Modifier.height(2.dp))

            stats.forEachIndexed { idx, stat ->
                val ratio = stat.totalCount.toFloat() / maxCount.toFloat()
                val syncedRatio = if (stat.totalCount > 0) stat.syncedCount.toFloat() / maxCount.toFloat() else 0f
                val barColor = if (idx % 2 == 0) primaryBarColor else secondaryBarColor

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDepartmentClick(stat.department, includeLeft) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stat.department,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(106.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                    ) {
                        val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = corner
                        )
                        if (ratio > 0f) {
                            val totalW = (size.width * ratio).coerceAtLeast(8.dp.toPx())
                            drawRoundRect(
                                color = if (stat.needsActionCount > 0) warnColor.copy(alpha = 0.72f) else barColor,
                                topLeft = Offset.Zero,
                                size = Size(totalW, size.height),
                                cornerRadius = corner
                            )
                            if (syncedRatio > 0f && stat.needsActionCount > 0) {
                                val syncW = (size.width * syncedRatio).coerceAtLeast(6.dp.toPx())
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset.Zero,
                                    size = Size(syncW, size.height),
                                    cornerRadius = corner
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stat.totalCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (stat.needsActionCount > 0) warnColor else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(28.dp)
                    )
                }
            }
        }
    }
}
