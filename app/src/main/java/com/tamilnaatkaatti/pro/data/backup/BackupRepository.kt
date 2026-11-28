package com.tamilnaatkaatti.pro.data.backup

import android.content.Context
import android.net.Uri
import com.tamilnaatkaatti.pro.data.db.AppDatabase
import com.tamilnaatkaatti.pro.data.db.ChitGroupEntity
import com.tamilnaatkaatti.pro.data.db.ChitInstallmentEntity
import com.tamilnaatkaatti.pro.data.db.ExpiryCategory
import com.tamilnaatkaatti.pro.data.db.ExpiryItemEntity
import com.tamilnaatkaatti.pro.data.db.InvoiceEntity
import com.tamilnaatkaatti.pro.data.db.InvoiceItemEntity
import com.tamilnaatkaatti.pro.data.db.MoiDirection
import com.tamilnaatkaatti.pro.data.db.MoiEntryEntity
import com.tamilnaatkaatti.pro.data.db.MoiFunctionEntity
import com.tamilnaatkaatti.pro.data.db.NoteEntity
import com.tamilnaatkaatti.pro.data.db.WaterLogEntity
import com.tamilnaatkaatti.pro.engine.backup.BackupCodec
import com.tamilnaatkaatti.pro.engine.backup.BackupException
import com.tamilnaatkaatti.pro.engine.backup.BackupFile
import com.tamilnaatkaatti.pro.engine.backup.ChitGroupDto
import com.tamilnaatkaatti.pro.engine.backup.ChitInstallmentDto
import com.tamilnaatkaatti.pro.engine.backup.ExpiryItemDto
import com.tamilnaatkaatti.pro.engine.backup.InvoiceDto
import com.tamilnaatkaatti.pro.engine.backup.InvoiceItemDto
import com.tamilnaatkaatti.pro.engine.backup.MoiEntryDto
import com.tamilnaatkaatti.pro.engine.backup.MoiFunctionDto
import com.tamilnaatkaatti.pro.engine.backup.NoteDto
import com.tamilnaatkaatti.pro.engine.backup.WaterLogDto
import com.tamilnaatkaatti.pro.notify.ToolScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full JSON backup of every table, written to and read from a file the user picks
 * (Storage Access Framework). No storage permission is needed and nothing leaves the phone
 * unless the user moves the file.
 */
class BackupRepository(private val context: Context, private val db: AppDatabase) {

    suspend fun snapshot(): BackupFile = withContext(Dispatchers.IO) {
        BackupFile(
            createdAtMillis = System.currentTimeMillis(),
            moiFunctions = db.moiDao().allFunctions().map { MoiFunctionDto(it.id, it.title, it.functionEpochDay, it.place, it.notes, it.createdAtMillis) },
            moiEntries = db.moiDao().allEntries().map {
                MoiEntryDto(it.id, it.functionId, it.personName, it.village, it.amountPaise, it.direction.name, it.notes, it.createdAtMillis)
            },
            chitGroups = db.chitDao().allGroups().map {
                ChitGroupDto(it.id, it.name, it.organizer, it.chitValuePaise, it.monthlyDuePaise, it.memberCount, it.durationMonths, it.startEpochDay, it.commissionPercent, it.notes, it.createdAtMillis)
            },
            chitInstallments = db.chitDao().allInstallments().map {
                ChitInstallmentDto(it.id, it.groupId, it.monthNumber, it.dueEpochDay, it.auctionAmountPaise, it.dividendPaise, it.paidAmountPaise, it.isPaid, it.paidEpochDay, it.wonByMe, it.notes)
            },
            notes = db.noteDao().all().map {
                NoteDto(it.id, it.epochDay, it.title, it.body, it.isTodo, it.isDone, it.reminderAtMillis, it.createdAtMillis, it.updatedAtMillis)
            },
            expiryItems = db.expiryDao().all().map {
                ExpiryItemDto(it.id, it.name, it.category.name, it.expiryEpochDay, it.remindDaysBefore, it.notes, it.createdAtMillis)
            },
            invoices = db.invoiceDao().allInvoices().map {
                InvoiceDto(it.id, it.invoiceNumber, it.customerName, it.customerPhone, it.customerAddress, it.dateEpochDay, it.taxPercent, it.discountPaise, it.notes, it.createdAtMillis)
            },
            invoiceItems = db.invoiceDao().allItems().map { InvoiceItemDto(it.id, it.invoiceId, it.description, it.quantity, it.unitPricePaise, it.position) },
            waterLogs = db.waterDao().all().map { WaterLogDto(it.id, it.timestampMillis, it.amountMl) },
        )
    }

    /** Writes the backup and returns how many records went in. */
    suspend fun exportTo(uri: Uri): Int {
        val file = snapshot()
        withContext(Dispatchers.IO) {
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw BackupException("Could not open the file for writing.")
            out.use { it.write(BackupCodec.encode(file).toByteArray(Charsets.UTF_8)) }
        }
        return file.totalRecords
    }

    /** Reads a file the user picked without changing anything. */
    suspend fun read(uri: Uri): BackupFile = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw BackupException("Could not open the file.")
        val text = input.use { it.readBytes().toString(Charsets.UTF_8) }
        BackupCodec.decode(text)
    }

    /**
     * Replaces all saved data with the backup in one transaction. If anything fails,
     * the old data stays as it was. Note reminders in the future are scheduled again.
     */
    suspend fun restore(file: BackupFile): Int = withContext(Dispatchers.IO) {
        db.inTransaction {
            db.moiDao().clearAll()
            db.chitDao().clearAll()
            db.noteDao().clearAll()
            db.expiryDao().clearAll()
            db.invoiceDao().clearAll()
            db.waterDao().clearAll()

            db.moiDao().insertFunctions(file.moiFunctions.map { MoiFunctionEntity(it.id, it.title, it.functionEpochDay, it.place, it.notes, it.createdAtMillis) })
            db.moiDao().insertEntries(file.moiEntries.map {
                MoiEntryEntity(it.id, it.functionId, it.personName, it.village, it.amountPaise, enumOr(it.direction, MoiDirection.RECEIVED), it.notes, it.createdAtMillis)
            })
            db.chitDao().insertGroups(file.chitGroups.map {
                ChitGroupEntity(it.id, it.name, it.organizer, it.chitValuePaise, it.monthlyDuePaise, it.memberCount, it.durationMonths, it.startEpochDay, it.commissionPercent, it.notes, it.createdAtMillis)
            })
            db.chitDao().insertInstallments(file.chitInstallments.map {
                ChitInstallmentEntity(it.id, it.groupId, it.monthNumber, it.dueEpochDay, it.auctionAmountPaise, it.dividendPaise, it.paidAmountPaise, it.isPaid, it.paidEpochDay, it.wonByMe, it.notes)
            })
            db.noteDao().insertAll(file.notes.map {
                NoteEntity(it.id, it.epochDay, it.title, it.body, it.isTodo, it.isDone, it.reminderAtMillis, it.createdAtMillis, it.updatedAtMillis)
            })
            db.expiryDao().insertAll(file.expiryItems.map {
                ExpiryItemEntity(it.id, it.name, enumOr(it.category, ExpiryCategory.OTHER), it.expiryEpochDay, it.remindDaysBefore, it.notes, it.createdAtMillis)
            })
            db.invoiceDao().insertInvoices(file.invoices.map {
                InvoiceEntity(it.id, it.invoiceNumber, it.customerName, it.customerPhone, it.customerAddress, it.dateEpochDay, it.taxPercent, it.discountPaise, it.notes, it.createdAtMillis)
            })
            db.invoiceDao().insertItems(file.invoiceItems.map { InvoiceItemEntity(it.id, it.invoiceId, it.description, it.quantity, it.unitPricePaise, it.position) })
            db.waterDao().insertAll(file.waterLogs.map { WaterLogEntity(it.id, it.timestampMillis, it.amountMl) })
        }
        val now = System.currentTimeMillis()
        file.notes.filter { !it.isDone && (it.reminderAtMillis ?: 0) > now }.forEach {
            ToolScheduler.scheduleNote(context, it.id, it.reminderAtMillis ?: return@forEach)
        }
        file.totalRecords
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default
}
