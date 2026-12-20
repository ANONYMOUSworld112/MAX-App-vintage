package com.example.services.audio_playback

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.notifications.MaxNotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlaybackUiState(
    val noteId: String? = null,
    val title: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val clipEndMs: Long? = null,
    val clipFinishedCount: Int = 0,
    val errorMessage: String? = null,
)

class AudioPlaybackService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSession? = null
    private var progressJob: Job? = null
    private var currentPath: String? = null
    private var currentNoteId: String? = null
    private var currentTitle: String = ""
    private var currentSpeed: Float = 1f
    private var clipEndMs: Long? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        MaxNotificationChannels.createAll(this)
        mediaSession = MediaSession(this, "MaxAudioPlayback").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = resumePlayback()
                override fun onPause() = pausePlayback()
                override fun onSeekTo(pos: Long) = seekTo(pos)
                override fun onStop() = stopPlayback()
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val noteId = intent.getStringExtra(EXTRA_NOTE_ID) ?: return START_NOT_STICKY
                val path = intent.getStringExtra(EXTRA_AUDIO_PATH) ?: return START_NOT_STICKY
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Voice note"
                val startMs = intent.getLongExtra(EXTRA_START_MS, 0L)
                val endMs = intent.getLongExtra(EXTRA_END_MS, -1L).takeIf { it > 0L }
                playFile(noteId, path, title, startMs, endMs)
            }
            ACTION_PAUSE -> pausePlayback()
            ACTION_RESUME -> resumePlayback()
            ACTION_TOGGLE -> {
                if (mediaPlayer?.isPlaying == true) pausePlayback() else resumePlayback()
            }
            ACTION_SEEK -> seekTo(intent.getLongExtra(EXTRA_SEEK_MS, 0L))
            ACTION_DELTA -> {
                val delta = intent.getLongExtra(EXTRA_DELTA_MS, 0L)
                val current = mediaPlayer?.currentPosition?.toLong() ?: 0L
                seekTo(current + delta)
            }
            ACTION_SPEED -> setSpeed(intent.getFloatExtra(EXTRA_SPEED, 1f))
            ACTION_STOP -> stopPlayback()
        }
        return START_NOT_STICKY
    }

    private fun playFile(noteId: String, path: String, title: String, startMs: Long, endMs: Long?) {
        val file = File(path)
        if (!file.exists()) {
            _playbackState.update { it.copy(errorMessage = "Original audio file not found.", isPlaying = false) }
            return
        }

        // Reuse prepared player for same file when seeking/replaying
        if (currentPath == path && mediaPlayer != null) {
            clipEndMs = endMs
            seekTo(startMs)
            resumePlayback()
            return
        }

        releasePlayer()
        currentPath = path
        currentNoteId = noteId
        currentTitle = title
        clipEndMs = endMs

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(path)
                setOnPreparedListener { player ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && currentSpeed != 1f) {
                        runCatching {
                            player.playbackParams = PlaybackParams().setSpeed(currentSpeed)
                        }
                    }
                    val safeStart = startMs.coerceIn(0L, player.duration.toLong().coerceAtLeast(0L))
                    if (safeStart > 0L) player.seekTo(safeStart.toInt())
                    player.start()
                    updateMetadata(title, player.duration.toLong())
                    updateSessionPlaybackState(true, safeStart)
                    startForeground(MaxNotificationChannels.NOTIF_ID_PLAYBACK, buildNotification(title, true))
                    _playbackState.value = AudioPlaybackUiState(
                        noteId = noteId,
                        title = title,
                        isPlaying = true,
                        positionMs = safeStart,
                        durationMs = player.duration.toLong(),
                        speed = currentSpeed,
                        clipEndMs = endMs,
                        clipFinishedCount = _playbackState.value.clipFinishedCount,
                    )
                    startProgressLoop()
                }
                setOnCompletionListener {
                    progressJob?.cancel()
                    val endPos = it.duration.toLong()
                    _playbackState.update { st ->
                        st.copy(
                            isPlaying = false,
                            positionMs = endPos,
                            clipFinishedCount = if (clipEndMs != null) st.clipFinishedCount + 1 else st.clipFinishedCount,
                        )
                    }
                    clipEndMs = null
                    updateSessionPlaybackState(false, endPos)
                    stopForegroundCompat()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    _playbackState.update { it.copy(isPlaying = false, errorMessage = "Unable to play recording.") }
                    stopForegroundCompat()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaPlayer", e)
            _playbackState.update { it.copy(isPlaying = false, errorMessage = e.localizedMessage ?: "Playback failed.") }
        }
    }

    private fun pausePlayback() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) mp.pause()
        progressJob?.cancel()
        val pos = mp.currentPosition.toLong()
        _playbackState.update { it.copy(isPlaying = false, positionMs = pos) }
        updateSessionPlaybackState(false, pos)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(MaxNotificationChannels.NOTIF_ID_PLAYBACK, buildNotification(currentTitle, false))
    }

    private fun resumePlayback() {
        val mp = mediaPlayer ?: return
        if (!mp.isPlaying) {
            mp.start()
            startForeground(MaxNotificationChannels.NOTIF_ID_PLAYBACK, buildNotification(currentTitle, true))
            val pos = mp.currentPosition.toLong()
            _playbackState.update { it.copy(isPlaying = true, positionMs = pos, errorMessage = null) }
            updateSessionPlaybackState(true, pos)
            startProgressLoop()
        }
    }

    private fun seekTo(targetMs: Long) {
        val mp = mediaPlayer ?: return
        val max = mp.duration.toLong().coerceAtLeast(0L)
        val clamped = targetMs.coerceIn(0L, max)
        mp.seekTo(clamped.toInt())
        _playbackState.update { it.copy(positionMs = clamped) }
        updateSessionPlaybackState(mp.isPlaying, clamped)
    }

    private fun setSpeed(speed: Float) {
        val allowed = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
        currentSpeed = allowed.minByOrNull { kotlin.math.abs(it - speed) } ?: 1f
        val mp = mediaPlayer
        if (mp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val wasPlaying = mp.isPlaying
            runCatching {
                mp.playbackParams = PlaybackParams().setSpeed(currentSpeed)
                if (!wasPlaying) mp.pause()
            }
        }
        _playbackState.update { it.copy(speed = currentSpeed) }
    }

    private fun stopPlayback() {
        progressJob?.cancel()
        releasePlayer()
        currentPath = null
        currentNoteId = null
        clipEndMs = null
        _playbackState.value = AudioPlaybackUiState()
        stopForegroundCompat()
        stopSelf()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                if (!mp.isPlaying) break
                val pos = mp.currentPosition.toLong()
                val endBound = clipEndMs
                if (endBound != null && pos >= endBound) {
                    pausePlayback()
                    clipEndMs = null
                    _playbackState.update { st ->
                        st.copy(clipEndMs = null, clipFinishedCount = st.clipFinishedCount + 1)
                    }
                    break
                }
                _playbackState.update { it.copy(positionMs = pos) }
                delay(120L)
            }
        }
    }

    private fun updateMetadata(title: String, durationMs: Long) {
        mediaSession?.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "MAX Idea Vault")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs)
                .build()
        )
    }

    private fun updateSessionPlaybackState(isPlaying: Boolean, positionMs: Long) {
        val state = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        mediaSession?.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_STOP
                )
                .setState(state, positionMs, currentSpeed)
                .build()
        )
    }

    private fun buildNotification(title: String, isPlaying: Boolean) = run {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 41, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleIntent = Intent(this, AudioPlaybackService::class.java).apply { action = ACTION_TOGGLE }
        val togglePi = PendingIntent.getService(
            this, 42, toggleIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, AudioPlaybackService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this, 43, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        NotificationCompat.Builder(this, MaxNotificationChannels.CHANNEL_PLAYBACK)
            .setSmallIcon(R.drawable.ic_tile_record)
            .setContentTitle(title)
            .setContentText(if (isPlaying) "Playing original recording" else "Paused")
            .setContentIntent(openPi)
            .setOngoing(isPlaying)
            .setSilent(true)
            .addAction(0, if (isPlaying) getString(R.string.action_pause) else "Play", togglePi)
            .addAction(0, getString(R.string.action_stop), stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun releasePlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onDestroy() {
        progressJob?.cancel()
        releasePlayer()
        mediaSession?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AudioPlaybackService"
        const val ACTION_PLAY = "com.example.playback.PLAY"
        const val ACTION_PAUSE = "com.example.playback.PAUSE"
        const val ACTION_RESUME = "com.example.playback.RESUME"
        const val ACTION_TOGGLE = "com.example.playback.TOGGLE"
        const val ACTION_SEEK = "com.example.playback.SEEK"
        const val ACTION_DELTA = "com.example.playback.DELTA"
        const val ACTION_SPEED = "com.example.playback.SPEED"
        const val ACTION_STOP = "com.example.playback.STOP"

        const val EXTRA_NOTE_ID = "note_id"
        const val EXTRA_AUDIO_PATH = "audio_path"
        const val EXTRA_TITLE = "title"
        const val EXTRA_START_MS = "start_ms"
        const val EXTRA_END_MS = "end_ms"
        const val EXTRA_SEEK_MS = "seek_ms"
        const val EXTRA_DELTA_MS = "delta_ms"
        const val EXTRA_SPEED = "speed"

        private val _playbackState = MutableStateFlow(AudioPlaybackUiState())
        val playbackState: StateFlow<AudioPlaybackUiState> = _playbackState.asStateFlow()

        fun play(
            context: Context,
            noteId: String,
            audioPath: String,
            title: String,
            startMs: Long = 0L,
            endMs: Long? = null,
        ) {
            val intent = Intent(context, AudioPlaybackService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_NOTE_ID, noteId)
                putExtra(EXTRA_AUDIO_PATH, audioPath)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_START_MS, startMs)
                putExtra(EXTRA_END_MS, endMs ?: -1L)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun toggle(context: Context) {
            context.startService(Intent(context, AudioPlaybackService::class.java).apply { action = ACTION_TOGGLE })
        }

        fun pause(context: Context) {
            context.startService(Intent(context, AudioPlaybackService::class.java).apply { action = ACTION_PAUSE })
        }

        fun seekTo(context: Context, positionMs: Long) {
            context.startService(Intent(context, AudioPlaybackService::class.java).apply {
                action = ACTION_SEEK
                putExtra(EXTRA_SEEK_MS, positionMs)
            })
        }

        fun seekDelta(context: Context, deltaMs: Long) {
            context.startService(Intent(context, AudioPlaybackService::class.java).apply {
                action = ACTION_DELTA
                putExtra(EXTRA_DELTA_MS, deltaMs)
            })
        }

        fun setSpeed(context: Context, speed: Float) {
            context.startService(Intent(context, AudioPlaybackService::class.java).apply {
                action = ACTION_SPEED
                putExtra(EXTRA_SPEED, speed)
            })
        }

        fun stop(context: Context) {
            context.startService(Intent(context, AudioPlaybackService::class.java).apply { action = ACTION_STOP })
        }
    }
}
