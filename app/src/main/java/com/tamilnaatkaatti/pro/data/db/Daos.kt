package com.tamilnaatkaatti.pro.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class MoiFunctionTotal(
    val functionId: Long,
    val entryCount: Int,
    val receivedPaise: Long,
    val givenPaise: Long,
)

@Dao
interface MoiDao {
    @Query("SELECT * FROM moi_function ORDER BY functionEpochDay DESC, id DESC")
    fun observeFunctions(): Flow<List<MoiFunctionEntity>>

    @Query("SELECT * FROM moi_entry WHERE functionId = :functionId ORDER BY createdAtMillis DESC")
    fun observeEntries(functionId: Long): Flow<List<MoiEntryEntity>>

    @Query(
        "SELECT functionId, COUNT(*) AS entryCount, " +
            "COALESCE(SUM(CASE WHEN direction = 'RECEIVED' THEN amountPaise ELSE 0 END), 0) AS receivedPaise, " +
            "COALESCE(SUM(CASE WHEN direction = 'GIVEN' THEN amountPaise ELSE 0 END), 0) AS givenPaise " +
            "FROM moi_entry GROUP BY functionId"
    )
    fun observeTotals(): Flow<List<MoiFunctionTotal>>

    @Query("SELECT * FROM moi_entry WHERE personName LIKE '%' || :query || '%' OR village LIKE '%' || :query || '%' ORDER BY createdAtMillis DESC")
    fun search(query: String): Flow<List<MoiEntryEntity>>

    @Upsert
    suspend fun upsertFunction(function: MoiFunctionEntity): Long

    @Upsert
    suspend fun upsertEntry(entry: MoiEntryEntity): Long

    @Delete
    suspend fun deleteFunction(function: MoiFunctionEntity)

    @Delete
    suspend fun deleteEntry(entry: MoiEntryEntity)

    @Query("SELECT * FROM moi_function")
    suspend fun allFunctions(): List<MoiFunctionEntity>

    @Query("SELECT * FROM moi_entry")
    suspend fun allEntries(): List<MoiEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFunctions(items: List<MoiFunctionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(items: List<MoiEntryEntity>)

    @Query("SELECT * FROM moi_function WHERE id = :id")
    fun observeFunction(id: Long): Flow<MoiFunctionEntity?>

    @Query("SELECT * FROM moi_entry WHERE functionId = :functionId ORDER BY createdAtMillis")
    suspend fun entriesFor(functionId: Long): List<MoiEntryEntity>

    /** Child entries go with their function (ON DELETE CASCADE). */
    @Query("DELETE FROM moi_function")
    suspend fun clearAll()
}

@Dao
interface ChitDao {
    @Query("SELECT * FROM chit_group ORDER BY startEpochDay DESC")
    fun observeGroups(): Flow<List<ChitGroupEntity>>

    @Query("SELECT * FROM chit_installment WHERE groupId = :groupId ORDER BY monthNumber")
    fun observeInstallments(groupId: Long): Flow<List<ChitInstallmentEntity>>

    @Upsert
    suspend fun upsertGroup(group: ChitGroupEntity): Long

    @Upsert
    suspend fun upsertInstallment(installment: ChitInstallmentEntity): Long

    @Update
    suspend fun updateInstallment(installment: ChitInstallmentEntity)

    @Delete
    suspend fun deleteGroup(group: ChitGroupEntity)

    @Query("SELECT * FROM chit_group")
    suspend fun allGroups(): List<ChitGroupEntity>

    @Query("SELECT * FROM chit_installment")
    suspend fun allInstallments(): List<ChitInstallmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(items: List<ChitGroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallments(items: List<ChitInstallmentEntity>)

    @Query("SELECT * FROM chit_group WHERE id = :id")
    fun observeGroup(id: Long): Flow<ChitGroupEntity?>

    @Query("SELECT * FROM chit_installment")
    fun observeAllInstallments(): Flow<List<ChitInstallmentEntity>>

    @Query("DELETE FROM chit_group")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM note WHERE epochDay = :epochDay ORDER BY isDone, updatedAtMillis DESC")
    fun observeForDay(epochDay: Long): Flow<List<NoteEntity>>

    @Query("SELECT DISTINCT epochDay FROM note WHERE epochDay BETWEEN :fromEpochDay AND :toEpochDay")
    fun observeDaysWithNotes(fromEpochDay: Long, toEpochDay: Long): Flow<List<Long>>

    @Query("SELECT * FROM note ORDER BY epochDay DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM note WHERE reminderAtMillis IS NOT NULL AND reminderAtMillis > :nowMillis AND isDone = 0")
    suspend fun pendingReminders(nowMillis: Long): List<NoteEntity>

    @Upsert
    suspend fun upsert(note: NoteEntity): Long

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("SELECT * FROM note")
    suspend fun all(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NoteEntity>)

    @Query("SELECT * FROM note WHERE id = :id")
    suspend fun get(id: Long): NoteEntity?

    @Query("DELETE FROM note")
    suspend fun clearAll()
}

@Dao
interface ExpiryDao {
    @Query("SELECT * FROM expiry_item ORDER BY expiryEpochDay")
    fun observeAll(): Flow<List<ExpiryItemEntity>>

    @Query("SELECT * FROM expiry_item WHERE expiryEpochDay - remindDaysBefore <= :todayEpochDay")
    suspend fun dueForReminder(todayEpochDay: Long): List<ExpiryItemEntity>

    @Upsert
    suspend fun upsert(item: ExpiryItemEntity): Long

    @Delete
    suspend fun delete(item: ExpiryItemEntity)

    @Query("SELECT * FROM expiry_item")
    suspend fun all(): List<ExpiryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExpiryItemEntity>)

    @Query("DELETE FROM expiry_item")
    suspend fun clearAll()
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoice ORDER BY dateEpochDay DESC, id DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoice_item WHERE invoiceId = :invoiceId ORDER BY position, id")
    fun observeItems(invoiceId: Long): Flow<List<InvoiceItemEntity>>

    @Query("SELECT * FROM invoice_item WHERE invoiceId = :invoiceId ORDER BY position, id")
    suspend fun itemsFor(invoiceId: Long): List<InvoiceItemEntity>

    @Query("SELECT COUNT(*) FROM invoice")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertInvoice(invoice: InvoiceEntity): Long

    @Upsert
    suspend fun upsertItem(item: InvoiceItemEntity): Long

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)

    @Delete
    suspend fun deleteItem(item: InvoiceItemEntity)

    @Query("SELECT * FROM invoice")
    suspend fun allInvoices(): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_item")
    suspend fun allItems(): List<InvoiceItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(items: List<InvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("SELECT * FROM invoice WHERE id = :id")
    fun observeInvoice(id: Long): Flow<InvoiceEntity?>

    @Query("SELECT * FROM invoice_item")
    fun observeAllItems(): Flow<List<InvoiceItemEntity>>

    @Query("SELECT * FROM invoice WHERE id = :id")
    suspend fun getInvoice(id: Long): InvoiceEntity?

    @Query("DELETE FROM invoice_item WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsFor(invoiceId: Long)

    @Query("DELETE FROM invoice")
    suspend fun clearAll()
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_log WHERE timestampMillis BETWEEN :fromMillis AND :toMillis ORDER BY timestampMillis DESC")
    fun observeBetween(fromMillis: Long, toMillis: Long): Flow<List<WaterLogEntity>>

    @Insert
    suspend fun insert(log: WaterLogEntity): Long

    @Delete
    suspend fun delete(log: WaterLogEntity)

    @Query("SELECT * FROM water_log")
    suspend fun all(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WaterLogEntity>)

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_log WHERE timestampMillis BETWEEN :fromMillis AND :toMillis")
    suspend fun totalBetween(fromMillis: Long, toMillis: Long): Int

    @Query("DELETE FROM water_log")
    suspend fun clearAll()
}
