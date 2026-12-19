package fr.widgetdeezer

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** Écran de réglage : autorisations et options. */
class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        fun text(t: String, size: Float = 15f) = TextView(this).apply {
            text = t; textSize = size; setPadding(0, pad / 2, 0, pad / 2)
        }

        col.addView(text("Widget Deezer", 24f))
        status = text("", 16f)
        col.addView(status)

        col.addView(text("1. Autorise l'accès aux notifications. C'est ce qui permet au widget de lire le morceau en cours et de piloter Deezer."))
        col.addView(Button(this).apply {
            text = "Accès aux notifications"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        })
        col.addView(text("Si l'option est grisée : ouvre « Infos sur l'appli », touche ⋮ en haut à droite, puis « Autoriser les paramètres restreints », et réessaie."))
        col.addView(Button(this).apply {
            text = "Infos sur l'appli"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")))
            }
        })

        col.addView(text("2. Ajoute le widget « Lecteur Deezer » sur l'écran d'accueil (appui long sur l'écran, puis Widgets)."))

        col.addView(text("Options"))
        col.addView(Switch(this).apply {
            text = "Suivre aussi les autres lecteurs (Spotify, YouTube Music…) quand Deezer ne joue pas"
            isChecked = Player.followAllPlayers(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Player.setFollowAllPlayers(this@MainActivity, checked)
                NotificationListenerService.requestRebind(Player.listenerComponent(this@MainActivity))
            }
        })

        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() {
        super.onResume()
        val ok = Player.isListenerEnabled(this)
        status.text = if (ok) "✓ Accès aux notifications activé" else "✗ Accès aux notifications désactivé"
        status.setTextColor(if (ok) Color.rgb(60, 180, 90) else Color.rgb(220, 70, 70))
        status.gravity = Gravity.START
        if (ok) NotificationListenerService.requestRebind(Player.listenerComponent(this))
    }
}
