package pk.edu.nfc.staffregistry.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StaffMasterDao {
    @Query("SELECT * FROM staff_master ORDER BY personalNo ASC")
    fun observeAll(): Flow<List<StaffMasterEntity>>

    @Query("SELECT * FROM staff_master ORDER BY personalNo ASC")
    suspend fun getAllOnce(): List<StaffMasterEntity>

    @Query("SELECT * FROM staff_master WHERE personalNo = :personalNo LIMIT 1")
    fun observeById(personalNo: Int): Flow<StaffMasterEntity?>

    @Query("SELECT * FROM staff_master WHERE personalNo = :personalNo LIMIT 1")
    suspend fun getById(personalNo: Int): StaffMasterEntity?

    @Query("SELECT COUNT(*) FROM staff_master")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(srNo), 0) FROM staff_master")
    suspend fun maxSrNo(): Int

    @Query("SELECT COALESCE(MAX(personalNo), 0) FROM staff_master")
    suspend fun maxPersonalNo(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StaffMasterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<StaffMasterEntity>)

    @Update
    suspend fun update(entity: StaffMasterEntity)

    @Query("DELETE FROM staff_master WHERE personalNo = :personalNo")
    suspend fun deleteById(personalNo: Int)

    @Query("DELETE FROM staff_master")
    suspend fun deleteAll()
}

@Dao
interface HistoricalIdDao {
    @Query("SELECT * FROM all_historical_ids ORDER BY personalNo ASC")
    fun observeAll(): Flow<List<HistoricalIdEntity>>

    @Query("SELECT * FROM all_historical_ids ORDER BY personalNo ASC")
    suspend fun getAllOnce(): List<HistoricalIdEntity>

    @Query("SELECT * FROM all_historical_ids WHERE personalNo = :personalNo LIMIT 1")
    fun observeById(personalNo: Int): Flow<HistoricalIdEntity?>

    @Query("SELECT * FROM all_historical_ids WHERE personalNo = :personalNo LIMIT 1")
    suspend fun getById(personalNo: Int): HistoricalIdEntity?

    @Query("SELECT COUNT(*) FROM all_historical_ids")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HistoricalIdEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<HistoricalIdEntity>)

    @Query("DELETE FROM all_historical_ids")
    suspend fun deleteAll()
}

@Dao
interface NewEnrollmentDao {
    @Query("SELECT * FROM new_enrollments ORDER BY personalNo ASC")
    fun observeAll(): Flow<List<NewEnrollmentEntity>>

    @Query("SELECT * FROM new_enrollments ORDER BY personalNo ASC")
    suspend fun getAllOnce(): List<NewEnrollmentEntity>

    @Query("SELECT * FROM new_enrollments WHERE personalNo = :personalNo LIMIT 1")
    suspend fun getById(personalNo: Int): NewEnrollmentEntity?

    @Query("SELECT COALESCE(MAX(personalNo), 0) FROM new_enrollments WHERE TRIM(fullStaffName) != ''")
    suspend fun maxFilledPersonalNo(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NewEnrollmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<NewEnrollmentEntity>)

    @Query("DELETE FROM new_enrollments WHERE personalNo = :personalNo")
    suspend fun deleteById(personalNo: Int)

    @Query("DELETE FROM new_enrollments")
    suspend fun deleteAll()
}

@Dao
interface BlockedConflictDao {
    @Query("SELECT * FROM blocked_conflicts ORDER BY id ASC")
    fun observeAll(): Flow<List<BlockedConflictEntity>>

    @Query("SELECT * FROM blocked_conflicts ORDER BY id ASC")
    suspend fun getAllOnce(): List<BlockedConflictEntity>

    @Query("SELECT * FROM blocked_conflicts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): BlockedConflictEntity?

    @Query("SELECT * FROM blocked_conflicts WHERE id = :personalNo OR correctOfficialId = :personalNo")
    fun observeRelatedTo(personalNo: Int): Flow<List<BlockedConflictEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BlockedConflictEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<BlockedConflictEntity>)

    @Query("UPDATE blocked_conflicts SET isResolved = :resolved, resolvedAt = :resolvedAt WHERE id = :id")
    suspend fun setResolved(id: Int, resolved: Boolean, resolvedAt: Long?)

    @Query("DELETE FROM blocked_conflicts")
    suspend fun deleteAll()
}
