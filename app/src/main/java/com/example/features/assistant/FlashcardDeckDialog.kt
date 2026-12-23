package com.example.features.assistant

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.entities.StudyItemEntity
import com.example.core.datastore.ReplyLanguage
import com.example.data.repository.StudyFlashcard
import com.example.ui.theme.MaxMonoLabel
import org.json.JSONArray
import java.util.Locale

data class DeckCard(
    val studyItemId: String,
    val subject: String,
    val topic: String,
    val question: String,
    val answer: String,
    val isSummaryFallback: Boolean = false,
)

/**
 * Pure parser converting StudyItemEntity.flashcardsJson into reviewable StudyFlashcards.
 */
fun parseStudyFlashcards(json: String): List<StudyFlashcard> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = obj.optString("q").ifBlank { obj.optString("question") }.trim()
            val a = obj.optString("a").ifBlank { obj.optString("answer") }.trim()
            if (q.isBlank() || a.isBlank()) null else StudyFlashcard(q, a)
        }
    }.getOrDefault(emptyList())
}

/**
 * Flattens one or more study items into an ordered deck of flip cards.
 * If an item has no flashcards yet, creates a summary recall card so every item is reviewable.
 */
fun buildFlashcardDeck(items: List<StudyItemEntity>): List<DeckCard> {
    return items.flatMap { item ->
        val cards = parseStudyFlashcards(item.flashcardsJson)
        if (cards.isNotEmpty()) {
            cards.map { fc ->
                DeckCard(
                    studyItemId = item.id,
                    subject = item.subject,
                    topic = item.topic,
                    question = fc.question,
                    answer = fc.answer,
                )
            }
        } else {
            listOf(
                DeckCard(
                    studyItemId = item.id,
                    subject = item.subject,
                    topic = item.topic,
                    question = "Summarize the key concepts of: ${item.topic}",
                    answer = item.summary.ifBlank { "No summary saved yet — revisit your lecture note." },
                    isSummaryFallback = true,
                )
            )
        }
    }
}

private fun localeForLanguage(lang: ReplyLanguage): Locale = when (lang) {
    ReplyLanguage.ENGLISH -> Locale.US
    ReplyLanguage.TELUGU -> Locale.forLanguageTag("te-IN")
    ReplyLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
    ReplyLanguage.TAMIL -> Locale.forLanguageTag("ta-IN")
}

@Composable
fun FlashcardDeckDialog(
    items: List<StudyItemEntity>,
    replyLanguage: ReplyLanguage,
    streakCount: Int,
    reviewsToday: Int,
    onGradeStudyItem: (studyItemId: String, confidence: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val deck = remember(items) { buildFlashcardDeck(items) }
    var currentIndex by remember(deck) { mutableIntStateOf(0) }
    var showAnswer by remember(currentIndex, deck) { mutableStateOf(false) }
    var finished by remember(deck) { mutableStateOf(false) }
    val gradedItemIds = remember(deck) { mutableSetOf<String>() }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsSpeaking by remember { mutableStateOf(false) }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val desired = localeForLanguage(replyLanguage)
                val langResult = instance?.setLanguage(desired)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    instance?.setLanguage(Locale.US)
                }
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { ttsSpeaking = false }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { ttsSpeaking = false }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post { ttsSpeaking = false }
                    }
                })
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    fun speak(text: String) {
        if (!ttsReady) return
        val desired = localeForLanguage(replyLanguage)
        val res = tts.setLanguage(desired)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US)
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "max_flashcard_tts")
        ttsSpeaking = true
    }

    fun stopSpeaking() {
        tts.stop()
        ttsSpeaking = false
    }

    Dialog(
        onDismissRequest = {
            stopSpeaking()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header with Streak Chip and Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Revision Deck", style = MaterialTheme.typography.titleLarge)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${streakCount}d · ${reviewsToday} today",
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            stopSpeaking()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("flashcard_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close review deck")
                    }
                }

                if (deck.isEmpty()) {
                    Text(
                        text = "No study items in your queue yet. Generate a Study Package from lecture notes or a voice note first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("Done")
                    }
                } else if (finished) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Text("Deck complete", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "You reviewed ${deck.size} card${if (deck.size == 1) "" else "s"} across ${gradedItemIds.size.coerceAtLeast(1)} topic${if (gradedItemIds.size == 1) "" else "s"}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                stopSpeaking()
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("flashcard_done_button"),
                        ) { Text("Back to Student Hub") }
                    }
                } else {
                    val card = deck[currentIndex]
                    val progress = (currentIndex + 1).toFloat() / deck.size.toFloat()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${card.subject} · ${card.topic}",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Card ${currentIndex + 1} / ${deck.size}",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Flip / Reveal Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (showAnswer) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 210.dp, max = 320.dp)
                            .clickable {
                                stopSpeaking()
                                showAnswer = !showAnswer
                            }
                            .testTag("flashcard_surface"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (showAnswer) "ANSWER" else "QUESTION",
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (ttsSpeaking) {
                                                stopSpeaking()
                                            } else {
                                                speak(if (showAnswer) card.answer else card.question)
                                            }
                                        },
                                        enabled = ttsReady,
                                        modifier = Modifier.testTag("flashcard_tts_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (ttsSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (ttsSpeaking) "Stop reading aloud" else "Read card aloud",
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Flip,
                                        contentDescription = "Tap to flip",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            AnimatedContent(
                                targetState = showAnswer,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "flashcard_flip",
                            ) { revealed ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = if (revealed) card.answer else card.question,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (revealed) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (showAnswer) "Rate recall below or tap to see question" else "Tap card to reveal answer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Spaced-Repetition Grading Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "WEAK" to "Weak (+1d)",
                            "MEDIUM" to "OK (+3d)",
                            "STRONG" to "Strong (+7d)",
                        ).forEach { (key, label) ->
                            val isStrong = key == "STRONG"
                            if (isStrong) {
                                Button(
                                    onClick = {
                                        stopSpeaking()
                                        gradedItemIds.add(card.studyItemId)
                                        onGradeStudyItem(card.studyItemId, key)
                                        if (currentIndex < deck.lastIndex) {
                                            currentIndex += 1
                                        } else {
                                            finished = true
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("flashcard_grade_${key.lowercase()}"),
                                ) { Text(label, maxLines = 1) }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        stopSpeaking()
                                        gradedItemIds.add(card.studyItemId)
                                        onGradeStudyItem(card.studyItemId, key)
                                        if (currentIndex < deck.lastIndex) {
                                            currentIndex += 1
                                        } else {
                                            finished = true
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("flashcard_grade_${key.lowercase()}"),
                                ) { Text(label, maxLines = 1) }
                            }
                        }
                    }

                    // Prev / Next controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            onClick = {
                                stopSpeaking()
                                if (currentIndex > 0) currentIndex -= 1
                            },
                            enabled = currentIndex > 0,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Previous")
                        }
                        TextButton(
                            onClick = {
                                stopSpeaking()
                                if (currentIndex < deck.lastIndex) currentIndex += 1 else finished = true
                            },
                        ) {
                            Text(if (currentIndex < deck.lastIndex) "Next card" else "Finish")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
