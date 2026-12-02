package com.aarush.monofocus.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FocusAudioState(
    val trackUri: String? = null,
    val trackName: String? = null,
    val isPlaying: Boolean = false,
    val isLooping: Boolean = true,
    val pauseOnBreak: Boolean = true,
    val volume: Float = 0.75f
)

object FocusAudioManager {

    private const val PREFS_NAME = "focus_audio_prefs"
    private const val KEY_TRACK_URI = "track_uri"
    private const val KEY_TRACK_NAME = "track_name"
    private const val KEY_IS_LOOPING = "is_looping"
    private const val KEY_PAUSE_ON_BREAK = "pause_on_break"
    private const val KEY_VOLUME = "volume"

    private val lock = Any()
    private val _state = MutableStateFlow(FocusAudioState())
    val state: StateFlow<FocusAudioState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var loadedUri: String? = null

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedUri = prefs.getString(KEY_TRACK_URI, null)
        val savedName = prefs.getString(KEY_TRACK_NAME, null)
        val savedLooping = prefs.getBoolean(KEY_IS_LOOPING, true)
        val savedPauseOnBreak = prefs.getBoolean(KEY_PAUSE_ON_BREAK, true)
        val savedVolume = prefs.getFloat(KEY_VOLUME, 0.75f).coerceIn(0f, 1f)

        synchronized(lock) {
            val currentlyPlaying = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
            _state.value = FocusAudioState(
                trackUri = savedUri,
                trackName = savedName,
                isPlaying = currentlyPlaying,
                isLooping = savedLooping,
                pauseOnBreak = savedPauseOnBreak,
                volume = savedVolume
            )
        }
    }

    fun setTrack(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        try {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Some document providers do not support persistable permissions.
        }

        val displayName = resolveDisplayName(appContext, uri)
        val uriString = uri.toString()

        synchronized(lock) {
            releasePlayerLocked()
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TRACK_URI, uriString)
                .putString(KEY_TRACK_NAME, displayName)
                .apply()

            _state.update {
                it.copy(
                    trackUri = uriString,
                    trackName = displayName,
                    isPlaying = false
                )
            }
        }
    }

    fun clearTrack(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            releasePlayerLocked()
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_TRACK_URI)
                .remove(KEY_TRACK_NAME)
                .apply()

            _state.update {
                it.copy(
                    trackUri = null,
                    trackName = null,
                    isPlaying = false
                )
            }
        }
    }

    fun play(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            val current = _state.value
            val uriString = current.trackUri ?: return
            val existing = mediaPlayer

            if (existing != null && loadedUri == uriString) {
                try {
                    if (existing.isPlaying) return
                    existing.isLooping = current.isLooping
                    existing.setVolume(current.volume, current.volume)
                    existing.start()
                    _state.update { it.copy(isPlaying = true) }
                    return
                } catch (_: Exception) {
                    releasePlayerLocked()
                }
            } else {
                releasePlayerLocked()
            }

            val player = MediaPlayer()
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                player.setDataSource(appContext, Uri.parse(uriString))
                player.isLooping = current.isLooping
                player.setVolume(current.volume, current.volume)

                player.setOnCompletionListener { mp ->
                    synchronized(lock) {
                        if (mp === mediaPlayer && !_state.value.isLooping) {
                            _state.update { it.copy(isPlaying = false) }
                        }
                    }
                }
                player.setOnErrorListener { mp, _, _ ->
                    synchronized(lock) {
                        if (mp === mediaPlayer) {
                            releasePlayerLocked()
                            _state.update { it.copy(isPlaying = false) }
                        } else {
                            runCatching { mp.release() }
                        }
                    }
                    true
                }

                player.prepare()
                player.start()
                mediaPlayer = player
                loadedUri = uriString
                _state.update { it.copy(isPlaying = true) }
            } catch (_: Exception) {
                runCatching { player.release() }
                mediaPlayer = null
                loadedUri = null
                _state.update { it.copy(isPlaying = false) }
            }
        }
    }

    fun pause() {
        synchronized(lock) {
            val player = mediaPlayer ?: return
            try {
                if (player.isPlaying) {
                    player.pause()
                }
            } catch (_: Exception) {
                releasePlayerLocked()
            }
            _state.update { it.copy(isPlaying = false) }
        }
    }

    fun stop() {
        synchronized(lock) {
            releasePlayerLocked()
            _state.update { it.copy(isPlaying = false) }
        }
    }

    fun onFocusPhaseChanged(context: Context, isRunning: Boolean, isBreak: Boolean) {
        if (!isRunning) {
            stop()
            return
        }

        val current = _state.value
        if (current.trackUri == null) return

        if (isBreak) {
            if (current.pauseOnBreak) {
                pause()
            } else if (!current.isPlaying) {
                play(context)
            }
        } else {
            play(context)
        }
    }

    fun setLooping(context: Context, looping: Boolean) {
        val appContext = context.applicationContext
        synchronized(lock) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_IS_LOOPING, looping)
                .apply()

            runCatching { mediaPlayer?.isLooping = looping }
            _state.update { it.copy(isLooping = looping) }
        }
    }

    fun setPauseOnBreak(context: Context, pause: Boolean) {
        val appContext = context.applicationContext
        synchronized(lock) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PAUSE_ON_BREAK, pause)
                .apply()

            _state.update { it.copy(pauseOnBreak = pause) }
        }
    }

    fun setVolume(context: Context, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val appContext = context.applicationContext
        synchronized(lock) {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_VOLUME, clamped)
                .apply()

            runCatching { mediaPlayer?.setVolume(clamped, clamped) }
            _state.update { it.copy(volume = clamped) }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    val name = cursor.getString(nameIndex)
                    if (!name.isNullOrBlank()) return name
                }
            }
        } catch (_: Exception) {
            // Fall back to URI segment when provider query fails.
        }
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
            ?: "Custom Audio"
    }

    private fun releasePlayerLocked() {
        val player = mediaPlayer
        mediaPlayer = null
        loadedUri = null
        if (player != null) {
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }
}
