package pk.edu.nfc.staffregistry

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.seed.SeedRegistryPayload
import java.io.File

class SeedIntegrityTest {

    private fun loadBundledSeed(): SeedRegistryPayload {
        val candidates = listOf(
            File("src/main/assets/seed_registry.json"),
            File("app/src/main/assets/seed_registry.json")
        )
        val seedFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate seed_registry.json from working dir ${File(".").absolutePath}")
        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        return json.decodeFromString(seedFile.readText(Charsets.UTF_8))
    }

    @Test
    fun verifyExactV22SeedCountsAndCriticalPersonnel() {
        val seed = loadBundledSeed()

        // 1. Staff_Master: 272 total (270 Active, 2 Left: 179 & 316; ID 146 confirmed Active)
        assertEquals(272, seed.staffMaster.size)
        val activeMaster = seed.staffMaster.filter { it.employmentStatus == RegistryConstants.EMP_ACTIVE }
        val leftMaster = seed.staffMaster.filter { it.employmentStatus == RegistryConstants.EMP_LEFT }
        assertEquals(270, activeMaster.size)
        assertEquals(2, leftMaster.size)
        assertEquals(setOf(179, 316), leftMaster.map { it.personalNo }.toSet())

        val ziaUlHaq = seed.staffMaster.firstOrNull { it.personalNo == 146 }
        assertNotNull(ziaUlHaq)
        assertEquals(RegistryConstants.EMP_ACTIVE, ziaUlHaq!!.employmentStatus)

        // Active sync distribution
        assertEquals(253, activeMaster.count { it.machineSyncStatus == RegistryConstants.SYNC_ALL_3 })
        assertEquals(13, activeMaster.count { it.machineSyncStatus == RegistryConstants.SYNC_MISSING })
        assertEquals(2, activeMaster.count { it.machineSyncStatus == RegistryConstants.SYNC_FIX_OVERWRITE })
        assertEquals(2, activeMaster.count { it.machineSyncStatus == RegistryConstants.SYNC_VERIFY_OWNER })

        // 2. Complete_All_451_IDs
        assertEquals(451, seed.historicalIds.size)
        val empCounts = seed.historicalIds.groupingBy { it.employmentStatus }.eachCount()
        assertEquals(266, empCounts["Active"])
        assertEquals(115, empCounts["Left / Inactive"])
        assertEquals(43, empCounts["Unused Slot"])
        assertEquals(19, empCounts["Duplicate Slot"])
        assertEquals(4, empCounts["Left (Former Owner)"])
        assertEquals(2, empCounts["Active (ID Overwritten)"])
        assertEquals(2, empCounts["Verify (Former vs New)"])

        // 3. Blocked Conflicts: 27 total (2 P1, 6 P2, 19 P3)
        assertEquals(27, seed.blockedConflicts.size)
        assertEquals(2, seed.blockedConflicts.count { it.priority.startsWith("P1") })
        assertEquals(6, seed.blockedConflicts.count { it.priority.startsWith("P2") })
        assertEquals(19, seed.blockedConflicts.count { it.priority.startsWith("P3") })

        // 4. Missing IDs (13), Left/Inactive (119), Reserved 525..600 slots (76)
        assertEquals(13, seed.missingIds.size)
        val leftAndInactiveTotal = seed.historicalIds.count {
            it.employmentStatus == "Left / Inactive" || it.employmentStatus == "Left (Former Owner)"
        }
        assertEquals(119, leftAndInactiveTotal)
        assertEquals(76, seed.newEnrollments.size)
        assertEquals(525, seed.newEnrollments.first().personalNo)
        assertEquals(600, seed.newEnrollments.last().personalNo)
        assertTrue(seed.seedVersion >= 2)
    }
}
