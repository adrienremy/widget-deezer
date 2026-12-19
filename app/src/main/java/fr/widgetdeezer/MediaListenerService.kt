package fr.widgetdeezer

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Service lancé par le système (accès aux notifications). Il suit la session
 * média de Deezer et met le widget à jour à chaque changement.
 */
class MediaListenerService : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var msm: MediaSessionManager? = null
    private var current: MediaController? = null
    private var pending: Job? = null

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { refresh() }

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() = refresh()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        msm = getSystemService(MediaSessionManager::class.java)
        try {
            msm?.addOnActiveSessionsChangedListener(
                sessionsListener, Player.listenerComponent(this), handler
            )
        } catch (_: SecurityException) {
        }
        refresh()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        msm?.removeOnActiveSessionsChangedListener(sessionsListener)
        current?.unregisterCallback(callback)
        current = null
        // Demande au système de nous reconnecter (ColorOS coupe parfois le service).
        requestRebind(Player.listenerComponent(this))
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refresh() {
        val c = Player.controller(this)
        if (c?.sessionToken != current?.sessionToken) {
            current?.unregisterCallback(callback)
            current = c
            c?.registerCallback(callback, handler)
        }
        publish()
    }

    /** Regroupe les changements rapprochés pour ne pas redessiner le widget 10 fois. */
    private fun publish() {
        pending?.cancel()
        pending = scope.launch {
            delay(150)
            WidgetState.update(applicationContext, current)
            PlayerWidget().updateAll(applicationContext)
        }
    }
}
