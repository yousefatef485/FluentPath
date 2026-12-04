package com.example.data

import org.json.JSONArray

data class GlobalWordDefinition(
    val partOfSpeech: String,
    val definition: String,
    val example: String = ""
)

/**
 * Lightweight helper retained for parsing cached dictionary definitions that are
 * stored as JSON in the Room global cache. The heavy network caching layer moved
 * to [com.example.data.room.CurriculumRoomRepository].
 */
object GlobalKnowledgeRepository {

    fun parseDefinitions(definitionsJson: String): List<GlobalWordDefinition> {
        return runCatching {
            val arr = JSONArray(definitionsJson)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val def = o.optString("definition").trim()
                if (def.isBlank()) return@mapNotNull null
                GlobalWordDefinition(
                    partOfSpeech = o.optString("partOfSpeech", "").trim(),
                    definition = def,
                    example = o.optString("example", "").trim()
                )
            }
        }.getOrDefault(emptyList())
    }
}
