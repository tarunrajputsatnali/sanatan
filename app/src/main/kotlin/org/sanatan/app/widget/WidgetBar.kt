package org.sanatan.app.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.sanatan.app.ui.components.Ambient
import org.sanatan.app.ui.components.Motif
import org.sanatan.app.ui.components.drawAmbient
import org.sanatan.app.ui.components.drawFestivalMotif
import org.sanatan.app.ui.components.drawMoon

/**
 * Paints the Calendar tab's blue bar as a picture for the home-screen widget: the same gradient, blooms,
 * glass edge, themed background and sticker (festival art, else the Moon), drawn by the app's own drawing code.
 * A widget cannot run animations, so the background and sticker are one still frame.
 */
internal object WidgetBar {
    /** @param widthDp/heightDp the widget's size; the picture is drawn at most 2x so it stays light for the launcher. */
    fun render(
        context: Context, widthDp: Float, heightDp: Float, dark: Boolean,
        ambient: Ambient, motif: Motif?, tithi: Int?, stickerDp: Float, showSticker: Boolean,
    ): Bitmap {
        val density = minOf(context.resources.displayMetrics.density, 2f)
        val w = (widthDp * density).toInt().coerceAtLeast(1)
        val h = (heightDp * density).toInt().coerceAtLeast(1)
        val image = ImageBitmap(w, h)
        val d = Density(density)
        CanvasDrawScope().draw(d, LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat())) {
            val radius = 24 * density
            val shape = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, w.toFloat(), h.toFloat(), CornerRadius(radius))) }
            clipPath(shape) {
                // the hero gradient (135 degrees: #1E40AF > #2563EB > #3B82F6; deeper at night), as in Sanatan.hero
                val deep = if (dark) Color(0xFF1A3680) else Color(0xFF1E40AF)
                val mid = if (dark) Color(0xFF2350B8) else Color(0xFF2563EB)
                drawRect(Brush.linearGradient(0f to deep, 0.55f to mid, 1f to Color(0xFF3B82F6), start = Offset(0f, 0f), end = Offset(1000f, 1000f)))
                // an indigo bloom bottom-right, a bright sheen top-left, a warm sun glow low left
                drawRect(Brush.radialGradient(listOf(Color(0xFF6366F1).copy(alpha = 0.45f), Color.Transparent), center = Offset(size.width, size.height), radius = size.width * 0.8f))
                drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent), center = Offset(size.width * 0.12f, 0f), radius = size.width * 0.7f))
                drawRect(Brush.radialGradient(listOf(Color(0xFFFBBF24).copy(alpha = 0.16f), Color.Transparent), center = Offset(0f, size.height), radius = size.width * 0.55f))
                // the themed background, one still frame
                drawAmbient(ambient, 0.3f)
                if (showSticker) {
                    val s = stickerDp * density
                    val x = size.width - 14 * density - s
                    val y = 10 * density
                    // the sticker draws into a square of its own, so it sees its own size
                    val whole = drawContext.size
                    translate(x, y) {
                        drawContext.size = Size(s, s)
                        try { if (motif != null) drawFestivalMotif(motif, null) else if (tithi != null) drawMoon(tithi, 1f) }
                        finally { drawContext.size = whole }
                    }
                }
            }
            drawRoundRect(
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.25f))),
                topLeft = Offset(0.5f * density, 0.5f * density), size = Size(size.width - density, size.height - density),
                cornerRadius = CornerRadius(radius), style = Stroke(density),
            )
        }
        return image.asAndroidBitmap()
    }
}
