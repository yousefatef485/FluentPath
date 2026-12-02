package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.TtsController
import com.example.data.AppSettings
import com.example.data.AppSettingsStore
import com.example.data.DictionaryEntry
import com.example.data.GeminiRepository
import com.example.data.OfflineDictionaryHelper
import com.example.data.SpeechAccent
import com.example.data.TranslationEngineManager
import com.example.data.room.FluentPathDatabase
import com.example.data.room.SpacedRepetitionEntity
import com.example.firebase.configureAppCheck
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.theme.FluentPathTheme
import com.example.ui.theme.PhoneticTextStyle
import kotlinx.coroutines.launch
import java.util.Locale

class ProcessTextLookupActivity : AppCompatActivity() {

    private lateinit var ttsController: TtsController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        ttsController = TtsController(applicationContext)
        val offlineDb = OfflineDictionaryHelper(applicationContext)
        val settingsStore = AppSettingsStore(applicationContext)
        val translator = TranslationEngineManager(GeminiRepository(), offlineDb)
        val roomDb = FluentPathDatabase.getInstance(applicationContext)

        val selectedText = intent
            ?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
            ?.toString()
            ?.trim()
            .orEmpty()

        if (selectedText.isBlank()) {
            finish()
            return
        }

        setContent {
            val settings by settingsStore.settingsFlow.collectAsState(initial = AppSettings())
            val scope = rememberCoroutineScope()
            var entry by remember { mutableStateOf<DictionaryEntry?>(null) }
            var instantTranslation by remember { mutableStateOf<String?>(null) }
            var loading by remember { mutableStateOf(true) }
            var savedToSrs by remember { mutableStateOf(false) }

            LaunchedEffect(selectedText) {
                loading = true
                val dictHit = offlineDb.lookupWord(selectedText)
                entry = dictHit
                instantTranslation = dictHit?.arabicMeaning?.takeIf { it.isNotBlank() }
                    ?: translator.translateEnToAr(selectedText, preferContextualAi = false)
                loading = false
            }

            FluentPathTheme(settings = settings) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                Column {
                                    Text(
                                        text = "FluentPath · ترجمة فورية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    EnglishText(
                                        text = entry?.word ?: selectedText.take(90),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val ipa = entry?.phonetic.orEmpty()
                                    if (ipa.isNotBlank()) {
                                        Text(ipa, style = PhoneticTextStyle, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    ttsController.speak(
                                        text = selectedText,
                                        accent = SpeechAccent.US,
                                        speechRate = settings.speechSpeed
                                    )
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_listen_audio)
                                )
                            }
                        }

                        if (loading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("جاري الترجمة الفورية…", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            val resolvedMeaning = instantTranslation.orEmpty().ifBlank {
                                stringResource(R.string.floating_word_not_found)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ArabicTextBlock(
                                        text = resolvedMeaning,
                                        isTitle = true,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    val ex = entry?.example.orEmpty()
                                    if (ex.isNotBlank()) {
                                        EnglishText(text = ex, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }

                        // Save directly into SM-2 Review Queue without leaving the active app
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    val key = selectedText.lowercase(Locale.US)
                                        .replace(Regex("[^a-z0-9]+"), "_")
                                        .trim('_')
                                        .ifBlank { "ext_${System.currentTimeMillis()}" }
                                    roomDb.srsDao().upsertReview(
                                        SpacedRepetitionEntity(
                                            wordId = "proc_$key",
                                            word = entry?.word ?: selectedText.take(80),
                                            phonetic = entry?.phonetic.orEmpty(),
                                            arabicMeaning = instantTranslation.orEmpty().ifBlank { "كلمة محفوظة" },
                                            exampleEn = entry?.example.orEmpty(),
                                            level = "B1",
                                            domain = "ProcessText",
                                            nextReviewEpochMs = System.currentTimeMillis()
                                        )
                                    )
                                    savedToSrs = true
                                }
                            },
                            enabled = !loading && !savedToSrs,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (savedToSrs) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (savedToSrs) "✅ تم الحفظ في مراجعة SM-2 بنجاح!" else "حفظ في جدول المراجعة (SM-2)"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { finish() },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(stringResource(R.string.close))
                            }
                            Button(
                                onClick = {
                                    val launchIntent = Intent(this@ProcessTextLookupActivity, MainActivity::class.java).apply {
                                        putExtra(EXTRA_FAHHEMNI_QUERY, selectedText)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    }
                                    startActivity(launchIntent)
                                    finish()
                                },
                                modifier = Modifier.weight(1.3f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.floating_open_fahhemni), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        ttsController.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FAHHEMNI_QUERY = "extra_fahhemni_query"
    }
}
