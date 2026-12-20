package com.example.services.ai_processing

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MaxApplication
import com.example.domain.models.ProcessingState
import kotlinx.coroutines.CancellationException

/**
 * Persistent background worker for voice note transcription and summarization.
 * Runs off the main thread with network constraint and exponential backoff.
 */
class MaxAiProcessingWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val noteId = inputData.getString(KEY_NOTE_ID) ?: return Result.failure()
        val forceRegenerate = inputData.getBoolean(KEY_FORCE_REGENERATE, false)
        val container = (applicationContext as MaxApplication).container
        val noteRepo = container.noteRepository
        val prefsRepo = container.preferencesRepository
        val aiGateway = container.aiGatewayRepository

        val entity = noteRepo.getNoteEntity(noteId) ?: return Result.success()
        val prefs = prefsRepo.getSnapshot()

        // Respect user AI opt-out consent
        if (!prefs.aiProcessingEnabled && !forceRegenerate) {
            noteRepo.updateProcessingState(noteId, ProcessingState.AUDIO_ONLY, null)
            return Result.success()
        }

        // Enforce monthly free-tier AI cap
        if (prefs.aiUsageCount >= prefs.aiMonthlyLimit) {
            noteRepo.updateProcessingState(
                noteId,
                ProcessingState.AUDIO_ONLY,
                "Monthly AI limit reached (${prefs.aiMonthlyLimit}/${prefs.aiMonthlyLimit}). Audio remains playable."
            )
            return Result.success()
        }

        noteRepo.updateProcessingState(noteId, ProcessingState.PROCESSING, null)

        return try {
            val outcome = if (forceRegenerate && entity.transcriptPlain.isNotBlank()) {
                aiGateway.regenerateSummaryFromTranscript(
                    transcriptText = entity.transcriptPlain,
                    durationMs = entity.durationMs,
                    fallbackTitle = entity.title,
                    recordedAtMs = entity.createdAtMs,
                )
            } else {
                aiGateway.transcribeAndSummarizeAudio(
                    audioPath = entity.audioPath,
                    durationMs = entity.durationMs,
                    fallbackTitle = entity.title,
                    recordedAtMs = entity.createdAtMs,
                )
            }

            outcome.fold(
                onSuccess = { (result, tokens) ->
                    prefsRepo.recordAiQuotaConsumption(tokens.inputTokens, tokens.outputTokens)
                    noteRepo.applyAiResult(noteId, result)
                    Result.success()
                },
                onFailure = { error ->
                    val message = error.localizedMessage ?: "AI processing failed."
                    Log.e(TAG, "Note $noteId AI processing failed: $message", error)
                    val isNetwork = "network" in message.lowercase() || "unable to resolve" in message.lowercase()
                    if (isNetwork && runAttemptCount < 2) {
                        noteRepo.updateProcessingState(noteId, ProcessingState.NEEDS_NETWORK, message)
                        Result.retry()
                    } else {
                        noteRepo.updateProcessingState(noteId, ProcessingState.FAILED, message)
                        Result.failure()
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Unexpected AI error."
            Log.e(TAG, "Worker crashed for $noteId", e)
            noteRepo.updateProcessingState(noteId, ProcessingState.FAILED, msg)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "MaxAiProcessingWorker"
        const val KEY_NOTE_ID = "note_id"
        const val KEY_FORCE_REGENERATE = "force_regenerate"
    }
}
