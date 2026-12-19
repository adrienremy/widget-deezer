package fr.widgetdeezer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.view.KeyEvent

/** Accès aux sessions média et commandes de lecture. */
object Player {
    const val DEEZER = "deezer.android.app"

    private const val PREFS = "reglages"
    private const val KEY_ALL_PLAYERS = "tous_les_lecteurs"

    fun followAllPlayers(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ALL_PLAYERS, false)

    fun setFollowAllPlayers(ctx: Context, value: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ALL_PLAYERS, value).apply()
    }

    fun listenerComponent(ctx: Context) = ComponentName(ctx, MediaListenerService::class.java)

    fun isListenerEnabled(ctx: Context): Boolean {
        val enabled = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners")
            ?: return false
        return enabled.split(":").any {
            ComponentName.unflattenFromString(it)?.packageName == ctx.packageName
        }
    }

    /** La session à afficher : Deezer en priorité, sinon (si l'option est activée) un autre lecteur. */
    fun controller(ctx: Context): MediaController? {
        val msm = ctx.getSystemService(MediaSessionManager::class.java) ?: return null
        val sessions = try {
            msm.getActiveSessions(listenerComponent(ctx))
        } catch (e: SecurityException) {
            return null
        }
        sessions.firstOrNull { it.packageName == DEEZER }?.let { return it }
        if (!followAllPlayers(ctx)) return null
        return sessions.firstOrNull { it.isPlaying() } ?: sessions.firstOrNull()
    }

    fun MediaController.isPlaying(): Boolean {
        val s = playbackState?.state ?: return false
        return s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING ||
            s == PlaybackState.STATE_CONNECTING
    }

    /** Paquet du lecteur ciblé quand aucune session n'est active. */
    fun targetPackage(ctx: Context): String =
        WidgetState.current(ctx).packageName ?: DEEZER

    fun playPause(ctx: Context) {
        val c = controller(ctx)
        when {
            c == null -> sendMediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY)
            c.isPlaying() -> c.transportControls.pause()
            else -> c.transportControls.play()
        }
    }

    fun next(ctx: Context) {
        controller(ctx)?.transportControls?.skipToNext()
            ?: sendMediaKey(ctx, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun previous(ctx: Context) {
        controller(ctx)?.transportControls?.skipToPrevious()
            ?: sendMediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    /** Envoie une touche média directement au lecteur (utile quand sa session est fermée). */
    private fun sendMediaKey(ctx: Context, keyCode: Int) {
        val pkg = targetPackage(ctx)
        for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            val intent = Intent(Intent.ACTION_MEDIA_BUTTON)
                .setPackage(pkg)
                .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(action, keyCode))
            ctx.sendBroadcast(intent)
        }
    }

    fun launchIntent(ctx: Context, pkg: String = targetPackage(ctx)): Intent? =
        ctx.packageManager.getLaunchIntentForPackage(pkg)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
