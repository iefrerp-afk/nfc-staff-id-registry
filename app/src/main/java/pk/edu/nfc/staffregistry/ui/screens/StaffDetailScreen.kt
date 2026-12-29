package pk.edu.nfc.staffregistry.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import pk.edu.nfc.staffregistry.sync.AttendanceCalendarCard
import pk.edu.nfc.staffregistry.sync.PortalSyncClient
import pk.edu.nfc.staffregistry.sync.PortalSyncPrefs
import pk.edu.nfc.staffregistry.ui.components.AdminShieldBadge
import pk.edu.nfc.staffregistry.ui.components.DropdownSelectorField
import pk.edu.nfc.staffregistry.ui.components.PersonalIdBadge
import pk.edu.nfc.staffregistry.ui.components.StatusChipBadge
import pk.edu.nfc.staffregistry.ui.components.copyTextToClipboard
import pk.edu.nfc.staffregistry.ui.components.employmentStatusColor
import pk.edu.nfc.staffregistry.ui.components.syncStatusColor
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusSyncedGreen
import pk.edu.nfc.staffregistry.ui.theme.StatusWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDetailScreen(
    staff: StaffMasterEntity?,
    historical: HistoricalIdEntity?,
    relatedConflicts: List<BlockedConflictEntity>,
    onBack: () -> Unit,
    onSaveStaff: (StaffMasterEntity, Boolean) -> Unit,
    onOffboardStaff: (Int, String, String) -> Unit,
    onUpdateOffboardingChecklist: (Int, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onToggleMachine: (Int, String, Boolean) -> Unit,
    onOpenInHistorical: (Int) -> Unit,
    onOpenConflictsTab: () -> Unit,
    onFeedback: (String) -> Unit,
    syncClient: PortalSyncClient? = null,
    syncPrefs: PortalSyncPrefs? = null,
    onOpenSyncSettings: () -> Unit = {},
    onOpenWebCalendar: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    if (staff == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Staff Details") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text("Staff record not found.")
            }
        }
        return
    }

    val todayFormatted = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var isEditing by remember(staff.personalNo) { mutableStateOf(false) }
    var editName by remember(staff) { mutableStateOf(staff.staffName) }
    var editDesignation by remember(staff) { mutableStateOf(staff.designation) }
    var editDepartment by remember(staff) { mutableStateOf(staff.department) }
    var editEmploymentStatus by remember(staff) { mutableStateOf(staff.employmentStatus) }
    var editExitDate by remember(staff) { mutableStateOf(staff.exitDate) }
    var editTier by remember(staff) { mutableStateOf(staff.rosterTier) }
    var editNotes by remember(staff) { mutableStateOf(staff.notes) }

    var showEditExitDatePicker by remember { mutableStateOf(false) }
    var showOffboardDialog by remember { mutableStateOf(false) }
    var offboardStatusChoice by remember { mutableStateOf(RegistryConstants.EMP_LEFT) }
    var offboardExitDate by remember { mutableStateOf(staff.exitDate.ifBlank { todayFormatted }) }
    var showOffboardDatePicker by remember { mutableStateOf(false) }

    val isDeparted = RegistryConstants.isDepartedEmploymentStatus(staff.employmentStatus)
    val adminRole = historical?.adminRole?.takeIf { it.isNotBlank() && it != "User" }
        ?: RegistryConstants.NOTABLE_ADMINS[staff.personalNo]?.roleLabel
    val notableAdmin = RegistryConstants.NOTABLE_ADMINS[staff.personalNo]
    val machineLabel = RegistryConstants.MACHINE_LABEL_SUGGESTIONS[staff.personalNo]
        ?: RegistryBusinessRules.deriveMachineDisplayName(staff.staffName)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Personal No. #${staff.personalNo}", fontWeight = FontWeight.Bold) },
                actions = {
                    if (isEditing) {
                        TextButton(onClick = { isEditing = false }) { Text("Cancel") }
                        TextButton(
                            enabled = editName.isNotBlank(),
                            onClick = {
                                onSaveStaff(
                                    staff.copy(
                                        staffName = editName,
                                        designation = editDesignation,
                                        department = editDepartment,
                                        employmentStatus = editEmploymentStatus,
                                        exitDate = editExitDate,
                                        rosterTier = editTier,
                                        notes = editNotes
                                    ),
                                    false
                                )
                                isEditing = false
                            }
                        ) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        IconButton(onClick = { isEditing = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Summary / Edit Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (isDeparted) StatusCriticalRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PersonalIdBadge(
                            personalNo = staff.personalNo,
                            accentColor = if (isDeparted) StatusCriticalRed else MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusChipBadge(text = staff.employmentStatus, color = employmentStatusColor(staff.employmentStatus))
                            StatusChipBadge(text = staff.machineSyncStatus, color = syncStatusColor(staff.machineSyncStatus))
                        }
                    }

                    if (adminRole != null) {
                        AdminShieldBadge(adminRole = adminRole, isUrgent = isDeparted && !staff.adminRevoked)
                        if (notableAdmin?.reviewWarning != null && (!staff.adminRevoked)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusCriticalRed.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, StatusCriticalRed.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = notableAdmin.reviewWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusCriticalRed,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    if (isEditing) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Staff Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editDesignation,
                            onValueChange = { editDesignation = it },
                            label = { Text("Designation") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownSelectorField(
                            label = "Department",
                            selectedValue = editDepartment,
                            options = RegistryConstants.DEPARTMENTS,
                            onSelect = { editDepartment = it }
                        )
                        DropdownSelectorField(
                            label = "Employment Status",
                            selectedValue = editEmploymentStatus,
                            options = RegistryConstants.EMPLOYMENT_STATUS_OPTIONS,
                            onSelect = { editEmploymentStatus = it }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showEditExitDatePicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (editExitDate.isBlank()) "Set Exit Date (Optional)" else "Exit Date: $editExitDate")
                            }
                            if (editExitDate.isNotBlank()) {
                                TextButton(onClick = { editExitDate = "" }) { Text("Clear") }
                            }
                        }
                        DropdownSelectorField(
                            label = "Roster Tier",
                            selectedValue = editTier,
                            options = RegistryConstants.ROSTER_TIERS,
                            onSelect = { editTier = it }
                        )
                        OutlinedTextField(
                            value = editNotes,
                            onValueChange = { editNotes = it },
                            label = { Text("Notes") },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(staff.staffName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("${staff.designation} • ${staff.department}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Employment: ${staff.employmentStatus}" +
                                if (staff.exitDate.isNotBlank()) " • Exit Date: ${staff.exitDate}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = employmentStatusColor(staff.employmentStatus)
                        )
                        Text("Roster Tier: ${staff.rosterTier} • Machine Label: $machineLabel (${machineLabel.length}/22)", style = MaterialTheme.typography.bodySmall)
                        if (staff.notes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = staff.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Offboarding Trigger Button (when currently Active / On Long Leave)
                        if (!isDeparted) {
                            OutlinedButton(
                                onClick = {
                                    offboardStatusChoice = RegistryConstants.EMP_LEFT
                                    offboardExitDate = staff.exitDate.ifBlank { todayFormatted }
                                    showOffboardDialog = true
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCriticalRed),
                                border = BorderStroke(1.dp, StatusCriticalRed.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PersonOff, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Mark as Left / Terminated (Offboard)", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 1b. Native Live Attendance Calendar (Mon–Sun Grid, same as Desktop v5.1)
            if (syncClient != null && syncPrefs != null) {
                AttendanceCalendarCard(
                    personalNo = staff.personalNo,
                    syncClient = syncClient,
                    syncPrefs = syncPrefs,
                    onOpenSyncSettings = onOpenSyncSettings,
                    onOpenWebCalendar = onOpenWebCalendar
                )
            }

            // 2. Interactive 3-Machine Biometric Offboarding Checklist (Shown for Departed Staff)
            if (isDeparted) {
                val allWiped = staff.biometricsWipedAf4c && staff.biometricsWipedCkpg && staff.biometricsWipedJym &&
                    (adminRole == null || staff.adminRevoked)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (allWiped) StatusSyncedGreen.copy(alpha = 0.08f) else StatusCriticalRed.copy(alpha = 0.08f)
                    ),
                    border = BorderStroke(1.dp, if (allWiped) StatusSyncedGreen.copy(alpha = 0.45f) else StatusCriticalRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GppMaybe, null, tint = if (allWiped) StatusSyncedGreen else StatusCriticalRed)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "3-Machine Biometric Offboarding Checklist",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allWiped) StatusSyncedGreen else StatusCriticalRed
                                )
                                Text(
                                    text = "ID #${staff.personalNo} is permanently locked — never reuse for new hires.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OffboardChecklistRow(
                            label = "Wiped FP / Face / PIN on AF4C211960443",
                            checked = staff.biometricsWipedAf4c,
                            onCheckedChange = { onUpdateOffboardingChecklist(staff.personalNo, it, null, null, null) }
                        )
                        OffboardChecklistRow(
                            label = "Wiped FP / Face / PIN on CKPG224760097",
                            checked = staff.biometricsWipedCkpg,
                            onCheckedChange = { onUpdateOffboardingChecklist(staff.personalNo, null, it, null, null) }
                        )
                        OffboardChecklistRow(
                            label = "Wiped FP / Face / PIN on JYM6243800108",
                            checked = staff.biometricsWipedJym,
                            onCheckedChange = { onUpdateOffboardingChecklist(staff.personalNo, null, null, it, null) }
                        )
                        if (adminRole != null) {
                            OffboardChecklistRow(
                                label = "Revoked Admin privilege ($adminRole) & rotated device Comm Key",
                                checked = staff.adminRevoked,
                                isUrgent = !staff.adminRevoked,
                                onCheckedChange = { onUpdateOffboardingChecklist(staff.personalNo, null, null, null, it) }
                            )
                        }
                    }
                }
            }

            // 3. Interactive Terminal Sync Toggles
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Terminal Enrollment Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val flags = listOf(
                        Triple(RegistryConstants.TERMINALS[0], staff.onAf4c == "Yes", historical?.af4cName ?: ""),
                        Triple(RegistryConstants.TERMINALS[1], staff.onCkpg == "Yes", historical?.ckpgName ?: ""),
                        Triple(RegistryConstants.TERMINALS[2], staff.onJym == "Yes", historical?.jymName ?: "")
                    )
                    flags.forEach { (terminal, isYes, histName) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${terminal.serial} (${terminal.label})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${terminal.faceAlgorithm} • Machine Name: ${histName.ifBlank { if (isYes) machineLabel else "MISSING" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isYes) StatusSyncedGreen else StatusCriticalRed
                                )
                            }
                            Switch(
                                checked = isYes,
                                onCheckedChange = { checked -> onToggleMachine(staff.personalNo, terminal.code, checked) }
                            )
                        }
                    }
                }
            }

            // 4. Related Conflict Callout
            if (relatedConflicts.isNotEmpty() || staff.machineSyncStatus == RegistryConstants.SYNC_FIX_OVERWRITE || staff.machineSyncStatus == RegistryConstants.SYNC_VERIFY_OWNER) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusCriticalRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, StatusCriticalRed.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WarningAmber, null, tint = StatusCriticalRed)
                            Spacer(Modifier.width(8.dp))
                            Text("Conflict / Verification Alert", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = StatusCriticalRed)
                        }
                        relatedConflicts.forEach { c ->
                            Text(
                                text = "ID ${c.id} [${c.priority}]: ${c.ruleAction}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenConflictsTab,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Conflict Details")
                        }
                    }
                }
            }

            // 5. Quick Actions
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                copyTextToClipboard(context, "Personal No.", staff.personalNo.toString())
                                onFeedback("Copied ID ${staff.personalNo}")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Copy ID")
                        }
                        OutlinedButton(
                            onClick = {
                                copyTextToClipboard(context, "Machine Label", machineLabel)
                                onFeedback("Copied \"$machineLabel\"")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Copy Label")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val text = RegistryBusinessRules.formatShareText(staff, adminRole)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    this.type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Staff Details"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Details")
                        }
                        OutlinedButton(
                            onClick = { onOpenInHistorical(staff.personalNo) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.History, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("451 Ledger")
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Offboard Confirmation Dialog
    if (showOffboardDialog) {
        AlertDialog(
            onDismissRequest = { showOffboardDialog = false },
            icon = { Icon(Icons.Default.PersonOff, null, tint = StatusCriticalRed) },
            title = { Text("Offboard #${staff.personalNo} ${staff.staffName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Marking this employee as Left or Terminated locks Personal No. #${staff.personalNo} permanently (never reuse) and opens the 3-machine biometric wipe checklist.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = offboardStatusChoice == RegistryConstants.EMP_LEFT,
                            onClick = { offboardStatusChoice = RegistryConstants.EMP_LEFT },
                            label = { Text("Left") }
                        )
                        FilterChip(
                            selected = offboardStatusChoice == RegistryConstants.EMP_TERMINATED,
                            onClick = { offboardStatusChoice = RegistryConstants.EMP_TERMINATED },
                            label = { Text("Terminated") }
                        )
                    }
                    OutlinedButton(
                        onClick = { showOffboardDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Exit Date: $offboardExitDate")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onOffboardStaff(staff.personalNo, offboardStatusChoice, offboardExitDate)
                        showOffboardDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCriticalRed, contentColor = Color.White)
                ) { Text("Confirm Offboard") }
            },
            dismissButton = { TextButton(onClick = { showOffboardDialog = false }) { Text("Cancel") } }
        )
    }

    if (showEditExitDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showEditExitDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                        editExitDate = fmt.format(Date(millis))
                    }
                    showEditExitDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showEditExitDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showOffboardDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showOffboardDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                        offboardExitDate = fmt.format(Date(millis))
                    }
                    showOffboardDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showOffboardDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun OffboardChecklistRow(
    label: String,
    checked: Boolean,
    isUrgent: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Medium,
            color = when {
                checked -> StatusSyncedGreen
                isUrgent -> StatusCriticalRed
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
