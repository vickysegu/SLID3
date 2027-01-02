package com.vickysegu.slid3.data

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.graphics.asImageBitmap
import com.vickysegu.slid3.model.MediaTrackState
import com.vickysegu.slid3.service.Slid3NotificationListenerService

/**
 * Real Android MediaSession + AudioManager bridge for SLID3 MiniDisc Player.
 * - Reads active media metadata & playback state when Notification Listener access is granted.
 * - Controls Play/Pause, Next, Previous via active MediaController, with automatic fallback to
 *   AudioManager.dispatchMediaKeyEvent so controls work even without Notification Access.
 */
class MediaControlManager(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val listenerComponent =
        ComponentName(context, Slid3NotificationListenerService::class.java)

    private fun getActiveController(): MediaController? = runCatching {
        val sessions = mediaSessionManager.getActiveSessions(listenerComponent)
        sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
    }.getOrNull()

    fun readCurrentTrack(): MediaTrackState {
        val ctrl = getActiveController()
        if (ctrl == null) {
            return MediaTrackState(
                title = "Siap Putar Musik",
                artist = "Buka Spotify / YouTube Music",
                isPlaying = audioManager.isMusicActive,
                progressFraction = 0f,
                hasActiveSession = false
            )
        }
        val meta = ctrl.metadata
        val pb = ctrl.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Sedang Memutar"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
            ?: ctrl.packageName.substringAfterLast('.').uppercase()
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val pos = pb?.position?.coerceAtLeast(0L) ?: 0L
        val progress = if (duration > 0L) (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
        val artBmp = runCatching {
            (meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART))?.asImageBitmap()
        }.getOrNull()
        val playing = pb?.state == PlaybackState.STATE_PLAYING

        return MediaTrackState(
            title = title,
            artist = artist,
            isPlaying = playing,
            progressFraction = progress,
            positionMs = pos,
            durationMs = duration,
            albumArt = artBmp,
            packageName = ctrl.packageName,
            hasActiveSession = true
        )
    }

    fun seekTo(positionMs: Long) {
        val ctrl = getActiveController() ?: return
        runCatching { ctrl.transportControls.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    fun togglePlayPause() {
        val ctrl = getActiveController()
        if (ctrl != null) {
            runCatching {
                if (ctrl.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    ctrl.transportControls.pause()
                } else {
                    ctrl.transportControls.play()
                }
                return
            }
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun nextTrack() {
        val ctrl = getActiveController()
        if (ctrl != null) {
            runCatching {
                ctrl.transportControls.skipToNext()
                return
            }
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun prevTrack() {
        val ctrl = getActiveController()
        if (ctrl != null) {
            runCatching {
                ctrl.transportControls.skipToPrevious()
                return
            }
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    private fun dispatchMediaKey(keyCode: Int) {
        runCatching {
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
