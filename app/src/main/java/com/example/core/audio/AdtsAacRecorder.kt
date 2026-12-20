package com.example.core.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaRecorder
import android.util.Log
import com.example.core.common.MaxConstants
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Native AAC-LC ADTS recorder (16 kHz, mono, 32 kbps CBR) per spec C4.
 * ADTS streaming frames remain playable even if the process is killed mid-recording,
 * and constant bitrate ensures accurate millisecond seeking.
 */
class AdtsAacRecorder(
    private val outputFile: File,
    private val onAmplitude: (Float) -> Unit,
    private val onElapsedMs: (Long) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val isRecording = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private var workerThread: Thread? = null

    @Volatile
    private var elapsedActiveMs: Long = 0L

    fun getElapsedMs(): Long = elapsedActiveMs

    fun start(): Boolean {
        if (isRecording.get()) return true
        isRecording.set(true)
        isPaused.set(false)
        elapsedActiveMs = 0L

        val thread = Thread({ runEncodingLoop() }, "max-adts-recorder")
        workerThread = thread
        thread.start()
        return true
    }

    fun pause() {
        isPaused.set(true)
    }

    fun resume() {
        isPaused.set(false)
    }

    fun isPaused(): Boolean = isPaused.get()

    fun stop(): Long {
        isRecording.set(false)
        isPaused.set(false)
        runCatching { workerThread?.join(2_500L) }
        workerThread = null
        return elapsedActiveMs
    }

    @SuppressLint("MissingPermission")
    private fun runEncodingLoop() {
        var audioRecord: AudioRecord? = null
        var codec: MediaCodec? = null
        var outputStream: BufferedOutputStream? = null

        try {
            val sampleRate = MaxConstants.AUDIO_SAMPLE_RATE_HZ
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val pcmEncoding = AudioFormat.ENCODING_PCM_16BIT
            val minBufSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, pcmEncoding)
                .coerceAtLeast(sampleRate / 10 * 2)

            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                pcmEncoding,
                minBufSize * 2,
            )

            if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                isRecording.set(false)
                onError("Microphone is busy or unavailable.")
                return
            }

            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRate,
                MaxConstants.AUDIO_CHANNEL_COUNT,
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, MaxConstants.AUDIO_BITRATE_BPS)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, minBufSize * 2)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            outputStream = BufferedOutputStream(FileOutputStream(outputFile), 8_192)
            val bufferInfo = MediaCodec.BufferInfo()
            val pcmBuffer = ByteArray(2_048)
            var lastActiveTickMs = System.currentTimeMillis()
            var presentationTimeUs = 0L
            var lastUiPushMs = 0L
            var flushCounter = 0

            audioRecord.startRecording()

            while (isRecording.get()) {
                val nowMs = System.currentTimeMillis()
                if (isPaused.get()) {
                    lastActiveTickMs = nowMs
                    Thread.sleep(40L)
                    continue
                }

                val readBytes = audioRecord.read(pcmBuffer, 0, pcmBuffer.size)
                if (readBytes > 0) {
                    val deltaMs = (nowMs - lastActiveTickMs).coerceIn(0L, 500L)
                    elapsedActiveMs += deltaMs
                    lastActiveTickMs = nowMs

                    // Push amplitude and timer at ~15 Hz to protect UI frame budget
                    if (nowMs - lastUiPushMs >= 65L) {
                        onAmplitude(calculateNormalizedRms(pcmBuffer, readBytes))
                        onElapsedMs(elapsedActiveMs)
                        lastUiPushMs = nowMs
                    }

                    val inputIndex = codec.dequeueInputBuffer(10_000L)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                        inputBuffer?.clear()
                        inputBuffer?.put(pcmBuffer, 0, readBytes)
                        codec.queueInputBuffer(inputIndex, 0, readBytes, presentationTimeUs, 0)
                        presentationTimeUs += (readBytes * 1_000_000L) / (sampleRate * 2L)
                    }

                    drainEncoder(codec, bufferInfo, outputStream, endOfStream = false)
                    flushCounter++
                    if (flushCounter >= 25) {
                        outputStream.flush()
                        flushCounter = 0
                    }
                } else if (readBytes < 0) {
                    Log.w(TAG, "AudioRecord.read returned error: $readBytes")
                }
            }

            // Signal end-of-stream and drain final ADTS frames
            val inputIndex = codec.dequeueInputBuffer(20_000L)
            if (inputIndex >= 0) {
                codec.queueInputBuffer(inputIndex, 0, 0, presentationTimeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
            drainEncoder(codec, bufferInfo, outputStream, endOfStream = true)
            outputStream.flush()
            onElapsedMs(elapsedActiveMs)
        } catch (e: Exception) {
            Log.e(TAG, "ADTS recording failure", e)
            onError(e.localizedMessage ?: "Recording interrupted.")
        } finally {
            isRecording.set(false)
            runCatching { audioRecord?.stop() }
            runCatching { audioRecord?.release() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { outputStream?.close() }
        }
    }

    private fun drainEncoder(
        codec: MediaCodec,
        bufferInfo: MediaCodec.BufferInfo,
        outputStream: BufferedOutputStream,
        endOfStream: Boolean,
    ) {
        var attempts = 0
        while (attempts < if (endOfStream) 30 else 8) {
            val outIndex = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
            if (outIndex >= 0) {
                val outBuffer = codec.getOutputBuffer(outIndex)
                if (outBuffer != null && bufferInfo.size > 0 &&
                    (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                ) {
                    val packetSize = bufferInfo.size + ADTS_HEADER_SIZE
                    val packet = ByteArray(packetSize)
                    writeAdtsHeader(packet, packetSize)
                    outBuffer.position(bufferInfo.offset)
                    outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                    outBuffer.get(packet, ADTS_HEADER_SIZE, bufferInfo.size)
                    outputStream.write(packet)
                }
                codec.releaseOutputBuffer(outIndex, false)
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
            } else if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) break
                attempts++
            } else {
                attempts++
            }
        }
    }

    /**
     * Prepends a 7-byte ADTS header for AAC-LC (profile=2), 16 kHz (freqIdx=8), mono (chanCfg=1).
     */
    private fun writeAdtsHeader(packet: ByteArray, packetLen: Int) {
        val profile = 2 // AAC LC
        val freqIdx = 8 // 16000 Hz
        val chanCfg = 1 // Mono
        packet[0] = 0xFF.toByte()
        packet[1] = 0xF9.toByte()
        packet[2] = (((profile - 1) shl 6) + (freqIdx shl 2) + (chanCfg shr 2)).toByte()
        packet[3] = (((chanCfg and 3) shl 6) + (packetLen shr 11)).toByte()
        packet[4] = ((packetLen and 0x7FF) shr 3).toByte()
        packet[5] = (((packetLen and 7) shl 5) + 0x1F).toByte()
        packet[6] = 0xFC.toByte()
    }

    private fun calculateNormalizedRms(pcm: ByteArray, length: Int): Float {
        var sum = 0.0
        val sampleCount = length / 2
        if (sampleCount == 0) return 0f
        var i = 0
        while (i + 1 < length) {
            val low = pcm[i].toInt() and 0xFF
            val high = pcm[i + 1].toInt()
            val sample = (high shl 8) or low
            val norm = sample / 32768.0
            sum += norm * norm
            i += 2
        }
        val rms = sqrt(sum / sampleCount).toFloat()
        return (rms * 3.8f).coerceIn(0.04f, 1f)
    }

    companion object {
        private const val TAG = "AdtsAacRecorder"
        private const val ADTS_HEADER_SIZE = 7
    }
}
