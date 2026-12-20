package com.cinetv.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.cinetv.app.core.VideoSelector
import com.cinetv.app.data.ArchiveClient
import com.cinetv.app.data.Prefs
import com.cinetv.app.ui.StatusView
import java.util.concurrent.Executors
import java.util.concurrent.Future

/**
 * Reproductor a pantalla completa.
 * El reproductor se crea en onStart y se libera en onStop.
 */
@OptIn(markerClass = [UnstableApi::class])
class PlayerActivity : BaseActivity() {

    private lateinit var movieId: String
    private lateinit var prefs: Prefs
    private lateinit var playerView: PlayerView
    private lateinit var status: StatusView

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var request: Future<*>? = null
    private var generation = 0

    private var player: ExoPlayer? = null
    private var urls: List<String> = emptyList()
    private var urlIndex = 0
    private var resumeOnReturn = false
    private var lastBack = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra(EXTRA_ID)
        if (id == null) {
            finish()
            return
        }
        movieId = id
        prefs = Prefs(this)
        setContentView(R.layout.activity_player)
        playerView = findViewById(R.id.playerView)
        status = StatusView(this, onRetry = { load() }, onBack = { finish() })
    }

    override fun onStart() {
        super.onStart()
        if (::movieId.isInitialized) load()
    }

    override fun onPause() {
        player?.let {
            resumeOnReturn = it.playWhenReady
            it.pause()
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (resumeOnReturn) player?.play()
    }

    override fun onStop() {
        generation++            // invalida respuestas pendientes
        request?.cancel(true)
        releasePlayer()
        super.onStop()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    /** Consulta los archivos del ítem y comienza la reproducción. */
    private fun load() {
        releasePlayer()
        if (!isOnline()) {
            status.showError(R.string.error_offline)
            return
        }
        status.showLoading()
        val current = ++generation
        request?.cancel(true)
        request = executor.submit {
            val result = runCatching { ArchiveClient.videoUrls(movieId) }
            main.post {
                if (current != generation) return@post
                val found = result.getOrNull()
                if (found.isNullOrEmpty()) {
                    status.showError(R.string.error_load)
                } else {
                    urls = found
                    urlIndex = 0
                    startPlayer()
                }
            }
        }
    }

    private fun startPlayer() {
        val newPlayer = ExoPlayer.Builder(this)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(30_000)
            .build()
        newPlayer.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            /* handleAudioFocus= */ true
        )
        newPlayer.addListener(listener)
        newPlayer.setMediaItem(MediaItem.fromUri(urls[urlIndex]), prefs.position(movieId))
        newPlayer.playWhenReady = true
        newPlayer.prepare()
        player = newPlayer
        playerView.player = newPlayer
    }

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                prefs.lastMovieId = movieId
                if (status.isVisible) {
                    status.hide()
                    playerView.requestFocus()
                }
            } else if (playbackState == Player.STATE_ENDED) {
                finish()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            // Evita el protector de pantalla solo mientras se reproduce.
            if (isPlaying) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            savePosition()
            // Prueba la siguiente versión del archivo antes de mostrar el error.
            if (urlIndex < urls.lastIndex && isOnline()) {
                urlIndex++
                val position = prefs.position(movieId)
                player?.apply {
                    setMediaItem(MediaItem.fromUri(urls[urlIndex]), position)
                    prepare()
                }
            } else {
                val message =
                    if (isOnline()) R.string.error_playback else R.string.error_offline
                releasePlayer()
                status.showError(message)
            }
        }
    }

    private fun savePosition() {
        val active = player ?: return
        // Si todavía no cargó, no se pisa la posición guardada.
        val duration = active.duration
        if (duration == C.TIME_UNSET) return
        prefs.savePosition(
            movieId,
            VideoSelector.resumePosition(active.currentPosition, duration)
        )
    }

    private fun releasePlayer() {
        val active = player ?: return
        savePosition()
        active.removeListener(listener)
        active.release()
        player = null
        if (::playerView.isInitialized) playerView.player = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /**
     * Las flechas, OK y las teclas multimedia las gestiona PlayerView.
     * Atrás y las pantallas de carga o error siguen el flujo normal.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK && !status.isVisible && player != null) {
            if (playerView.dispatchKeyEvent(event)) return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** Atrás: oculta los controles; con ellos ocultos, pide confirmar la salida. */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (status.isVisible || player == null) {
            finish()
            return
        }
        if (playerView.isControllerFullyVisible) {
            playerView.hideController()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastBack < 2500) {
            finish()
        } else {
            lastBack = now
            Toast.makeText(this, R.string.press_back_stop, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val EXTRA_ID = "movie_id"

        fun intent(context: Context, movieId: String): Intent =
            Intent(context, PlayerActivity::class.java).putExtra(EXTRA_ID, movieId)
    }
}
