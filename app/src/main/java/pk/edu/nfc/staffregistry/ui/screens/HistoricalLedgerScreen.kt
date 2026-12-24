package pk.edu.nfc.staffregistry.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.ui.components.AdminShieldBadge
import pk.edu.nfc.staffregistry.ui.components.DropdownSelectorField
import pk.edu.nfc.staffregistry.ui.components.PersonalIdBadge
import pk.edu.nfc.staffregistry.ui.components.RegistrySearchBar
import pk.edu.nfc.staffregistry.ui.components.StatusChipBadge
import pk.edu.nfc.staffregistry.ui.components.syncStatusColor
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusSyncedGreen
import pk.edu.nfc.staffregistry.ui.theme.StatusWarningAmber

private data class StatusFilterDef(val shortLabel: String, val exactStatus: String?)

private val HISTORICAL_STATUS_FILTERS = listOf(
    StatusFilterDef("All", null),
    StatusFilterDef("Official Active", "Official Active (Synced All 3)"),
    StatusFilterDef("Missing", "Official — Missing on Machine(s)"),
    StatusFilterDef("Other Active", "Other Active Staff"),
    StatusFilterDef("Duplicate", "DUPLICATE Low ID — DO NOT USE"),
    StatusFilterDef("Overwritten", "OVERWRITTEN Conflict — Fix First"),
    StatusFilterDef("Verify", "Verify Owner"),
    StatusFilterDef("Inactive", "Inactive / Former — Do Not Reuse"),
    StatusFilterDef("Empty Slot", "Empty / Numeric Slot — Reserved")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoricalLedgerScreen(
    historicalIds: List<HistoricalIdEntity>,
    staffMaster: List<StaffMasterEntity>,
    blockedConflicts: List<BlockedConflictEntity>,
    focusedId: Int?,
    onClearFocusedId: () -> Unit,
    onOpenInStaffMaster: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<String?>(null) }
    var selectedDepartment by remember { mutableStateOf("All Departments") }
    var sortDescending by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<HistoricalIdEntity?>(null) }

    LaunchedEffect(focusedId, historicalIds) {
        if (focusedId != null) {
            val match = historicalIds.firstOrNull { it.personalNo == focusedId }
            if (match != null) {
                selectedItem = match
            }
            onClearFocusedId()
        }
    }

    val masterIds = remember(staffMaster) { staffMaster.map { it.personalNo }.toSet() }
    val conflictById = remember(blockedConflicts) { blockedConflicts.associateBy { it.id } }

    val deptOptions = remember(historicalIds) {
        listOf("All Departments") + historicalIds.map { it.department }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(historicalIds, query, selectedStatus, selectedDepartment, sortDescending) {
        val q = query.trim().lowercase()
        val list = historicalIds.filter { h ->
            val stOk = selectedStatus == null || h.registryStatus == selectedStatus
            val dOk = selectedDepartment == "All Departments" || h.department == selectedDepartment
            val qOk = q.isEmpty() ||
                h.personalNo.toString().contains(q) ||
                h.recommendedCleanName.lowercase().contains(q) ||
                h.af4cName.lowercase().contains(q) ||
                h.ckpgName.lowercase().contains(q) ||
                h.jymName.lowercase().contains(q) ||
                h.octNovPdfName.lowercase().contains(q) ||
                h.department.lowercase().contains(q) ||
                h.guidance.lowercase().contains(q)
            stOk && dOk && qOk
        }
        if (sortDescending) list.sortedByDescending { it.personalNo } else list.sortedBy { it.personalNo }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RegistrySearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search ID, clean name, machine names, PDF, guidance..."
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DropdownSelectorField(
                    label = "",
                    selectedValue = selectedDepartment,
                    options = deptOptions,
                    onSelect = { selectedDepartment = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { sortDescending = !sortDescending },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Sort, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (sortDescending) "ID Desc" else "ID Asc", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HISTORICAL_STATUS_FILTERS) { def ->
                FilterChip(
                    selected = selectedStatus == def.exactStatus,
                    onClick = { selectedStatus = def.exactStatus },
                    label = { Text(def.shortLabel) }
                )
            }
        }

        Text(
            text = "Showing ${filtered.size} of ${historicalIds.size} historical IDs",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
        )

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No historical IDs match your active filters.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(filtered, key = { it.personalNo }) { item ->
                    HistoricalIdCard(
                        item = item,
                        onClick = { selectedItem = item }
                    )
                }
            }
        }
    }

    selectedItem?.let { item ->
        val conflict = conflictById[item.personalNo]
        HistoricalIdDetailSheet(
            item = item,
            conflict = conflict,
            isInStaffMaster = item.personalNo in masterIds,
            onDismiss = { selectedItem = null },
            onJumpToOfficialId = { officialId ->
                val target = historicalIds.firstOrNull { it.personalNo == officialId }
                if (target != null) {
                    selectedItem = target
                } else {
                    selectedItem = null
                    if (officialId in masterIds) onOpenInStaffMaster(officialId)
                }
            },
            onOpenInStaffMaster = { id ->
                selectedItem = null
                onOpenInStaffMaster(id)
            }
        )
    }
}

private fun namesDiffer(af4c: String, other: String): Boolean {
    val a = af4c.trim().lowercase()
    val b = other.trim().lowercase()
    if (a == b) return false
    return true
}

@Composable
private fun HistoricalIdCard(
    item: HistoricalIdEntity,
    onClick: () -> Unit
) {
    val accent = syncStatusColor(item.registryStatus)
    val af4cDiffCkpg = namesDiffer(item.af4cName, item.ckpgName)
    val af4cDiffJym = namesDiffer(item.af4cName, item.jymName)
    val hasDiff = af4cDiffCkpg || af4cDiffJym

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PersonalIdBadge(personalNo = item.personalNo, accentColor = accent)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.recommendedCleanName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.department} • ${item.designation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusChipBadge(text = item.registryStatus, color = accent, modifier = Modifier.weight(1f, fill = false))
                if (item.adminRole.isNotBlank() && item.adminRole != "User") {
                    Spacer(Modifier.width(6.dp))
                    AdminShieldBadge(adminRole = item.adminRole)
                }
            }

            // 3 compact comparison indicators highlighting AF4C vs CKPG/JYM differences
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MachineNameMiniChip("AF4C", item.af4cName, isWarning = hasDiff && item.af4cName != "MISSING", modifier = Modifier.weight(1f))
                MachineNameMiniChip("CKPG", item.ckpgName, isWarning = af4cDiffCkpg, modifier = Modifier.weight(1f))
                MachineNameMiniChip("JYM", item.jymName, isWarning = af4cDiffJym, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MachineNameMiniChip(
    code: String,
    machineName: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    val isMissing = machineName.equals("MISSING", ignoreCase = true) || machineName.isBlank()
    val tint = when {
        isMissing -> StatusCriticalRed
        isWarning -> StatusWarningAmber
        else -> StatusSyncedGreen
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(code, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tint)
                if (isWarning && !isMissing) {
                    Spacer(Modifier.width(3.dp))
                    Icon(Icons.Default.CompareArrows, null, tint = tint, modifier = Modifier.size(11.dp))
                }
            }
            Text(
                text = machineName.ifBlank { "MISSING" },
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoricalIdDetailSheet(
    item: HistoricalIdEntity,
    conflict: BlockedConflictEntity?,
    isInStaffMaster: Boolean,
    onDismiss: () -> Unit,
    onJumpToOfficialId: (Int) -> Unit,
    onOpenInStaffMaster: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isBlockedConflict = item.registryStatus.startsWith("DUPLICATE") || item.registryStatus.startsWith("OVERWRITTEN")
    val notableAdmin = RegistryConstants.NOTABLE_ADMINS[item.personalNo]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PersonalIdBadge(personalNo = item.personalNo, accentColor = syncStatusColor(item.registryStatus))
                StatusChipBadge(text = item.registryStatus, color = syncStatusColor(item.registryStatus))
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.recommendedCleanName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${item.department} • ${item.designation}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (item.adminRole.isNotBlank() && item.adminRole != "User") {
                AdminShieldBadge(adminRole = item.adminRole)
                if (notableAdmin?.reviewWarning != null) {
                    Text(notableAdmin.reviewWarning, style = MaterialTheme.typography.bodySmall, color = StatusWarningAmber)
                }
            }

            // Red Warning Banner for DUPLICATE or OVERWRITTEN with 1-tap Jump to Correct Official ID
            if (isBlockedConflict) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusCriticalRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, StatusCriticalRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WarningAmber, null, tint = StatusCriticalRed)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "DO NOT USE / CONFLICT ON AF4C",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusCriticalRed
                            )
                        }
                        val targetId = conflict?.correctOfficialId
                        if (targetId != null) {
                            Text(
                                text = "Official ID for ${conflict.officialStaffName} (${conflict.department}) is #$targetId.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = { onJumpToOfficialId(targetId) },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusCriticalRed, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Jump to Correct Official ID #$targetId")
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Side-by-Side Terminal & Archive Comparison Table
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cross-Machine & Archive Comparison", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    ComparisonTableRow("AF4C211960443 (Main)", item.af4cName)
                    HorizontalDivider()
                    ComparisonTableRow("CKPG224760097", item.ckpgName)
                    HorizontalDivider()
                    ComparisonTableRow("JYM6243800108", item.jymName)
                    HorizontalDivider()
                    ComparisonTableRow(
                        "Oct-Nov PDF Archive",
                        if (item.octNovPdfName.isBlank()) "None (${item.octNovDays} days)" else "${item.octNovPdfName} (${item.octNovDays} days)"
                    )
                }
            }

            // Action Guidance Callout
            if (item.guidance.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Enrollment / Action Guidance", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(item.guidance, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (isInStaffMaster) {
                Button(
                    onClick = { onOpenInStaffMaster(item.personalNo) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open in Staff Master")
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ComparisonTableRow(sourceLabel: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(sourceLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (value.equals("MISSING", ignoreCase = true)) StatusCriticalRed else MaterialTheme.colorScheme.onSurface
        )
    }
}
