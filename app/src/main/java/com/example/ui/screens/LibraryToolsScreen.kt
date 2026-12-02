package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.CommuteAudioItem
import com.example.audio.CommuteAudioService
import com.example.audio.SoundHapticsManager
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.DictionaryEntry
import com.example.data.GrammarBook
import com.example.data.IdiomRow
import com.example.data.ImportedBookRow
import com.example.data.IrregularVerbRow
import com.example.data.MistakeCategory
import com.example.data.OfflineWordRow
import com.example.data.PlaylistVideoRow
import com.example.data.StoryBook
import com.example.data.SyntaxSegment
import com.example.data.WordBookmark
import com.example.data.YouTubePlaylistRow
import com.example.data.room.BookEntity
import com.example.data.room.CachedGlobalBookEntity
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.theme.PhoneticTextStyle
import com.example.util.ExternalLinksHelper
import com.example.viewmodel.BookImportProgress
import kotlinx.coroutines.launch

@Composable
fun LibraryToolsScreen(
    settings: AppSettings,
    accentCode: String,
    bookmarks: List<WordBookmark>,
    dictWords: List<OfflineWordRow>,
    dictVerbs: List<IrregularVerbRow>,
    dictIdioms: List<IdiomRow>,
    dictHasMoreWords: Boolean,
    grammarBook: GrammarBook?,
    storyBook: StoryBook?,
    importedBooks: List<ImportedBookRow>,
    bookImportProgress: BookImportProgress,
    syntaxSegments: List<SyntaxSegment>,
    syntaxLoading: Boolean,
    youtubePlaylists: List<YouTubePlaylistRow>,
    selectedPlaylistVideos: List<PlaylistVideoRow>,
    youtubeSyncing: Boolean,
    youtubeStatusMessage: String,
    soundHaptics: SoundHapticsManager,
    onOpenBook: (OpenBookTarget) -> Unit,
    onImportBook: (Uri, Boolean) -> Unit,
    onDeleteImportedBook: (String) -> Unit,
    onSearchWords: (String, CefrLevel?, Boolean) -> Unit,
    onSearchVerbs: (String) -> Unit,
    onSearchIdioms: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onAnalyzeSyntax: (String) -> Unit,
    onUpdateWordBlitzHighScore: (Int) -> Unit,
    onAwardLabXp: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit,
    onAddPlaylist: (String, String) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onSyncPlaylist: (YouTubePlaylistRow) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenCameraTranslator: () -> Unit = {},
    onOpenDocumentTranslator: () -> Unit = {},
    onOpenSpecialtyPacks: () -> Unit = {},
    roomBooks: List<BookEntity> = emptyList(),
    cachedGlobalCatalog: List<CachedGlobalBookEntity> = emptyList(),
    onSearchGlobalBooks: suspend (String) -> Result<List<CachedGlobalBookEntity>> = { Result.success(emptyList()) },
    onDownloadGlobalBook: suspend (CachedGlobalBookEntity) -> Result<BookEntity> = {
        Result.failure(UnsupportedOperationException("Global download not wired"))
    }
) {
    var activeTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 8.dp) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(stringResource(R.string.lib_tab_books), maxLines = 1) },
                modifier = Modifier.testTag("lib_tab_books")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("استكشف المكتبة العالمية", maxLines = 1) },
                modifier = Modifier.testTag("lib_tab_global_library")
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text(stringResource(R.string.lib_tab_dictionary), maxLines = 1) },
                modifier = Modifier.testTag("lib_tab_dictionary")
            )
            Tab(
                selected = activeTab == 3,
                onClick = { activeTab = 3 },
                text = { Text(stringResource(R.string.lib_tab_labs), maxLines = 1) },
                modifier = Modifier.testTag("lib_tab_labs")
            )
            Tab(
                selected = activeTab == 4,
                onClick = { activeTab = 4 },
                text = { Text(stringResource(R.string.lib_tab_youtube), maxLines = 1) },
                modifier = Modifier.testTag("lib_tab_youtube")
            )
        }

        when (activeTab) {
            0 -> BooksAndImporterTab(
                grammarBook = grammarBook,
                storyBook = storyBook,
                importedBooks = importedBooks,
                roomBooks = roomBooks,
                importProgress = bookImportProgress,
                onOpenBook = onOpenBook,
                onImportBook = onImportBook,
                onDeleteImported = onDeleteImportedBook,
                onOpenCameraTranslator = onOpenCameraTranslator,
                onOpenDocumentTranslator = onOpenDocumentTranslator,
                onOpenSpecialtyPacks = onOpenSpecialtyPacks
            )
            1 -> GlobalLibraryExploreTab(
                roomBooks = roomBooks,
                cachedCatalog = cachedGlobalCatalog,
                onSearchGlobalBooks = onSearchGlobalBooks,
                onDownloadGlobalBook = onDownloadGlobalBook,
                onOpenBook = onOpenBook
            )
            2 -> DictionaryAndBookmarksTab(
                accentCode = accentCode,
                bookmarks = bookmarks,
                dictWords = dictWords,
                dictVerbs = dictVerbs,
                dictIdioms = dictIdioms,
                hasMoreWords = dictHasMoreWords,
                onSearchWords = onSearchWords,
                onSearchVerbs = onSearchVerbs,
                onSearchIdioms = onSearchIdioms,
                onToggleBookmark = onToggleBookmark,
                onRemoveBookmark = onRemoveBookmark,
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni
            )
            3 -> InteractiveLabsView(
                settings = settings,
                dictWordsPool = dictWords,
                syntaxSegments = syntaxSegments,
                syntaxLoading = syntaxLoading,
                soundHaptics = soundHaptics,
                onSpeak = onSpeak,
                onAnalyzeSyntax = onAnalyzeSyntax,
                onUpdateWordBlitzHighScore = onUpdateWordBlitzHighScore,
                onAwardLabXp = onAwardLabXp,
                onLogMistake = onLogMistake
            )
            4 -> YouTubeHubTab(
                playlists = youtubePlaylists,
                selectedVideos = selectedPlaylistVideos,
                syncing = youtubeSyncing,
                statusMessage = youtubeStatusMessage,
                onAddPlaylist = onAddPlaylist,
                onSelectPlaylist = onSelectPlaylist,
                onSyncPlaylist = onSyncPlaylist,
                onDeletePlaylist = onDeletePlaylist
            )
        }
    }
}

@Composable
private fun BooksAndImporterTab(
    grammarBook: GrammarBook?,
    storyBook: StoryBook?,
    importedBooks: List<ImportedBookRow>,
    roomBooks: List<BookEntity>,
    importProgress: BookImportProgress,
    onOpenBook: (OpenBookTarget) -> Unit,
    onImportBook: (Uri, Boolean) -> Unit,
    onDeleteImported: (String) -> Unit,
    onOpenCameraTranslator: () -> Unit,
    onOpenDocumentTranslator: () -> Unit,
    onOpenSpecialtyPacks: () -> Unit
) {
    var preferGeoscience by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBook(uri, preferGeoscience)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Smart Translators & Specialty Packs Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onOpenCameraTranslator,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("library_camera_translator_btn")
                ) {
                    Text("📷 الكاميرا", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenDocumentTranslator,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("library_doc_translator_btn")
                ) {
                    Text("📄 مستندات", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenSpecialtyPacks,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("library_specialty_packs_btn")
                ) {
                    Text("📦 تخصصات", maxLines = 1)
                }
            }
        }

        // Smart Book Importer & Automated AI Vocab Extractor Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📥 ${stringResource(R.string.smart_book_importer_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.smart_book_importer_subtitle), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !preferGeoscience,
                            onClick = { preferGeoscience = false },
                            label = { Text("General English") }
                        )
                        FilterChip(
                            selected = preferGeoscience,
                            onClick = { preferGeoscience = true },
                            label = { Text("🪨 Geology / Geophysics") }
                        )
                    }
                    Button(
                        onClick = { picker.launch(arrayOf("application/pdf", "application/epub+zip", "text/*")) },
                        enabled = !importProgress.isImporting,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_book_btn")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.import_book_button))
                    }
                    if (importProgress.isImporting) {
                        LinearProgressIndicator(
                            progress = {
                                (importProgress.currentChunk.toFloat() / importProgress.totalChunks.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(importProgress.statusMessage, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Built-in Books
        grammarBook?.let { gb ->
            item {
                Card(
                    onClick = { onOpenBook(OpenBookTarget.Grammar(gb)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("open_grammar_handbook")
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            EnglishText(gb.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            ArabicTextBlock("${gb.arabicTitle} · ${gb.chapters.size} فصل", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        storyBook?.let { sb ->
            item {
                Card(
                    onClick = { onOpenBook(OpenBookTarget.Stories(sb)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("open_bilingual_stories")
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            EnglishText(sb.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            ArabicTextBlock("${sb.arabicTitle} · ${sb.chapters.size} قصة", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // Downloaded Global Books stored in Room
        val downloadedGlobalBooks = roomBooks.filter { it.source.startsWith("global_") }
        if (downloadedGlobalBooks.isNotEmpty()) {
            item {
                Text(
                    "🌐 كتب عالمية محفوظة أوفلاين (${downloadedGlobalBooks.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(downloadedGlobalBooks, key = { it.id }) { book ->
                Card(
                    onClick = { onOpenBook(OpenBookTarget.RoomBook(book.id, book.title)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth().testTag("offline_global_book_${book.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            EnglishText(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${book.arabicTitle.ifBlank { book.description }} · ${book.totalChapters} فصول محفوظة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Imported Books
        if (importedBooks.isNotEmpty()) {
            item {
                Text("📚 Imported Books (${importedBooks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(importedBooks, key = { it.id }) { book ->
                Card(
                    onClick = { onOpenBook(OpenBookTarget.Imported(book)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${book.fileType} · ${book.totalChapters} ch · +${book.extractedWordsCount} words extracted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDeleteImported(book.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete_entry))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DictionaryAndBookmarksTab(
    accentCode: String,
    bookmarks: List<WordBookmark>,
    dictWords: List<OfflineWordRow>,
    dictVerbs: List<IrregularVerbRow>,
    dictIdioms: List<IdiomRow>,
    hasMoreWords: Boolean,
    onSearchWords: (String, CefrLevel?, Boolean) -> Unit,
    onSearchVerbs: (String) -> Unit,
    onSearchIdioms: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(1) } // 0=Saved, 1=Words, 2=Verbs, 3=Idioms
    var query by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf<CefrLevel?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "${stringResource(R.string.dict_subtab_saved)} (${bookmarks.size})",
                stringResource(R.string.dict_subtab_words),
                stringResource(R.string.dict_subtab_verbs),
                stringResource(R.string.dict_subtab_idioms)
            ).forEachIndexed { idx, lbl ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(lbl) })
            }
        }

        if (subTab != 0) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    when (subTab) {
                        1 -> onSearchWords(it, selectedLevel, true)
                        2 -> onSearchVerbs(it)
                        3 -> onSearchIdioms(it)
                    }
                },
                placeholder = { Text(stringResource(R.string.search_dictionary_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("dictionary_search_input")
            )
        }

        if (subTab == 1) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selectedLevel == null,
                    onClick = {
                        selectedLevel = null
                        onSearchWords(query, null, true)
                    },
                    label = { Text("All") }
                )
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = {
                            selectedLevel = lvl
                            onSearchWords(query, lvl, true)
                        },
                        label = { Text(lvl.code) }
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (subTab) {
                0 -> {
                    if (bookmarks.isNotEmpty()) {
                        item {
                            FilledTonalButton(
                                onClick = {
                                    val items = bookmarks.map { CommuteAudioItem(it.word, it.arabicMeaning, it.example) }
                                    CommuteAudioService.start(context, items, accentCode)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("🎧 Play Saved Words in Commute Mode")
                            }
                        }
                    }
                    items(bookmarks, key = { it.id }) { bm ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    EnglishText(bm.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    ArabicTextBlock(bm.arabicMeaning, color = MaterialTheme.colorScheme.primary)
                                }
                                AudioSpeakButton(speaking = false, onClick = { onSpeak(bm.word) })
                                IconButton(onClick = { onRemoveBookmark(bm.id) }) {
                                    Icon(Icons.Rounded.BookmarkRemove, contentDescription = stringResource(R.string.cd_delete_entry))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    items(dictWords, key = { it.id }) { w ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                        Column {
                                            EnglishText("${w.word} (${w.level})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (w.phonetic.isNotBlank()) Text(w.phonetic, style = PhoneticTextStyle, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    AudioSpeakButton(speaking = false, onClick = { onSpeak(w.word) })
                                }
                                ArabicTextBlock(w.arabic, color = MaterialTheme.colorScheme.primary)
                                if (w.example.isNotBlank()) EnglishText(w.example, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onToggleBookmark(w.toDictionaryEntry()) }) { Text(stringResource(R.string.save)) }
                                    FahhemniChipButton(onClick = { onOpenFahhemni(w.word, w.example) })
                                }
                            }
                        }
                    }
                    if (hasMoreWords) {
                        item {
                            FilledTonalButton(
                                onClick = { onSearchWords(query, selectedLevel, false) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text(stringResource(R.string.load_more)) }
                        }
                    }
                }
                2 -> {
                    items(dictVerbs, key = { it.id }) { v ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    EnglishText("${v.base}  →  ${v.past}  →  ${v.pastParticiple}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    ArabicTextBlock(v.arabic, color = MaterialTheme.colorScheme.primary)
                                }
                                AudioSpeakButton(speaking = false, onClick = { onSpeak("${v.base}, ${v.past}, ${v.pastParticiple}") })
                            }
                        }
                    }
                }
                3 -> {
                    items(dictIdioms, key = { it.id }) { idm ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EnglishText(idm.phrase, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    AudioSpeakButton(speaking = false, onClick = { onSpeak(idm.phrase) })
                                }
                                ArabicTextBlock(idm.meaningAr, color = MaterialTheme.colorScheme.primary)
                                EnglishText(idm.example, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeHubTab(
    playlists: List<YouTubePlaylistRow>,
    selectedVideos: List<PlaylistVideoRow>,
    syncing: Boolean,
    statusMessage: String,
    onAddPlaylist: (String, String) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onSyncPlaylist: (YouTubePlaylistRow) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val context = LocalContext.current
    var playlistUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General English") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Auto-Updating YouTube Playlists Hub
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("▶️ ${stringResource(R.string.yt_playlists_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.yt_playlists_subtitle), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = playlistUrl,
                        onValueChange = { playlistUrl = it },
                        label = { Text(stringResource(R.string.yt_playlists_add)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("yt_playlist_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = category == "General English", onClick = { category = "General English" }, label = { Text("General English") })
                        FilterChip(selected = category == "Geology & Geophysics", onClick = { category = "Geology & Geophysics" }, label = { Text("🪨 Geology") })
                    }
                    Button(
                        onClick = {
                            onAddPlaylist(playlistUrl, category)
                            playlistUrl = ""
                        },
                        enabled = !syncing && playlistUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("yt_add_playlist_btn")
                    ) {
                        if (syncing) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.yt_playlists_add))
                        }
                    }
                    if (statusMessage.isNotBlank()) {
                        Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        items(playlists, key = { it.playlistId }) { pl ->
            Card(
                onClick = { onSelectPlaylist(pl.playlistId) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${pl.channelName} · ${pl.category} · ${pl.videoCount} videos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onSyncPlaylist(pl) }, enabled = !syncing) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.yt_playlists_sync_now))
                        }
                        OutlinedButton(onClick = { onDeletePlaylist(pl.playlistId) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (selectedVideos.isNotEmpty()) {
            item { Text("🎬 Synced Videos (${selectedVideos.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            items(selectedVideos, key = { it.videoId }) { vid ->
                Card(
                    onClick = { ExternalLinksHelper.openUrl(context, "https://www.youtube.com/watch?v=${vid.videoId}") },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(vid.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (vid.summaryAr.isNotBlank()) {
                            ArabicTextBlock(vid.summaryAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (vid.extractedWordsCount > 0) {
                            Text("✨ +${vid.extractedWordsCount} words added to offline dictionary", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Curated 8 Trusted English Channels
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("📺 Trusted English YouTube Channels", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(ExternalLinksHelper.trustedYouTubeChannels, key = { it.url }) { ch ->
            Card(
                onClick = { ExternalLinksHelper.openUrl(context, ch.url) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        EnglishText("${ch.name} (${ch.levelRange})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        ArabicTextBlock(ch.subtitleAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun GlobalLibraryExploreTab(
    roomBooks: List<BookEntity>,
    cachedCatalog: List<CachedGlobalBookEntity>,
    onSearchGlobalBooks: suspend (String) -> Result<List<CachedGlobalBookEntity>>,
    onDownloadGlobalBook: suspend (CachedGlobalBookEntity) -> Result<BookEntity>,
    onOpenBook: (OpenBookTarget) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("Sherlock Holmes") }
    var searchResults by remember { mutableStateOf<List<CachedGlobalBookEntity>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    fun triggerSearch(q: String) {
        val trimmed = q.trim()
        if (trimmed.isBlank()) return
        query = trimmed
        searching = true
        statusMsg = null
        scope.launch {
            onSearchGlobalBooks(trimmed)
                .onSuccess { list ->
                    searchResults = list
                    if (list.isEmpty()) statusMsg = "لم يتم العثور على نتائج مطابقة لـ «$trimmed»"
                }
                .onFailure { err ->
                    statusMsg = err.localizedMessage ?: "تعذر الاتصال بالمكتبة العالمية — يتم عرض المحفوظ محلياً"
                }
            searching = false
        }
    }

    val displayedBooks = if (searchResults.isNotEmpty()) searchResults else cachedCatalog
    val quickChips = listOf("Sherlock Holmes", "Mystery", "Geology", "Science")

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "استكشف المكتبة العالمية (Gutendex & Open Library)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "ابحث مجاناً بدون مفاتيح، وحمّل الروايات والكتب العلمية في Room للقراءة أوفلاين.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("ابحث عن كتاب أو موضوع...") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            modifier = Modifier.weight(1f).testTag("global_library_search_input")
                        )
                        Button(
                            onClick = { triggerSearch(query) },
                            enabled = !searching && query.isNotBlank(),
                            modifier = Modifier.height(52.dp).testTag("global_library_search_btn")
                        ) {
                            Text("بحث")
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickChips.forEach { topic ->
                            FilterChip(
                                selected = query.equals(topic, ignoreCase = true),
                                onClick = { triggerSearch(topic) },
                                label = { Text(topic) },
                                modifier = Modifier.testTag("global_quick_chip_$topic")
                            )
                        }
                    }
                }
            }
        }

        if (searching) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        statusMsg?.let { msg ->
            item {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (displayedBooks.isEmpty() && !searching) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ابدأ باختيار أحد الموضوعات السريعة أعلاه مثل Sherlock Holmes أو Geology.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        items(displayedBooks, key = { it.id }) { book ->
            val downloadedBookId = book.localBookId.ifBlank { "global_${book.id}" }
            val isSaved = book.isDownloaded || roomBooks.any { it.id == downloadedBookId }
            val isDownloadingThis = downloadingId == book.id
            val sourceLabel = if (book.source.equals("gutendex", ignoreCase = true)) "Gutendex • نص كامل" else "Open Library"

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("global_book_card_${book.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                            Column {
                                EnglishText(
                                    text = book.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                EnglishText(
                                    text = book.author,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = sourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (book.subjects.isNotBlank()) {
                        EnglishText(
                            text = book.subjects,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (isSaved) {
                        FilledTonalButton(
                            onClick = { onOpenBook(OpenBookTarget.RoomBook(downloadedBookId, book.title)) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("read_global_book_${book.id}")
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("اقرأ أوفلاين الآن")
                        }
                    } else if (book.downloadUrl.isNotBlank()) {
                        Button(
                            onClick = {
                                if (downloadingId == null) {
                                    downloadingId = book.id
                                    statusMsg = null
                                    scope.launch {
                                        onDownloadGlobalBook(book)
                                            .onSuccess { saved ->
                                                statusMsg = "✅ تم حفظ «${saved.title}» للقراءة أوفلاين"
                                            }
                                            .onFailure { err ->
                                                statusMsg = err.localizedMessage ?: "تعذر تحميل الكتاب"
                                            }
                                        downloadingId = null
                                    }
                                }
                            },
                            enabled = !isDownloadingThis,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("download_global_book_${book.id}")
                        ) {
                            if (isDownloadingThis) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("جاري التحميل إلى Room...")
                            } else {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("تحميل للقراءة أوفلاين")
                            }
                        }
                    } else {
                        Text(
                            text = "سجل وصفي من Open Library (المؤلف والموضوع محفوظان أوفلاين)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
