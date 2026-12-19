package fr.widgetdeezer

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

private val Fond = Color(0xEE121216)
private val Accent = Color(0xFFA238FF)
private val Blanc = Color.White
private val Gris = Color(0xFFB3B3BD)

class PlayerWidget : GlanceAppWidget() {

    companion object {
        val PETIT = DpSize(110.dp, 110.dp)
        val LARGE = DpSize(220.dp, 90.dp)
        /** Bande sur une ligne d'icônes (toute la largeur, peu de hauteur). */
        val BANDE = DpSize(110.dp, 40.dp)
    }

    override val sizeMode = SizeMode.Responsive(setOf(PETIT, LARGE, BANDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val flow = WidgetState.flow(context)
        provideContent {
            val s by flow.collectAsState()
            GlanceTheme { Contenu(s) }
        }
    }
}

@Composable
private fun Contenu(s: TrackState) {
    val ctx = LocalContext.current
    val size = LocalSize.current
    val large = size.width >= PlayerWidget.LARGE.width
    val ouvrirLecteur: Action = Player.launchIntent(ctx)?.let { actionStartActivity(it) }
        ?: actionStartActivity(Intent(ctx, MainActivity::class.java))

    if (size == PlayerWidget.BANDE) {
        Bande(s, ouvrirLecteur)
        return
    }

    Box(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Fond))
            .cornerRadius(24.dp).padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (large) {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pochette(s, GlanceModifier.size(84.dp).clickable(ouvrirLecteur))
                Spacer(GlanceModifier.width(12.dp))
                Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = s.title ?: "Aucun morceau",
                        style = TextStyle(ColorProvider(Blanc), fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        modifier = GlanceModifier.clickable(ouvrirLecteur),
                    )
                    Text(
                        text = s.artist ?: if (s.title == null) "Appuie sur lecture" else "",
                        style = TextStyle(ColorProvider(Gris), fontSize = 13.sp),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    Boutons(s, GlanceModifier.fillMaxWidth())
                }
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Pochette(s, GlanceModifier.defaultWeight().fillMaxWidth().clickable(ouvrirLecteur))
                Spacer(GlanceModifier.height(6.dp))
                Boutons(s, GlanceModifier.fillMaxWidth())
            }
        }
    }
}

/** Disposition sur une seule ligne : pochette, titre et artiste, puis les boutons. */
@Composable
private fun Bande(s: TrackState, ouvrirLecteur: Action) {
    Row(
        modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Fond))
            .cornerRadius(20.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pochette(s, GlanceModifier.size(46.dp).clickable(ouvrirLecteur))
        Spacer(GlanceModifier.width(10.dp))
        Column(
            modifier = GlanceModifier.defaultWeight().clickable(ouvrirLecteur),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = s.title ?: "Aucun morceau",
                style = TextStyle(ColorProvider(Blanc), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            val sousTitre = s.artist ?: if (s.title == null) "Appuie sur lecture" else null
            if (sousTitre != null) {
                Text(
                    text = sousTitre,
                    style = TextStyle(ColorProvider(Gris), fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.width(4.dp))
        Boutons(s, GlanceModifier)
    }
}

@Composable
private fun Pochette(s: TrackState, modifier: GlanceModifier) {
    val art = s.art
    if (art != null) {
        Image(
            provider = ImageProvider(art),
            contentDescription = "Pochette",
            contentScale = ContentScale.Crop,
            modifier = modifier.cornerRadius(14.dp),
        )
    } else {
        Box(
            modifier = modifier.background(ColorProvider(Color(0xFF2A2A33))).cornerRadius(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_music),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(Gris)),
                modifier = GlanceModifier.size(36.dp),
            )
        }
    }
}

@Composable
private fun Boutons(s: TrackState, modifier: GlanceModifier) {
    // Sans session active, le bouton lecture passe par une activité invisible
    // qui sait relancer Deezer en arrière-plan, ou l'ouvrir en dernier recours.
    val lecture: Action = if (s.hasSession) actionRunCallback<PlayPauseAction>()
    else actionStartActivity(ResumeActivity::class.java)

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Bouton(R.drawable.ic_previous, "Précédent", actionRunCallback<PreviousAction>())
        Spacer(GlanceModifier.width(10.dp))
        Box(
            modifier = GlanceModifier.size(42.dp).background(ColorProvider(Accent))
                .cornerRadius(21.dp).clickable(lecture),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(if (s.playing) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = if (s.playing) "Pause" else "Lecture",
                colorFilter = ColorFilter.tint(ColorProvider(Blanc)),
                modifier = GlanceModifier.size(26.dp),
            )
        }
        Spacer(GlanceModifier.width(10.dp))
        Bouton(R.drawable.ic_next, "Suivant", actionRunCallback<NextAction>())
    }
}

@Composable
private fun Bouton(icon: Int, label: String, action: Action) {
    Box(modifier = GlanceModifier.size(36.dp).cornerRadius(18.dp).clickable(action),
        contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = label,
            colorFilter = ColorFilter.tint(ColorProvider(Blanc)),
            modifier = GlanceModifier.size(26.dp),
        )
    }
}

class PlayPauseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) =
        Player.playPause(context)
}

class NextAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) =
        Player.next(context)
}

class PreviousAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) =
        Player.previous(context)
}

class PlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlayerWidget()
}
