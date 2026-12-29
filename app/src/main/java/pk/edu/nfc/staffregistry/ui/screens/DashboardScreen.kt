package pk.edu.nfc.staffregistry.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import pk.edu.nfc.staffregistry.ui.components.PersonalIdBadge
import pk.edu.nfc.staffregistry.ui.components.RegistrySearchBar
import pk.edu.nfc.staffregistry.ui.components.StatusChipBadge
import pk.edu.nfc.staffregistry.ui.components.employmentStatusColor
import pk.edu.nfc.staffregistry.ui.components.DepartmentBarChartCard
import pk.edu.nfc.staffregistry.ui.theme.PrimaryNavy
import pk.edu.nfc.staffregistry.ui.theme.PrimaryNavyDeep
import pk.edu.nfc.staffregistry.ui.theme.SecondaryTeal
import pk.edu.nfc.staffregistry.ui.theme.StatusCriticalRed
import pk.edu.nfc.staffregistry.ui.theme.StatusFutureBlue
import pk.edu.nfc.staffregistry.ui.theme.StatusSyncedGreen
import pk.edu.nfc.staffregistry.ui.theme.StatusWarningAmber
import pk.edu.nfc.staffregistry.ui.viewmodel.DashboardKpis

@Composable
fun DashboardScreen(
    kpis: DashboardKpis,
    staffMaster: List<StaffMasterEntity> = emptyList(),
    onStaffClick: (Int) -> Unit = {},
    onQuickCheckNameOrId: () -> Unit,
    onQuickEnrollNew: () -> Unit,
    onQuickFixMissing: () -> Unit,
    onOpenConflicts: () -> Unit,
    onOpenOffboarding: () -> Unit,
    onOpenStaffActive: () -> Unit,
    onOpenStaffSynced: () -> Unit,
    onDepartmentClick: (department: String, includeLeft: Boolean) -> Unit
) {
    var sopExpanded by remember { mutableStateOf(false) }
    var quickSearch by remember { mutableStateOf("") }

    val quickSearchResults = remember(staffMaster, quickSearch) {
        val q = quickSearch.trim().lowercase()
        if (q.isEmpty()) {
            emptyList()
        } else {
            staffMaster
                .filter { s ->
                    s.personalNo.toString().contains(q) ||
                        s.staffName.lowercase().contains(q) ||
                        s.designation.lowercase().contains(q) ||
                        s.department.lowercase().contains(q) ||
                        s.notes.lowercase().contains(q)
                }
                .sortedWith(
                    compareBy<StaffMasterEntity> {
                        if (it.personalNo.toString() == q) 0 else 1
                    }.thenBy {
                        if (it.employmentStatus == RegistryConstants.EMP_ACTIVE) 0 else 1
                    }.thenBy {
                        RegistryBusinessRules.getDesignationRank(it.designation)
                    }.thenBy { it.personalNo }
                )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Institutional Header Banner
        item(key = "hero_banner") {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(PrimaryNavyDeep, PrimaryNavy, SecondaryTeal)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CAMPUS BIOMETRIC REGISTRY v2.2",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF2C06B),
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = "NFC Staff ID Registry",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.VerifiedUser, null, tint = Color(0xFF86EFAC), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Offline + Sync", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                        Text(
                            text = "${kpis.activeStaffCount} Active • ${kpis.totalLeftAndInactiveCount} Locked/Departed • Next Sequential ID: #${kpis.nextNewId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // 1b. Instant Staff Search Bar on Dashboard (Name, ID, Designation, Dept -> Tap for Calendar & Profile)
        item(key = "dashboard_staff_search") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RegistrySearchBar(
                    query = quickSearch,
                    onQueryChange = { quickSearch = it },
                    placeholder = "Search staff by name, ID, designation, dept..."
                )

                if (quickSearch.trim().isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Matching Staff (${quickSearchResults.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryNavy
                                )
                                Text(
                                    text = "Tap for Calendar & Details",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (quickSearchResults.isEmpty()) {
                                Text(
                                    text = "No matching staff found in Staff Master.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                quickSearchResults.take(8).forEach { s ->
                                    Surface(
                                        onClick = { onStaffClick(s.personalNo) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            PersonalIdBadge(
                                                personalNo = s.personalNo,
                                                accentColor = if (RegistryConstants.isDepartedEmploymentStatus(s.employmentStatus)) StatusCriticalRed else PrimaryNavy
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = s.staffName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${s.designation.ifBlank { "Staff" }} • ${s.department}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (s.employmentStatus != RegistryConstants.EMP_ACTIVE) {
                                                StatusChipBadge(
                                                    text = s.employmentStatus,
                                                    color = employmentStatusColor(s.employmentStatus)
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Open",
                                                tint = PrimaryNavy,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (quickSearchResults.size > 8) {
                                    Text(
                                        text = "+${quickSearchResults.size - 8} more matches — narrow your search or open the Staff tab.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. High-Visibility ADMIN SECURITY ALERT BANNER (shown whenever departed staff still have unrevoked Admin)
        if (kpis.unrevokedAdminAlerts.isNotEmpty()) {
            item(key = "admin_security_alert") {
                Card(
                    onClick = onOpenOffboarding,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusCriticalRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.GppMaybe, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "URGENT ADMIN SECURITY ALERT (${kpis.unrevokedAdminAlerts.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }

                        kpis.unrevokedAdminAlerts.forEach { alert ->
                            Text(
                                text = "• ID #${alert.personalNo} ${alert.name} — Admin on ${alert.adminMachines} (${alert.employmentStatus})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.22f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Verify a 2nd active Admin exists alongside ID 270 (Mr. Waqas Irshad) before revoking ID 316, then rotate device Comm Key. Tap to open Offboarding.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.95f),
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Updated v2.0 KPI Grid (6 Live Metrics)
        item(key = "kpi_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiTile(
                        title = "Active Staff",
                        value = kpis.activeStaffCount.toString(),
                        subtitle = "of ${kpis.totalMasterCount} in Staff Master",
                        accent = PrimaryNavy,
                        onClick = onOpenStaffActive,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = "Synced All 3 Active",
                        value = kpis.syncedAll3ActiveCount.toString(),
                        subtitle = "AF4C + CKPG + JYM",
                        accent = StatusSyncedGreen,
                        onClick = onOpenStaffSynced,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiTile(
                        title = "Missing on Machines",
                        value = kpis.missingActiveCount.toString(),
                        subtitle = "Active staff to enroll",
                        accent = StatusWarningAmber,
                        onClick = onQuickFixMissing,
                        modifier = Modifier.weight(1f)
                    )
                    // P1 Urgent Overwrites — Red Card (IDs 11 & 155)
                    Card(
                        onClick = onOpenConflicts,
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (kpis.p1UrgentCount > 0) StatusCriticalRed.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = if (kpis.p1UrgentCount > 0) 1.5.dp else 1.dp,
                            color = if (kpis.p1UrgentCount > 0) StatusCriticalRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "P1 Urgent Overwrites",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusCriticalRed,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = kpis.p1UrgentCount.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusCriticalRed
                            )
                            Text(
                                text = "IDs 11 & 155 • ${kpis.unresolvedConflictCount} open total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiTile(
                        title = "Recent Left / Offboard",
                        value = kpis.recentLeftCount.toString(),
                        subtitle = "${kpis.offboardingPendingCount} pending • ${kpis.totalLeftAndInactiveCount} locked",
                        accent = StatusCriticalRed,
                        onClick = onOpenOffboarding,
                        modifier = Modifier.weight(1f)
                    )
                    // Green Next New ID Card
                    Card(
                        onClick = onQuickEnrollNew,
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusSyncedGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "NEXT NEW ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f),
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = kpis.nextNewId.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${kpis.filledNewHiresCount} hired • Tap to enroll",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. Quick Actions Row
        item(key = "quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onQuickEnrollNew,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enroll (${kpis.nextNewId}+)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onQuickCheckNameOrId,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check Name / ID", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onQuickFixMissing,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusWarningAmber.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarningAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Build, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fix Missing on Machines (${kpis.missingActiveCount})")
                }
            }
        }

        // 5. Machine Fleet Summary Card (Active Staff Enrollment across 3 Terminals)
        item(key = "fleet_summary") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Fingerprint, null, tint = PrimaryNavy)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Biometric Terminal Fleet (Active Staff)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val counts = listOf(kpis.af4cActiveCount, kpis.ckpgActiveCount, kpis.jymActiveCount)
                    val total = kpis.activeStaffCount.coerceAtLeast(1)

                    RegistryConstants.TERMINALS.forEachIndexed { idx, term ->
                        val enrolled = counts[idx]
                        val progress = (enrolled.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${term.serial} — ${term.label}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = term.faceAlgorithm,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "$enrolled / ${kpis.activeStaffCount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (enrolled == kpis.activeStaffCount) StatusSyncedGreen else StatusWarningAmber
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (enrolled == kpis.activeStaffCount) StatusSyncedGreen else SecondaryTeal,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusFutureBlue.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, StatusFutureBlue.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Info, null, tint = StatusFutureBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Face Algo Note: AF4C (Algo 7) faces cannot sync to CKPG/JYM (Algo 12); enroll faces directly on newer machines. CKPG & JYM (both Algo 12) can share templates bi-directionally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 6. Active Staff Department Bar Chart (with toggle to include/exclude Left staff)
        item(key = "dept_chart") {
            DepartmentBarChartCard(
                activeStats = kpis.activeDepartmentStats,
                allStats = kpis.allDepartmentStats,
                onDepartmentClick = onDepartmentClick
            )
        }

        // 7. Collapsible 6-Step Enrollment & Offboarding SOP
        item(key = "sop_card") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sopExpanded = !sopExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CheckCircle, null, tint = StatusSyncedGreen)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Enrollment & Offboarding SOP (6 Steps)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (sopExpanded) "Tap to collapse checklist" else "525+ assignment, biometric wipe & ID lock rules",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            if (sopExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle SOP"
                        )
                    }

                    AnimatedVisibility(visible = sopExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RegistryConstants.STANDARD_ENROLLMENT_AND_OFFBOARDING_SOP.forEach { (title, desc) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
