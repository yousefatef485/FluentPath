package com.example.audio

import com.example.data.SpeechAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.BreakIterator
import java.util.Locale

data class SentenceSegment(
    val index: Int,
    val start: Int,
    val end: Int,
    val text: String
)

data class WordToken(
    val start: Int,
    val end: Int,
    val word: String
)

data class AudioPlaybackState(
    val isPlayingParagraph: Boolean = false,
    val activeSentenceIndex: Int = -1,
    val totalSentences: Int = 0,
    val speed: Float = 1.0f
)

/**
 * Full-sentence and paragraph TextToSpeech engine built atop TtsController.
 * Splits text using java.text.BreakIterator into sentences & words and streams
 * sentences seamlessly across book pages with 0.75x / 1.0x / 1.25x speed control.
 */
class AudioSpeechManager(private val ttsController: TtsController) {

    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    private val _activeSentenceIndex = MutableStateFlow(-1)
    val activeSentenceIndex: StateFlow<Int> = _activeSentenceIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private var queueSentences: List<SentenceSegment> = emptyList()
    private var currentAccent: SpeechAccent = SpeechAccent.US
    private var currentPreferredVoice: String = ""
    private var currentSpeed: Float = 1.0f
    private var onParagraphFinishedCallback: (() -> Unit)? = null
    private var onSentenceAdvanceCallback: ((Int) -> Unit)? = null

    fun splitSentences(text: String, locale: Locale = Locale.US): List<SentenceSegment> {
        if (text.isBlank()) return emptyList()
        val iterator = BreakIterator.getSentenceInstance(locale)
        iterator.setText(text)
        val out = mutableListOf<SentenceSegment>()
        var start = iterator.first()
        var end = iterator.next()
        var idx = 0
        while (end != BreakIterator.DONE) {
            val sub = text.substring(start, end)
            if (sub.trim().any { it.isLetterOrDigit() }) {
                out.add(SentenceSegment(index = idx++, start = start, end = end, text = sub.trim()))
            }
            start = end
            end = iterator.next()
        }
        if (out.isEmpty() && text.isNotBlank()) {
            out.add(SentenceSegment(0, 0, text.length, text.trim()))
        }
        return out
    }

    fun splitIntoSentences(text: String, locale: Locale = Locale.US): List<String> =
        splitSentences(text, locale).map { it.text }

    fun splitWords(text: String, locale: Locale = Locale.US): List<WordToken> {
        if (text.isBlank()) return emptyList()
        val iterator = BreakIterator.getWordInstance(locale)
        iterator.setText(text)
        val out = mutableListOf<WordToken>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            val token = text.substring(start, end)
            if (token.any { it.isLetterOrDigit() }) {
                out.add(WordToken(start = start, end = end, word = token))
            }
            start = end
            end = iterator.next()
        }
        return out
    }

    fun speakWordOrSentence(
        text: String,
        accent: SpeechAccent = SpeechAccent.US,
        speed: Float = 1.0f,
        preferredVoiceName: String = "",
        onDone: (() -> Unit)? = null
    ) {
        stopParagraphPlayback()
        currentSpeed = speed.coerceIn(0.75f, 1.25f)
        ttsController.speak(
            text = text,
            accent = accent,
            speechRate = currentSpeed,
            preferredVoiceName = preferredVoiceName,
            onDone = onDone
        )
    }

    fun speakWord(
        word: String,
        accent: SpeechAccent = SpeechAccent.US,
        preferredVoiceName: String = ""
    ) {
        speakWordOrSentence(
            text = word,
            accent = accent,
            speed = 1.0f,
            preferredVoiceName = preferredVoiceName
        )
    }

    fun speakSentence(
        sentence: String,
        speed: Float = 1.0f,
        accent: SpeechAccent = SpeechAccent.US,
        preferredVoiceName: String = ""
    ) {
        speakWordOrSentence(
            text = sentence,
            accent = accent,
            speed = speed,
            preferredVoiceName = preferredVoiceName
        )
    }

    fun speakSentencesQueued(
        sentences: List<String>,
        startIndex: Int = 0,
        speed: Float = 1.0f,
        accent: SpeechAccent = SpeechAccent.US,
        preferredVoiceName: String = "",
        onSentenceChange: (Int) -> Unit = {},
        onCompleteAll: () -> Unit = {}
    ) {
        val segments = sentences.mapIndexed { idx, s ->
            SentenceSegment(index = idx, start = 0, end = s.length, text = s)
        }
        playSentences(
            sentences = segments,
            startIndex = startIndex,
            accent = accent,
            speed = speed,
            preferredVoiceName = preferredVoiceName,
            onSentenceChange = onSentenceChange,
            onCompleteAll = onCompleteAll
        )
    }

    fun playSentences(
        sentences: List<SentenceSegment>,
        startIndex: Int = 0,
        accent: SpeechAccent = SpeechAccent.US,
        speed: Float = 1.0f,
        preferredVoiceName: String = "",
        onSentenceChange: (Int) -> Unit = {},
        onCompleteAll: () -> Unit = {}
    ) {
        if (sentences.isEmpty()) {
            stopParagraphPlayback()
            onCompleteAll()
            return
        }
        queueSentences = sentences
        currentAccent = accent
        currentSpeed = speed.coerceIn(0.75f, 1.25f)
        currentPreferredVoice = preferredVoiceName
        onSentenceAdvanceCallback = onSentenceChange
        onParagraphFinishedCallback = onCompleteAll
        playAtIndex(startIndex.coerceIn(0, sentences.lastIndex))
    }

    fun playParagraph(
        paragraphText: String,
        accent: SpeechAccent = SpeechAccent.US,
        speed: Float = 1.0f,
        preferredVoiceName: String = "",
        onSentenceChange: (Int) -> Unit = {},
        onCompleteAll: () -> Unit = {}
    ) {
        val segments = splitSentences(paragraphText)
        playSentences(
            sentences = segments,
            startIndex = 0,
            accent = accent,
            speed = speed,
            preferredVoiceName = preferredVoiceName,
            onSentenceChange = onSentenceChange,
            onCompleteAll = onCompleteAll
        )
    }

    private fun playAtIndex(idx: Int) {
        val list = queueSentences
        if (idx !in list.indices) {
            stopParagraphPlayback()
            onParagraphFinishedCallback?.invoke()
            return
        }
        val seg = list[idx]
        _playbackState.value = AudioPlaybackState(
            isPlayingParagraph = true,
            activeSentenceIndex = idx,
            totalSentences = list.size,
            speed = currentSpeed
        )
        _activeSentenceIndex.value = idx
        _isPlaying.value = true
        onSentenceAdvanceCallback?.invoke(idx)

        ttsController.speak(
            text = seg.text,
            accent = currentAccent,
            speechRate = currentSpeed,
            utteranceKey = "sent_$idx",
            preferredVoiceName = currentPreferredVoice,
            onDone = {
                if (_playbackState.value.isPlayingParagraph) {
                    playAtIndex(idx + 1)
                }
            }
        )
    }

    fun updateSpeed(newSpeed: Float) {
        currentSpeed = newSpeed.coerceIn(0.75f, 1.25f)
        _playbackState.value = _playbackState.value.copy(speed = currentSpeed)
    }

    fun stop() = stopParagraphPlayback()

    fun stopParagraphPlayback() {
        queueSentences = emptyList()
        _playbackState.value = _playbackState.value.copy(
            isPlayingParagraph = false,
            activeSentenceIndex = -1,
            totalSentences = 0
        )
        _activeSentenceIndex.value = -1
        _isPlaying.value = false
        ttsController.stop()
    }
}
