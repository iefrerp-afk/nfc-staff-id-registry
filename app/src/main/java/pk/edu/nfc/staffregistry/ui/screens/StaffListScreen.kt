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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import pk.edu.nfc.staffregistry.ui.components.DropdownSelectorField
import pk.edu.nfc.staffregistry.ui.components.PersonalIdBadge
import pk.edu.nfc.staffregistry.ui.components.RegistrySearchBar
import pk.edu.nfc.staffregistry.ui.components.StatusChipBadge
import pk.edu.nfc.staffregistry.ui.components.TerminalStatusPill
import pk.edu.nfc.staffregistry.ui.components.employmentStatusColor
import pk.edu.nfc.staffregistry.ui.components.syncStatusColor
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusFutureBlue

private enum class StaffSortOption(val label: String) {
    SENIORITY("Seniority"),
    DEPT_SENIORITY("Dept + Seniority"),
    ID_ASC("ID Asc"),
    ID_DESC("ID Desc"),
    NAME_AZ("Name A–Z")
}

private val STAFF_FILTER_CHIPS = listOf(
    "All",
    "Synced All 3",
    "Missing",
    "Overwrite/Verify",
    "Official Master",
    "Other Active",
    "Admin Only"
)

@Composable
fun StaffListScreen(
    staffList: List<StaffMasterEntity>,
    historicalIds: List<HistoricalIdEntity>,
    selectedEmploymentFilter: String,
    selectedDepartment: String,
    selectedFilterChip: String,
    onEmploymentFilterChange: (String) -> Unit,
    onDepartmentChange: (String) -> Unit,
    onFilterChipChange: (String) -> Unit,
    onStaffClick: (Int) -> Unit
) {
    var rawQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(StaffSortOption.SENIORITY) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(rawQuery) {
        delay(160)
        debouncedQuery = rawQuery.trim()
    }

    val adminRolesById = remember(historicalIds) {
        buildMap {
            RegistryConstants.NOTABLE_ADMINS.forEach { (id, info) -> put(id, info.roleLabel) }
            historicalIds.forEach { h ->
                if (h.adminRole.isNotBlank() && h.adminRole != "User") {
                    put(h.personalNo, h.adminRole)
                }
            }
        }
    }

    val activeCount = remember(staffList) { staffList.count { it.employmentStatus == RegistryConstants.EMP_ACTIVE } }
    val leftTermCount = remember(staffList) { staffList.count { RegistryConstants.isDepartedEmploymentStatus(it.employmentStatus) } }
    val longLeaveCount = remember(staffList) { staffList.count { it.employmentStatus == RegistryConstants.EMP_LONG_LEAVE } }

    val empFilterOptions = remember(activeCount, leftTermCount, longLeaveCount, staffList.size) {
        listOf(
            RegistryConstants.EMP_ACTIVE to "Active ($activeCount)",
            "LEFT_OR_TERMINATED" to "Left / Terminated ($leftTermCount)",
            RegistryConstants.EMP_LONG_LEAVE to "On Long Leave ($longLeaveCount)",
            "ALL" to "All (${staffList.size})"
        )
    }

    val filtered = remember(staffList, debouncedQuery, selectedEmploymentFilter, selectedFilterChip, selectedDepartment, sortOption, adminRolesById) {
        val q = debouncedQuery.lowercase()
        val matching = staffList.filter { s ->
            val empOk = when (selectedEmploymentFilter) {
                RegistryConstants.EMP_ACTIVE -> s.employmentStatus == RegistryConstants.EMP_ACTIVE
                "LEFT_OR_TERMINATED" -> RegistryConstants.isDepartedEmploymentStatus(s.employmentStatus)
                RegistryConstants.EMP_LONG_LEAVE -> s.employmentStatus == RegistryConstants.EMP_LONG_LEAVE
                else -> true
            }
            val chipOk = when (selectedFilterChip) {
                "Synced All 3" -> s.machineSyncStatus == RegistryConstants.SYNC_ALL_3
                "Missing" -> s.onAf4c != "Yes" || s.onCkpg != "Yes" || s.onJym != "Yes"
                "Overwrite/Verify" -> s.machineSyncStatus == RegistryConstants.SYNC_FIX_OVERWRITE || s.machineSyncStatus == RegistryConstants.SYNC_VERIFY_OWNER
                "Official Master" -> s.rosterTier == "Official Master"
                "Other Active" -> s.rosterTier == "Other Active Staff"
                "Admin Only" -> s.personalNo in adminRolesById
                else -> true
            }
            val deptOk = selectedDepartment == "All Departments" || s.department == selectedDepartment
            val queryOk = q.isEmpty() ||
                s.personalNo.toString().contains(q) ||
                s.staffName.lowercase().contains(q) ||
                s.designation.lowercase().contains(q) ||
                s.department.lowercase().contains(q) ||
                s.employmentStatus.lowercase().contains(q) ||
                s.notes.lowercase().contains(q)
            empOk && chipOk && deptOk && queryOk
        }
        when (sortOption) {
            StaffSortOption.SENIORITY -> matching.sortedWith(
                compareBy<StaffMasterEntity> { RegistryBusinessRules.getDesignationRank(it.designation) }
                    .thenBy { it.personalNo }
            )
            StaffSortOption.DEPT_SENIORITY -> matching.sortedWith(
                compareBy<StaffMasterEntity> { it.department.lowercase() }
                    .thenBy { RegistryBusinessRules.getDesignationRank(it.designation) }
                    .thenBy { it.personalNo }
            )
            StaffSortOption.ID_ASC -> matching.sortedBy { it.personalNo }
            StaffSortOption.ID_DESC -> matching.sortedByDescending { it.personalNo }
            StaffSortOption.NAME_AZ -> matching.sortedBy { it.staffName.lowercase() }
        }
    }

    val deptOptions = remember(staffList) {
        listOf("All Departments") + (RegistryConstants.DEPARTMENTS + staffList.map { it.department }).distinct().sorted()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Employment Status Filter Bar (Default: Active (270))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(empFilterOptions) { (key, label) ->
                FilterChip(
                    selected = selectedEmploymentFilter == key,
                    onClick = { onEmploymentFilterChange(key) },
                    label = { Text(label, fontWeight = if (selectedEmploymentFilter == key) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RegistrySearchBar(
                query = rawQuery,
                onQueryChange = { rawQuery = it },
                placeholder = "Search ID, name, designation, dept, notes..."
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
                    onSelect = onDepartmentChange,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    OutlinedButton(
                        onClick = { sortMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Sort, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(sortOption.label, style = MaterialTheme.typography.labelMedium)
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        StaffSortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label, fontWeight = if (opt == sortOption) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    sortOption = opt
                                    sortMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(STAFF_FILTER_CHIPS) { chip ->
                FilterChip(
                    selected = selectedFilterChip == chip,
                    onClick = { onFilterChipChange(chip) },
                    label = { Text(chip) }
                )
            }
        }

        Text(
            text = "Showing ${filtered.size} of ${staffList.size} staff",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
        )

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No staff records match your active search or filters.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.personalNo }) { staff ->
                    val adminRole = adminRolesById[staff.personalNo]
                    StaffMasterCard(
                        staff = staff,
                        adminRole = adminRole,
                        onClick = { onStaffClick(staff.personalNo) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffMasterCard(
    staff: StaffMasterEntity,
    adminRole: String?,
    onClick: () -> Unit
) {
    val isDeparted = RegistryConstants.isDepartedEmploymentStatus(staff.employmentStatus)
    val statusColor = syncStatusColor(staff.machineSyncStatus)
    val empColor = employmentStatusColor(staff.employmentStatus)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isDeparted) StatusCriticalRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PersonalIdBadge(
                    personalNo = staff.personalNo,
                    accentColor = if (isDeparted) StatusCriticalRed else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = staff.staffName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (adminRole != null) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin: $adminRole",
                                tint = if (isDeparted && !staff.adminRevoked) StatusCriticalRed else StatusFutureBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = staff.designation.ifBlank { "Staff" } +
                            if (staff.exitDate.isNotBlank()) " • Exit: ${staff.exitDate}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = staff.department,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TerminalStatusPill("AF4C", staff.onAf4c == "Yes")
                    TerminalStatusPill("CKPG", staff.onCkpg == "Yes")
                    TerminalStatusPill("JYM", staff.onJym == "Yes")
                }
                if (staff.employmentStatus != RegistryConstants.EMP_ACTIVE) {
                    StatusChipBadge(text = staff.employmentStatus, color = empColor)
                } else {
                    StatusChipBadge(text = staff.machineSyncStatus, color = statusColor)
                }
            }
        }
    }
}
