package com.example.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GlobalCacheDao {
    // --- CachedWordEntity (Free Dictionary API) ---
    @Query("SELECT * FROM cached_words WHERE word = :word LIMIT 1")
    suspend fun getWord(word: String): CachedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWord(entity: CachedWordEntity)

    // --- CachedWikiEntity (Wikipedia REST v1) ---
    @Query("SELECT * FROM cached_wiki WHERE title = :title COLLATE NOCASE LIMIT 1")
    suspend fun getWiki(title: String): CachedWikiEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWiki(entity: CachedWikiEntity)

    // --- CachedGeoRockEntity (Macrostrat API v2 + Wikipedia) ---
    @Query("SELECT * FROM cached_geo_rocks ORDER BY cachedAtEpochMs DESC, name ASC")
    fun observeAllGeoRocks(): Flow<List<CachedGeoRockEntity>>

    @Query("SELECT * FROM cached_geo_rocks ORDER BY cachedAtEpochMs DESC, name ASC")
    suspend fun getAllGeoRocksOnce(): List<CachedGeoRockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGeoRocks(items: List<CachedGeoRockEntity>)

    // --- CachedGeoMineralEntity (Macrostrat Minerals + Wikipedia Geology) ---
    @Query("SELECT * FROM cached_geo_minerals ORDER BY cachedAtEpochMs DESC, nameEn ASC")
    fun observeAllGeoMinerals(): Flow<List<CachedGeoMineralEntity>>

    @Query(
        "SELECT * FROM cached_geo_minerals " +
            "WHERE nameEn LIKE '%' || :query || '%' OR nameAr LIKE '%' || :query || '%' " +
            "OR formula LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' " +
            "OR descriptionEn LIKE '%' || :query || '%' " +
            "ORDER BY cachedAtEpochMs DESC, nameEn ASC"
    )
    suspend fun searchGeoMinerals(query: String): List<CachedGeoMineralEntity>

    @Query("SELECT * FROM cached_geo_minerals ORDER BY cachedAtEpochMs DESC, nameEn ASC")
    suspend fun getAllGeoMineralsOnce(): List<CachedGeoMineralEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGeoMinerals(items: List<CachedGeoMineralEntity>)

    // --- CachedGeoImageEntity (Wikipedia PageImages API cache) ---
    @Query("SELECT * FROM cached_geo_images WHERE title = :title COLLATE NOCASE LIMIT 1")
    suspend fun getGeoImage(title: String): CachedGeoImageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGeoImage(entity: CachedGeoImageEntity)

    // --- CachedGlobalBookEntity (Gutendex + Open Library) ---
    @Query("SELECT * FROM cached_book_catalog ORDER BY isDownloaded DESC, cachedAtEpochMs DESC")
    fun observeCatalogBooks(): Flow<List<CachedGlobalBookEntity>>

    @Query(
        "SELECT * FROM cached_book_catalog " +
            "WHERE queryTag LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%' OR subjects LIKE '%' || :query || '%' " +
            "ORDER BY isDownloaded DESC, cachedAtEpochMs DESC"
    )
    suspend fun searchCachedBooks(query: String): List<CachedGlobalBookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogBooks(items: List<CachedGlobalBookEntity>)

    @Query("UPDATE cached_book_catalog SET isDownloaded = 1, localBookId = :localBookId WHERE id = :catalogId")
    suspend fun markBookDownloaded(catalogId: String, localBookId: String)
}
