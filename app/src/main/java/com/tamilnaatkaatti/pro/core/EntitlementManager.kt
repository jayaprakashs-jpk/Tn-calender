package com.tamilnaatkaatti.pro.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Features that a paid tier could gate. Today every one of them is free. */
enum class ProFeature {
    PANCHANGAM_DETAILS,
    GOWRI_PANCHANGAM,
    RASIPALAN,
    THIRUMANA_PORUTHAM,
    ASTROLOGY_GUIDE,
    SHARE_DAILY_SHEET,
    DAILY_NOTIFICATION,
    CUSTOM_THEMES,
    MOI_LEDGER,
    CHIT_FUND,
    INVOICE_PDF,
    AGE_CALCULATOR,
    EXPIRY_MANAGER,
    WATER_REMINDER,
    NOTES,
    DEVOTIONAL_SOUNDS,
    BACKUP_RESTORE,
}

/**
 * Where entitlement comes from. The shipped source always says yes.
 * A future Google Play Billing source would implement this interface and call
 * [EntitlementManager.refresh] after a purchase or a restore.
 */
fun interface EntitlementSource {
    fun isProUnlocked(): Boolean
}

object AlwaysUnlocked : EntitlementSource {
    override fun isProUnlocked(): Boolean = true
}

class EntitlementManager(private var source: EntitlementSource = AlwaysUnlocked) {
    private val state = MutableStateFlow(source.isProUnlocked())

    /** True by default: every feature is free and unlocked. */
    val isProUnlocked: Boolean get() = state.value

    val proUnlocked: StateFlow<Boolean> = state.asStateFlow()

    fun isEnabled(feature: ProFeature): Boolean = state.value

    /** Hook for a billing integration. Swapping the source re-reads entitlement at once. */
    fun replaceSource(newSource: EntitlementSource) {
        source = newSource
        refresh()
    }

    fun refresh() {
        state.value = source.isProUnlocked()
    }
}
