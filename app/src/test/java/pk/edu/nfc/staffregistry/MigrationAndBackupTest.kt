package pk.edu.nfc.staffregistry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.export.BackupJsonCodec
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity

class MigrationAndBackupTest {

    @Test
    fun v1JsonBackupImportsCleanlyIntoV2SchemaWithSensibleDefaults() {
        val v1Json = """
            {
              "app": "NfcStaffIdRegistry",
              "schemaVersion": 1,
              "exportedAt": 1766500000000,
              "staffMaster": [
                {
                  "personalNo": 146,
                  "srNo": 80,
                  "staffName": "Mr. Zia ul Haq",
                  "designation": "Superintendent",
                  "department": "Library",
                  "rosterTier": "Official Master",
                  "onAf4c": "Yes",
                  "onCkpg": "Yes",
                  "onJym": "Yes",
                  "machineSyncStatus": "Synced All 3",
                  "notes": "Confirmed active"
                }
              ],
              "historicalIds": [
                {
                  "personalNo": 146,
                  "recommendedCleanName": "Mr. Zia ul Haq",
                  "department": "Library",
                  "designation": "Superintendent",
                  "registryStatus": "Official Active (Synced All 3)",
                  "af4cName": "Zia-ul-Haq",
                  "ckpgName": "Zia-ul-Haq",
                  "jymName": "Zia-ul-Haq",
                  "octNovPdfName": "Zia-ul-Haq",
                  "octNovDays": 11,
                  "adminRole": "User",
                  "guidance": "Keep ID synced across all 3 machines"
                }
              ],
              "newEnrollments": [
                {
                  "personalNo": 525,
                  "fullStaffName": "Dr. New Hire",
                  "designation": "Assistant Professor",
                  "department": "CS",
                  "joiningDate": "2026-12-25",
                  "onAf4c": "Yes",
                  "onCkpg": "Pending",
                  "onJym": "Pending",
                  "addedToMaster": false,
                  "machineDisplayName": "Dr. New Hire",
                  "overallSyncStatus": "Pending Machines",
                  "remarks": ""
                }
              ],
              "blockedConflicts": [
                {
                  "id": 11,
                  "category": "Overwritten Shared ID (CRITICAL)",
                  "currentNameOnAf4c": "javed iqbal driver",
                  "correctOfficialId": 186,
                  "officialStaffName": "Mr. Javaid Iqbal",
                  "department": "P&A",
                  "ruleAction": "Fix on AF4C",
                  "isResolved": true,
                  "resolvedAt": 1766500000000
                }
              ]
            }
        """.trimIndent()

        val preview = BackupJsonCodec.decodeAndPreview(v1Json).getOrThrow()
        assertEquals(1, preview.sourceSchemaVersion)
        assertEquals(1, preview.staffMasterCount)
        assertEquals(1, preview.filledNewHiresCount)

        val entities = BackupJsonCodec.toEntities(preview.payload)
        val staff = entities.staffMaster.single()
        assertEquals(RegistryConstants.EMP_ACTIVE, staff.employmentStatus)
        assertEquals("", staff.exitDate)
        assertFalse(staff.biometricsWipedAf4c)
        assertFalse(staff.biometricsWipedCkpg)
        assertFalse(staff.biometricsWipedJym)
        assertFalse(staff.adminRevoked)

        val conflict = entities.blockedConflicts.single()
        assertEquals(RegistryConstants.PRIORITY_P1, conflict.priority)
        assertTrue(conflict.isResolved)
    }

    @Test
    fun v2JsonRoundTripPreservesOffboardingChecklistStates() {
        val staff = listOf(
            StaffMasterEntity(
                personalNo = 316,
                srNo = 196,
                staffName = "Mr. Fiaz Waheed",
                designation = "Lecturer",
                department = "CS",
                rosterTier = "Official Master",
                onAf4c = "Yes",
                onCkpg = "Yes",
                onJym = "Yes",
                machineSyncStatus = RegistryConstants.SYNC_ALL_3,
                notes = "Offboarded",
                updatedAt = 1766600000000L,
                employmentStatus = RegistryConstants.EMP_LEFT,
                exitDate = "2026-12-22",
                biometricsWipedAf4c = true,
                biometricsWipedCkpg = true,
                biometricsWipedJym = false,
                adminRevoked = true
            )
        )
        val hist = listOf(
            HistoricalIdEntity(
                personalNo = 316,
                recommendedCleanName = "Mr. Fiaz Waheed",
                department = "CS",
                designation = "Lecturer",
                registryStatus = "Inactive / Former — Do Not Reuse",
                af4cName = "Fiaz Waheed",
                ckpgName = "Fiaz Waheed",
                jymName = "Fiaz Waheed",
                octNovPdfName = "Fiaz Waheed",
                octNovDays = 12,
                adminRole = "AF4C, CKPG",
                guidance = "Wiped & locked",
                employmentStatus = "Left / Inactive",
                exitDate = "2026-12-22"
            )
        )
        val slots = listOf(
            NewEnrollmentEntity(525, "", "", "", "", "Pending", "Pending", "Pending", false, "", "Reserved Slot", "", 0L)
        )
        val conflicts = listOf(
            BlockedConflictEntity(
                id = 155,
                category = "Overwritten Shared ID (CRITICAL)",
                currentNameOnAf4c = "saleem anwar",
                correctOfficialId = 218,
                officialStaffName = "Mr.M.Saleem Anwar",
                department = "CS",
                ruleAction = "Fix on AF4C",
                isResolved = false,
                resolvedAt = null,
                priority = RegistryConstants.PRIORITY_P1,
                originalOwnerStatus = "Active (Both Staff Active)"
            )
        )

        val encoded = BackupJsonCodec.encode(staff, hist, slots, conflicts)
        val decodedPreview = BackupJsonCodec.decodeAndPreview(encoded).getOrThrow()
        assertEquals(2, decodedPreview.sourceSchemaVersion)
        assertEquals(1, decodedPreview.departedStaffCount)

        val restored = BackupJsonCodec.toEntities(decodedPreview.payload)
        val restored316 = restored.staffMaster.single()
        assertEquals(RegistryConstants.EMP_LEFT, restored316.employmentStatus)
        assertEquals("2026-12-22", restored316.exitDate)
        assertTrue(restored316.biometricsWipedAf4c)
        assertTrue(restored316.biometricsWipedCkpg)
        assertFalse(restored316.biometricsWipedJym)
        assertTrue(restored316.adminRevoked)

        val restoredConflict = restored.blockedConflicts.single()
        assertEquals(RegistryConstants.PRIORITY_P1, restoredConflict.priority)
        assertEquals("Active (Both Staff Active)", restoredConflict.originalOwnerStatus)
    }
}
