package pk.edu.nfc.staffregistry.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.export.BackupPreview
import pk.edu.nfc.staffregistry.data.export.CsvExportType
import pk.edu.nfc.staffregistry.data.export.StaffImportPreview
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.data.prefs.ThemeMode
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import pk.edu.nfc.staffregistry.ui.components.AdminShieldBadge
import pk.edu.nfc.staffregistry.ui.components.PersonalIdBadge
import pk.edu.nfc.staffregistry.ui.components.RegistrySearchBar
import pk.edu.nfc.staffregistry.ui.components.SectionHeaderLabel
import pk.edu.nfc.staffregistry.ui.components.StatusChipBadge
import pk.edu.nfc.staffregistry.ui.theme.PrimaryNavy
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusFutureBlue
import pk.edu.nfc.staffregistry.ui.theme.StatusNeutralSlate
import pk.edu.nfc.staffregistry.ui.theme.StatusSyncedGreen
import pk.edu.nfc.staffregistry.ui.theme.StatusWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsToolsScreen(
    selectedSubTab: Int,
    onSubTabChange: (Int) -> Unit,
    conflicts: List<BlockedConflictEntity>,
    staffMaster: List<StaffMasterEntity>,
    historicalIds: List<HistoricalIdEntity>,
    filledNewHiresCount: Int,
    seedVersion: Int,
    themeMode: ThemeMode,
    pendingBackupPreview: BackupPreview?,
    pendingStaffImportPreview: StaffImportPreview?,
    onSetConflictResolved: (Int, Boolean) -> Unit,
    onJumpToOfficialId: (Int) -> Unit,
    onOpenStaffDetail: (Int) -> Unit,
    onToggleStaffMachine: (Int, String, Boolean) -> Unit,
    onUpdateOffboardingChecklist: (Int, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onExportJsonBackup: (Uri) -> Unit,
    onInspectBackupJson: (Uri) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onConfirmRestoreBackup: (Boolean) -> Unit,
    onExportCsv: (Uri, CsvExportType) -> Unit,
    onExportXlsx: (Uri) -> Unit,
    onInspectStaffImport: (Uri) -> Unit,
    onDismissStaffImport: () -> Unit,
    onConfirmStaffImport: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSyncV22SeedKeepingEdits: () -> Unit,
    onResetToOriginalSeed: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            listOf("Conflicts", "Missing", "Offboard", "Tools").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedSubTab == idx,
                    onClick = { onSubTabChange(idx) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 4),
                    icon = {}
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when (selectedSubTab) {
            0 -> ConflictsSubTab(
                conflicts = conflicts,
                onSetResolved = onSetConflictResolved,
                onJumpToOfficialId = onJumpToOfficialId
            )
            1 -> MissingChecklistSubTab(
                staffMaster = staffMaster,
                onToggleMachine = onToggleStaffMachine
            )
            2 -> LeftAndOffboardingSubTab(
                staffMaster = staffMaster,
                historicalIds = historicalIds,
                conflicts = conflicts,
                onUpdateOffboardingChecklist = onUpdateOffboardingChecklist,
                onOpenStaffDetail = onOpenStaffDetail,
                onOpenConflictsTab = { onSubTabChange(0) },
                onJumpToOfficialId = onJumpToOfficialId
            )
            else -> BackupAndSettingsSubTab(
                staffCount = staffMaster.size,
                activeStaffCount = staffMaster.count { it.employmentStatus == RegistryConstants.EMP_ACTIVE },
                historicalCount = historicalIds.size,
                filledNewHiresCount = filledNewHiresCount,
                conflictsCount = conflicts.size,
                seedVersion = seedVersion,
                themeMode = themeMode,
                onExportJsonBackup = onExportJsonBackup,
                onInspectBackupJson = onInspectBackupJson,
                onExportCsv = onExportCsv,
                onExportXlsx = onExportXlsx,
                onInspectStaffImport = onInspectStaffImport,
                onSetThemeMode = onSetThemeMode,
                onSyncV22SeedKeepingEdits = onSyncV22SeedKeepingEdits,
                onResetToOriginalSeed = onResetToOriginalSeed
            )
        }
    }

    // JSON Backup Preview & Confirmation Dialog
    pendingBackupPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text("Restore v${preview.sourceSchemaVersion} JSON Backup?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Backup contents verified:", fontWeight = FontWeight.Bold)
                    Text("• Staff Master: ${preview.staffMasterCount} (${preview.activeStaffCount} Active, ${preview.departedStaffCount} Departed)")
                    Text("• Historical 451 Ledger: ${preview.historicalCount} rows")
                    Text("• New Hires (525+): ${preview.filledNewHiresCount} filled / ${preview.totalSlotsCount} slots")
                    Text("• Blocked Conflicts: ${preview.conflictsCount} (${preview.resolvedConflictsCount} resolved)")
                    if (preview.sourceSchemaVersion == 1) {
                        Text(
                            "v1 backup detected — v2 fields (Employment Status, Exit Date, Priorities) will be upgraded safely with sensible defaults.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusFutureBlue
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Choose 'Replace All' to overwrite current database or 'Merge' to upsert matching IDs.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onConfirmRestoreBackup(false) }) { Text("Merge") }
                    Button(onClick = { onConfirmRestoreBackup(true) }) { Text("Replace All") }
                }
            },
            dismissButton = { TextButton(onClick = onDismissBackupPreview) { Text("Cancel") } }
        )
    }

    // CSV / XLSX Staff Import Preview Diff Dialog
    pendingStaffImportPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissStaffImport,
            title = { Text("Import Staff Master Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Source: ${preview.sourceName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• New staff to add: ${preview.rowsToAdd.size}", color = StatusSyncedGreen, fontWeight = FontWeight.Bold)
                    Text("• Existing staff to update: ${preview.rowsToUpdate.size}", color = StatusFutureBlue, fontWeight = FontWeight.Bold)
                    Text("• Unchanged / skipped rows: ${preview.skippedCount}")
                    if (preview.rowsToAdd.isEmpty() && preview.rowsToUpdate.isEmpty()) {
                        Text("No changes detected in the selected file.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = preview.rowsToAdd.isNotEmpty() || preview.rowsToUpdate.isNotEmpty(),
                    onClick = onConfirmStaffImport
                ) { Text("Apply Import") }
            },
            dismissButton = { TextButton(onClick = onDismissStaffImport) { Text("Cancel") } }
        )
    }
}

// =============================================================================
// SUB-TAB A: PRIORITY-GROUPED CONFLICTS (P1 Red, P2 Amber, P3 Blue)
// =============================================================================

@Composable
private fun ConflictsSubTab(
    conflicts: List<BlockedConflictEntity>,
    onSetResolved: (Int, Boolean) -> Unit,
    onJumpToOfficialId: (Int) -> Unit
) {
    var filterMode by remember { mutableStateOf("Unresolved") }
    var pendingToggle by remember { mutableStateOf<Pair<BlockedConflictEntity, Boolean>?>(null) }

    val visible = remember(conflicts, filterMode) {
        when (filterMode) {
            "Unresolved" -> conflicts.filter { !it.isResolved }
            "Resolved" -> conflicts.filter { it.isResolved }
            else -> conflicts
        }
    }

    val p1Urgent = visible.filter { it.priority.startsWith("P1") }.sortedBy { it.id }
    val p2FormerLeft = visible.filter { it.priority.startsWith("P2 — Former") }.sortedBy { it.id }
    val p2Verify = visible.filter { it.priority.startsWith("P2") && !it.priority.startsWith("P2 — Former") }.sortedBy { it.id }
    val p3Vacated = visible.filter { !it.priority.startsWith("P1") && !it.priority.startsWith("P2") }.sortedBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "conflict_filter_row") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val unresolvedCount = conflicts.count { !it.isResolved }
                val resolvedCount = conflicts.count { it.isResolved }
                FilterChip(selected = filterMode == "Unresolved", onClick = { filterMode = "Unresolved" }, label = { Text("Unresolved ($unresolvedCount)") })
                FilterChip(selected = filterMode == "Resolved", onClick = { filterMode = "Resolved" }, label = { Text("Resolved ($resolvedCount)") })
                FilterChip(selected = filterMode == "All", onClick = { filterMode = "All" }, label = { Text("All (${conflicts.size})") })
            }
        }

        if (p1Urgent.isNotEmpty()) {
            item(key = "hdr_p1") {
                SectionHeaderLabel("P1 — URGENT (Both Active) [${p1Urgent.size}]", color = StatusCriticalRed)
            }
            items(p1Urgent, key = { it.id }) { item ->
                ConflictCard(item, StatusCriticalRed, onJumpToOfficialId) { checked -> pendingToggle = item to checked }
            }
        }

        if (p2FormerLeft.isNotEmpty()) {
            item(key = "hdr_p2_left") {
                SectionHeaderLabel("P2 — Former Owner Left [${p2FormerLeft.size}]", color = StatusWarningAmber)
            }
            items(p2FormerLeft, key = { it.id }) { item ->
                ConflictCard(item, StatusWarningAmber, onJumpToOfficialId) { checked -> pendingToggle = item to checked }
            }
        }

        if (p2Verify.isNotEmpty()) {
            item(key = "hdr_p2_verify") {
                SectionHeaderLabel("P2 — Verify Former vs New [${p2Verify.size}]", color = StatusWarningAmber)
            }
            items(p2Verify, key = { it.id }) { item ->
                ConflictCard(item, StatusWarningAmber, onJumpToOfficialId) { checked -> pendingToggle = item to checked }
            }
        }

        if (p3Vacated.isNotEmpty()) {
            item(key = "hdr_p3") {
                SectionHeaderLabel("P3 — Vacated Slots Reused on AF4C [${p3Vacated.size}]", color = StatusFutureBlue)
            }
            items(p3Vacated, key = { it.id }) { item ->
                ConflictCard(item, StatusFutureBlue, onJumpToOfficialId) { checked -> pendingToggle = item to checked }
            }
        }

        if (visible.isEmpty()) {
            item(key = "no_conflicts") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No conflicts in this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }

    pendingToggle?.let { (conflict, targetResolved) ->
        AlertDialog(
            onDismissRequest = { pendingToggle = null },
            title = { Text(if (targetResolved) "Mark Conflict Resolved?" else "Reopen Conflict?") },
            text = {
                Text(
                    if (targetResolved) {
                        "Confirm that ID #${conflict.id} (${conflict.officialStaffName}) [${conflict.priority}] has been physically fixed on the biometric terminal(s)?"
                    } else {
                        "Reopen conflict ID #${conflict.id} (${conflict.officialStaffName}) for further audit?"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetResolved(conflict.id, targetResolved)
                    pendingToggle = null
                }) { Text("Confirm", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pendingToggle = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ConflictCard(
    item: BlockedConflictEntity,
    accent: Color,
    onJumpToOfficialId: (Int) -> Unit,
    onRequestToggleResolved: (Boolean) -> Unit
) {
    val activeAccent = if (item.isResolved) StatusSyncedGreen else accent
    val adminAlert = RegistryConstants.NOTABLE_ADMINS[item.id]

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PersonalIdBadge(personalNo = item.id, accentColor = activeAccent)
                    if (item.correctOfficialId != null) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = activeAccent, modifier = Modifier.size(16.dp))
                        PersonalIdBadge(personalNo = item.correctOfficialId, accentColor = StatusSyncedGreen)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (item.isResolved) "Resolved" else "Open", style = MaterialTheme.typography.labelSmall, color = activeAccent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = item.isResolved, onCheckedChange = onRequestToggleResolved)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusChipBadge(text = item.priority, color = activeAccent)
                if (adminAlert != null) {
                    AdminShieldBadge(adminRole = adminAlert.roleLabel, isUrgent = !item.isResolved)
                }
            }

            Text(
                text = "AF4C: \"${item.currentNameOnAf4c}\"  →  Official: ${item.officialStaffName} (${item.department})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (item.originalOwnerStatus.isNotBlank()) {
                Text("Original Owner: ${item.originalOwnerStatus}", style = MaterialTheme.typography.labelSmall, color = activeAccent)
            }
            Text(item.ruleAction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (item.correctOfficialId != null) {
                OutlinedButton(
                    onClick = { onJumpToOfficialId(item.correctOfficialId) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Jump to Official ID #${item.correctOfficialId}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

// =============================================================================
// SUB-TAB B: MISSING (13) INTERACTIVE CHECKLIST
// =============================================================================

@Composable
private fun MissingChecklistSubTab(
    staffMaster: List<StaffMasterEntity>,
    onToggleMachine: (Int, String, Boolean) -> Unit
) {
    val checklistItems = remember(staffMaster) {
        staffMaster
            .filter {
                it.employmentStatus == RegistryConstants.EMP_ACTIVE &&
                    (it.personalNo in RegistryConstants.ORIGINAL_MISSING_IDS ||
                        it.onAf4c != "Yes" || it.onCkpg != "Yes" || it.onJym != "Yes")
            }
            .sortedBy { it.personalNo }
    }

    val completedCount = checklistItems.count { it.onAf4c == "Yes" && it.onCkpg == "Yes" && it.onJym == "Yes" }
    val totalCount = checklistItems.size.coerceAtLeast(1)
    val progress = (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "missing_progress") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Terminal Enrollment Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "$completedCount / ${checklistItems.size} completed",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (completedCount == checklistItems.size) StatusSyncedGreen else StatusWarningAmber
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (completedCount == checklistItems.size) StatusSyncedGreen else PrimaryNavy,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        "Tick off each terminal as you enroll the employee under their exact Official ID. Changes sync live to Staff Master & 451 Ledger.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(checklistItems, key = { it.personalNo }) { staff ->
            val allDone = staff.onAf4c == "Yes" && staff.onCkpg == "Yes" && staff.onJym == "Yes"
            val labelSuggestion = RegistryConstants.MACHINE_LABEL_SUGGESTIONS[staff.personalNo]
                ?: RegistryBusinessRules.deriveMachineDisplayName(staff.staffName)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (allDone) StatusSyncedGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        PersonalIdBadge(
                            personalNo = staff.personalNo,
                            accentColor = if (allDone) StatusSyncedGreen else StatusCriticalRed
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(staff.staffName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${staff.department} • ${staff.designation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Machine Label: $labelSuggestion", style = MaterialTheme.typography.labelSmall, color = PrimaryNavy)
                        }
                        StatusChipBadge(
                            text = if (allDone) "Synced" else "Pending",
                            color = if (allDone) StatusSyncedGreen else StatusCriticalRed
                        )
                    }

                    if (staff.personalNo == 503) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusWarningAmber.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, StatusWarningAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WarningAmber, null, tint = StatusWarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Label as 'Asad Ali (Sports)' to avoid confusion with ID 190 (Mr. Asad Ali, ME)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusWarningAmber
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TerminalCheckbox("AF4C", staff.onAf4c == "Yes") { onToggleMachine(staff.personalNo, "AF4C", it) }
                        TerminalCheckbox("CKPG", staff.onCkpg == "Yes") { onToggleMachine(staff.personalNo, "CKPG", it) }
                        TerminalCheckbox("JYM", staff.onJym == "Yes") { onToggleMachine(staff.personalNo, "JYM", it) }
                    }
                }
            }
        }
    }
}

// =============================================================================
// SUB-TAB C: LEFT & OFFBOARDING (119) — 3 PRIORITY GROUPS
// =============================================================================

@Composable
private fun LeftAndOffboardingSubTab(
    staffMaster: List<StaffMasterEntity>,
    historicalIds: List<HistoricalIdEntity>,
    conflicts: List<BlockedConflictEntity>,
    onUpdateOffboardingChecklist: (Int, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onOpenStaffDetail: (Int) -> Unit,
    onOpenConflictsTab: () -> Unit,
    onJumpToOfficialId: (Int) -> Unit
) {
    var historicalArchiveExpanded by remember { mutableStateOf(false) }
    var archiveSearch by remember { mutableStateOf("") }

    val histById = remember(historicalIds) { historicalIds.associateBy { it.personalNo } }
    val conflictById = remember(conflicts) { conflicts.associateBy { it.id } }

    // Group 1: Confirmed Recent Left / Terminated (ID 316 & ID 179 first, plus any newly offboarded staff)
    val recentLeft = remember(staffMaster) {
        staffMaster
            .filter { RegistryConstants.isDepartedEmploymentStatus(it.employmentStatus) }
            .sortedWith(
                compareByDescending<StaffMasterEntity> { it.personalNo in RegistryConstants.NOTABLE_ADMINS }
                    .thenByDescending { it.personalNo }
            )
    }
    val recentLeftIds = remember(recentLeft) { recentLeft.map { it.personalNo }.toSet() }

    // Group 2: Former Owners of Overwritten IDs (IDs 17, 18*, 25, 52)
    val formerOverwritten = remember(historicalIds, recentLeftIds) {
        historicalIds
            .filter { it.employmentStatus == "Left (Former Owner)" && it.personalNo !in recentLeftIds }
            .sortedBy { it.personalNo }
    }
    val formerIds = remember(formerOverwritten) { formerOverwritten.map { it.personalNo }.toSet() }

    // Group 3: Historical Left / Inactive (113 IDs)
    val historicalInactive = remember(historicalIds, recentLeftIds, formerIds) {
        historicalIds
            .filter { it.employmentStatus == "Left / Inactive" && it.personalNo !in recentLeftIds && it.personalNo !in formerIds }
            .sortedBy { it.personalNo }
    }
    val filteredHistoricalInactive = remember(historicalInactive, archiveSearch) {
        val q = archiveSearch.trim().lowercase()
        if (q.isEmpty()) historicalInactive
        else historicalInactive.filter {
            it.personalNo.toString().contains(q) ||
                it.recommendedCleanName.lowercase().contains(q) ||
                it.department.lowercase().contains(q)
        }
    }

    val totalDeparted = recentLeft.size + formerOverwritten.size + historicalInactive.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "offboard_summary_hdr") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, null, tint = StatusWarningAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$totalDeparted Locked / Departed IDs (${recentLeft.size} Recent • ${formerOverwritten.size} Overwritten • ${historicalInactive.size} Historical). NEVER reuse — assign 525+.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // GROUP 1: Confirmed Recent Left (Red)
        item(key = "grp1_hdr") {
            SectionHeaderLabel("Group 1 — Confirmed Recent Left (${recentLeft.size})", color = StatusCriticalRed)
        }
        items(recentLeft, key = { "recent_${it.personalNo}" }) { staff ->
            val adminRole = histById[staff.personalNo]?.adminRole?.takeIf { it.isNotBlank() && it != "User" }
                ?: RegistryConstants.NOTABLE_ADMINS[staff.personalNo]?.roleLabel
            val isFullyOffboarded = !RegistryBusinessRules.isOffboardingIncomplete(staff, adminRole)

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (!isFullyOffboarded) 1.5.dp else 1.dp,
                    color = if (isFullyOffboarded) StatusSyncedGreen.copy(alpha = 0.5f) else StatusCriticalRed.copy(alpha = 0.6f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            PersonalIdBadge(
                                personalNo = staff.personalNo,
                                accentColor = if (isFullyOffboarded) StatusSyncedGreen else StatusCriticalRed
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(staff.staffName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${staff.department} • ${staff.designation}" +
                                        if (staff.exitDate.isNotBlank()) " • Exit: ${staff.exitDate}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusChipBadge(
                            text = if (isFullyOffboarded) "Wiped" else staff.employmentStatus,
                            color = if (isFullyOffboarded) StatusSyncedGreen else StatusCriticalRed
                        )
                    }

                    // URGENT SECURITY Banner for ID 316 (or any departed Admin)
                    if (adminRole != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (staff.adminRevoked) StatusSyncedGreen.copy(alpha = 0.10f) else StatusCriticalRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (staff.adminRevoked) StatusSyncedGreen.copy(alpha = 0.4f) else StatusCriticalRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.GppMaybe, null, tint = if (staff.adminRevoked) StatusSyncedGreen else StatusCriticalRed, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (staff.adminRevoked) "Admin Revoked ($adminRole)" else "URGENT SECURITY: Admin on $adminRole",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (staff.adminRevoked) StatusSyncedGreen else StatusCriticalRed
                                    )
                                }
                                if (!staff.adminRevoked) {
                                    Text(
                                        text = "Verify a 2nd active Admin exists alongside ID 270 (Mr. Waqas Irshad), revoke Admin on $adminRole, wipe FP/Face/PIN on all 3 machines, and rotate Comm Key.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Admin Revoked & Comm Key Rotated", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Switch(
                                        checked = staff.adminRevoked,
                                        onCheckedChange = { checked ->
                                            onUpdateOffboardingChecklist(staff.personalNo, null, null, null, checked)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 3-Machine Biometric Wipe Checkboxes
                    Text("Wiped FP / Face / PIN on Terminals:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TerminalCheckbox("AF4C", staff.biometricsWipedAf4c) {
                            onUpdateOffboardingChecklist(staff.personalNo, it, null, null, null)
                        }
                        TerminalCheckbox("CKPG", staff.biometricsWipedCkpg) {
                            onUpdateOffboardingChecklist(staff.personalNo, null, it, null, null)
                        }
                        TerminalCheckbox("JYM", staff.biometricsWipedJym) {
                            onUpdateOffboardingChecklist(staff.personalNo, null, null, it, null)
                        }
                    }

                    OutlinedButton(
                        onClick = { onOpenStaffDetail(staff.personalNo) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Full Profile / Edit Exit Date")
                    }
                }
            }
        }

        // GROUP 2: Former Owners of Overwritten IDs (Amber: 17, 18*, 25, 52)
        item(key = "grp2_hdr") {
            Spacer(Modifier.height(4.dp))
            SectionHeaderLabel("Group 2 — Former Owners of Overwritten IDs (${formerOverwritten.size})", color = StatusWarningAmber)
        }
        items(formerOverwritten, key = { "former_${it.personalNo}" }) { hist ->
            val conflict = conflictById[hist.personalNo]
            val isAdmin = hist.adminRole.isNotBlank() && hist.adminRole != "User"
            val resolved = conflict?.isResolved == true
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (isAdmin && !resolved) StatusCriticalRed.copy(alpha = 0.55f) else StatusWarningAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PersonalIdBadge(personalNo = hist.personalNo, accentColor = if (isAdmin && !resolved) StatusCriticalRed else StatusWarningAmber)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(hist.recommendedCleanName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("AF4C Overwritten by: ${hist.af4cName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (isAdmin) {
                            AdminShieldBadge(adminRole = hist.adminRole, isUrgent = !resolved)
                        }
                    }
                    Text(hist.guidance, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenConflictsTab, shape = RoundedCornerShape(10.dp)) {
                            Text("Manage in Conflicts", style = MaterialTheme.typography.labelMedium)
                        }
                        conflict?.correctOfficialId?.let { targetId ->
                            OutlinedButton(onClick = { onJumpToOfficialId(targetId) }, shape = RoundedCornerShape(10.dp)) {
                                Text("Target ID #$targetId", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // GROUP 3: Collapsible Gray Historical Left / Inactive (113 IDs)
        item(key = "grp3_card") {
            Spacer(Modifier.height(4.dp))
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { historicalArchiveExpanded = !historicalArchiveExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Group 3 — Historical Left / Inactive (${historicalInactive.size} IDs)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusNeutralSlate
                            )
                            Text(
                                text = if (historicalArchiveExpanded) "Tap to collapse archive" else "0 punches in Oct–Dec • Locked forever • Tap to search",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (historicalArchiveExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Archive"
                        )
                    }

                    AnimatedVisibility(visible = historicalArchiveExpanded) {
                        RegistrySearchBar(
                            query = archiveSearch,
                            onQueryChange = { archiveSearch = it },
                            placeholder = "Search ${historicalInactive.size} archived departed IDs..."
                        )
                    }
                }
            }
        }

        if (historicalArchiveExpanded) {
            items(filteredHistoricalInactive, key = { "hist_left_${it.personalNo}" }) { h ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PersonalIdBadge(personalNo = h.personalNo, accentColor = StatusNeutralSlate)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.recommendedCleanName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${h.department} • Locked — Do Not Reuse", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.Lock, null, tint = StatusNeutralSlate, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalCheckbox(
    code: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(
            text = code,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (checked) StatusSyncedGreen else StatusCriticalRed
        )
    }
}

// =============================================================================
// SUB-TAB D: BACKUP, EXPORT, NON-DESTRUCTIVE v2.2 SEED SYNC & SETTINGS
// =============================================================================

@Composable
private fun BackupAndSettingsSubTab(
    staffCount: Int,
    activeStaffCount: Int,
    historicalCount: Int,
    filledNewHiresCount: Int,
    conflictsCount: Int,
    seedVersion: Int,
    themeMode: ThemeMode,
    onExportJsonBackup: (Uri) -> Unit,
    onInspectBackupJson: (Uri) -> Unit,
    onExportCsv: (Uri, CsvExportType) -> Unit,
    onExportXlsx: (Uri) -> Unit,
    onInspectStaffImport: (Uri) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSyncV22SeedKeepingEdits: () -> Unit,
    onResetToOriginalSeed: () -> Unit
) {
    var pendingCsvType by remember { mutableStateOf(CsvExportType.STAFF_MASTER) }
    var showSyncV22Confirm by remember { mutableStateOf(false) }
    var showResetStep1 by remember { mutableStateOf(false) }
    var showResetStep2 by remember { mutableStateOf(false) }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportJsonBackup(uri) }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onInspectBackupJson(uri) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportCsv(uri, pendingCsvType) }

    val xlsxExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> if (uri != null) onExportXlsx(uri) }

    val staffImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onInspectStaffImport(uri) }

    val timestamp = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Full JSON Backup & Restore (v2, backward-compatible with v1)
        item(key = "json_backup_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Full Offline JSON Backup & Restore (v2)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Saves Employment Status, Exit Dates, Offboarding checklists, P1–P3 priorities, and all 525+ hires. Backward-compatible with v1 JSON backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { jsonExportLauncher.launch("nfc_staff_registry_v2_backup_$timestamp.json") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Backup, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Restore, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore JSON")
                        }
                    }
                }
            }
        }

        // 2. 7-Sheet Excel (.xlsx) & CSV Exports (Compatible with Windows Desktop App v3.3)
        item(key = "excel_csv_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Excel v2.2 (.xlsx) & CSV Spreadsheets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { xlsxExportLauncher.launch("Complete_Master_Staff_Enrollment_Registry_v2.2_$timestamp.xlsx") },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSyncedGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.TableChart, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export Full 7-Sheet Excel Workbook (.xlsx)")
                    }

                    OutlinedButton(
                        onClick = {
                            staffImportLauncher.launch(
                                arrayOf(
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "*/*"
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Import Updated Staff_Master (CSV / XLSX)")
                    }

                    SectionHeaderLabel("Individual CSV Exports")
                    CsvExportType.entries.forEach { csvType ->
                        OutlinedButton(
                            onClick = {
                                pendingCsvType = csvType
                                csvExportLauncher.launch(csvType.defaultFileName)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Export ${csvType.defaultFileName}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 3. Appearance, Non-Destructive Seed Sync & Full Reset
        item(key = "settings_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance & Seed Maintenance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showSyncV22Confirm = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Sync, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sync Latest v2.2 Seed Updates (Keep My Edits)")
                    }

                    OutlinedButton(
                        onClick = { showResetStep1 = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCriticalRed),
                        border = BorderStroke(1.dp, StatusCriticalRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RestartAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Database to Original Seed Data")
                    }
                }
            }
        }

        // 4. App Info & Offline Privacy Footer
        item(key = "app_info_footer") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, null, tint = StatusSyncedGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("100% Offline Privacy Verified", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = StatusSyncedGreen)
                    }
                    Text(
                        "Zero INTERNET permission • android:allowBackup=\"false\" • Stores enrollment & offboarding audit metadata only (no raw fingerprint/face templates or Comm Keys).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "NFC Staff ID Registry v2.0.0 • Room DB v${RegistryConstants.DATABASE_VERSION} • Seed v$seedVersion • $activeStaffCount/$staffCount active • $historicalCount historical • $filledNewHiresCount new hires • $conflictsCount conflicts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showSyncV22Confirm) {
        AlertDialog(
            onDismissRequest = { showSyncV22Confirm = false },
            title = { Text("Sync Latest v2.2 Seed Updates?") },
            text = {
                Text("Safely applies v2.2 conflict priorities (P1–P3), confirmed Left statuses (IDs 179 & 316), and confirmed Active status (ID 146) while preserving your 525+ hires, custom notes, terminal ticks, and conflict resolutions.")
            },
            confirmButton = {
                Button(onClick = {
                    showSyncV22Confirm = false
                    onSyncV22SeedKeepingEdits()
                }) { Text("Sync Now") }
            },
            dismissButton = { TextButton(onClick = { showSyncV22Confirm = false }) { Text("Cancel") } }
        )
    }

    if (showResetStep1) {
        AlertDialog(
            onDismissRequest = { showResetStep1 = false },
            title = { Text("Reset Database to Original Seed?") },
            text = { Text("This will discard all local edits, terminal checkmarks, offboarding checklists, resolved conflicts, and 525+ hires, restoring the original v2.2 seed data. Export a JSON backup first if needed.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetStep1 = false
                    showResetStep2 = true
                }) { Text("Continue", color = StatusCriticalRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showResetStep1 = false }) { Text("Cancel") } }
        )
    }

    if (showResetStep2) {
        AlertDialog(
            onDismissRequest = { showResetStep2 = false },
            icon = { Icon(Icons.Default.WarningAmber, null, tint = StatusCriticalRed) },
            title = { Text("Final Confirmation: Erase & Reset?") },
            text = { Text("Are you absolutely sure? All local changes will be permanently overwritten with the original v2.2 seed dataset (270 Active, 2 Left, 451 Historical, 27 Conflicts, 76 Slots).") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetStep2 = false
                        onResetToOriginalSeed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCriticalRed, contentColor = Color.White)
                ) { Text("Yes, Reset Now") }
            },
            dismissButton = { TextButton(onClick = { showResetStep2 = false }) { Text("Cancel") } }
        )
    }
}
