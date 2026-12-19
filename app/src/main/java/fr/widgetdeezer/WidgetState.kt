package fr.widgetdeezer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import fr.widgetdeezer.Player.isPlaying
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class TrackState(
    val title: String? = null,
    val artist: String? = null,
    val art: Bitmap? = null,
    val playing: Boolean = false,
    val hasSession: Boolean = false,
    val packageName: String? = null,
)

/**
 * Dernier état connu du lecteur. Il est gardé sur le disque, pour que le widget
 * affiche encore le dernier morceau quand Deezer est fermé.
 */
object WidgetState {
    private const val PREFS = "etat"
    private const val ART_FILE = "pochette.png"
    private const val ART_MAX = 400

    private val state = MutableStateFlow(TrackState())
    @Volatile private var loaded = false

    fun flow(ctx: Context): StateFlow<TrackState> {
        ensureLoaded(ctx)
        return state
    }

    fun current(ctx: Context): TrackState {
        ensureLoaded(ctx)
        return state.value
    }

    @Synchronized
    private fun ensureLoaded(ctx: Context) {
        if (loaded) return
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val file = File(ctx.filesDir, ART_FILE)
        state.value = TrackState(
            title = p.getString("titre", null),
            artist = p.getString("artiste", null),
            art = if (file.exists()) BitmapFactory.decodeFile(file.path) else null,
            playing = false,
            hasSession = false,
            packageName = p.getString("paquet", null),
        )
        loaded = true
    }

    /** Met à jour l'état depuis la session média (null = plus de session active). */
    fun update(ctx: Context, controller: MediaController?) {
        ensureLoaded(ctx)
        val old = state.value
        if (controller == null) {
            state.value = old.copy(playing = false, hasSession = false)
            return
        }
        val md = controller.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val sameTrack = title == old.title && artist == old.artist
        val rawArt = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val art = when {
            rawArt != null -> scale(rawArt)
            sameTrack -> old.art
            else -> null
        }
        val new = TrackState(
            title = title ?: old.title.takeIf { sameTrack },
            artist = artist,
            art = art,
            playing = controller.isPlaying(),
            hasSession = true,
            packageName = controller.packageName,
        )
        state.value = new

        if (new.title != old.title || new.artist != old.artist || new.packageName != old.packageName) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("titre", new.title)
                .putString("artiste", new.artist)
                .putString("paquet", new.packageName)
                .apply()
        }
        if (art !== old.art) saveArt(ctx, art)
    }

    private fun scale(src: Bitmap): Bitmap {
        val max = maxOf(src.width, src.height)
        if (max <= ART_MAX) return src.copy(Bitmap.Config.ARGB_8888, false) ?: src
        val f = ART_MAX.toFloat() / max
        return Bitmap.createScaledBitmap(src, (src.width * f).toInt(), (src.height * f).toInt(), true)
    }

    private fun saveArt(ctx: Context, art: Bitmap?) {
        val file = File(ctx.filesDir, ART_FILE)
        try {
            if (art == null) file.delete()
            else file.outputStream().use { art.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (_: Exception) {
        }
    }
}
