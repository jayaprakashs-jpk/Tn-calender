package com.tamilnaatkaatti.pro.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

@Database(
    entities = [
        MoiFunctionEntity::class,
        MoiEntryEntity::class,
        ChitGroupEntity::class,
        ChitInstallmentEntity::class,
        NoteEntity::class,
        ExpiryItemEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        WaterLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun moiDao(): MoiDao
    abstract fun chitDao(): ChitDao
    abstract fun noteDao(): NoteDao
    abstract fun expiryDao(): ExpiryDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun waterDao(): WaterDao

    /** Runs [block] in one transaction. Used by restore so a bad file never leaves half the data. */
    suspend fun <R> inTransaction(block: suspend () -> R): R = withTransaction(block)

    companion object {
        private const val NAME = "tamil_naatkaatti.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).build()
    }
}
