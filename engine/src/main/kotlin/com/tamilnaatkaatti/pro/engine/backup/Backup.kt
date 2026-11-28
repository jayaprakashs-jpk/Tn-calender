package com.tamilnaatkaatti.pro.engine.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * Plain copies of every database table, used for the JSON backup file.
 * Enums are kept as their names so an old app version can still read a newer file.
 */

@Serializable
data class MoiFunctionDto(val id: Long, val title: String, val functionEpochDay: Long, val place: String = "", val notes: String = "", val createdAtMillis: Long = 0)

@Serializable
data class MoiEntryDto(
    val id: Long, val functionId: Long, val personName: String, val village: String = "", val amountPaise: Long,
    val direction: String = "RECEIVED", val notes: String = "", val createdAtMillis: Long = 0,
)

@Serializable
data class ChitGroupDto(
    val id: Long, val name: String, val organizer: String = "", val chitValuePaise: Long, val monthlyDuePaise: Long,
    val memberCount: Int, val durationMonths: Int, val startEpochDay: Long, val commissionPercent: Double = 5.0,
    val notes: String = "", val createdAtMillis: Long = 0,
)

@Serializable
data class ChitInstallmentDto(
    val id: Long, val groupId: Long, val monthNumber: Int, val dueEpochDay: Long, val auctionAmountPaise: Long = 0,
    val dividendPaise: Long = 0, val paidAmountPaise: Long = 0, val isPaid: Boolean = false, val paidEpochDay: Long? = null,
    val wonByMe: Boolean = false, val notes: String = "",
)

@Serializable
data class NoteDto(
    val id: Long, val epochDay: Long, val title: String, val body: String = "", val isTodo: Boolean = false,
    val isDone: Boolean = false, val reminderAtMillis: Long? = null, val createdAtMillis: Long = 0, val updatedAtMillis: Long = 0,
)

@Serializable
data class ExpiryItemDto(
    val id: Long, val name: String, val category: String = "OTHER", val expiryEpochDay: Long, val remindDaysBefore: Int = 7,
    val notes: String = "", val createdAtMillis: Long = 0,
)

@Serializable
data class InvoiceDto(
    val id: Long, val invoiceNumber: String, val customerName: String, val customerPhone: String = "", val customerAddress: String = "",
    val dateEpochDay: Long, val taxPercent: Double = 0.0, val discountPaise: Long = 0, val notes: String = "", val createdAtMillis: Long = 0,
)

@Serializable
data class InvoiceItemDto(val id: Long, val invoiceId: Long, val description: String, val quantity: Double, val unitPricePaise: Long, val position: Int = 0)

@Serializable
data class WaterLogDto(val id: Long, val timestampMillis: Long, val amountMl: Int)

@Serializable
data class BackupFile(
    val app: String = APP_ID,
    val formatVersion: Int = FORMAT_VERSION,
    val createdAtMillis: Long,
    val moiFunctions: List<MoiFunctionDto> = emptyList(),
    val moiEntries: List<MoiEntryDto> = emptyList(),
    val chitGroups: List<ChitGroupDto> = emptyList(),
    val chitInstallments: List<ChitInstallmentDto> = emptyList(),
    val notes: List<NoteDto> = emptyList(),
    val expiryItems: List<ExpiryItemDto> = emptyList(),
    val invoices: List<InvoiceDto> = emptyList(),
    val invoiceItems: List<InvoiceItemDto> = emptyList(),
    val waterLogs: List<WaterLogDto> = emptyList(),
) {
    val totalRecords: Int
        get() = moiFunctions.size + moiEntries.size + chitGroups.size + chitInstallments.size + notes.size +
            expiryItems.size + invoices.size + invoiceItems.size + waterLogs.size

    companion object {
        const val APP_ID = "com.tamilnaatkaatti.pro"
        const val FORMAT_VERSION = 1
    }
}

class BackupException(message: String) : Exception(message)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(BackupFile.serializer(), file)

    /** Reads and checks a backup. Throws [BackupException] with a plain reason when it is unusable. */
    fun decode(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: Exception) {
            throw BackupException("Not a valid backup file: ${e.message?.take(120)}")
        }
        if (file.app != BackupFile.APP_ID) throw BackupException("This backup is from another app (${file.app}).")
        if (file.formatVersion > BackupFile.FORMAT_VERSION) {
            throw BackupException("This backup was made by a newer app version. Update the app first.")
        }
        validate(file)
        return file
    }

    private fun validate(f: BackupFile) {
        fun dupes(name: String, ids: List<Long>) {
            if (ids.size != ids.toSet().size) throw BackupException("Duplicate ids in $name.")
        }
        dupes("moiFunctions", f.moiFunctions.map { it.id })
        dupes("moiEntries", f.moiEntries.map { it.id })
        dupes("chitGroups", f.chitGroups.map { it.id })
        dupes("chitInstallments", f.chitInstallments.map { it.id })
        dupes("notes", f.notes.map { it.id })
        dupes("expiryItems", f.expiryItems.map { it.id })
        dupes("invoices", f.invoices.map { it.id })
        dupes("invoiceItems", f.invoiceItems.map { it.id })
        dupes("waterLogs", f.waterLogs.map { it.id })
        val functions = f.moiFunctions.map { it.id }.toSet()
        f.moiEntries.firstOrNull { it.functionId !in functions }?.let { throw BackupException("Moi entry ${it.id} points to a missing function.") }
        val groups = f.chitGroups.map { it.id }.toSet()
        f.chitInstallments.firstOrNull { it.groupId !in groups }?.let { throw BackupException("Chit month ${it.id} points to a missing group.") }
        val invoices = f.invoices.map { it.id }.toSet()
        f.invoiceItems.firstOrNull { it.invoiceId !in invoices }?.let { throw BackupException("Invoice item ${it.id} points to a missing invoice.") }
    }
}
