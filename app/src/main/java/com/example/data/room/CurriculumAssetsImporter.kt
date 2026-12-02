package com.example.data.room

import android.content.Context
import android.util.Log
import com.example.data.BookRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val IMPORTER_TAG = "CurriculumImporter"

object CurriculumAssetsImporter {

    suspend fun ensureSeeded(context: Context, db: FluentPathDatabase) = withContext(Dispatchers.IO) {
        try {
            val curriculumDao = db.curriculumDao()
            if (curriculumDao.countVocab() == 0) {
                seedVocab(context, curriculumDao, db.srsDao())
                seedLessons(context, curriculumDao)
                seedRoleplays(context, curriculumDao)
                seedIdioms(context, curriculumDao)
                seedBuiltInBooks(context, db.booksDao())
            }
        } catch (e: Exception) {
            Log.e(IMPORTER_TAG, "Failed seeding initial Room curriculum: ${e.message}", e)
        }
    }

    private suspend fun seedVocab(
        context: Context,
        dao: CurriculumDao,
        srsDao: SrsDao
    ) {
        val raw = context.assets.open("curriculum/vocab_a1_c2.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).getJSONArray("words")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            CurriculumVocabEntity(
                id = o.getString("id"),
                word = o.getString("word"),
                phonetic = o.optString("phonetic"),
                pos = o.optString("pos", "noun"),
                level = o.optString("level", "B1"),
                domain = o.optString("domain", "Daily Life"),
                arabic = o.getString("arabic"),
                definitionEn = o.optString("definitionEn"),
                exampleEn = o.optString("exampleEn"),
                exampleAr = o.optString("exampleAr")
            )
        }
        dao.insertVocab(list)
        val now = System.currentTimeMillis()
        srsDao.insertIfMissing(
            list.take(12).map { v ->
                SpacedRepetitionEntity(
                    wordId = v.id,
                    word = v.word,
                    phonetic = v.phonetic,
                    arabicMeaning = v.arabic,
                    exampleEn = v.exampleEn,
                    level = v.level,
                    domain = v.domain,
                    nextReviewEpochMs = now
                )
            }
        )
    }

    private suspend fun seedLessons(context: Context, dao: CurriculumDao) {
        val raw = context.assets.open("curriculum/grammar_lessons.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).getJSONArray("lessons")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            CurriculumLessonEntity(
                id = o.getString("id"),
                level = o.optString("level", "B1"),
                titleEn = o.getString("titleEn"),
                titleAr = o.optString("titleAr"),
                explanationAr = o.getString("explanationAr"),
                examplesJson = o.optJSONArray("examples")?.toString() ?: "[]",
                quizQuestion = o.optString("quizQuestion"),
                quizOptionsJson = o.optJSONArray("quizOptions")?.toString() ?: "[]",
                quizAnswerIndex = o.optInt("quizAnswerIndex", 0)
            )
        }
        dao.insertLessons(list)
    }

    private suspend fun seedRoleplays(context: Context, dao: CurriculumDao) {
        val raw = context.assets.open("curriculum/roleplay_scenarios.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).getJSONArray("scenarios")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            RoleplayScenarioEntity(
                id = o.getString("id"),
                category = o.optString("category", "Daily Life"),
                level = o.optString("level", "B1"),
                titleEn = o.getString("titleEn"),
                titleAr = o.optString("titleAr"),
                starterPrompt = o.optString("starterPrompt")
            )
        }
        dao.insertRoleplayScenarios(list)
    }

    private suspend fun seedIdioms(context: Context, dao: CurriculumDao) {
        val raw = context.assets.open("curriculum/idioms_phrasal_verbs.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).getJSONArray("items")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            IdiomPhrasalEntity(
                id = o.getString("id"),
                type = o.optString("type", "idiom"),
                phrase = o.getString("phrase"),
                meaningEn = o.optString("meaningEn"),
                meaningAr = o.optString("meaningAr"),
                example = o.optString("example")
            )
        }
        dao.insertIdioms(list)
    }

    private suspend fun seedBuiltInBooks(context: Context, booksDao: BooksDao) {
        runCatching {
            val stories = BookRepository.loadBilingualStories(context)
            booksDao.insertBook(
                BookEntity(
                    id = stories.id,
                    title = stories.title,
                    arabicTitle = stories.arabicTitle,
                    description = stories.description,
                    source = "built_in",
                    totalChapters = stories.chapters.size,
                    isBuiltIn = true
                )
            )
            booksDao.insertChapters(
                stories.chapters.mapIndexed { idx, ch ->
                    BookChapterEntity(
                        id = "${stories.id}_ch_$idx",
                        bookId = stories.id,
                        chapterIndex = idx,
                        level = ch.level,
                        title = ch.title,
                        arabicTitle = ch.arabicTitle,
                        contentEn = ch.paragraphs.joinToString("\n\n") { it.en },
                        contentAr = ch.paragraphs.joinToString("\n\n") { it.ar },
                        keyWordsJson = JSONArray(ch.keyWords).toString()
                    )
                }
            )
        }

        runCatching {
            val grammar = BookRepository.loadGrammarHandbook(context)
            booksDao.insertBook(
                BookEntity(
                    id = grammar.id,
                    title = grammar.title,
                    arabicTitle = grammar.arabicTitle,
                    description = grammar.description,
                    source = "built_in",
                    totalChapters = grammar.chapters.size,
                    isBuiltIn = true
                )
            )
            booksDao.insertChapters(
                grammar.chapters.mapIndexed { idx, ch ->
                    BookChapterEntity(
                        id = "${grammar.id}_ch_$idx",
                        bookId = grammar.id,
                        chapterIndex = idx,
                        level = ch.level,
                        title = ch.title,
                        arabicTitle = ch.arabicTitle,
                        contentEn = ch.summary,
                        contentAr = ch.arabicExplanation,
                        keyWordsJson = "[]"
                    )
                }
            )
        }
    }
}
