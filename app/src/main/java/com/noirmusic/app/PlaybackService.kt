package com.noirmusic.app

import android.app.PendingIntent
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import android.os.Bundle
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private var player: ExoPlayer? = null
    private lateinit var store: Store
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())

    private val saveTicker = object : Runnable {
        override fun run() {
            saveState()
            if (player?.isPlaying == true) handler.postDelayed(this, 5000)
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == Store.K_SKIP) player?.skipSilenceEnabled = store.skipSilence
        if (key == "favorites") refreshLayout()
        if (key == "language") { Lang.set(store.language); refreshLayout() }
    }

    private val cmdFav = SessionCommand("noir.fav", Bundle.EMPTY)
    private val cmdMode = SessionCommand("noir.mode", Bundle.EMPTY)

    private fun buildLayout(): List<CommandButton> {
        val p = player ?: return emptyList()
        val id = p.currentMediaItem?.mediaId?.toLongOrNull()
        val fav = id != null && id in store.favorites
        val fb = CommandButton.Builder(CommandButton.ICON_UNDEFINED).setCustomIconResId(if (fav) R.drawable.ic_nt_heart else R.drawable.ic_nt_heart_outline)
            .setDisplayName(if (fav) tr("Remove from favorites") else tr("Add to favorites")).setSessionCommand(cmdFav).build()
        val (icon, name) = when {
            p.shuffleModeEnabled -> R.drawable.ic_nt_shuffle to tr("Shuffle")
            p.repeatMode == Player.REPEAT_MODE_ONE -> R.drawable.ic_nt_repeat_one to tr("Repeat one")
            else -> R.drawable.ic_nt_repeat to tr("Repeat all")
        }
        val mb = CommandButton.Builder(CommandButton.ICON_UNDEFINED).setCustomIconResId(icon).setDisplayName(name).setSessionCommand(cmdMode).build()
        return listOf(mb, fb)
    }

    private fun refreshLayout() { session?.setCustomLayout(buildLayout()) }

    private val callback = object : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            val cmds = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                .add(cmdFav).add(cmdMode).build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(cmds)
                .setCustomLayout(ImmutableList.copyOf(buildLayout()))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle
        ): ListenableFuture<SessionResult> {
            val p = player ?: return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_UNKNOWN))
            when (customCommand.customAction) {
                "noir.fav" -> p.currentMediaItem?.mediaId?.toLongOrNull()?.let { id ->
                    val f = store.favorites
                    store.favorites = if (id in f) f - id else f + id
                }
                "noir.mode" -> when {
                    p.shuffleModeEnabled -> { p.shuffleModeEnabled = false; p.repeatMode = Player.REPEAT_MODE_ALL }
                    p.repeatMode == Player.REPEAT_MODE_ONE -> { p.repeatMode = Player.REPEAT_MODE_ALL; p.shuffleModeEnabled = true }
                    else -> { p.shuffleModeEnabled = false; p.repeatMode = Player.REPEAT_MODE_ONE }
                }
            }
            refreshLayout()
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        Lang.init(this)
        // Remove the stock channel created by older versions so only our localised channel remains.
        runCatching {
            (getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).deleteNotificationChannel("default_channel_id")
        }
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exo.skipSilenceEnabled = store.skipSilence
        player = exo
        SleepTimer.player = exo
        AudioFx.attach(this, exo.audioSessionId)

        exo.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioFx.attach(this@PlaybackService, audioSessionId)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                saveState()
                refreshLayout()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = refreshLayout()
            override fun onRepeatModeChanged(repeatMode: Int) = refreshLayout()

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) = saveState()

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                saveState()
                handler.removeCallbacks(saveTicker)
                if (isPlaying) handler.postDelayed(saveTicker, 5000)
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                    SleepTimer.onEndOfTrackReached()
                }
            }
        })

        val activityIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        session = MediaSession.Builder(this, exo).setSessionActivity(activityIntent).setCallback(callback).build()
        setMediaNotificationProvider(NoirNotificationProvider(this))
        store.sp.registerOnSharedPreferenceChangeListener(prefListener)
    }

    private fun saveState() {
        val p = player ?: return
        if (p.mediaItemCount == 0) return
        val ids = (0 until p.mediaItemCount).mapNotNull { p.getMediaItemAt(it).mediaId.toLongOrNull() }
        store.lastQueue = ids
        store.lastCurrentId = p.currentMediaItem?.mediaId?.toLongOrNull() ?: -1L
        store.lastPosition = p.currentPosition.coerceAtLeast(0)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        saveState()
        handler.removeCallbacksAndMessages(null)
        store.sp.unregisterOnSharedPreferenceChangeListener(prefListener)
        SleepTimer.cancel()
        SleepTimer.player = null
        AudioFx.release()
        scope.cancel()
        session?.run { player.release(); release() }
        session = null
        player = null
        super.onDestroy()
    }
}
