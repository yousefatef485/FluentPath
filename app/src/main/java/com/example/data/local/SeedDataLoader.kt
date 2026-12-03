package com.example.data.local

import android.content.Context
import com.example.data.local.entity.CurriculumEntity
import com.example.data.local.entity.MineralEntity
import com.example.data.local.entity.RockEntity
import com.example.data.local.entity.SentenceEntity
import com.example.data.local.entity.WordEntity
import com.example.data.room.FluentPathDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

@Serializable
data class WordSeed(
    val english: String,
    val arabic: String,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val cefrLevel: String,
    val definitionEn: String? = null,
    val definitionAr: String? = null,
    val exampleEn: String? = null,
    val exampleAr: String? = null,
    val audioUrl: String? = null,
    val category: String? = null,
    val tags: String? = null
)

@Serializable
data class SentenceSeed(
    val english: String,
    val arabic: String,
    val cefrLevel: String,
    val category: String? = null,
    val audioUrl: String? = null,
    val notesAr: String? = null
)

@Serializable
data class RockSeed(
    val nameEn: String,
    val nameAr: String,
    val type: String,
    val descriptionEn: String? = null,
    val descriptionAr: String? = null,
    val formationProcess: String? = null,
    val mineralComposition: String? = null,
    val commonUses: String? = null,
    val hardness: String? = null,
    val imageUrl: String? = null
)

@Serializable
data class MineralSeed(
    val nameEn: String,
    val nameAr: String,
    val chemicalFormula: String? = null,
    val hardnessMohs: Float? = null,
    val color: String? = null,
    val luster: String? = null,
    val cleavage: String? = null,
    val descriptionEn: String? = null,
    val descriptionAr: String? = null,
    val commonUses: String? = null,
    val imageUrl: String? = null
)

@Serializable
data class CurriculumSeed(
    val level: String,
    val topic: String,
    val titleEn: String,
    val titleAr: String,
    val contentEn: String? = null,
    val contentAr: String? = null,
    val orderIndex: Int = 0,
    val isGeoscience: Boolean = false
)

class SeedDataLoader(
    private val context: Context,
    private val db: FluentPathDatabase
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun loadIfNeeded() = withContext(Dispatchers.IO) {
        if (db.wordDao().count() == 0) {
            readAssetList("seed/words").forEach { path ->
                runCatching {
                    val text = context.assets.open(path).bufferedReader().use { it.readText() }
                    val items: List<WordSeed> = json.decodeFromString(text)
                    db.wordDao().insertAll(items.map {
                        WordEntity(
                            english = it.english,
                            arabic = it.arabic,
                            phonetic = it.phonetic,
                            partOfSpeech = it.partOfSpeech,
                            cefrLevel = it.cefrLevel,
                            definitionEn = it.definitionEn,
                            definitionAr = it.definitionAr,
                            exampleEn = it.exampleEn,
                            exampleAr = it.exampleAr,
                            audioUrl = it.audioUrl,
                            category = it.category,
                            tags = it.tags
                        )
                    })
                }
            }
        }

        if (db.sentenceDao().count() == 0) {
            readAssetList("seed/sentences").forEach { path ->
                runCatching {
                    val text = context.assets.open(path).bufferedReader().use { it.readText() }
                    val items: List<SentenceSeed> = json.decodeFromString(text)
                    db.sentenceDao().insertAll(items.map {
                        SentenceEntity(
                            english = it.english,
                            arabic = it.arabic,
                            cefrLevel = it.cefrLevel,
                            category = it.category,
                            audioUrl = it.audioUrl,
                            notesAr = it.notesAr
                        )
                    })
                }
            }
        }

        if (db.rockDao().count() == 0) {
            readAssetList("seed/rocks").forEach { path ->
                runCatching {
                    val text = context.assets.open(path).bufferedReader().use { it.readText() }
                    val items: List<RockSeed> = json.decodeFromString(text)
                    db.rockDao().insertAll(items.map {
                        RockEntity(
                            nameEn = it.nameEn,
                            nameAr = it.nameAr,
                            type = it.type,
                            descriptionEn = it.descriptionEn,
                            descriptionAr = it.descriptionAr,
                            formationProcess = it.formationProcess,
                            mineralComposition = it.mineralComposition,
                            commonUses = it.commonUses,
                            hardness = it.hardness,
                            imageUrl = it.imageUrl
                        )
                    })
                }
            }
        }

        if (db.mineralDao().count() == 0) {
            readAssetList("seed/minerals").forEach { path ->
                runCatching {
                    val text = context.assets.open(path).bufferedReader().use { it.readText() }
                    val items: List<MineralSeed> = json.decodeFromString(text)
                    db.mineralDao().insertAll(items.map {
                        MineralEntity(
                            nameEn = it.nameEn,
                            nameAr = it.nameAr,
                            chemicalFormula = it.chemicalFormula,
                            hardnessMohs = it.hardnessMohs,
                            color = it.color,
                            luster = it.luster,
                            cleavage = it.cleavage,
                            descriptionEn = it.descriptionEn,
                            descriptionAr = it.descriptionAr,
                            commonUses = it.commonUses,
                            imageUrl = it.imageUrl
                        )
                    })
                }
            }
        }

        if (db.seedCurriculumDao().count() == 0) {
            readAssetList("seed/curriculum").forEach { path ->
                runCatching {
                    val text = context.assets.open(path).bufferedReader().use { it.readText() }
                    val items: List<CurriculumSeed> = json.decodeFromString(text)
                    db.seedCurriculumDao().insertAll(items.map {
                        CurriculumEntity(
                            level = it.level,
                            topic = it.topic,
                            titleEn = it.titleEn,
                            titleAr = it.titleAr,
                            contentEn = it.contentEn,
                            contentAr = it.contentAr,
                            orderIndex = it.orderIndex,
                            isGeoscience = it.isGeoscience
                        )
                    })
                }
            }
        }
    }

    private fun readAssetList(folder: String): List<String> =
        runCatching {
            context.assets.list(folder)?.filter { it.endsWith(".json") }?.map { "$folder/$it" }
                ?: emptyList()
        }.getOrDefault(emptyList())
}
