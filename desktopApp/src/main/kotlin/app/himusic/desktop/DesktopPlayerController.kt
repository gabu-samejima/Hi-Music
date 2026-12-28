package app.himusic.desktop

import app.himusic.core.data.db.LibraryRepository
import app.himusic.core.data.player.PlaybackState
import app.himusic.core.data.player.PlaybackTrack
import app.himusic.core.data.player.PlayerController
import app.himusic.providers.innertube.Innertube
import app.himusic.providers.innertube.models.bodies.PlayerBody
import app.himusic.providers.innertube.requests.player
import app.himusic.providers.innertube.utils.NewPipeExtractorHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter

enum class QueueModeToggle {
    Shuffle,
    Repeat
}

/**
 * Desktop [PlayerController] backed by Innertube/NewPipeExtractor stream resolution
 * and VLCJ (`libvlc`) audio playback.
 */
class DesktopPlayerController(
    private val libraryRepository: LibraryRepository
) : PlayerController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatEnabled = MutableStateFlow(false)
    val repeatEnabled: StateFlow<Boolean> = _repeatEnabled.asStateFlow()

    private var playJob: Job? = null
    private var factory: MediaPlayerFactory? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vlcInitError: String? = null

    private fun ensurePlayer(): MediaPlayer? {
        mediaPlayer?.let { return it }
        if (vlcInitError != null) return null

        return runCatching {
            val createdFactory = MediaPlayerFactory("--no-video")
            val player = createdFactory.mediaPlayers().newMediaPlayer()
            player.events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
                override fun playing(mediaPlayer: MediaPlayer) {
                    _state.update { it.copy(isPlaying = true, isBuffering = false, error = null) }
                }

                override fun paused(mediaPlayer: MediaPlayer) {
                    _state.update { it.copy(isPlaying = false) }
                }

                override fun stopped(mediaPlayer: MediaPlayer) {
                    _state.update { it.copy(isPlaying = false, isBuffering = false) }
                }

                override fun timeChanged(mediaPlayer: MediaPlayer, newTime: Long) {
                    _state.update { it.copy(positionMs = newTime) }
                }

                override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
                    _state.update { it.copy(durationMs = newLength) }
                }

                override fun finished(mediaPlayer: MediaPlayer) {
                    next()
                }

                override fun error(mediaPlayer: MediaPlayer) {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            error = "Playback failed for current track"
                        )
                    }
                }
            })
            factory = createdFactory
            mediaPlayer = player
            player
        }.getOrElse { err ->
            vlcInitError = "VLC (libvlc) not found. Install VLC to enable desktop audio playback. (${err.message})"
            null
        }
    }

    override fun play(track: PlaybackTrack) {
        playQueue(listOf(track), 0)
    }

    override fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val index = startIndex.coerceIn(tracks.indices)
        val track = tracks[index]

        playJob?.cancel()
        _state.update {
            it.copy(
                currentTrack = track,
                queue = tracks,
                currentIndex = index,
                isBuffering = true,
                positionMs = 0L,
                durationMs = 0L,
                error = null
            )
        }

        playJob = scope.launch {
            libraryRepository.recordPlay(track)
            val streamUrl = track.streamUrl ?: resolveStreamUrl(track.id)
            if (streamUrl == null) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        error = "Could not resolve audio stream for ${track.title}"
                    )
                }
                return@launch
            }

            val player = ensurePlayer()
            if (player == null) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        error = vlcInitError ?: "Audio backend unavailable"
                    )
                }
                return@launch
            }

            player.media().play(streamUrl)
        }
    }

    private suspend fun resolveStreamUrl(videoId: String): String? {
        val body = Innertube.player(PlayerBody(videoId = videoId))?.getOrNull()
        val directUrl = body?.streamingData?.highestQualityFormat?.url
        if (directUrl != null) return directUrl

        return runCatching {
            NewPipeExtractorHelper.extractAudioStream(videoId)?.url
        }.getOrNull()
    }

    override fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (player.status().isPlaying) {
            player.controls().pause()
        } else {
            player.controls().play()
        }
    }

    override fun seekTo(positionMs: Long) {
        mediaPlayer?.controls()?.setTime(positionMs)
        _state.update { it.copy(positionMs = positionMs) }
    }

    fun toggleQueueMode(toggle: QueueModeToggle) {
        when (toggle) {
            QueueModeToggle.Shuffle -> _shuffleEnabled.update { !it }
            QueueModeToggle.Repeat -> _repeatEnabled.update { !it }
        }
    }

    override fun next() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        if (_shuffleEnabled.value && current.queue.size > 1) {
            val nextIndex = (current.queue.indices - current.currentIndex).random()
            playQueue(current.queue, nextIndex)
            return
        }
        val nextIndex = current.currentIndex + 1
        if (nextIndex < current.queue.size) {
            playQueue(current.queue, nextIndex)
        } else if (_repeatEnabled.value) {
            playQueue(current.queue, 0)
        } else {
            stop()
        }
    }

    override fun previous() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        if (current.positionMs > 3000L) {
            seekTo(0L)
            return
        }
        val prevIndex = (current.currentIndex - 1).coerceAtLeast(0)
        playQueue(current.queue, prevIndex)
    }

    override fun stop() {
        playJob?.cancel()
        mediaPlayer?.controls()?.stop()
        _state.update { it.copy(isPlaying = false, isBuffering = false, positionMs = 0L) }
    }

    override fun release() {
        playJob?.cancel()
        scope.cancel()
        runCatching { mediaPlayer?.release() }
        runCatching { factory?.release() }
        mediaPlayer = null
        factory = null
    }
}
