package com.tamilnaatkaatti.pro.di

import android.content.Context
import com.tamilnaatkaatti.pro.core.EntitlementManager
import com.tamilnaatkaatti.pro.data.backup.BackupRepository
import com.tamilnaatkaatti.pro.data.db.AppDatabase
import com.tamilnaatkaatti.pro.data.prefs.SettingsRepository
import com.tamilnaatkaatti.pro.data.repo.AstrologyRepository
import com.tamilnaatkaatti.pro.data.repo.HolidayRepository
import com.tamilnaatkaatti.pro.data.repo.PanchangamRepository

/** Hand-written dependency container. Everything is created lazily on first use. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.build(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val holidayRepository: HolidayRepository by lazy { HolidayRepository(appContext) }
    val panchangamRepository: PanchangamRepository by lazy { PanchangamRepository() }
    val entitlementManager: EntitlementManager by lazy { EntitlementManager() }
    val astrologyRepository: AstrologyRepository by lazy { AstrologyRepository(appContext, panchangamRepository) }
    val backupRepository: BackupRepository by lazy { BackupRepository(appContext, database) }
}
