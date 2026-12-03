package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "words",
    indices = [Index("english"), Index("cefrLevel"), Index("category")]
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(
    tableName = "sentences",
    indices = [Index("cefrLevel"), Index("category")]
)
data class SentenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val english: String,
    val arabic: String,
    val cefrLevel: String,
    val category: String? = null,
    val audioUrl: String? = null,
    val notesAr: String? = null
)

@Entity(
    tableName = "rocks",
    indices = [Index("type"), Index("nameEn")]
)
data class RockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(
    tableName = "minerals",
    indices = [Index("nameEn"), Index("hardnessMohs")]
)
data class MineralEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(
    tableName = "curriculum",
    indices = [Index("level"), Index("topic")]
)
data class CurriculumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: String,
    val topic: String,
    val titleEn: String,
    val titleAr: String,
    val contentEn: String? = null,
    val contentAr: String? = null,
    val orderIndex: Int = 0,
    val isGeoscience: Boolean = false
)

@Fts4(contentEntity = WordEntity::class)
@Entity(tableName = "words_fts")
data class WordFtsEntity(
    val english: String,
    val arabic: String,
    val definitionEn: String?,
    val definitionAr: String?
)
