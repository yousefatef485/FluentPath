package com.example.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_words")
data class CachedWordEntity(
    @PrimaryKey val word: String,
    val phonetic: String = "",
    val audioUrl: String = "",
    val definitionsJson: String = "[]",
    val synonyms: String = "",
    val cachedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_wiki")
data class CachedWikiEntity(
    @PrimaryKey val title: String,
    val extract: String,
    val sourceUrl: String = "",
    val cachedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_geo_rocks")
data class CachedGeoRockEntity(
    @PrimaryKey val name: String,
    val lithology: String = "",
    val age: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val cachedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_geo_minerals")
data class CachedGeoMineralEntity(
    @PrimaryKey val nameEn: String,
    val nameAr: String = "",
    val formula: String = "",
    val crystalSystem: String = "",
    val mohsHardness: Double = 0.0,
    val luster: String = "",
    val streak: String = "",
    val cleavage: String = "",
    val category: String = "",
    val descriptionEn: String = "",
    val descriptionAr: String = "",
    val imageUrl: String = "",
    val source: String = "Macrostrat",
    val cachedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_geo_images")
data class CachedGeoImageEntity(
    @PrimaryKey val title: String,
    val imageUrl: String,
    val cachedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_book_catalog")
data class CachedGlobalBookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String = "",
    val source: String = "Gutendex",
    val downloadUrl: String = "",
    val subjects: String = "",
    val queryTag: String = "",
    val isDownloaded: Boolean = false,
    val localBookId: String = "",
    val cachedAtEpochMs: Long = System.currentTimeMillis()
)
