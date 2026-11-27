package com.tamilnaatkaatti.pro.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Money is stored as Long paise (1 rupee = 100 paise) so totals never drift.
 * Dates are stored as epoch days (LocalDate.toEpochDay()) so they sort and compare cheaply.
 */

enum class MoiDirection { RECEIVED, GIVEN }

@Entity(tableName = "moi_function")
data class MoiFunctionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val functionEpochDay: Long,
    val place: String = "",
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "moi_entry",
    foreignKeys = [
        ForeignKey(
            entity = MoiFunctionEntity::class,
            parentColumns = ["id"],
            childColumns = ["functionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("functionId"), Index("personName")],
)
data class MoiEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val functionId: Long,
    val personName: String,
    val village: String = "",
    val amountPaise: Long,
    val direction: MoiDirection = MoiDirection.RECEIVED,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chit_group")
data class ChitGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val organizer: String = "",
    val chitValuePaise: Long,
    val monthlyDuePaise: Long,
    val memberCount: Int,
    val durationMonths: Int,
    val startEpochDay: Long,
    val commissionPercent: Double = 5.0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chit_installment",
    foreignKeys = [
        ForeignKey(
            entity = ChitGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["groupId", "monthNumber"], unique = true)],
)
data class ChitInstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val monthNumber: Int,
    val dueEpochDay: Long,
    val auctionAmountPaise: Long = 0,
    val dividendPaise: Long = 0,
    val paidAmountPaise: Long = 0,
    val isPaid: Boolean = false,
    val paidEpochDay: Long? = null,
    val wonByMe: Boolean = false,
    val notes: String = "",
)

@Entity(tableName = "note", indices = [Index("epochDay")])
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Calendar date the note belongs to. */
    val epochDay: Long,
    val title: String,
    val body: String = "",
    val isTodo: Boolean = false,
    val isDone: Boolean = false,
    val reminderAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

enum class ExpiryCategory { MEDICINE, DOCUMENT, GROCERY, OTHER }

@Entity(tableName = "expiry_item", indices = [Index("expiryEpochDay")])
data class ExpiryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: ExpiryCategory = ExpiryCategory.OTHER,
    val expiryEpochDay: Long,
    val remindDaysBefore: Int = 7,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "invoice")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val customerName: String,
    val customerPhone: String = "",
    val customerAddress: String = "",
    val dateEpochDay: Long,
    val taxPercent: Double = 0.0,
    val discountPaise: Long = 0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "invoice_item",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("invoiceId")],
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val description: String,
    val quantity: Double,
    val unitPricePaise: Long,
    val position: Int = 0,
)

@Entity(tableName = "water_log", indices = [Index("timestampMillis")])
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val amountMl: Int,
)
