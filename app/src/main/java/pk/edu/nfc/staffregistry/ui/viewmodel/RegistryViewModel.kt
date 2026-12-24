package pk.edu.nfc.staffregistry.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pk.edu.nfc.staffregistry.StaffRegistryApplication
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.export.BackupJsonCodec
import pk.edu.nfc.staffregistry.data.export.BackupPreview
import pk.edu.nfc.staffregistry.data.export.CsvExportType
import pk.edu.nfc.staffregistry.data.export.CsvExporter
import pk.edu.nfc.staffregistry.data.export.MinimalXlsxCodec
import pk.edu.nfc.staffregistry.data.export.StaffImportPreview
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.data.prefs.ThemeMode
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules

data class DepartmentStat(
    val department: String,
    val totalCount: Int,
    val syncedCount: Int,
    val needsActionCount: Int
)

data class DashboardKpis(
    val masterCount: Int = 0,
    val syncedAll3Count: Int = 0,
    val missingCount: Int = 0,
    val blockedTotalCount: Int = 0,
    val unresolvedConflictCount: Int = 0,
    val overwrittenCount: Int = 0,
    val historicalCount: Int = 0,
    val nextNewId: Int = RegistryConstants.MIN_NEW_STAFF_ID,
    val af4cCount: Int = 0,
    val ckpgCount: Int = 0,
    val jymCount: Int = 0,
    val filledNewHiresCount: Int = 0,
    val departmentStats: List<DepartmentStat> = emptyList()
)

class RegistryViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as StaffRegistryApplication).repository

    val staffMaster: StateFlow<List<StaffMasterEntity>> = repo.staffMasterFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historicalIds: StateFlow<List<HistoricalIdEntity>> = repo.historicalIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newEnrollments: StateFlow<List<NewEnrollmentEntity>> = repo.newEnrollmentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedConflicts: StateFlow<List<BlockedConflictEntity>> = repo.blockedConflictsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<ThemeMode> = repo.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val dashboardKpis: StateFlow<DashboardKpis> = combine(
        staffMaster,
        historicalIds,
        newEnrollments,
        blockedConflicts
    ) { master, hist, newHires, conflicts ->
        val byDept = master.groupBy { it.department }
        val allDeptNames = (RegistryConstants.DEPARTMENTS + byDept.keys).distinct()
        val deptStats = allDeptNames.map { dept ->
            val items = byDept[dept].orEmpty()
            val synced = items.count { it.machineSyncStatus == RegistryConstants.SYNC_ALL_3 }
            DepartmentStat(
                department = dept,
                totalCount = items.size,
                syncedCount = synced,
                needsActionCount = items.size - synced
            )
        }.sortedWith(compareByDescending<DepartmentStat> { it.totalCount }.thenBy { it.department })

        DashboardKpis(
            masterCount = master.size,
            syncedAll3Count = master.count { it.machineSyncStatus == RegistryConstants.SYNC_ALL_3 },
            missingCount = master.count { it.onAf4c != "Yes" || it.onCkpg != "Yes" || it.onJym != "Yes" },
            blockedTotalCount = conflicts.size,
            unresolvedConflictCount = conflicts.count { !it.isResolved },
            overwrittenCount = conflicts.count { it.category.contains("Overwritten", ignoreCase = true) },
            historicalCount = hist.size,
            nextNewId = RegistryBusinessRules.computeNextAvailableId(master, newHires),
            af4cCount = master.count { it.onAf4c == "Yes" },
            ckpgCount = master.count { it.onCkpg == "Yes" },
            jymCount = master.count { it.onJym == "Yes" },
            filledNewHiresCount = newHires.count { it.fullStaffName.isNotBlank() },
            departmentStats = deptStats
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardKpis())

    // Cross-tab navigation filter/focus state
    private val _staffDepartmentFilter = MutableStateFlow("All Departments")
    val staffDepartmentFilter: StateFlow<String> = _staffDepartmentFilter.asStateFlow()

    private val _staffFilterChip = MutableStateFlow("All")
    val staffFilterChip: StateFlow<String> = _staffFilterChip.asStateFlow()

    private val _enrollSubTab = MutableStateFlow(0) // 0 = New Hires, 1 = Quick ID Lookup
    val enrollSubTab: StateFlow<Int> = _enrollSubTab.asStateFlow()

    private val _openEnrollModalTrigger = MutableStateFlow(false)
    val openEnrollModalTrigger: StateFlow<Boolean> = _openEnrollModalTrigger.asStateFlow()

    private val _alertsSubTab = MutableStateFlow(0) // 0 = Conflicts, 1 = Missing, 2 = Backup/Settings
    val alertsSubTab: StateFlow<Int> = _alertsSubTab.asStateFlow()

    private val _focusedHistoricalId = MutableStateFlow<Int?>(null)
    val focusedHistoricalId: StateFlow<Int?> = _focusedHistoricalId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _pendingBackupPreview = MutableStateFlow<BackupPreview?>(null)
    val pendingBackupPreview: StateFlow<BackupPreview?> = _pendingBackupPreview.asStateFlow()

    private val _pendingStaffImportPreview = MutableStateFlow<StaffImportPreview?>(null)
    val pendingStaffImportPreview: StateFlow<StaffImportPreview?> = _pendingStaffImportPreview.asStateFlow()

    private val _isSeeding = MutableStateFlow(true)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeededOnFirstLaunch()
            _isSeeding.value = false
        }
    }

    fun observeStaffById(personalNo: Int): Flow<StaffMasterEntity?> = repo.observeStaffById(personalNo)
    fun observeHistoricalById(personalNo: Int): Flow<HistoricalIdEntity?> = repo.observeHistoricalById(personalNo)
    fun observeRelatedConflicts(personalNo: Int): Flow<List<BlockedConflictEntity>> = repo.observeRelatedConflicts(personalNo)

    fun setStaffDepartmentFilter(dept: String) {
        _staffDepartmentFilter.value = dept
    }

    fun setStaffFilterChip(chip: String) {
        _staffFilterChip.value = chip
    }

    fun setEnrollSubTab(index: Int) {
        _enrollSubTab.value = index
    }

    fun triggerOpenEnrollModal() {
        _enrollSubTab.value = 0
        _openEnrollModalTrigger.value = true
    }

    fun consumeEnrollModalTrigger() {
        _openEnrollModalTrigger.value = false
    }

    fun setAlertsSubTab(index: Int) {
        _alertsSubTab.value = index
    }

    fun setFocusedHistoricalId(personalNo: Int?) {
        _focusedHistoricalId.value = personalNo
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    // Staff CRUD
    fun updateStaff(updated: StaffMasterEntity, clearSpecialStatus: Boolean = false) {
        viewModelScope.launch {
            repo.updateStaffMember(updated, clearSpecialStatus)
            _statusMessage.value = "Updated ID ${updated.personalNo} (${updated.staffName})"
        }
    }

    fun toggleStaffMachine(personalNo: Int, machineCode: String, enrolled: Boolean) {
        viewModelScope.launch {
            repo.toggleStaffMachine(personalNo, machineCode, enrolled)
        }
    }

    // New Enrollments 525+
    fun saveNewEnrollment(entry: NewEnrollmentEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.saveNewEnrollment(entry)
            res.onSuccess {
                _statusMessage.value = "Saved ID ${entry.personalNo} (${entry.fullStaffName.trim()})"
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Could not save enrollment"
            }
        }
    }

    fun deleteNewEnrollment(personalNo: Int) {
        viewModelScope.launch {
            repo.clearOrDeleteNewEnrollment(personalNo)
            _statusMessage.value = "Cleared enrollment slot $personalNo"
        }
    }

    fun promoteNewHire(personalNo: Int) {
        viewModelScope.launch {
            val res = repo.promoteNewHireToStaffMaster(personalNo)
            res.onSuccess {
                _statusMessage.value = "Promoted ID $personalNo to Staff Master & Historical Ledger"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Promotion failed"
            }
        }
    }

    // Conflicts
    fun setConflictResolved(conflictId: Int, resolved: Boolean) {
        viewModelScope.launch {
            repo.setConflictResolved(conflictId, resolved)
            _statusMessage.value = if (resolved) "Marked ID $conflictId resolved" else "Reopened conflict ID $conflictId"
        }
    }

    // Reset Seed
    fun resetToOriginalSeed() {
        viewModelScope.launch {
            repo.resetToOriginalSeedData()
            _statusMessage.value = "Database reset to original seed registry (272 master / 451 historical)"
        }
    }

    // =========================================================================
    // SAF EXPORTS & IMPORTS (NO LEGACY STORAGE PERMISSIONS)
    // =========================================================================

    fun exportFullJsonBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                val snap = repo.snapshotAll()
                val jsonText = BackupJsonCodec.encode(
                    staffMaster = snap.staffMaster,
                    historicalIds = snap.historicalIds,
                    newEnrollments = snap.newEnrollments,
                    blockedConflicts = snap.blockedConflicts
                )
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open destination file.")
                "Exported full JSON backup (${snap.staffMaster.size} staff, ${snap.historicalIds.size} historical IDs)"
            }
            _statusMessage.value = res.getOrElse { "Backup export failed: ${it.message}" }
        }
    }

    fun inspectBackupJsonUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to read selected JSON file.")
                BackupJsonCodec.decodeAndPreview(raw).getOrThrow()
            }
            res.onSuccess { preview ->
                _pendingBackupPreview.value = preview
            }.onFailure { err ->
                _statusMessage.value = "Invalid backup: ${err.message}"
            }
        }
    }

    fun dismissBackupPreview() {
        _pendingBackupPreview.value = null
    }

    fun confirmRestoreBackup(replaceAll: Boolean) {
        val preview = _pendingBackupPreview.value ?: return
        _pendingBackupPreview.value = null
        viewModelScope.launch {
            repo.restoreFromBackup(preview, replaceAll)
            val modeText = if (replaceAll) "Replaced database" else "Merged backup"
            _statusMessage.value = "$modeText (${preview.staffMasterCount} staff, ${preview.historicalCount} historical IDs)"
        }
    }

    fun exportCsv(uri: Uri, type: CsvExportType) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                val snap = repo.snapshotAll()
                val csv = when (type) {
                    CsvExportType.STAFF_MASTER -> CsvExporter.exportStaffMaster(snap.staffMaster)
                    CsvExportType.ALL_451_IDS -> CsvExporter.exportHistoricalIds(snap.historicalIds)
                    CsvExportType.NEW_ENROLLMENTS -> CsvExporter.exportNewEnrollments(snap.newEnrollments)
                    CsvExportType.CONFLICTS_AND_MISSING -> CsvExporter.exportConflictsAndMissing(snap.blockedConflicts, snap.staffMaster)
                }
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open CSV destination.")
                "Exported ${type.defaultFileName}"
            }
            _statusMessage.value = res.getOrElse { "CSV export failed: ${it.message}" }
        }
    }

    fun exportFullXlsxWorkbook(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                val snap = repo.snapshotAll()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    MinimalXlsxCodec.writeWorkbook(
                        output = out,
                        staffMaster = snap.staffMaster,
                        historicalIds = snap.historicalIds,
                        newEnrollments = snap.newEnrollments,
                        blockedConflicts = snap.blockedConflicts
                    )
                } ?: error("Unable to open XLSX destination.")
                "Exported 5-sheet Excel workbook (.xlsx)"
            }
            _statusMessage.value = res.getOrElse { "Excel export failed: ${it.message}" }
        }
    }

    fun inspectStaffImportUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                val resolver = getApplication<Application>().contentResolver
                val fileName = resolveFileName(uri)
                val isXlsx = fileName.endsWith(".xlsx", ignoreCase = true) ||
                    (resolver.getType(uri)?.contains("spreadsheet", ignoreCase = true) == true)

                val tableRows: List<List<String>> = if (isXlsx) {
                    resolver.openInputStream(uri)?.use { input ->
                        MinimalXlsxCodec.readStaffMasterSheetRows(input).getOrThrow()
                    } ?: error("Unable to read XLSX file.")
                } else {
                    val raw = resolver.openInputStream(uri)?.use {
                        it.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read CSV file.")
                    CsvExporter.parseCsvRows(raw)
                }

                val existingMap = repo.snapshotAll().staffMaster.associateBy { it.personalNo }
                CsvExporter.parseStaffMasterTable(tableRows, existingMap, fileName).getOrThrow()
            }
            res.onSuccess { preview ->
                _pendingStaffImportPreview.value = preview
            }.onFailure { err ->
                _statusMessage.value = "Import parse failed: ${err.message}"
            }
        }
    }

    fun dismissStaffImportPreview() {
        _pendingStaffImportPreview.value = null
    }

    fun confirmStaffImport() {
        val preview = _pendingStaffImportPreview.value ?: return
        _pendingStaffImportPreview.value = null
        viewModelScope.launch {
            val (added, updated) = repo.applyStaffImport(preview.rowsToAdd + preview.rowsToUpdate)
            _statusMessage.value = "Import complete: $added added, $updated updated, ${preview.skippedCount} unchanged/skipped"
        }
    }

    private fun resolveFileName(uri: Uri): String {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx) ?: "import_file"
            }
        }
        return uri.lastPathSegment ?: "import_file"
    }
}
