package pk.edu.nfc.staffregistry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules

class RegistryBusinessRulesTest {

    private fun sampleStaff(id: Int, af4c: String = "Yes", ckpg: String = "Yes", jym: String = "Yes", status: String = RegistryConstants.SYNC_ALL_3) =
        StaffMasterEntity(
            personalNo = id,
            srNo = 1,
            staffName = "Staff $id",
            designation = "Lecturer",
            department = "CS",
            rosterTier = "Official Master",
            onAf4c = af4c,
            onCkpg = ckpg,
            onJym = jym,
            machineSyncStatus = status,
            notes = "",
            updatedAt = 0L
        )

    private fun sampleSlot(id: Int, name: String = "") =
        NewEnrollmentEntity(
            personalNo = id,
            fullStaffName = name,
            designation = "",
            department = "CS",
            joiningDate = "2026-12-24",
            onAf4c = "Pending",
            onCkpg = "Pending",
            onJym = "Pending",
            addedToMaster = false,
            machineDisplayName = name.take(22),
            overallSyncStatus = if (name.isBlank()) RegistryConstants.ENROLL_STATUS_RESERVED else RegistryConstants.ENROLL_STATUS_PENDING,
            remarks = "",
            updatedAt = 0L
        )

    @Test
    fun nextAvailableIdStartsAt525WhenOnlyReservedSlotsExist() {
        val master = listOf(sampleStaff(4), sampleStaff(524))
        val slots = (525..600).map { sampleSlot(it, "") }
        assertEquals(525, RegistryBusinessRules.computeNextAvailableId(master, slots))
    }

    @Test
    fun nextAvailableIdAdvancesSequentiallyAfterFilledNewHire() {
        val master = listOf(sampleStaff(524))
        val slots = listOf(sampleSlot(525, "Dr. New Faculty"), sampleSlot(526, ""))
        assertEquals(526, RegistryBusinessRules.computeNextAvailableId(master, slots))
    }

    @Test
    fun legacyIdsUpTo524AreBlocked() {
        assertTrue(RegistryBusinessRules.isLegacyBlockedId(1))
        assertTrue(RegistryBusinessRules.isLegacyBlockedId(524))
        assertFalse(RegistryBusinessRules.isLegacyBlockedId(525))
    }

    @Test
    fun syncStatusPreservesOverwriteAndVerifyUnlessExplicitlyCleared() {
        assertEquals(
            RegistryConstants.SYNC_FIX_OVERWRITE,
            RegistryBusinessRules.recomputeMachineSyncStatus("Yes", "Yes", "Yes", RegistryConstants.SYNC_FIX_OVERWRITE, clearSpecialStatus = false)
        )
        assertEquals(
            RegistryConstants.SYNC_ALL_3,
            RegistryBusinessRules.recomputeMachineSyncStatus("Yes", "Yes", "Yes", RegistryConstants.SYNC_FIX_OVERWRITE, clearSpecialStatus = true)
        )
        assertEquals(
            RegistryConstants.SYNC_MISSING,
            RegistryBusinessRules.recomputeMachineSyncStatus("Yes", "Missing", "Yes", RegistryConstants.SYNC_ALL_3)
        )
    }

    @Test
    fun machineLabelTruncatesAndDisambiguatesWithin22Chars() {
        val longName = "Mr. Muhammad Awais Altaf"
        assertEquals(22, RegistryBusinessRules.deriveMachineDisplayName(longName).length)
        val disambiguated = RegistryBusinessRules.suggestDisambiguatedMachineLabel("Asad Ali", "Sports Complex")
        assertTrue(disambiguated.length <= 22)
        assertTrue(disambiguated.contains("(SC)"))
    }

    @Test
    fun designationRankHandlesTyposAndHierarchy() {
        val prof = RegistryBusinessRules.getDesignationRank("Professor")
        val assoc = RegistryBusinessRules.getDesignationRank("Associate Prof.")
        val asst = RegistryBusinessRules.getDesignationRank("Assistant Professor")
        val typo = RegistryBusinessRules.getDesignationRank("Asistant Professor")
        val abbr = RegistryBusinessRules.getDesignationRank("Asstt.Prof.")
        val lect = RegistryBusinessRules.getDesignationRank("Lecturer")

        assertTrue(prof < assoc)
        assertTrue(assoc < asst)
        assertEquals(asst, typo)
        assertEquals(asst, abbr)
        assertTrue(asst < lect)
    }
}
