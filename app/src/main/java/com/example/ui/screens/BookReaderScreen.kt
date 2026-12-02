package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AudioSpeechManager
import com.example.data.AppSettings
import com.example.data.BookRepository
import com.example.data.ChapterQuizBundle
import com.example.data.DictionaryEntry
import com.example.data.GrammarBook
import com.example.data.ImportedBookRow
import com.example.data.ReaderPaperTexture
import com.example.data.SpeechAccent
import com.example.data.StoryBook
import com.example.data.WordBookmark
import com.example.data.room.BookBookmarkEntity
import com.example.data.room.BookChapterEntity
import com.example.data.room.CachedWikiEntity
import com.example.data.room.CachedWordEntity
import com.example.data.room.FluentPathDatabase
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.DictionaryEntrySheet
import com.example.ui.components.EnglishText
import com.example.ui.components.LiveIconKind
import com.example.ui.components.LiveThemeIcon
import com.example.ui.components.ReaderTypographySheet
import com.example.ui.theme.LocalFluentTypographyConfig
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.absoluteValue

sealed interface OpenBookTarget {
    data class Grammar(val book: GrammarBook) : OpenBookTarget
    data class Stories(val book: StoryBook) : OpenBookTarget
    data class Imported(val book: ImportedBookRow) : OpenBookTarget
    data class AudioStory(val title: String, val arabicTitle: String, val bodyEn: String, val bodyAr: String) : OpenBookTarget
    data class RoomBook(val bookId: String, val title: String) : OpenBookTarget
}

private data class IndexedSentence(
    val globalIndex: Int,
    val text: String
)

private data class BookPageModel(
    val pageNumber: Int,
    val sentences: List<IndexedSentence>,
    val isLastPageOfChapter: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookReaderScreen(
    target: OpenBookTarget,
    settings: AppSettings,
    accent: SpeechAccent,
    bookmarks: List<WordBookmark>,
    audioManager: AudioSpeechManager,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSaveChapterProgress: (String, Int) -> Unit,
    onSpeak: (String) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onTranslateSentence: suspend (String) -> String,
    onSummarizeChapterArabic: suspend (String, String) -> Result<String>,
    onGenerateChapterQuiz: suspend (String, String) -> Result<ChapterQuizBundle>,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onRecordPageRead: () -> Unit = {},
    onLookupGlobalWord: (suspend (String) -> Result<CachedWordEntity>)? = null,
    onLookupWikipedia: (suspend (String) -> Result<CachedWikiEntity>)? = null
) {
    BackHandler {
        audioManager.stop()
        onBack()
    }
    DisposableEffect(Unit) {
        onDispose { audioManager.stop() }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val roomDb = remember { FluentPathDatabase.getInstance(context) }

    val bookId = when (target) {
        is OpenBookTarget.Grammar -> target.book.id
        is OpenBookTarget.Stories -> target.book.id
        is OpenBookTarget.Imported -> target.book.id
        is OpenBookTarget.AudioStory -> "ai_story_${target.title.hashCode()}"
        is OpenBookTarget.RoomBook -> target.bookId
    }
    val bookTitle = when (target) {
        is OpenBookTarget.Grammar -> target.book.title
        is OpenBookTarget.Stories -> target.book.title
        is OpenBookTarget.Imported -> target.book.title
        is OpenBookTarget.AudioStory -> target.title
        is OpenBookTarget.RoomBook -> target.title
    }

    val importedChapters = remember(target) {
        if (target is OpenBookTarget.Imported) BookRepository.decodeChaptersFromJson(target.book.contentJson)
        else emptyList()
    }
    val roomChaptersState = remember { mutableStateListOf<BookChapterEntity>() }
    LaunchedEffect(target) {
        if (target is OpenBookTarget.RoomBook) {
            roomChaptersState.clear()
            roomChaptersState.addAll(roomDb.booksDao().getChaptersForBook(target.bookId))
        }
    }

    val totalChapters = when (target) {
        is OpenBookTarget.Grammar -> target.book.chapters.size
        is OpenBookTarget.Stories -> target.book.chapters.size
        is OpenBookTarget.Imported -> importedChapters.size
        is OpenBookTarget.AudioStory -> 1
        is OpenBookTarget.RoomBook -> roomChaptersState.size
    }.coerceAtLeast(1)

    var chapterIdx by remember(bookId) {
        mutableIntStateOf((settings.bookProgress[bookId] ?: 0).coerceIn(0, totalChapters - 1))
    }

    val roomBookmarks by roomDb.booksDao().observeBookmarksForBook(bookId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val chapterTitle: String
    val chapterTitleAr: String
    val chapterBodyEn: String
    val chapterBodyAr: String

    when (target) {
        is OpenBookTarget.Grammar -> {
            val ch = target.book.chapters[chapterIdx.coerceIn(0, target.book.chapters.lastIndex)]
            chapterTitle = "${ch.number}. ${ch.title} (${ch.level})"
            chapterTitleAr = ch.arabicTitle
            val tableSection = if (ch.tableRows.isNotEmpty()) {
                "\n\nKey Examples:\n" + ch.tableRows.joinToString("\n") { it.joinToString(" — ") }
            } else ""
            chapterBodyEn = "${ch.summary}$tableSection"
            chapterBodyAr = ch.arabicExplanation
        }
        is OpenBookTarget.Stories -> {
            val ch = target.book.chapters[chapterIdx.coerceIn(0, target.book.chapters.lastIndex)]
            chapterTitle = "${ch.number}. ${ch.title} (${ch.level})"
            chapterTitleAr = ch.arabicTitle
            chapterBodyEn = ch.paragraphs.joinToString("\n\n") { it.en }
            chapterBodyAr = ch.paragraphs.joinToString("\n\n") { it.ar }
        }
        is OpenBookTarget.Imported -> {
            val pair = importedChapters.getOrElse(chapterIdx) { "Chapter 1" to "" }
            chapterTitle = pair.first
            chapterTitleAr = ""
            chapterBodyEn = pair.second
            chapterBodyAr = ""
        }
        is OpenBookTarget.AudioStory -> {
            chapterTitle = target.title
            chapterTitleAr = target.arabicTitle
            chapterBodyEn = target.bodyEn
            chapterBodyAr = target.bodyAr
        }
        is OpenBookTarget.RoomBook -> {
            val ch = roomChaptersState.getOrNull(chapterIdx)
            chapterTitle = ch?.title ?: "Chapter ${chapterIdx + 1}"
            chapterTitleAr = ch?.arabicTitle.orEmpty()
            chapterBodyEn = ch?.contentEn.orEmpty()
            chapterBodyAr = ch?.contentAr.orEmpty()
        }
    }

    var showArabicParallel by remember { mutableStateOf(!settings.challengeMode) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var activeLookup by remember { mutableStateOf<DictionaryEntry?>(null) }
    var sentenceTranslationSheet by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isTranslatingSentence by remember { mutableStateOf(false) }
    var readingSpeed by remember { mutableStateOf(1.0f) }

    // Gemini End-of-Chapter AI tools state
    var chapterSummaryAr by remember(bookId, chapterIdx) { mutableStateOf<String?>(null) }
    var isSummarizing by remember { mutableStateOf(false) }
    var chapterQuiz by remember(bookId, chapterIdx) { mutableStateOf<ChapterQuizBundle?>(null) }
    var isGeneratingQuiz by remember { mutableStateOf(false) }
    var showQuizModal by remember { mutableStateOf(false) }

    val activeSentenceIdx by audioManager.activeSentenceIndex.collectAsStateWithLifecycle()
    val isTtsPlaying by audioManager.isPlaying.collectAsStateWithLifecycle()

    // Paper theme palette
    val (paperBg, paperInk, paperSecondary, spineColor) = when (settings.paperTexture) {
        ReaderPaperTexture.CREAM -> listOf(Color(0xFFFAF6EE), Color(0xFF1E242B), Color(0xFF5A6572), Color(0xFFDCD3C2))
        ReaderPaperTexture.SEPIA -> listOf(Color(0xFFF3E7D3), Color(0xFF3E2A1C), Color(0xFF70533C), Color(0xFFCDB99C))
        ReaderPaperTexture.WHITE -> listOf(Color(0xFFFFFFFF), Color(0xFF0F172A), Color(0xFF475569), Color(0xFFE2E8F0))
        ReaderPaperTexture.NIGHT -> listOf(Color(0xFF111419), Color(0xFFE5EAF2), Color(0xFF9AA5B4), Color(0xFF232933))
    }

    val typoCfg = LocalFluentTypographyConfig.current
    val readerTextStyle = remember(settings.readerFontSizeSp, settings.lineSpacingPreset, settings.englishFont, paperInk) {
        TextStyle(
            fontFamily = typoCfg.englishFontFamily,
            fontSize = settings.readerFontSizeSp.sp,
            lineHeight = (settings.readerFontSizeSp * settings.lineSpacingPreset.multiplier).sp,
            color = paperInk
        )
    }

    val allSentences = remember(chapterBodyEn) {
        val segmented = audioManager.splitIntoSentences(chapterBodyEn)
        if (segmented.isEmpty() && chapterBodyEn.isNotBlank()) listOf(chapterBodyEn) else segmented
    }.mapIndexed { idx, s -> IndexedSentence(idx, s) }

    val textMeasurer = rememberTextMeasurer()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = paperBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(paperBg)
        ) {
            // Top Reader Bar
            Surface(
                color = paperBg,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                audioManager.stop()
                                onBack()
                            },
                            modifier = Modifier.testTag("reader_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = paperInk)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                bookTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = paperInk,
                                maxLines = 1
                            )
                            Text(
                                chapterTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = paperSecondary,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { showTypographySheet = true },
                            modifier = Modifier.testTag("reader_typography_btn")
                        ) {
                            Icon(Icons.Rounded.FormatSize, contentDescription = "Typography", tint = paperInk)
                        }
                        FilledTonalButton(
                            onClick = { showArabicParallel = !showArabicParallel },
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(if (showArabicParallel) "AR ✓" else "AR", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Paper Texture Selector Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReaderPaperTexture.entries.forEach { tex ->
                            val selected = settings.paperTexture == tex
                            val chipBg = when (tex) {
                                ReaderPaperTexture.CREAM -> Color(0xFFFAF6EE)
                                ReaderPaperTexture.SEPIA -> Color(0xFFF3E7D3)
                                ReaderPaperTexture.WHITE -> Color(0xFFFFFFFF)
                                ReaderPaperTexture.NIGHT -> Color(0xFF181C24)
                            }
                            val chipFg = if (tex == ReaderPaperTexture.NIGHT) Color.White else Color(0xFF1E242B)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = chipBg,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else spineColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onUpdateSettings { it.copy(paperTexture = tex) }
                                    }
                            ) {
                                Text(
                                    tex.labelAr,
                                    color = chipFg,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Main Book Canvas with Dynamic TextMeasurer Paging
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val density = LocalDensity.current
                val horizontalPadPx = with(density) { 40.dp.roundToPx() }
                val verticalPadPx = with(density) { 88.dp.roundToPx() }
                val availableWidthPx = (constraints.maxWidth - horizontalPadPx).coerceAtLeast(240)
                val availableHeightPx = (constraints.maxHeight - verticalPadPx).coerceAtLeast(220)

                val pages = remember(allSentences, readerTextStyle, availableWidthPx, availableHeightPx) {
                    paginateSentences(
                        sentences = allSentences,
                        textMeasurer = textMeasurer,
                        style = readerTextStyle,
                        maxWidthPx = availableWidthPx,
                        maxHeightPx = availableHeightPx
                    )
                }

                val pagerState = rememberPagerState(
                    initialPage = 0,
                    pageCount = { pages.size.coerceAtLeast(1) }
                )

                // Reset pager when switching chapter
                LaunchedEffect(chapterIdx, bookId) {
                    pagerState.scrollToPage(0)
                }

                // Auto Page-Turn TTS sync!
                LaunchedEffect(activeSentenceIdx, isTtsPlaying) {
                    if (isTtsPlaying && activeSentenceIdx >= 0) {
                        val targetPage = pages.indexOfFirst { page ->
                            page.sentences.any { it.globalIndex == activeSentenceIdx }
                        }
                        if (targetPage >= 0 && targetPage != pagerState.currentPage) {
                            pagerState.animateScrollToPage(targetPage)
                            onRecordPageRead()
                        }
                    }
                }

                val currentPageModel = pages.getOrNull(pagerState.currentPage)
                val isCurrentPageBookmarked = roomBookmarks.any {
                    it.chapterIndex == chapterIdx && it.pageIndex == pagerState.currentPage
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    LinearProgressIndicator(
                        progress = {
                            if (pages.isEmpty()) 1f else (pagerState.currentPage + 1f) / pages.size.toFloat()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Open-Book Paged Sheet
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { pageIndex ->
                                val page = pages[pageIndex]
                                val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = paperBg,
                                    border = BorderStroke(1.dp, spineColor),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 4.dp)
                                        .shadow(4.dp, RoundedCornerShape(14.dp))
                                        .graphicsLayer {
                                            cameraDistance = 16f * density.density
                                            val clamped = pageOffset.coerceIn(-1f, 1f)
                                            rotationY = clamped * -18f
                                            transformOrigin = if (clamped >= 0f) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
                                            alpha = 1f - (clamped.absoluteValue * 0.25f)
                                        }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        // Subtle Book Spine Shadow along Left Binding Edge
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(18.dp)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(spineColor.copy(alpha = 0.55f), Color.Transparent)
                                                    )
                                                )
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)
                                        ) {
                                            // Page top header + Bookmark Ribbon
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    if (pageIndex == 0) chapterTitle else bookTitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = paperSecondary,
                                                    maxLines = 1,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val existing = roomBookmarks.firstOrNull {
                                                                it.chapterIndex == chapterIdx && it.pageIndex == pageIndex
                                                            }
                                                            if (existing != null) {
                                                                roomDb.booksDao().deleteBookmark(existing.id)
                                                            } else {
                                                                roomDb.booksDao().insertBookmark(
                                                                    BookBookmarkEntity(
                                                                        id = UUID.randomUUID().toString(),
                                                                        bookId = bookId,
                                                                        chapterIndex = chapterIdx,
                                                                        pageIndex = pageIndex,
                                                                        snippet = page.sentences.firstOrNull()?.text?.take(80).orEmpty()
                                                                    )
                                                                )
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.size(40.dp).testTag("reader_bookmark_ribbon")
                                                ) {
                                                    Icon(
                                                        if (isCurrentPageBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                        contentDescription = "Bookmark page ribbon",
                                                        tint = if (isCurrentPageBookmarked) Color(0xFFDC2626) else paperSecondary
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.height(4.dp))

                                            if (page.isLastPageOfChapter) {
                                                // Last page includes Gemini end-of-chapter actions + scrolling if needed
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .verticalScroll(rememberScrollState()),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    InteractivePageTextBlock(
                                                        sentences = page.sentences,
                                                        activeSentenceIndex = activeSentenceIdx,
                                                        style = readerTextStyle,
                                                        highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                                        onWordTap = { token ->
                                                            audioManager.speakWord(token)
                                                            scope.launch {
                                                                activeLookup = onLookupWordOffline(token) ?: DictionaryEntry(
                                                                    word = token,
                                                                    phonetic = "",
                                                                    arabicMeaning = "جاري الترجمة السياقية — اضغط فهمني للتفاصيل",
                                                                    example = "",
                                                                    category = bookTitle
                                                                )
                                                            }
                                                        },
                                                        onSentenceLongPress = { sent ->
                                                            audioManager.speakSentence(sent, readingSpeed)
                                                            isTranslatingSentence = true
                                                            sentenceTranslationSheet = sent to "جاري ترجمة الجملة..."
                                                            scope.launch {
                                                                val ar = onTranslateSentence(sent)
                                                                isTranslatingSentence = false
                                                                sentenceTranslationSheet = sent to ar
                                                            }
                                                        }
                                                    )

                                                    if (showArabicParallel && chapterBodyAr.isNotBlank()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = spineColor.copy(alpha = 0.25f)
                                                        ) {
                                                            ArabicTextBlock(
                                                                text = chapterBodyAr,
                                                                isReaderText = true,
                                                                color = paperInk,
                                                                modifier = Modifier.padding(10.dp)
                                                            )
                                                        }
                                                    }

                                                    // 2 End-of-Chapter Gemini AI Cards
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                LiveThemeIcon(kind = LiveIconKind.AI_COMPASS_STAR, size = 20.dp, contentDescription = "AI End of Chapter")
                                                                Text("أدوات نهاية الفصل الذكية", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = paperInk)
                                                            }
                                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                Button(
                                                                    onClick = {
                                                                        if (!isSummarizing) {
                                                                            isSummarizing = true
                                                                            scope.launch {
                                                                                val res = onSummarizeChapterArabic(chapterTitle, chapterBodyEn)
                                                                                chapterSummaryAr = res.getOrElse { "تعذر التلخيص: ${it.message}" }
                                                                                isSummarizing = false
                                                                            }
                                                                        }
                                                                    },
                                                                    modifier = Modifier.weight(1f).testTag("reader_summarize_btn")
                                                                ) {
                                                                    if (isSummarizing) {
                                                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                                                    } else {
                                                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    }
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text("لخّص بالعربية", style = MaterialTheme.typography.labelSmall)
                                                                }
                                                                FilledTonalButton(
                                                                    onClick = {
                                                                        if (!isGeneratingQuiz) {
                                                                            isGeneratingQuiz = true
                                                                            scope.launch {
                                                                                val res = onGenerateChapterQuiz(chapterTitle, chapterBodyEn)
                                                                                res.onSuccess {
                                                                                    chapterQuiz = it
                                                                                    showQuizModal = true
                                                                                }
                                                                                isGeneratingQuiz = false
                                                                            }
                                                                        }
                                                                    },
                                                                    modifier = Modifier.weight(1f).testTag("reader_quiz_btn")
                                                                ) {
                                                                    if (isGeneratingQuiz) {
                                                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                                                    } else {
                                                                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    }
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text("اختبار 5 أسئلة", style = MaterialTheme.typography.labelSmall)
                                                                }
                                                            }
                                                            chapterSummaryAr?.let { sum ->
                                                                ArabicTextBlock(text = sum, color = paperInk)
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                    InteractivePageTextBlock(
                                                        sentences = page.sentences,
                                                        activeSentenceIndex = activeSentenceIdx,
                                                        style = readerTextStyle,
                                                        highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                                        onWordTap = { token ->
                                                            audioManager.speakWord(token)
                                                            scope.launch {
                                                                activeLookup = onLookupWordOffline(token) ?: DictionaryEntry(
                                                                    word = token,
                                                                    phonetic = "",
                                                                    arabicMeaning = "اضغط فهمني للترجمة السياقية",
                                                                    example = "",
                                                                    category = bookTitle
                                                                )
                                                            }
                                                        },
                                                        onSentenceLongPress = { sent ->
                                                            audioManager.speakSentence(sent, readingSpeed)
                                                            isTranslatingSentence = true
                                                            sentenceTranslationSheet = sent to "جاري ترجمة الجملة..."
                                                            scope.launch {
                                                                val ar = onTranslateSentence(sent)
                                                                isTranslatingSentence = false
                                                                sentenceTranslationSheet = sent to ar
                                                            }
                                                        }
                                                    )
                                                }
                                            }

                                            // Page Footer hint & number
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "نقرة: نطق وترجمة الكلمة · ضغطة مطولة: الجملة كاملة",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = paperSecondary
                                                )
                                                Text(
                                                    "صفحة ${pageIndex + 1} من ${pages.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = paperInk
                                                )
                                            }
                                        }

                                        // Edge tap zones for quick page turning (left = previous, right = next)
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(
                                                modifier = Modifier
                                                    .width(24.dp)
                                                    .fillMaxHeight()
                                                    .clickable(
                                                        enabled = pageIndex > 0,
                                                        onClick = {
                                                            scope.launch { pagerState.animateScrollToPage(pageIndex - 1) }
                                                        }
                                                    )
                                            )
                                            Spacer(Modifier.weight(1f))
                                            Box(
                                                modifier = Modifier
                                                    .width(24.dp)
                                                    .fillMaxHeight()
                                                    .clickable(
                                                        enabled = pageIndex + 1 < pages.size,
                                                        onClick = {
                                                            scope.launch {
                                                                pagerState.animateScrollToPage(pageIndex + 1)
                                                                onRecordPageRead()
                                                            }
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Audio & Page Navigation Footer Bar
                    Surface(
                        tonalElevation = 3.dp,
                        color = paperBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Speed & Auto Page-Turn Audio Controls
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            if (isTtsPlaying) {
                                                audioManager.stop()
                                            } else {
                                                val startIdx = currentPageModel?.sentences?.firstOrNull()?.globalIndex ?: 0
                                                audioManager.speakSentencesQueued(
                                                    sentences = allSentences.map { it.text },
                                                    startIndex = startIdx,
                                                    speed = readingSpeed
                                                )
                                            }
                                        },
                                        modifier = Modifier.height(42.dp).testTag("reader_audio_play_btn")
                                    ) {
                                        if (isTtsPlaying) {
                                            LiveThemeIcon(kind = LiveIconKind.AUDIO_EQUALIZER, size = 18.dp, active = true)
                                            Spacer(Modifier.width(4.dp))
                                            Text("إيقاف", style = MaterialTheme.typography.labelSmall)
                                        } else {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Read aloud", modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("استماع وتقليب تلقائي", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    listOf(0.75f, 1.0f, 1.25f).forEach { spd ->
                                        val active = readingSpeed == spd
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) MaterialTheme.colorScheme.primary else spineColor.copy(alpha = 0.3f),
                                            modifier = Modifier.clickable { readingSpeed = spd }
                                        ) {
                                            Text(
                                                "${spd}x",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) Color.White else paperInk,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                // Chapter Prev/Next
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (chapterIdx > 0) {
                                                audioManager.stop()
                                                chapterIdx--
                                                onSaveChapterProgress(bookId, chapterIdx)
                                            }
                                        },
                                        enabled = chapterIdx > 0
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous chapter", tint = paperInk)
                                    }
                                    Text("فصل ${chapterIdx + 1}/$totalChapters", style = MaterialTheme.typography.labelSmall, color = paperInk)
                                    IconButton(
                                        onClick = {
                                            if (chapterIdx + 1 < totalChapters) {
                                                audioManager.stop()
                                                chapterIdx++
                                                onSaveChapterProgress(bookId, chapterIdx)
                                            }
                                        },
                                        enabled = chapterIdx + 1 < totalChapters
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next chapter", tint = paperInk)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTypographySheet) {
        ReaderTypographySheet(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showTypographySheet = false }
        )
    }

    activeLookup?.let { entry ->
        val saved = bookmarks.any { it.word.equals(entry.word, ignoreCase = true) }
        DictionaryEntrySheet(
            entry = entry,
            bookmarked = saved,
            accent = accent,
            onDismiss = { activeLookup = null },
            onSpeak = onSpeak,
            onToggleBookmark = { onToggleBookmark(entry) },
            onOpenFahhemni = { onOpenFahhemni(entry.word, bookTitle) },
            onLookupGlobalWord = onLookupGlobalWord,
            onLookupWikipedia = onLookupWikipedia
        )
    }

    sentenceTranslationSheet?.let { (sentenceEn, sentenceAr) ->
        ModalBottomSheet(onDismissRequest = { sentenceTranslationSheet = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { audioManager.speakSentence(sentenceEn, readingSpeed) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak sentence")
                    }
                    Text("الجملة وترجمتها السياقية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                EnglishText(sentenceEn, style = MaterialTheme.typography.bodyLarge)
                if (isTranslatingSentence) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                ArabicTextBlock(text = sentenceAr, isReaderText = true, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showQuizModal && chapterQuiz != null) {
        ChapterQuizModalSheet(
            quiz = chapterQuiz!!,
            onDismiss = { showQuizModal = false }
        )
    }
}

@Composable
private fun InteractivePageTextBlock(
    sentences: List<IndexedSentence>,
    activeSentenceIndex: Int,
    style: TextStyle,
    highlightColor: Color,
    onWordTap: (String) -> Unit,
    onSentenceLongPress: (String) -> Unit
) {
    val annotated = remember(sentences, activeSentenceIndex, highlightColor) {
        buildAnnotatedString {
            sentences.forEachIndexed { idx, sent ->
                val sentenceStart = length
                val wordRegex = Regex("[A-Za-z]+(?:'[A-Za-z]+)?")
                var cursor = 0
                wordRegex.findAll(sent.text).forEach { match ->
                    if (match.range.first > cursor) {
                        append(sent.text.substring(cursor, match.range.first))
                    }
                    val wordStart = length
                    append(match.value)
                    addStringAnnotation(tag = "WORD", annotation = match.value, start = wordStart, end = length)
                    cursor = match.range.last + 1
                }
                if (cursor < sent.text.length) {
                    append(sent.text.substring(cursor))
                }
                val sentenceEnd = length
                addStringAnnotation(tag = "SENTENCE", annotation = sent.text, start = sentenceStart, end = sentenceEnd)
                if (sent.globalIndex == activeSentenceIndex) {
                    addStyle(SpanStyle(background = highlightColor, fontWeight = FontWeight.SemiBold), sentenceStart, sentenceEnd)
                }
                if (idx < sentences.lastIndex) append(" ")
            }
        }
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = annotated,
        style = style,
        onTextLayout = { layoutResult = it },
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(annotated) {
                detectTapGestures(
                    onTap = { pos ->
                        val layout = layoutResult ?: return@detectTapGestures
                        val offset = layout.getOffsetForPosition(pos)
                        val word = annotated.getStringAnnotations("WORD", offset, offset).firstOrNull()?.item
                        if (!word.isNullOrBlank()) {
                            onWordTap(word)
                        }
                    },
                    onLongPress = { pos ->
                        val layout = layoutResult ?: return@detectTapGestures
                        val offset = layout.getOffsetForPosition(pos)
                        val sent = annotated.getStringAnnotations("SENTENCE", offset, offset).firstOrNull()?.item
                        if (!sent.isNullOrBlank()) {
                            onSentenceLongPress(sent)
                        }
                    }
                )
            }
    )
}

private fun paginateSentences(
    sentences: List<IndexedSentence>,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    maxWidthPx: Int,
    maxHeightPx: Int
): List<BookPageModel> {
    if (sentences.isEmpty()) {
        return listOf(BookPageModel(1, emptyList(), isLastPageOfChapter = true))
    }
    val pages = mutableListOf<BookPageModel>()
    val currentBucket = mutableListOf<IndexedSentence>()
    val constraints = Constraints(maxWidth = maxWidthPx)

    sentences.forEach { sentence ->
        val candidate = (currentBucket + sentence).joinToString(" ") { it.text }
        val measured = textMeasurer.measure(
            text = AnnotatedString(candidate),
            style = style,
            constraints = constraints
        )
        if (measured.size.height <= maxHeightPx || currentBucket.isEmpty()) {
            currentBucket.add(sentence)
        } else {
            pages.add(BookPageModel(pages.size + 1, currentBucket.toList(), isLastPageOfChapter = false))
            currentBucket.clear()
            currentBucket.add(sentence)
        }
    }
    if (currentBucket.isNotEmpty()) {
        pages.add(BookPageModel(pages.size + 1, currentBucket.toList(), isLastPageOfChapter = true))
    } else if (pages.isNotEmpty()) {
        val last = pages.removeAt(pages.lastIndex)
        pages.add(last.copy(isLastPageOfChapter = true))
    }
    return pages
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterQuizModalSheet(
    quiz: ChapterQuizBundle,
    onDismiss: () -> Unit
) {
    val selected = remember { mutableStateListOf<Int?>().apply { repeat(quiz.questions.size) { add(null) } } }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("اختبار الفهم القرائي (5 أسئلة)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            quiz.questions.forEachIndexed { qIdx, q ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EnglishText("${qIdx + 1}. ${q.question}", fontWeight = FontWeight.Bold)
                        q.options.forEachIndexed { oIdx, opt ->
                            val picked = selected[qIdx]
                            val prefix = when {
                                picked == null -> ""
                                oIdx == q.answerIndex -> "✅ "
                                picked == oIdx -> "❌ "
                                else -> ""
                            }
                            OutlinedButton(
                                onClick = { if (selected[qIdx] == null) selected[qIdx] = oIdx },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("$prefix$opt")
                            }
                        }
                        if (selected[qIdx] != null && q.explanationArabic.isNotBlank()) {
                            ArabicTextBlock("💡 ${q.explanationArabic}", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            val score = quiz.questions.indices.count { i -> selected[i] == quiz.questions[i].answerIndex }
            if (selected.all { it != null }) {
                Text(
                    "النتيجة: $score / ${quiz.questions.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("إغلاق")
            }
        }
    }
}
