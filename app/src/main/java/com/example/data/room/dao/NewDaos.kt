package com.example.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.room.entity.CurriculumEntity
import com.example.data.room.entity.MineralEntity
import com.example.data.room.entity.RockEntity
import com.example.data.room.entity.SentenceEntity
import com.example.data.room.entity.WordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(words: List<WordEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM words")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM words WHERE LOWER(english) = LOWER(:english)")
    suspend fun countByEnglish(english: String): Int

    @Query("SELECT * FROM words WHERE cefrLevel = :level ORDER BY english ASC")
    fun byLevel(level: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE english LIKE '%' || :q || '%' OR arabic LIKE '%' || :q || '%' LIMIT 50")
    fun search(q: String): Flow<List<WordEntity>>

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT :n")
    suspend fun random(n: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE category = :category LIMIT 100")
    fun byCategory(category: String): Flow<List<WordEntity>>
}

@Dao
interface SentenceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<SentenceEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM sentences")
    suspend fun count(): Int

    @Query("SELECT * FROM sentences WHERE cefrLevel = :level ORDER BY id ASC")
    fun byLevel(level: String): Flow<List<SentenceEntity>>
}

@Dao
interface RockDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<RockEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM rocks")
    suspend fun count(): Int

    @Query("SELECT * FROM rocks ORDER BY nameEn ASC")
    fun all(): Flow<List<RockEntity>>

    @Query("SELECT * FROM rocks WHERE type = :type ORDER BY nameEn ASC")
    fun byType(type: String): Flow<List<RockEntity>>

    @Query("SELECT * FROM rocks WHERE nameEn LIKE '%' || :q || '%' OR nameAr LIKE '%' || :q || '%' LIMIT 50")
    fun search(q: String): Flow<List<RockEntity>>
}

@Dao
interface MineralDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<MineralEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM minerals")
    suspend fun count(): Int

    @Query("SELECT * FROM minerals ORDER BY nameEn ASC")
    fun all(): Flow<List<MineralEntity>>

    @Query("SELECT * FROM minerals WHERE nameEn LIKE '%' || :q || '%' OR nameAr LIKE '%' || :q || '%' LIMIT 50")
    fun search(q: String): Flow<List<MineralEntity>>
}

@Dao
interface CurriculumDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<CurriculumEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM curriculum")
    suspend fun count(): Int

    @Query("SELECT * FROM curriculum WHERE level = :level ORDER BY orderIndex ASC")
    fun byLevel(level: String): Flow<List<CurriculumEntity>>

    @Query("SELECT * FROM curriculum WHERE isGeoscience = 1 ORDER BY orderIndex ASC")
    fun geoscience(): Flow<List<CurriculumEntity>>
}
