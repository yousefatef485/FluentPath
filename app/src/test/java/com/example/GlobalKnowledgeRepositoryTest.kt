package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.SoundHapticsManager
import com.example.data.AppSettings
import com.example.data.DictionaryEntry
import com.example.data.GlobalKnowledgeRepository
import com.example.data.SpeechAccent
import com.example.data.room.BookEntity
import com.example.data.room.CachedGeoRockEntity
import com.example.data.room.CachedGlobalBookEntity
import com.example.data.room.CachedWikiEntity
import com.example.data.room.CachedWordEntity
import com.example.data.room.FluentPathDatabase
import com.example.ui.components.DictionaryEntrySheet
import com.example.ui.screens.GeoPathScreen
import com.example.ui.screens.LibraryToolsScreen
import com.example.ui.screens.OpenBookTarget
import com.example.ui.theme.FluentPathTheme
import com.example.viewmodel.BookImportProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class GlobalKnowledgeRepositoryTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: FluentPathDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FluentPathDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `lookupLiveWord uses Room cache-first and avoids second network call`() = runBlocking {
        var networkCalls = 0
        val sampleJson = """
            [
              {
                "word": "granite",
                "phonetic": "/ˈɡrænɪt/",
                "phonetics": [{"text": "/ˈɡrænɪt/", "audio": "https://audio.example/granite.mp3"}],
                "meanings": [
                  {
                    "partOfSpeech": "noun",
                    "definitions": [
                      {"definition": "A very hard, granular, crystalline igneous rock.", "example": "The valley cliffs are carved from granite."}
                    ],
                    "synonyms": ["igneous stone", "plutonic rock"]
                  }
                ]
              }
            ]
        """.trimIndent()

        var failNetwork = false
        val repo = GlobalKnowledgeRepository(
            cacheDao = db.globalCacheDao(),
            booksDao = db.booksDao()
        ) { url, _ ->
            if (failNetwork) throw IOException("Offline")
            networkCalls++
            assertTrue(url.contains("api.dictionaryapi.dev/api/v2/entries/en/granite"))
            sampleJson
        }

        // First call fetches from network & saves to Room
        val firstRes = repo.lookupLiveWord("Granite!")
        assertTrue(firstRes.isSuccess)
        val firstEntity = firstRes.getOrThrow()
        assertEquals("granite", firstEntity.word)
        assertEquals("/ˈɡrænɪt/", firstEntity.phonetic)
        assertEquals("https://audio.example/granite.mp3", firstEntity.audioUrl)
        assertTrue(firstEntity.synonyms.contains("igneous stone"))
        assertEquals(1, networkCalls)

        // Second call offline must hit Room cache without touching network
        failNetwork = true
        val secondRes = repo.lookupLiveWord("granite")
        assertTrue(secondRes.isSuccess)
        assertEquals(firstEntity.definitionsJson, secondRes.getOrThrow().definitionsJson)
        assertEquals(1, networkCalls)
    }

    @Test
    fun `lookupWikipediaSummary sends FluentPath User-Agent header and caches in Room`() = runBlocking {
        var capturedUserAgent: String? = null
        var calls = 0
        val wikiJson = """
            {
              "title": "Basalt",
              "extract": "Basalt is an aphanitic extrusive igneous rock formed from the rapid cooling of low-viscosity lava.",
              "content_urls": {
                "desktop": {"page": "https://en.wikipedia.org/wiki/Basalt"}
              }
            }
        """.trimIndent()

        var offline = false
        val repo = GlobalKnowledgeRepository(db.globalCacheDao(), db.booksDao()) { url, headers ->
            if (offline) throw IOException("Offline")
            calls++
            capturedUserAgent = headers["User-Agent"]
            assertTrue(url.contains("en.wikipedia.org/api/rest_v1/page/summary/Basalt"))
            wikiJson
        }

        val res1 = repo.lookupWikipediaSummary("Basalt")
        assertTrue(res1.isSuccess)
        assertEquals("FluentPathAndroid/1.0", capturedUserAgent)
        assertEquals("Basalt", res1.getOrThrow().title)
        assertEquals("https://en.wikipedia.org/wiki/Basalt", res1.getOrThrow().sourceUrl)
        assertEquals(1, calls)

        offline = true
        val res2 = repo.lookupWikipediaSummary("Basalt")
        assertTrue(res2.isSuccess)
        assertTrue(res2.getOrThrow().extract.contains("igneous rock"))
        assertEquals(1, calls)
    }

    @Test
    fun `searchGlobalBooks merges Gutendex and Open Library and downloads book into Room chapters`() = runBlocking {
        val gutendexJson = """
            {
              "results": [
                {
                  "id": 1661,
                  "title": "The Adventures of Sherlock Holmes",
                  "authors": [{"name": "Arthur Conan Doyle"}],
                  "subjects": ["Detective and mystery stories", "Holmes, Sherlock"],
                  "formats": {"text/plain; charset=utf-8": "https://www.gutenberg.org/files/1661/1661-0.txt"}
                }
              ]
            }
        """.trimIndent()
        val openLibraryJson = """
            {
              "docs": [
                {
                  "key": "/works/OL262421W",
                  "title": "A Study in Scarlet",
                  "author_name": ["Arthur Conan Doyle"],
                  "subject": ["Mystery", "London"]
                }
              ]
            }
        """.trimIndent()
        val bookBody = """
            *** START OF THE PROJECT GUTENBERG EBOOK SHERLOCK HOLMES ***
            Chapter 1: A Scandal in Bohemia. To Sherlock Holmes she is always the woman.
            ${"The detective carefully examined every footprint near Baker Street. ".repeat(35)}
            *** END OF THE PROJECT GUTENBERG EBOOK ***
        """.trimIndent()

        var offline = false
        val repo = GlobalKnowledgeRepository(db.globalCacheDao(), db.booksDao()) { url, _ ->
            if (offline) throw IOException("Offline")
            when {
                url.contains("gutendex.com") -> gutendexJson
                url.contains("openlibrary.org") -> openLibraryJson
                url.contains("1661-0.txt") -> bookBody
                else -> "{}"
            }
        }

        val searchRes = repo.searchGlobalBooks("Sherlock Holmes")
        assertTrue(searchRes.isSuccess)
        val books = searchRes.getOrThrow()
        assertEquals(2, books.size)
        val gutenbergBook = books.first { it.source.equals("gutendex", ignoreCase = true) }
        assertEquals("The Adventures of Sherlock Holmes", gutenbergBook.title)

        // Download book into Room
        val downloadRes = repo.downloadBookToRoom(gutenbergBook)
        assertTrue(downloadRes.isSuccess)
        val savedBook = downloadRes.getOrThrow()
        assertEquals("global_${gutenbergBook.id}", savedBook.id)
        val chapters = db.booksDao().getChaptersForBook(savedBook.id)
        assertTrue(chapters.isNotEmpty())
        assertTrue(chapters.first().contentEn.contains("Sherlock Holmes"))

        // Offline search falls back cleanly to cached_book_catalog
        offline = true
        val cachedFallback = repo.searchGlobalBooks("Sherlock")
        assertTrue(cachedFallback.isSuccess)
        assertEquals(2, cachedFallback.getOrThrow().size)
        assertTrue(cachedFallback.getOrThrow().first { it.id == gutenbergBook.id }.isDownloaded)
    }

    @Test
    fun `syncMacrostratRocks parses lithologies and units into Room cache`() = runBlocking {
        val lithJson = """
            {
              "success": {
                "data": [
                  {"name": "sandstone", "type": "siliciclastic", "class": "sedimentary"}
                ]
              }
            }
        """.trimIndent()
        val unitsJson = """
            {
              "success": {
                "data": [
                  {
                    "unit_name": "Navajo Sandstone",
                    "lith": "sandstone",
                    "t_age": "Jurassic",
                    "descrip": "Cross-bedded eolian quartz sandstone formation."
                  }
                ]
              }
            }
        """.trimIndent()

        val repo = GlobalKnowledgeRepository(db.globalCacheDao(), db.booksDao()) { url, _ ->
            when {
                url.contains("defs/lithologies") -> lithJson
                url.contains("/units?") -> unitsJson
                else -> "{}"
            }
        }

        val syncRes = repo.syncMacrostratRocks("sandstone")
        assertTrue(syncRes.isSuccess)
        val stored = db.globalCacheDao().observeAllGeoRocks().first()
        assertTrue(stored.any { it.name.equals("sandstone", ignoreCase = true) })
        assertTrue(stored.any { it.name == "Navajo Sandstone" && it.age == "Jurassic" })
    }

    @Test
    fun `library global explore tab searches quick chips and opens offline Room book`() {
        val sampleBook = CachedGlobalBookEntity(
            id = "gut_1661",
            title = "The Adventures of Sherlock Holmes",
            author = "Arthur Conan Doyle",
            source = "gutendex",
            downloadUrl = "https://www.gutenberg.org/files/1661/1661-0.txt",
            subjects = "Mystery",
            queryTag = "Sherlock Holmes",
            isDownloaded = false
        )
        var openedTarget: OpenBookTarget? = null

        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                LibraryToolsScreen(
                    settings = AppSettings(),
                    accentCode = "US",
                    bookmarks = emptyList(),
                    dictWords = emptyList(),
                    dictVerbs = emptyList(),
                    dictIdioms = emptyList(),
                    dictHasMoreWords = false,
                    grammarBook = null,
                    storyBook = null,
                    importedBooks = emptyList(),
                    bookImportProgress = BookImportProgress(),
                    syntaxSegments = emptyList(),
                    syntaxLoading = false,
                    youtubePlaylists = emptyList(),
                    selectedPlaylistVideos = emptyList(),
                    youtubeSyncing = false,
                    youtubeStatusMessage = "",
                    soundHaptics = SoundHapticsManager(),
                    onOpenBook = { openedTarget = it },
                    onImportBook = { _, _ -> },
                    onDeleteImportedBook = {},
                    onSearchWords = { _, _, _ -> },
                    onSearchVerbs = {},
                    onSearchIdioms = {},
                    onToggleBookmark = {},
                    onRemoveBookmark = {},
                    onSpeak = {},
                    onOpenFahhemni = { _, _ -> },
                    onAnalyzeSyntax = {},
                    onUpdateWordBlitzHighScore = {},
                    onAwardLabXp = {},
                    onLogMistake = {},
                    onAddPlaylist = { _, _ -> },
                    onSelectPlaylist = {},
                    onSyncPlaylist = {},
                    onDeletePlaylist = {},
                    roomBooks = listOf(
                        BookEntity(
                            id = "global_gut_1661",
                            title = "The Adventures of Sherlock Holmes",
                            arabicTitle = "Arthur Conan Doyle",
                            description = "Global book",
                            source = "global_gutendex",
                            totalChapters = 3,
                            isBuiltIn = false
                        )
                    ),
                    cachedGlobalCatalog = listOf(sampleBook),
                    onSearchGlobalBooks = { Result.success(listOf(sampleBook)) },
                    onDownloadGlobalBook = {
                        Result.success(
                            BookEntity(
                                id = "global_gut_1661",
                                title = sampleBook.title,
                                arabicTitle = sampleBook.author,
                                description = "Saved",
                                source = "global_gutendex",
                                totalChapters = 1,
                                isBuiltIn = false
                            )
                        )
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("lib_tab_global_library").performClick()
        composeTestRule.onNodeWithTag("global_quick_chip_Sherlock Holmes").performClick()
        composeTestRule.onNodeWithTag("global_book_card_gut_1661").assertIsDisplayed()
        composeTestRule.onNodeWithTag("read_global_book_gut_1661").performClick()
        assertTrue(openedTarget is OpenBookTarget.RoomBook)
    }

    @Test
    fun `geopath rocks tab triggers Macrostrat sync button and displays cached rock`() {
        val cachedRock = CachedGeoRockEntity(
            name = "Navajo Sandstone",
            lithology = "Sandstone",
            age = "Jurassic",
            description = "Cross-bedded quartz sandstone."
        )
        var syncedClicked = false

        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                GeoPathScreen(
                    minerals = emptyList(),
                    geoTerms = emptyList(),
                    rocks = emptyList(),
                    analyticalKb = emptyList(),
                    geoAiResult = null,
                    geoAiAddedTermsCount = 0,
                    geoAiLoading = false,
                    geoAiError = null,
                    geoFollowUpAnswer = null,
                    isOnline = true,
                    onBack = {},
                    onFilterMinerals = { _, _, _, _ -> },
                    onFilterTerms = { _, _, _ -> },
                    onFilterRocks = { _, _ -> },
                    onSearchKb = {},
                    onAnalyzeGeoscience = { _, _, _, _ -> },
                    onAskFollowUp = {},
                    onSpeak = { _, _ -> },
                    onOpenFahhemni = { _, _ -> },
                    onAwardGeoXp = {},
                    cachedGeoRocks = listOf(cachedRock),
                    onSyncMacrostratRocks = {
                        syncedClicked = true
                        Result.success(listOf(cachedRock))
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("geo_submode_1").performClick()
        composeTestRule.onNodeWithTag("sync_macrostrat_btn").performClick()
        assertTrue(syncedClicked)
        composeTestRule.onNodeWithTag("macrostrat_rock_Navajo Sandstone").assertIsDisplayed()
    }

    @Test
    fun `dictionary sheet fetches global definition and wikipedia summary`() {
        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                DictionaryEntrySheet(
                    entry = DictionaryEntry(
                        word = "granite",
                        phonetic = "",
                        arabicMeaning = "جرانيت",
                        example = "Granite is an igneous rock.",
                        category = "Geology"
                    ),
                    bookmarked = false,
                    accent = SpeechAccent.US,
                    onDismiss = {},
                    onSpeak = {},
                    onToggleBookmark = {},
                    onLookupGlobalWord = {
                        Result.success(
                            CachedWordEntity(
                                word = "granite",
                                phonetic = "/ˈɡrænɪt/",
                                audioUrl = "",
                                definitionsJson = """[{"partOfSpeech":"noun","definition":"A coarse-grained igneous rock."}]""",
                                synonyms = "plutonic stone"
                            )
                        )
                    },
                    onLookupWikipedia = {
                        Result.success(
                            CachedWikiEntity(
                                title = "Granite",
                                extract = "Granite is a coarse-grained intrusive igneous rock composed mostly of quartz and feldspar.",
                                sourceUrl = "https://en.wikipedia.org/wiki/Granite"
                            )
                        )
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("sheet_global_definitions").assertIsDisplayed()
        composeTestRule.onNodeWithTag("word_wiki_btn").performClick()
        composeTestRule.onNodeWithTag("word_wiki_card").assertIsDisplayed()
    }
}
