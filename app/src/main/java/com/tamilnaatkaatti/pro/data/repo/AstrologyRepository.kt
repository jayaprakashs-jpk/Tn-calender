package com.tamilnaatkaatti.pro.data.repo

import android.content.Context
import com.tamilnaatkaatti.pro.engine.astrology.AstroGuide
import com.tamilnaatkaatti.pro.engine.astrology.RasipalanEngine
import com.tamilnaatkaatti.pro.engine.astrology.RasipalanRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads assets/rasipalan_rules.json and assets/astro_guide.json once.
 * A broken hand edit gives a readable error instead of a crash.
 */
class AstrologyRepository(private val context: Context, private val panchangam: PanchangamRepository) {
    private val mutex = Mutex()
    private var rulesResult: Result<RasipalanRules>? = null
    private var guideResult: Result<AstroGuide>? = null
    private val engines = ConcurrentHashMap<String, RasipalanEngine>()

    private fun readAsset(name: String): String =
        context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    suspend fun rules(): Result<RasipalanRules> = mutex.withLock {
        rulesResult ?: withContext(Dispatchers.IO) {
            runCatching {
                val rules = RasipalanRules.parse(readAsset(RULES_FILE))
                val problems = rules.validate()
                require(problems.isEmpty()) { "$RULES_FILE: " + problems.joinToString("; ") }
                rules
            }
        }.also { rulesResult = it }
    }

    suspend fun guide(): Result<AstroGuide> = mutex.withLock {
        guideResult ?: withContext(Dispatchers.IO) {
            runCatching {
                val guide = AstroGuide.parse(readAsset(GUIDE_FILE))
                val problems = guide.validate()
                require(problems.isEmpty()) { "$GUIDE_FILE: " + problems.joinToString("; ") }
                guide
            }
        }.also { guideResult = it }
    }

    suspend fun rasipalan(locationId: String): Result<RasipalanEngine> =
        rules().map { r -> engines.getOrPut(locationId) { RasipalanEngine(panchangam.engineFor(locationId), r) } }

    companion object {
        const val RULES_FILE = "rasipalan_rules.json"
        const val GUIDE_FILE = "astro_guide.json"
    }
}
