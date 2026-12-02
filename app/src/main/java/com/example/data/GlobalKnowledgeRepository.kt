package com.example.data

import com.example.data.room.BookChapterEntity
import com.example.data.room.BookEntity
import com.example.data.room.BooksDao
import com.example.data.room.CachedGeoImageEntity
import com.example.data.room.CachedGeoMineralEntity
import com.example.data.room.CachedGeoRockEntity
import com.example.data.room.CachedGlobalBookEntity
import com.example.data.room.CachedWikiEntity
import com.example.data.room.CachedWordEntity
import com.example.data.room.GlobalCacheDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class GlobalWordDefinition(
    val partOfSpeech: String,
    val definition: String,
    val example: String = ""
)

/**
 * Cache-First Repository connecting FluentPath's Room database to 5 free, key-less
 * global open APIs using only `HttpURLConnection` and `org.json`:
 * 1) Free Dictionary API (dictionaryapi.dev)
 * 2) Gutendex (Project Gutenberg JSON API)
 * 3) Open Library Search & Archive API
 * 4) Wikipedia REST v1 Summary API
 * 5) Macrostrat Geological API v2
 */
class GlobalKnowledgeRepository(
    private val cacheDao: GlobalCacheDao,
    private val booksDao: BooksDao,
    private val httpFetcher: (url: String, headers: Map<String, String>) -> String = ::defaultHttpGet
) {

    fun observeCachedGeoRocks(): Flow<List<CachedGeoRockEntity>> = cacheDao.observeAllGeoRocks()

    fun observeCachedGeoMinerals(): Flow<List<CachedGeoMineralEntity>> = cacheDao.observeAllGeoMinerals()

    fun observeCatalogBooks(): Flow<List<CachedGlobalBookEntity>> = cacheDao.observeCatalogBooks()

    fun observeRoomBooks(): Flow<List<BookEntity>> = booksDao.observeBooks()

    suspend fun lookupLiveWord(rawWord: String): Result<CachedWordEntity> = withContext(Dispatchers.IO) {
        val clean = rawWord.trim()
            .replace(Regex("^[^A-Za-z]+|[^A-Za-z'-]+$"), "")
            .lowercase(Locale.US)
        if (clean.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("كلمة غير صالحة للبحث"))
        }

        // 1. Cache-First check in Room
        cacheDao.getWord(clean)?.let { cached ->
            return@withContext Result.success(cached)
        }

        // 2. Fetch from dictionaryapi.dev and persist in Room
        runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val body = httpFetcher(
                "https://api.dictionaryapi.dev/api/v2/entries/en/$encoded",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
            val entity = parseDictionaryApiResponse(clean, body)
            cacheDao.upsertWord(entity)
            entity
        }
    }

    suspend fun lookupWikipediaSummary(rawTitle: String): Result<CachedWikiEntity> = withContext(Dispatchers.IO) {
        val clean = rawTitle.trim()
        if (clean.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("أدخل مصطلحاً للبحث في ويكيبيديا"))
        }

        cacheDao.getWiki(clean)?.let { cached ->
            return@withContext Result.success(cached)
        }

        runCatching {
            val formatted = clean.replace(" ", "_")
            val encoded = URLEncoder.encode(formatted, "UTF-8").replace("+", "%20")
            val body = httpFetcher(
                "https://en.wikipedia.org/api/rest_v1/page/summary/$encoded",
                mapOf(
                    "User-Agent" to USER_AGENT,
                    "Accept" to "application/json"
                )
            )
            val entity = parseWikipediaResponse(clean, body)
            cacheDao.upsertWiki(entity)
            entity
        }
    }

    suspend fun searchGlobalBooks(rawQuery: String): Result<List<CachedGlobalBookEntity>> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim().ifBlank { "Sherlock Holmes" }
        val encoded = URLEncoder.encode(query, "UTF-8")

        val gutendexItems = runCatching {
            val json = httpFetcher(
                "https://gutendex.com/books?search=$encoded",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
            parseGutendexBooks(json, query)
        }.getOrDefault(emptyList())

        val openLibraryItems = runCatching {
            val json = httpFetcher(
                "https://openlibrary.org/search.json?q=$encoded&limit=8",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
            parseOpenLibraryBooks(json, query)
        }.getOrDefault(emptyList())

        val merged = (gutendexItems + openLibraryItems)
            .distinctBy { it.id }

        if (merged.isNotEmpty()) {
            // Preserve isDownloaded flags if a book was already saved locally
            val existingCached = cacheDao.searchCachedBooks(query).associateBy { it.id }
            val withDownloadFlags = merged.map { item ->
                val prev = existingCached[item.id]
                if (prev != null && prev.isDownloaded) {
                    item.copy(isDownloaded = true, localBookId = prev.localBookId)
                } else {
                    item
                }
            }
            cacheDao.upsertCatalogBooks(withDownloadFlags)
            return@withContext Result.success(withDownloadFlags)
        }

        // Offline fallback from Room cache
        val cached = cacheDao.searchCachedBooks(query)
        if (cached.isNotEmpty()) {
            Result.success(cached)
        } else {
            Result.failure(IllegalStateException("تعذر الاتصال بـ Gutendex و Open Library ولا توجد نتائج مخزنة محلياً"))
        }
    }

    suspend fun downloadBookToRoom(catalogItem: CachedGlobalBookEntity): Result<BookEntity> = withContext(Dispatchers.IO) {
        val localBookId = catalogItem.localBookId.ifBlank { "global_${catalogItem.id}" }

        // 1. Check Room first
        booksDao.getBook(localBookId)?.let { existing ->
            return@withContext Result.success(existing)
        }

        if (catalogItem.downloadUrl.isBlank()) {
            return@withContext Result.failure(IllegalStateException("لا يتوفر نص مباشر قابل للتحميل لهذا الكتاب"))
        }

        runCatching {
            val rawText = httpFetcher(
                catalogItem.downloadUrl,
                mapOf("User-Agent" to USER_AGENT, "Accept" to "text/plain, */*")
            )
            val cleaned = cleanBookText(rawText)
            if (cleaned.length < 80) {
                throw IllegalStateException("المحتوى النصي للكتاب قصير جداً أو غير متاح بصيغة نصية")
            }

            val chapters = splitIntoReadableChapters(
                bookId = localBookId,
                fullText = cleaned,
                authorHint = catalogItem.author
            )
            val entity = BookEntity(
                id = localBookId,
                title = catalogItem.title.take(120),
                arabicTitle = catalogItem.author.ifBlank { catalogItem.source },
                description = catalogItem.subjects.ifBlank { "كتاب عالمي محفوظ أوفلاين من ${catalogItem.source}" },
                source = "global_${catalogItem.source.lowercase(Locale.US)}",
                totalChapters = chapters.size,
                isBuiltIn = false
            )
            booksDao.insertBook(entity)
            booksDao.insertChapters(chapters)
            cacheDao.markBookDownloaded(catalogItem.id, localBookId)
            entity
        }
    }

    suspend fun syncMacrostratRocks(rockFilter: String = "sandstone"): Result<List<CachedGeoRockEntity>> = withContext(Dispatchers.IO) {
        val cleanRock = rockFilter.trim().ifBlank { "sandstone" }
        val encoded = URLEncoder.encode(cleanRock, "UTF-8")

        val lithologies = runCatching {
            val json = httpFetcher(
                "https://macrostrat.org/api/v2/defs/lithologies?all",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
            parseMacrostratLithologies(json)
        }.getOrDefault(emptyList())

        val units = runCatching {
            val json = httpFetcher(
                "https://macrostrat.org/api/v2/units?lith=$encoded",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
            parseMacrostratUnits(json, cleanRock)
        }.getOrDefault(emptyList())

        val combined = (units + lithologies)
            .distinctBy { it.name.lowercase(Locale.US) }
            .take(45)

        if (combined.isNotEmpty()) {
            val enriched = combined.mapIndexed { idx, rock ->
                val img = if (rock.imageUrl.isBlank() && idx < 12) {
                    resolveWikipediaImageUrl(rock.name).orEmpty()
                } else rock.imageUrl
                if (img.isNotBlank()) rock.copy(imageUrl = img) else rock
            }
            cacheDao.upsertGeoRocks(enriched)
            return@withContext Result.success(cacheDao.getAllGeoRocksOnce())
        }

        val cached = cacheDao.getAllGeoRocksOnce()
        if (cached.isNotEmpty()) {
            Result.success(cached)
        } else {
            Result.failure(IllegalStateException("تعذر الوصول لخادم Macrostrat الآن"))
        }
    }

    /**
     * Resolves a real high-resolution specimen photo URL via Wikipedia PageImages API
     * (no API key required) and caches the URL in Room for instant reuse.
     */
    suspend fun resolveWikipediaImageUrl(rawTitle: String): String? = withContext(Dispatchers.IO) {
        val clean = cleanSpecimenTitle(rawTitle)
        if (clean.length < 2) return@withContext null

        cacheDao.getGeoImage(clean)?.let { cached ->
            return@withContext cached.imageUrl.takeIf { it.isNotBlank() }
        }

        val encoded = URLEncoder.encode(clean.replace(" ", "_"), "UTF-8").replace("+", "%20")
        val directUrl = "https://en.wikipedia.org/w/api.php?action=query&titles=$encoded&redirects=1&prop=pageimages&pithumbsize=600&format=json"
        var resolved = runCatching {
            val json = httpFetcher(
                directUrl,
                mapOf("User-Agent" to USER_AGENT, "Accept" to "application/json")
            )
            parseWikipediaPageImage(json)
        }.getOrNull()

        if (resolved.isNullOrBlank()) {
            val searchEncoded = URLEncoder.encode("$clean mineral rock", "UTF-8")
            val searchImgUrl = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$searchEncoded&gsrlimit=1&prop=pageimages&pithumbsize=600&format=json"
            resolved = runCatching {
                val json = httpFetcher(
                    searchImgUrl,
                    mapOf("User-Agent" to USER_AGENT, "Accept" to "application/json")
                )
                parseWikipediaPageImage(json)
            }.getOrNull()
        }

        if (!resolved.isNullOrBlank()) {
            cacheDao.upsertGeoImage(CachedGeoImageEntity(title = clean, imageUrl = resolved))
        }
        resolved?.takeIf { it.isNotBlank() }
    }

    /**
     * Searches massive global geology databases:
     * 1) Macrostrat Minerals (`defs/minerals?all`) & Lithologies (`defs/lithologies?all`)
     * 2) Wikipedia Geology Search (`list=search&srsearch={query}+mineral+geology`) + REST summary + PageImages
     * Persists all discovered minerals & rocks into Room (`cached_geo_minerals` & `cached_geo_rocks`).
     */
    suspend fun searchAndCacheGlobalGeology(
        rawQuery: String,
        translationEngine: TranslationEngineManager? = null
    ): Result<Pair<List<CachedGeoMineralEntity>, List<CachedGeoRockEntity>>> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("أدخل اسم معدن أو صخر للبحث العالمي"))
        }

        val encoded = URLEncoder.encode(query, "UTF-8")
        val foundMinerals = mutableListOf<CachedGeoMineralEntity>()
        val foundRocks = mutableListOf<CachedGeoRockEntity>()

        // 1. Macrostrat Minerals
        val macroMinerals = runCatching {
            val json = httpFetcher(
                "https://macrostrat.org/api/v2/defs/minerals?all",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
            parseMacrostratMinerals(json, query)
        }.getOrDefault(emptyList())

        // 2. Macrostrat Lithologies matching query
        val macroRocks = runCatching {
            val json = httpFetcher(
                "https://macrostrat.org/api/v2/defs/lithologies?all",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
            parseMacrostratLithologies(json).filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.lithology.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true)
            }
        }.getOrDefault(emptyList())

        // 3. Wikipedia Geology & Mineralogy Search API
        val wikiSearchJson = runCatching {
            httpFetcher(
                "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=${encoded}+mineral+geology&srlimit=5&format=json",
                mapOf("Accept" to "application/json", "User-Agent" to USER_AGENT)
            )
        }.getOrNull()

        val candidateTitles = linkedSetOf<String>()
        candidateTitles.add(query.replaceFirstChar { it.uppercase() })
        if (wikiSearchJson != null) {
            candidateTitles.addAll(parseWikipediaSearchTitles(wikiSearchJson))
        }

        for (title in candidateTitles.take(5)) {
            val clean = cleanSpecimenTitle(title)
            if (clean.length < 2) continue
            val wikiSummary = runCatching {
                val formatted = clean.replace(" ", "_")
                val titleEnc = URLEncoder.encode(formatted, "UTF-8").replace("+", "%20")
                val body = httpFetcher(
                    "https://en.wikipedia.org/api/rest_v1/page/summary/$titleEnc",
                    mapOf("User-Agent" to USER_AGENT, "Accept" to "application/json")
                )
                parseWikipediaResponse(clean, body)
            }.getOrNull() ?: continue

            val extractLower = wikiSummary.extract.lowercase(Locale.US)
            val isGeoEntry = clean.equals(query, ignoreCase = true) ||
                extractLower.contains("mineral") ||
                extractLower.contains("rock") ||
                extractLower.contains("igneous") ||
                extractLower.contains("sedimentary") ||
                extractLower.contains("metamorphic") ||
                extractLower.contains("geolog") ||
                extractLower.contains("crystal")

            if (!isGeoEntry) continue

            val imgUrl = resolveWikipediaImageUrl(wikiSummary.title).orEmpty()
            val formula = extractChemicalFormula(wikiSummary.extract)
            val isRock = extractLower.contains("igneous rock") ||
                extractLower.contains("sedimentary rock") ||
                extractLower.contains("metamorphic rock") ||
                extractLower.contains("volcanic rock") ||
                extractLower.contains("plutonic rock")

            val nameAr = runCatching {
                translationEngine?.translateEnToAr(wikiSummary.title, preferContextualAi = false).orEmpty()
            }.getOrDefault("")
            val descAr = runCatching {
                translationEngine?.translateEnToAr(wikiSummary.extract.take(220), preferContextualAi = false).orEmpty()
            }.getOrDefault("")

            if (isRock) {
                foundRocks.add(
                    CachedGeoRockEntity(
                        name = wikiSummary.title,
                        lithology = inferRockCategory(extractLower),
                        age = "Wikipedia & Macrostrat",
                        description = if (descAr.isNotBlank() && !descAr.equals(wikiSummary.extract, ignoreCase = true)) {
                            "$descAr\n${wikiSummary.extract}"
                        } else wikiSummary.extract,
                        imageUrl = imgUrl
                    )
                )
            } else {
                val matchingMacro = macroMinerals.firstOrNull {
                    it.nameEn.equals(wikiSummary.title, ignoreCase = true) ||
                        it.nameEn.contains(query, ignoreCase = true)
                }
                foundMinerals.add(
                    CachedGeoMineralEntity(
                        nameEn = wikiSummary.title,
                        nameAr = nameAr.ifBlank { wikiSummary.title },
                        formula = matchingMacro?.formula?.takeIf { it.isNotBlank() } ?: formula,
                        crystalSystem = matchingMacro?.crystalSystem?.takeIf { it.isNotBlank() } ?: inferCrystalSystem(extractLower),
                        mohsHardness = inferMohsHardness(wikiSummary.extract),
                        luster = matchingMacro?.luster ?: "",
                        category = matchingMacro?.category?.takeIf { it.isNotBlank() } ?: "Global Mineralogy",
                        descriptionEn = wikiSummary.extract,
                        descriptionAr = descAr,
                        imageUrl = imgUrl,
                        source = if (matchingMacro != null) "Macrostrat & Wikipedia" else "Wikipedia Geology"
                    )
                )
            }
        }

        // Include remaining Macrostrat minerals that weren't in Wikipedia direct summary
        for (m in macroMinerals) {
            if (foundMinerals.none { it.nameEn.equals(m.nameEn, ignoreCase = true) }) {
                val imgUrl = if (foundMinerals.size < 8) resolveWikipediaImageUrl(m.nameEn).orEmpty() else ""
                foundMinerals.add(m.copy(imageUrl = imgUrl))
            }
        }
        for (r in macroRocks) {
            if (foundRocks.none { it.name.equals(r.name, ignoreCase = true) }) {
                val imgUrl = if (foundRocks.size < 8) resolveWikipediaImageUrl(r.name).orEmpty() else ""
                foundRocks.add(r.copy(imageUrl = imgUrl))
            }
        }

        if (foundMinerals.isNotEmpty()) cacheDao.upsertGeoMinerals(foundMinerals)
        if (foundRocks.isNotEmpty()) cacheDao.upsertGeoRocks(foundRocks)

        if (foundMinerals.isNotEmpty() || foundRocks.isNotEmpty()) {
            Result.success(foundMinerals to foundRocks)
        } else {
            val cachedM = cacheDao.searchGeoMinerals(query)
            val cachedR = cacheDao.getAllGeoRocksOnce().filter {
                it.name.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
            }
            if (cachedM.isNotEmpty() || cachedR.isNotEmpty()) {
                Result.success(cachedM to cachedR)
            } else {
                Result.failure(IllegalStateException("لم يُعثر على «$query» في Macrostrat أو ويكيبيديا حالياً"))
            }
        }
    }

    companion object {
        const val USER_AGENT = "FluentPathAndroid/1.0"
        private const val MAX_BOOK_CHARS = 360_000
        private const val MAX_CHAPTERS = 28

        fun defaultHttpGet(urlString: String, headers: Map<String, String> = emptyMap()): String {
            var currentUrl = urlString
            var redirects = 0
            while (redirects < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", USER_AGENT)
                    headers.forEach { (k, v) -> setRequestProperty(k, v) }
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) {
                        throw IllegalStateException("Redirect without location ($code)")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    val err = runCatching {
                        conn.errorStream?.bufferedReader()?.readText().orEmpty()
                    }.getOrDefault("")
                    conn.disconnect()
                    throw IllegalStateException("HTTP $code ${err.take(120)}")
                }
                val sb = StringBuilder()
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    val buf = CharArray(8192)
                    var total = 0
                    while (total < MAX_BOOK_CHARS) {
                        val read = reader.read(buf)
                        if (read == -1) break
                        sb.append(buf, 0, read)
                        total += read
                    }
                }
                conn.disconnect()
                return sb.toString()
            }
            throw IllegalStateException("Too many redirects for $urlString")
        }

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

        fun parseDictionaryApiResponse(word: String, rawJson: String): CachedWordEntity {
            val rootArray = JSONArray(rawJson)
            val firstEntry = rootArray.getJSONObject(0)

            var phoneticText = firstEntry.optString("phonetic", "").trim()
            var audioUrl = ""
            val phoneticsArr = firstEntry.optJSONArray("phonetics")
            if (phoneticsArr != null) {
                for (i in 0 until phoneticsArr.length()) {
                    val p = phoneticsArr.optJSONObject(i) ?: continue
                    val t = p.optString("text", "").trim()
                    val a = p.optString("audio", "").trim()
                    if (phoneticText.isBlank() && t.isNotBlank()) phoneticText = t
                    if (audioUrl.isBlank() && a.isNotBlank()) audioUrl = a
                }
            }

            val defsJson = JSONArray()
            val synonymsSet = linkedSetOf<String>()
            val meaningsArr = firstEntry.optJSONArray("meanings")
            if (meaningsArr != null) {
                for (i in 0 until meaningsArr.length()) {
                    val m = meaningsArr.optJSONObject(i) ?: continue
                    val pos = m.optString("partOfSpeech", "").trim()
                    m.optJSONArray("synonyms")?.let { synArr ->
                        for (s in 0 until synArr.length()) {
                            synArr.optString(s).trim().takeIf { it.isNotBlank() }?.let { synonymsSet.add(it) }
                        }
                    }
                    val defsArr = m.optJSONArray("definitions") ?: continue
                    for (j in 0 until defsArr.length()) {
                        val d = defsArr.optJSONObject(j) ?: continue
                        val text = d.optString("definition").trim()
                        if (text.isNotBlank() && defsJson.length() < 6) {
                            defsJson.put(
                                JSONObject().apply {
                                    put("partOfSpeech", pos)
                                    put("definition", text)
                                    put("example", d.optString("example", "").trim())
                                }
                            )
                        }
                        d.optJSONArray("synonyms")?.let { dSyn ->
                            for (s in 0 until dSyn.length()) {
                                dSyn.optString(s).trim().takeIf { it.isNotBlank() }?.let { synonymsSet.add(it) }
                            }
                        }
                    }
                }
            }

            return CachedWordEntity(
                word = firstEntry.optString("word", word).lowercase(Locale.US).ifBlank { word },
                phonetic = phoneticText,
                audioUrl = audioUrl,
                definitionsJson = defsJson.toString(),
                synonyms = synonymsSet.take(8).joinToString(", ")
            )
        }

        fun parseWikipediaResponse(fallbackTitle: String, rawJson: String): CachedWikiEntity {
            val obj = JSONObject(rawJson)
            val title = obj.optString("title", fallbackTitle).ifBlank { fallbackTitle }
            val extract = obj.optString("extract", "").trim()
                .ifBlank { obj.optString("description", "لا يتوفر ملخص لهذه الصفحة.") }
            val contentUrls = obj.optJSONObject("content_urls")
            val desktopUrl = contentUrls?.optJSONObject("desktop")?.optString("page", "").orEmpty()
            val mobileUrl = contentUrls?.optJSONObject("mobile")?.optString("page", "").orEmpty()
            val sourceUrl = desktopUrl.ifBlank { mobileUrl }.ifBlank {
                "https://en.wikipedia.org/wiki/${URLEncoder.encode(title.replace(" ", "_"), "UTF-8")}"
            }
            return CachedWikiEntity(
                title = title,
                extract = extract,
                sourceUrl = sourceUrl
            )
        }

        fun parseGutendexBooks(rawJson: String, query: String): List<CachedGlobalBookEntity> {
            val obj = JSONObject(rawJson)
            val results = obj.optJSONArray("results") ?: return emptyList()
            val out = mutableListOf<CachedGlobalBookEntity>()
            for (i in 0 until minOf(results.length(), 15)) {
                val b = results.optJSONObject(i) ?: continue
                val idNum = b.optInt("id", i)
                val title = b.optString("title", "").trim()
                if (title.isBlank()) continue
                val authorsArr = b.optJSONArray("authors")
                val author = authorsArr?.optJSONObject(0)?.optString("name", "Classic Author") ?: "Classic Author"
                val subjectsArr = b.optJSONArray("subjects")
                val subjects = if (subjectsArr != null) {
                    (0 until minOf(subjectsArr.length(), 3))
                        .mapNotNull { idx -> subjectsArr.optString(idx).takeIf { it.isNotBlank() } }
                        .joinToString(" • ")
                } else ""

                val formats = b.optJSONObject("formats")
                val plainUrl = findBestPlainTextUrl(formats)
                if (plainUrl.isBlank()) continue

                out.add(
                    CachedGlobalBookEntity(
                        id = "gutendex_$idNum",
                        title = title,
                        author = author,
                        source = "Gutendex",
                        downloadUrl = plainUrl,
                        subjects = subjects.ifBlank { "Project Gutenberg" },
                        queryTag = query
                    )
                )
            }
            return out
        }

        private fun findBestPlainTextUrl(formats: JSONObject?): String {
            if (formats == null) return ""
            val preferredKeys = listOf(
                "text/plain; charset=utf-8",
                "text/plain; charset=us-ascii",
                "text/plain"
            )
            for (k in preferredKeys) {
                val url = formats.optString(k, "").trim()
                if (url.startsWith("http") && !url.endsWith(".zip")) return url
            }
            val keys = formats.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k.startsWith("text/plain", ignoreCase = true)) {
                    val url = formats.optString(k, "").trim()
                    if (url.startsWith("http") && !url.endsWith(".zip")) return url
                }
            }
            return ""
        }

        fun parseOpenLibraryBooks(rawJson: String, query: String): List<CachedGlobalBookEntity> {
            val obj = JSONObject(rawJson)
            val docs = obj.optJSONArray("docs") ?: return emptyList()
            val out = mutableListOf<CachedGlobalBookEntity>()
            for (i in 0 until minOf(docs.length(), 8)) {
                val doc = docs.optJSONObject(i) ?: continue
                val title = doc.optString("title", "").trim()
                if (title.isBlank()) continue
                val author = doc.optJSONArray("author_name")?.optString(0, "").orEmpty()
                    .ifBlank { "Open Library" }
                val iaId = doc.optJSONArray("ia")?.optString(0, "").orEmpty()
                val rawKey = doc.optString("key", "ol_$i").replace("/", "_")
                val downloadUrl = if (iaId.isNotBlank()) {
                    "https://archive.org/download/$iaId/${iaId}_djvu.txt"
                } else ""

                val subjects = doc.optJSONArray("subject")?.let { arr ->
                    (0 until minOf(arr.length(), 3))
                        .mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
                        .joinToString(" • ")
                }.orEmpty()

                out.add(
                    CachedGlobalBookEntity(
                        id = "openlib_$rawKey",
                        title = title,
                        author = author,
                        source = "Open Library",
                        downloadUrl = downloadUrl,
                        subjects = subjects.ifBlank { "Open Library Archive" },
                        queryTag = query
                    )
                )
            }
            return out
        }

        fun parseMacrostratLithologies(rawJson: String): List<CachedGeoRockEntity> {
            val dataArr = extractMacrostratDataArray(rawJson) ?: return emptyList()
            val out = mutableListOf<CachedGeoRockEntity>()
            for (i in 0 until minOf(dataArr.length(), 25)) {
                val item = dataArr.optJSONObject(i) ?: continue
                val name = item.optString("name", "").trim()
                if (name.isBlank()) continue
                val lithType = item.optString("type", "").trim()
                val lithClass = item.optString("class", "").trim()
                val group = item.optString("group", "").trim()
                val description = listOfNotNull(
                    lithClass.takeIf { it.isNotBlank() }?.let { "Class: $it" },
                    lithType.takeIf { it.isNotBlank() }?.let { "Type: $it" },
                    group.takeIf { it.isNotBlank() }?.let { "Group: $it" }
                ).joinToString(" · ").ifBlank { "Macrostrat standard lithology definition" }

                out.add(
                    CachedGeoRockEntity(
                        name = name,
                        lithology = lithType.ifBlank { lithClass }.ifBlank { "Lithology" },
                        age = "Global Reference",
                        description = description
                    )
                )
            }
            return out
        }

        fun parseMacrostratUnits(rawJson: String, rockFilter: String): List<CachedGeoRockEntity> {
            val dataArr = extractMacrostratDataArray(rawJson) ?: return emptyList()
            val out = mutableListOf<CachedGeoRockEntity>()
            for (i in 0 until minOf(dataArr.length(), 20)) {
                val item = dataArr.optJSONObject(i) ?: continue
                val name = item.optString("strat_name", "")
                    .ifBlank { item.optString("unit_name", "") }
                    .trim()
                if (name.isBlank()) continue
                val tAge = item.optDouble("t_age", Double.NaN)
                val bAge = item.optDouble("b_age", Double.NaN)
                val rawTAgeStr = item.optString("t_age", "").trim()
                val ageText = when {
                    !tAge.isNaN() && !bAge.isNaN() -> String.format(Locale.US, "%.1f – %.1f Ma", tAge, bAge)
                    !tAge.isNaN() -> String.format(Locale.US, "%.1f Ma", tAge)
                    rawTAgeStr.isNotBlank() && !rawTAgeStr.equals("null", ignoreCase = true) -> rawTAgeStr
                    else -> "Stratigraphic Unit"
                }
                val lith = item.optString("lith", rockFilter).trim().ifBlank { rockFilter }
                val descrip = item.optString("descrip", "").trim()
                val environ = item.optString("environ", "").trim()
                val combinedDesc = listOf(descrip, environ.takeIf { it.isNotBlank() }?.let { "Environment: $it" })
                    .filterNotNull()
                    .filter { it.isNotBlank() }
                    .joinToString(" — ")
                    .ifBlank { "Macrostrat stratigraphic unit containing $lith." }

                out.add(
                    CachedGeoRockEntity(
                        name = name,
                        lithology = lith,
                        age = ageText,
                        description = combinedDesc
                    )
                )
            }
            return out
        }

        private fun extractMacrostratDataArray(rawJson: String): JSONArray? {
            val root = JSONObject(rawJson)
            return root.optJSONObject("success")?.optJSONArray("data")
                ?: root.optJSONArray("data")
        }

        fun cleanBookText(rawText: String): String {
            val normalized = rawText.replace("\r\n", "\n").replace("\r", "\n")
            val startMarker = Regex("\\*\\*\\*\\s*START OF (?:THE|THIS) PROJECT GUTENBERG.*?\\*\\*\\*", RegexOption.IGNORE_CASE)
            val endMarker = Regex("\\*\\*\\*\\s*END OF (?:THE|THIS) PROJECT GUTENBERG.*", RegexOption.IGNORE_CASE)
            val startMatch = startMarker.find(normalized)
            val afterStart = if (startMatch != null) {
                normalized.substring((startMatch.range.last + 1).coerceAtMost(normalized.length))
            } else normalized
            val endMatch = endMarker.find(afterStart)
            val core = if (endMatch != null) {
                afterStart.substring(0, endMatch.range.first)
            } else afterStart
            return core.trim().take(MAX_BOOK_CHARS)
        }

        fun splitIntoReadableChapters(
            bookId: String,
            fullText: String,
            authorHint: String
        ): List<BookChapterEntity> {
            val chunkSize = 2400
            val paragraphs = fullText.split(Regex("\n{2,}"))
                .map { it.trim().replace(Regex("\\s+"), " ") }
                .filter { it.isNotBlank() }

            val buckets = mutableListOf<String>()
            val current = StringBuilder()
            for (para in paragraphs) {
                if (current.isNotEmpty() && current.length + para.length > chunkSize) {
                    buckets.add(current.toString().trim())
                    current.clear()
                    if (buckets.size >= MAX_CHAPTERS) break
                }
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(para)
            }
            if (current.isNotEmpty() && buckets.size < MAX_CHAPTERS) {
                buckets.add(current.toString().trim())
            }
            if (buckets.isEmpty()) {
                buckets.add(fullText.take(chunkSize))
            }

            return buckets.mapIndexed { idx, content ->
                BookChapterEntity(
                    id = "${bookId}_ch_${idx + 1}",
                    bookId = bookId,
                    chapterIndex = idx,
                    level = "B1",
                    title = "Chapter ${idx + 1}",
                    arabicTitle = authorHint,
                    contentEn = content,
                    contentAr = ""
                )
            }
        }

        fun cleanSpecimenTitle(rawTitle: String): String {
            return rawTitle
                .substringBefore("(")
                .substringBefore("/")
                .trim()
        }

        fun parseWikipediaPageImage(rawJson: String): String? {
            val root = JSONObject(rawJson)
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val source = page.optJSONObject("thumbnail")?.optString("source", "").orEmpty().trim()
                if (source.startsWith("http")) return source
            }
            return null
        }

        fun parseWikipediaSearchTitles(rawJson: String): List<String> {
            val root = JSONObject(rawJson)
            val arr = root.optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
            return (0 until arr.length())
                .mapNotNull { i -> arr.optJSONObject(i)?.optString("title", "")?.trim()?.takeIf { it.isNotBlank() } }
        }

        fun parseMacrostratMinerals(rawJson: String, filterQuery: String = ""): List<CachedGeoMineralEntity> {
            val dataArr = extractMacrostratDataArray(rawJson) ?: return emptyList()
            val out = mutableListOf<CachedGeoMineralEntity>()
            val q = filterQuery.trim()
            for (i in 0 until dataArr.length()) {
                val item = dataArr.optJSONObject(i) ?: continue
                val name = item.optString("mineral", "")
                    .ifBlank { item.optString("name", "") }
                    .trim()
                if (name.isBlank()) continue
                val type = item.optString("mineral_type", "").ifBlank { item.optString("type", "") }.trim()
                val formula = item.optString("formula", "").trim()
                val formulaTags = item.optString("formula_tags", "").trim()
                val hardnessMin = item.optDouble("hardness_min", Double.NaN)
                val hardnessMax = item.optDouble("hardness_max", Double.NaN)
                val mohs = when {
                    !hardnessMax.isNaN() && hardnessMax > 0 -> hardnessMax
                    !hardnessMin.isNaN() && hardnessMin > 0 -> hardnessMin
                    else -> 0.0
                }
                val crystal = item.optString("crystal_form", "").trim()

                if (q.isNotBlank() &&
                    !name.contains(q, ignoreCase = true) &&
                    !type.contains(q, ignoreCase = true) &&
                    !formula.contains(q, ignoreCase = true)
                ) {
                    continue
                }
                out.add(
                    CachedGeoMineralEntity(
                        nameEn = name,
                        nameAr = name,
                        formula = formula.ifBlank { formulaTags },
                        crystalSystem = crystal,
                        mohsHardness = mohs,
                        category = type.ifBlank { "Macrostrat Mineral" },
                        descriptionEn = listOfNotNull(
                            type.takeIf { it.isNotBlank() }?.let { "Class: $it" },
                            crystal.takeIf { it.isNotBlank() }?.let { "Crystal: $it" }
                        ).joinToString(" · "),
                        source = "Macrostrat"
                    )
                )
                if (out.size >= 25) break
            }
            return out
        }

        private fun extractChemicalFormula(text: String): String {
            val match = Regex("\\b(?:[A-Z][a-z]?[0-9]*(?:\\([A-Z][a-zA-Z0-9]+\\)[0-9]*)*){2,}\\b").find(text)
            return match?.value?.takeIf { it.length in 3..24 }.orEmpty()
        }

        private fun inferMohsHardness(text: String): Double {
            val m = Regex("(?:mohs|hardness)\\D{0,18}(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE).find(text)
            return m?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.coerceIn(1.0, 10.0) ?: 0.0
        }

        private fun inferCrystalSystem(lowerText: String): String = when {
            lowerText.contains("cubic") || lowerText.contains("isometric") -> "Cubic"
            lowerText.contains("hexagonal") -> "Hexagonal"
            lowerText.contains("trigonal") -> "Trigonal"
            lowerText.contains("tetragonal") -> "Tetragonal"
            lowerText.contains("orthorhombic") -> "Orthorhombic"
            lowerText.contains("monoclinic") -> "Monoclinic"
            lowerText.contains("triclinic") -> "Triclinic"
            else -> ""
        }

        private fun inferRockCategory(lowerText: String): String = when {
            lowerText.contains("igneous") || lowerText.contains("volcanic") || lowerText.contains("plutonic") -> "Igneous"
            lowerText.contains("sedimentary") -> "Sedimentary"
            lowerText.contains("metamorphic") -> "Metamorphic"
            else -> "Geological Formation"
        }
    }
}
