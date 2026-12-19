package fr.widgetdeezer

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.browse.MediaBrowser
import android.media.session.MediaController
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.media.MediaBrowserService
import fr.widgetdeezer.Player.isPlaying

/**
 * Activité invisible lancée par le bouton lecture quand le lecteur est fermé.
 * 1. Se connecte au service média de Deezer et demande la reprise de la lecture,
 *    comme le fait le lecteur du panneau de notifications d'Android.
 * 2. Si rien ne joue au bout de quelques secondes, ouvre Deezer.
 */
class ResumeActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = Player.targetPackage(this)

        // Une session existe déjà : simple lecture/pause.
        if (Player.controller(this) != null) {
            Player.playPause(this)
            finish()
            return
        }

        Resumer.start(applicationContext, pkg)

        var checks = 0
        val check = object : Runnable {
            override fun run() {
                if (Player.controller(this@ResumeActivity)?.isPlaying() == true) {
                    finish()
                } else if (++checks >= 8) {
                    Player.launchIntent(this@ResumeActivity, pkg)?.let { startActivity(it) }
                    finish()
                } else {
                    handler.postDelayed(this, 400)
                }
            }
        }
        handler.postDelayed(check, 400)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

/** Garde la connexion au service média le temps que la lecture démarre. */
object Resumer {
    private var browser: MediaBrowser? = null
    private val handler = Handler(Looper.getMainLooper())

    fun start(ctx: Context, pkg: String) {
        val service = ctx.packageManager
            .queryIntentServices(Intent(MediaBrowserService.SERVICE_INTERFACE).setPackage(pkg), 0)
            .firstOrNull()?.serviceInfo ?: return

        browser?.disconnect()
        handler.removeCallbacksAndMessages(null)

        val hints = Bundle().apply { putBoolean(MediaBrowserService.BrowserRoot.EXTRA_RECENT, true) }
        lateinit var b: MediaBrowser
        b = MediaBrowser(
            ctx,
            ComponentName(service.packageName, service.name),
            object : MediaBrowser.ConnectionCallback() {
                override fun onConnected() {
                    try {
                        MediaController(ctx, b.sessionToken).transportControls.play()
                    } catch (_: Exception) {
                    }
                }
            },
            hints,
        )
        browser = b
        try {
            b.connect()
        } catch (_: Exception) {
            browser = null
            return
        }
        // Le lecteur passe en service de premier plan dès qu'il joue : on peut se déconnecter.
        handler.postDelayed({ browser?.disconnect(); browser = null }, 15_000)
    }
}
