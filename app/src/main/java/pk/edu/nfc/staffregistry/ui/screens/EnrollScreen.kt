package pk.edu.nfc.staffregistry.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.DuplicateNameMatcher
import pk.edu.nfc.staffregistry.domain.LookupVerdictTone
import pk.edu.nfc.staffregistry.domain.QuickLookupEngine
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import pk.edu.nfc.staffregistry.ui.components.DropdownSelectorField
import pk.edu.nfc.staffregistry.ui.components.PersonalIdBadge
import pk.edu.nfc.staffregistry.ui.components.RegistrySearchBar
import pk.edu.nfc.staffregistry.ui.components.StatusChipBadge
import pk.edu.nfc.staffregistry.ui.components.copyTextToClipboard
import pk.edu.nfc.staffregistry.ui.theme.PrimaryNavy
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusFutureBlue
import pk.edu.nfc.staffregistry.ui.theme.StatusSyncedGreen
import pk.edu.nfc.staffregistry.ui.theme.StatusWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnrollScreen(
    selectedSubTab: Int,
    onSubTabChange: (Int) -> Unit,
    openModalTrigger: Boolean,
    onConsumeModalTrigger: () -> Unit,
    nextAvailableId: Int,
    newEnrollments: List<NewEnrollmentEntity>,
    staffMaster: List<StaffMasterEntity>,
    historicalIds: List<HistoricalIdEntity>,
    blockedConflicts: List<BlockedConflictEntity>,
    onSaveEnrollment: (NewEnrollmentEntity) -> Unit,
    onDeleteEnrollment: (Int) -> Unit,
    onPromoteToMaster: (Int) -> Unit,
    onOpenStaffDetail: (Int) -> Unit,
    onOpenHistoricalId: (Int) -> Unit,
    onFeedback: (String) -> Unit
) {
    var editingSlot by remember { mutableStateOf<NewEnrollmentEntity?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openModalTrigger) {
        if (openModalTrigger) {
            editingSlot = null
            showAddSheet = true
            onConsumeModalTrigger()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            listOf("New Hires (525+)", "Quick ID Lookup").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedSubTab == idx,
                    onClick = { onSubTabChange(idx) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (selectedSubTab == 0) {
            NewHiresSubTab(
                nextAvailableId = nextAvailableId,
                newEnrollments = newEnrollments,
                onClickEnrollNext = {
                    editingSlot = null
                    showAddSheet = true
                },
                onEditSlot = { slot ->
                    editingSlot = slot
                    showAddSheet = true
                },
                onDeleteSlot = onDeleteEnrollment,
                onPromote = onPromoteToMaster
            )
        } else {
            QuickIdLookupSubTab(
                nextAvailableId = nextAvailableId,
                staffMaster = staffMaster,
                historicalIds = historicalIds,
                newEnrollments = newEnrollments,
                blockedConflicts = blockedConflicts,
                onOpenStaffDetail = onOpenStaffDetail,
                onOpenHistoricalId = onOpenHistoricalId,
                onEnrollNextNewHire = {
                    onSubTabChange(0)
                    editingSlot = null
                    showAddSheet = true
                }
            )
        }
    }

    if (showAddSheet) {
        AddEditNewStaffSheet(
            initialSlot = editingSlot,
            nextAvailableId = nextAvailableId,
            staffMaster = staffMaster,
            historicalIds = historicalIds,
            blockedConflicts = blockedConflicts,
            onDismiss = {
                showAddSheet = false
                editingSlot = null
            },
            onSave = { entry ->
                onSaveEnrollment(entry)
                showAddSheet = false
                editingSlot = null
            },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun NewHiresSubTab(
    nextAvailableId: Int,
    newEnrollments: List<NewEnrollmentEntity>,
    onClickEnrollNext: () -> Unit,
    onEditSlot: (NewEnrollmentEntity) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onPromote: (Int) -> Unit
) {
    var showEmptyReserved by remember { mutableStateOf(false) }
    var deletingSlotId by remember { mutableStateOf<Int?>(null) }
    var confirmingPromoteSlot by remember { mutableStateOf<NewEnrollmentEntity?>(null) }

    val filledHires = remember(newEnrollments) { newEnrollments.filter { it.fullStaffName.isNotBlank() } }
    val visibleSlots = remember(newEnrollments, filledHires, showEmptyReserved) {
        if (showEmptyReserved) newEnrollments else filledHires
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "next_id_banner") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = StatusSyncedGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("NEXT AVAILABLE SEQUENTIAL ID", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
                            Text("#$nextAvailableId", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Never reuse departed or legacy IDs 1–524", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                        }
                        Button(
                            onClick = onClickEnrollNext,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = StatusSyncedGreen),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Enroll Next Staff", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item(key = "slot_filter") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showEmptyReserved,
                    onClick = { showEmptyReserved = false },
                    label = { Text("Filled Hires (${filledHires.size})") }
                )
                FilterChip(
                    selected = showEmptyReserved,
                    onClick = { showEmptyReserved = true },
                    label = { Text("Reserved Slots 525–600 (${newEnrollments.size})") }
                )
            }
        }

        if (visibleSlots.isEmpty()) {
            item(key = "empty_hires") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No 525+ hires enrolled yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap '+ Enroll Next Staff' above to assign ID #$nextAvailableId with live duplicate-name protection and 22-character machine labels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(visibleSlots, key = { it.personalNo }) { slot ->
                if (slot.fullStaffName.isBlank()) {
                    Card(
                        onClick = { onEditSlot(slot) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PersonalIdBadge(personalNo = slot.personalNo, accentColor = StatusFutureBlue)
                                Spacer(Modifier.width(10.dp))
                                Text("Available Reserved Slot", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Assign", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val allThreeYes = slot.onAf4c == "Yes" && slot.onCkpg == "Yes" && slot.onJym == "Yes"
                    val statusColor = if (slot.overallSyncStatus == RegistryConstants.ENROLL_STATUS_READY) StatusSyncedGreen else StatusWarningAmber
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                PersonalIdBadge(personalNo = slot.personalNo, accentColor = statusColor)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.fullStaffName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${slot.designation} • ${slot.department} • Joined ${slot.joiningDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onEditSlot(slot) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Edit, "Edit", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deletingSlotId = slot.personalNo }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "AF4C: ${slot.onAf4c} | CKPG: ${slot.onCkpg} | JYM: ${slot.onJym}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusChipBadge(text = slot.overallSyncStatus, color = statusColor)
                            }

                            Text(
                                "Machine Label: \"${slot.machineDisplayName}\" (${slot.machineDisplayName.length}/22)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (!slot.addedToMaster) {
                                Button(
                                    onClick = {
                                        if (allThreeYes) {
                                            onPromote(slot.personalNo)
                                        } else {
                                            confirmingPromoteSlot = slot
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (allThreeYes) StatusSyncedGreen else PrimaryNavy,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Publish, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Promote to Staff Master")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deletingSlotId?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingSlotId = null },
            title = { Text("Delete Enrollment Entry?") },
            text = { Text("Clear new-hire enrollment details for Personal No. #$id? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSlot(id)
                    deletingSlotId = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletingSlotId = null }) { Text("Cancel") } }
        )
    }

    confirmingPromoteSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { confirmingPromoteSlot = null },
            title = { Text("Promote Before All 3 Terminals?") },
            text = {
                Text("ID #${slot.personalNo} (${slot.fullStaffName}) is not yet marked 'Yes' on all 3 machines (AF4C=${slot.onAf4c}, CKPG=${slot.onCkpg}, JYM=${slot.onJym}). Promote to Staff Master now as Missing on Machine(s)?")
            },
            confirmButton = {
                TextButton(onClick = {
                    onPromote(slot.personalNo)
                    confirmingPromoteSlot = null
                }) { Text("Promote Anyway") }
            },
            dismissButton = { TextButton(onClick = { confirmingPromoteSlot = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuickIdLookupSubTab(
    nextAvailableId: Int,
    staffMaster: List<StaffMasterEntity>,
    historicalIds: List<HistoricalIdEntity>,
    newEnrollments: List<NewEnrollmentEntity>,
    blockedConflicts: List<BlockedConflictEntity>,
    onOpenStaffDetail: (Int) -> Unit,
    onOpenHistoricalId: (Int) -> Unit,
    onEnrollNextNewHire: () -> Unit
) {
    var lookupInput by remember { mutableStateOf("") }
    val trimmed = lookupInput.trim()
    val parsedId = trimmed.toIntOrNull()

    val numericVerdict = remember(parsedId, staffMaster, historicalIds, newEnrollments, blockedConflicts, nextAvailableId) {
        parsedId?.let {
            QuickLookupEngine.lookupById(
                id = it,
                staffMaster = staffMaster,
                historicalIds = historicalIds,
                newEnrollments = newEnrollments,
                blockedConflicts = blockedConflicts,
                nextAvailableId = nextAvailableId
            )
        }
    }

    val nameMatches = remember(trimmed, parsedId, staffMaster, historicalIds) {
        if (parsedId != null || trimmed.length < 3) emptyList()
        else DuplicateNameMatcher.findMatches(trimmed, staffMaster, historicalIds, limit = 10)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "lookup_input") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Counter Pre-Check: Enter any Personal No. (e.g. 11, 179, 316, 18, 525) or Staff Name before touching any biometric terminal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RegistrySearchBar(
                    query = lookupInput,
                    onQueryChange = { lookupInput = it },
                    placeholder = "Type ID number or employee name..."
                )
            }
        }

        if (numericVerdict != null) {
            item(key = "verdict_card") {
                val toneColor = when (numericVerdict.tone) {
                    LookupVerdictTone.GREEN_ACTIVE -> StatusSyncedGreen
                    LookupVerdictTone.RED_BLOCKED -> StatusCriticalRed
                    LookupVerdictTone.AMBER_DO_NOT_REUSE -> StatusWarningAmber
                    LookupVerdictTone.BLUE_AVAILABLE_FUTURE -> StatusFutureBlue
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = toneColor.copy(alpha = 0.11f)),
                    border = BorderStroke(1.5.dp, toneColor.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PersonalIdBadge(personalNo = numericVerdict.personalNo ?: 0, accentColor = toneColor)
                            Text(numericVerdict.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = toneColor)
                        }
                        Text(numericVerdict.subtitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(numericVerdict.detail, style = MaterialTheme.typography.bodySmall)

                        if (numericVerdict.showEnrollNextButton) {
                            Button(
                                onClick = onEnrollNextNewHire,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSyncedGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Enroll New Hire as ID $nextAvailableId+", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (numericVerdict.redirectOfficialId != null) {
                                Button(
                                    onClick = { lookupInput = numericVerdict.redirectOfficialId.toString() },
                                    colors = ButtonDefaults.buttonColors(containerColor = toneColor, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Inspect ID #${numericVerdict.redirectOfficialId}")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(15.dp))
                                }
                            } else if (numericVerdict.staffInMaster && numericVerdict.personalNo != null) {
                                OutlinedButton(
                                    onClick = { onOpenStaffDetail(numericVerdict.personalNo) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Open Staff Profile")
                                }
                            }
                            if (numericVerdict.personalNo != null && numericVerdict.personalNo <= RegistryConstants.MAX_LEGACY_ID) {
                                OutlinedButton(
                                    onClick = { onOpenHistoricalId(numericVerdict.personalNo) },
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("451 Ledger") }
                            }
                        }
                    }
                }
            }
        } else if (trimmed.length >= 3 && parsedId == null) {
            if (nameMatches.isEmpty()) {
                item(key = "no_name_dup") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusSyncedGreen.copy(alpha = 0.10f)),
                        border = BorderStroke(1.dp, StatusSyncedGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No Existing Match Found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusSyncedGreen)
                            Text("Safe to enroll \"$trimmed\" under next available ID #$nextAvailableId.", style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = onEnrollNextNewHire,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusSyncedGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Enroll New Hire as ID $nextAvailableId+")
                            }
                        }
                    }
                }
            } else {
                item(key = "dup_count_hdr") {
                    Text(
                        "Found ${nameMatches.size} potential name match(es) — verify before assigning a new ID:",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusWarningAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(nameMatches, key = { it.personalNo }) { cand ->
                    Card(
                        onClick = { lookupInput = cand.personalNo.toString() },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, StatusWarningAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PersonalIdBadge(personalNo = cand.personalNo, accentColor = StatusWarningAmber)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cand.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${cand.department} • ${cand.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(cand.matchReason, style = MaterialTheme.typography.labelSmall, color = StatusWarningAmber)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditNewStaffSheet(
    initialSlot: NewEnrollmentEntity?,
    nextAvailableId: Int,
    staffMaster: List<StaffMasterEntity>,
    historicalIds: List<HistoricalIdEntity>,
    blockedConflicts: List<BlockedConflictEntity>,
    onDismiss: () -> Unit,
    onSave: (NewEnrollmentEntity) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayFormatted = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    var idText by remember(initialSlot, nextAvailableId) {
        mutableStateOf((initialSlot?.personalNo ?: nextAvailableId).toString())
    }
    var idLocked by remember(initialSlot) { mutableStateOf(true) }
    var fullName by remember(initialSlot) { mutableStateOf(initialSlot?.fullStaffName ?: "") }
    var machineLabel by remember(initialSlot) { mutableStateOf(initialSlot?.machineDisplayName ?: "") }
    var manualLabelEdited by remember(initialSlot) { mutableStateOf(!initialSlot?.machineDisplayName.isNullOrBlank()) }
    var designation by remember(initialSlot) { mutableStateOf(initialSlot?.designation ?: "") }
    var department by remember(initialSlot) {
        mutableStateOf(initialSlot?.department?.takeIf { it.isNotBlank() } ?: RegistryConstants.DEPARTMENTS.first())
    }
    var joiningDate by remember(initialSlot) {
        mutableStateOf(initialSlot?.joiningDate?.takeIf { it.isNotBlank() } ?: todayFormatted)
    }
    var onAf4c by remember(initialSlot) { mutableStateOf(initialSlot?.onAf4c ?: "Pending") }
    var onCkpg by remember(initialSlot) { mutableStateOf(initialSlot?.onCkpg ?: "Pending") }
    var onJym by remember(initialSlot) { mutableStateOf(initialSlot?.onJym ?: "Pending") }
    var remarks by remember(initialSlot) { mutableStateOf(initialSlot?.remarks ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedId = idText.toIntOrNull()
    val legacyBlockedVerdict = remember(parsedId, staffMaster, historicalIds, blockedConflicts, nextAvailableId) {
        if (parsedId != null && RegistryBusinessRules.isLegacyBlockedId(parsedId)) {
            QuickLookupEngine.lookupById(
                id = parsedId,
                staffMaster = staffMaster,
                historicalIds = historicalIds,
                newEnrollments = emptyList(),
                blockedConflicts = blockedConflicts,
                nextAvailableId = nextAvailableId
            )
        } else null
    }

    val liveDuplicates = remember(fullName, staffMaster, historicalIds) {
        DuplicateNameMatcher.findMatches(fullName, staffMaster, historicalIds, limit = 4)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialSlot != null && initialSlot.fullStaffName.isNotBlank()) "Edit New Hire #${initialSlot.personalNo}" else "Enroll New Staff (525+)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = idText,
                    onValueChange = { raw -> idText = raw.filter(Char::isDigit).take(5) },
                    enabled = !idLocked,
                    label = { Text("Assigned Personal No. (525+)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = legacyBlockedVerdict != null || parsedId == null,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { idLocked = !idLocked }) {
                    Icon(
                        if (idLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (idLocked) "Unlock ID" else "Lock ID"
                    )
                }
                IconButton(onClick = {
                    copyTextToClipboard(context, "Personal No.", idText)
                    onFeedback("Copied ID $idText")
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID")
                }
            }

            AnimatedVisibility(visible = legacyBlockedVerdict != null) {
                legacyBlockedVerdict?.let { v ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusCriticalRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusCriticalRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WarningAmber, null, tint = StatusCriticalRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ID <= 524 BLOCKED: ${v.headline}", style = MaterialTheme.typography.labelLarge, color = StatusCriticalRed, fontWeight = FontWeight.Bold)
                            }
                            Text(v.subtitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(v.detail, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { idText = nextAvailableId.toString(); idLocked = true }) {
                                Text("Reset to Safe ID #$nextAvailableId")
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { input ->
                    fullName = input
                    if (!manualLabelEdited) {
                        machineLabel = RegistryBusinessRules.deriveMachineDisplayName(input)
                    }
                },
                label = { Text("Full Staff Name *") },
                placeholder = { Text("e.g., Asad Ali") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = liveDuplicates.isNotEmpty()) {
                val suggestedTag = RegistryBusinessRules.suggestDisambiguatedMachineLabel(fullName, department)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusWarningAmber.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, StatusWarningAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WarningAmber, null, tint = StatusWarningAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Possible Duplicate Name Detected (${liveDuplicates.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = StatusWarningAmber
                            )
                        }
                        liveDuplicates.forEach { d ->
                            Text(
                                text = "• ID #${d.personalNo} — ${d.displayName} (${d.department}) [${d.status}]",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                machineLabel = suggestedTag
                                manualLabelEdited = true
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Use Dept Tag Label: \"$suggestedTag\" (${suggestedTag.length}/22)")
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = machineLabel,
                    onValueChange = {
                        machineLabel = it.take(RegistryConstants.MACHINE_LABEL_MAX_CHARS)
                        manualLabelEdited = true
                    },
                    label = { Text("Machine Display Name (${machineLabel.length} / 22)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    copyTextToClipboard(context, "Machine Display Name", machineLabel)
                    onFeedback("Copied \"$machineLabel\"")
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Machine Label")
                }
            }

            OutlinedTextField(
                value = designation,
                onValueChange = { designation = it },
                label = { Text("Designation") },
                placeholder = { Text("e.g., Lecturer, Lab Engineer, Naib Qasid") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownSelectorField(
                label = "Department",
                selectedValue = department,
                options = RegistryConstants.DEPARTMENTS,
                onSelect = { department = it }
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Joining / Enroll Date: $joiningDate")
            }

            Text("Terminal Enrollment Checklist", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            MachineEnrollToggleRow("AF4C (Main)", onAf4c) { onAf4c = it }
            MachineEnrollToggleRow("CKPG (Machine 2)", onCkpg) { onCkpg = it }
            MachineEnrollToggleRow("JYM (Machine 3)", onJym) { onJym = it }

            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("Remarks") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            val canSave = parsedId != null && !RegistryBusinessRules.isLegacyBlockedId(parsedId) && fullName.isNotBlank()
            Button(
                enabled = canSave,
                onClick = {
                    val safeId = parsedId ?: return@Button
                    val addedMaster = initialSlot?.addedToMaster ?: false
                    onSave(
                        NewEnrollmentEntity(
                            personalNo = safeId,
                            fullStaffName = fullName.trim(),
                            designation = designation.trim(),
                            department = department,
                            joiningDate = joiningDate,
                            onAf4c = onAf4c,
                            onCkpg = onCkpg,
                            onJym = onJym,
                            addedToMaster = addedMaster,
                            machineDisplayName = machineLabel.ifBlank { RegistryBusinessRules.deriveMachineDisplayName(fullName) },
                            overallSyncStatus = RegistryBusinessRules.computeNewEnrollmentSyncStatus(fullName, onAf4c, onCkpg, onJym, addedMaster),
                            remarks = remarks.trim(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Default.Check, null)
                Spacer(Modifier.width(8.dp))
                Text("Save New Staff Entry", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        joiningDate = fmt.format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun MachineEnrollToggleRow(
    label: String,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RegistryConstants.ENROLL_MACHINE_STATES.forEach { state ->
                FilterChip(
                    selected = selected == state,
                    onClick = { onSelect(state) },
                    label = { Text(state, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
