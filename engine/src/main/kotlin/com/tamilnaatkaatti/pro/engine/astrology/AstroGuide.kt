package com.tamilnaatkaatti.pro.engine.astrology

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GuideEntry(
    val id: String,
    val category: String,
    val qTa: String,
    val qEn: String,
    val aTa: String,
    val aEn: String,
    val tags: List<String> = emptyList(),
)

@Serializable
data class GuideCategory(val id: String, val ta: String, val en: String)

/** The editable reference file: assets/astro_guide.json. */
@Serializable
data class AstroGuide(
    val version: Int = 1,
    val categories: List<GuideCategory>,
    val entries: List<GuideEntry>,
) {
    /**
     * Case-insensitive search over questions, answers and tags in both languages.
     * Every word of the query must appear somewhere in the entry.
     */
    fun search(query: String, categoryId: String? = null): List<GuideEntry> {
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return entries.filter { e ->
            (categoryId == null || e.category == categoryId) && words.all { w ->
                e.qTa.lowercase().contains(w) || e.qEn.lowercase().contains(w) ||
                    e.aTa.lowercase().contains(w) || e.aEn.lowercase().contains(w) ||
                    e.tags.any { it.lowercase().contains(w) }
            }
        }
    }

    fun validate(): List<String> {
        val problems = ArrayList<String>()
        val ids = entries.map { it.id }
        if (ids.size != ids.toSet().size) problems += "entry ids must be unique"
        val cats = categories.map { it.id }.toSet()
        entries.filter { it.category !in cats }.forEach { problems += "entry ${it.id} has unknown category ${it.category}" }
        return problems
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }
        fun parse(text: String): AstroGuide = json.decodeFromString(serializer(), text)
    }
}
