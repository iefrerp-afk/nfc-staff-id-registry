package pk.edu.nfc.staffregistry.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import pk.edu.nfc.staffregistry.ui.components.AdminShieldBadge
import pk.edu.nfc.staffregistry.ui.components.DropdownSelectorField
import pk.edu.nfc.staffregistry.ui.components.PersonalIdBadge
import pk.edu.nfc.staffregistry.ui.components.StatusChipBadge
import pk.edu.nfc.staffregistry.ui.components.copyTextToClipboard
import pk.edu.nfc.staffregistry.ui.components.syncStatusColor
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusSyncedGreen
import pk.edu.nfc.staffregistry.ui.theme.StatusWarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDetailScreen(
    staff: StaffMasterEntity?,
    historical: HistoricalIdEntity?,
    relatedConflicts: List<BlockedConflictEntity>,
    onBack: () -> Unit,
    onSaveStaff: (StaffMasterEntity, Boolean) -> Unit,
    onToggleMachine: (Int, String, Boolean) -> Unit,
    onOpenInHistorical: (Int) -> Unit,
    onOpenConflictsTab: () -> Unit,
    onFeedback: (String) -> Unit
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

    var isEditing by remember(staff.personalNo) { mutableStateOf(false) }
    var editName by remember(staff) { mutableStateOf(staff.staffName) }
    var editDesignation by remember(staff) { mutableStateOf(staff.designation) }
    var editDepartment by remember(staff) { mutableStateOf(staff.department) }
    var editTier by remember(staff) { mutableStateOf(staff.rosterTier) }
    var editNotes by remember(staff) { mutableStateOf(staff.notes) }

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
            // Summary / Edit Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PersonalIdBadge(personalNo = staff.personalNo)
                        StatusChipBadge(text = staff.machineSyncStatus, color = syncStatusColor(staff.machineSyncStatus))
                    }

                    if (adminRole != null) {
                        AdminShieldBadge(adminRole = adminRole)
                        if (notableAdmin?.reviewWarning != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusWarningAmber.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = notableAdmin.reviewWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarningAmber,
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
                    }
                }
            }

            // Interactive Terminal Sync Toggles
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

            // Related Conflict Callout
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
                                text = "ID ${c.id} (${c.category}): ${c.ruleAction}",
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

            // Quick Actions (Copy ID, Copy Machine Label, Share Details, Cross-link to 451 Ledger)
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
}
