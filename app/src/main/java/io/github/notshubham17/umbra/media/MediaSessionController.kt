package io.github.notshubham17.umbra.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.util.LruCache
import io.github.notshubham17.umbra.core.IslandActivity

/**
 * Pure callback-driven MediaSession integration:
 * - Zero polling of media applications.
 * - Zero microphone / audio recording permission (waveform animates strictly from playback state).
 * - RAM-adaptive bounded LRU cache for album artwork.
 */
class MediaSessionController(
    private val context: Context,
    private val listenerComponent: ComponentName,
    private val onMediaChanged: (IslandActivity.Music?) -> Unit
) {
    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val artworkCache = LruCache<String, Bitmap>(8)

    private var activeController: MediaController? = null
    private var isRegistered = false

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindPreferredController(controllers.orEmpty())
    }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishState()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishState()
        override fun onSessionDestroyed() {
            activeController = null
            onMediaChanged(null)
        }
    }

    fun resizeArtworkCache(maxEntries: Int) {
        artworkCache.resize(maxEntries.coerceIn(2, 16))
    }

    fun trimMemory() {
        artworkCache.evictAll()
    }

    fun getArtwork(key: String?): Bitmap? = if (key != null) artworkCache.get(key) else null

    fun start(): Boolean {
        if (isRegistered) return true
        return runCatching {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent)
            isRegistered = true
            bindPreferredController(sessionManager.getActiveSessions(listenerComponent))
            true
        }.getOrDefault(false)
    }

    fun stop() {
        activeController?.unregisterCallback(callback)
        activeController = null
        if (isRegistered) {
            runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsListener) }
            isRegistered = false
        }
        artworkCache.evictAll()
    }

    fun togglePlayPause() {
        val c = activeController ?: return
        val state = c.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun openActiveMediaApp() {
        val c = activeController ?: return
        val pi = c.sessionActivity
        if (pi != null) {
            runCatching { pi.send() }
            return
        }
        val launch = context.packageManager.getLaunchIntentForPackage(c.packageName) ?: return
        launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(launch) }
    }

    private fun bindPreferredController(controllers: List<MediaController>) {
        val chosen = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull {
                val st = it.playbackState?.state
                st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
            }

        if (chosen?.sessionToken == activeController?.sessionToken) {
            publishState()
            return
        }

        activeController?.unregisterCallback(callback)
        activeController = chosen
        chosen?.registerCallback(callback)
        publishState()
    }

    private fun publishState() {
        val c = activeController
        if (c == null) {
            onMediaChanged(null)
            return
        }
        val playback = c.playbackState
        val state = playback?.state ?: PlaybackState.STATE_NONE
        if (state == PlaybackState.STATE_STOPPED || state == PlaybackState.STATE_NONE) {
            onMediaChanged(null)
            return
        }

        val metadata = c.metadata ?: return
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val actions = playback?.actions ?: 0L

        val artworkKey = "${c.packageName}:$title:$album"
        if (artworkCache.get(artworkKey) == null) {
            val bmp = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            if (bmp != null) {
                artworkCache.put(artworkKey, downsample(bmp, 192))
            }
        }

        val appLabel = runCatching {
            val info = context.packageManager.getApplicationInfo(c.packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(c.packageName.substringAfterLast('.'))

        onMediaChanged(
            IslandActivity.Music(
                id = "music:${c.packageName}",
                packageName = c.packageName,
                appLabel = appLabel,
                title = title,
                artist = artist,
                album = album,
                isPlaying = state == PlaybackState.STATE_PLAYING,
                positionMs = (playback?.position ?: 0L).coerceAtLeast(0L),
                durationMs = duration,
                lastPositionUpdateElapsedMs = playback?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
                playbackSpeed = (playback?.playbackSpeed ?: 1f).takeIf { it > 0f } ?: 1f,
                canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L && duration > 0L,
                canSkipNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
                canSkipPrevious = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
                artworkKey = artworkKey,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    private fun downsample(src: Bitmap, maxDim: Int): Bitmap {
        if (src.width <= maxDim && src.height <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(src.width, src.height).toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
