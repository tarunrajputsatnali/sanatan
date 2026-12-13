package org.sanatan.app.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Height the floating bottom bar covers. Screens run underneath it, so anything that scrolls adds this much room
 * at its end, and anything pinned to the bottom stays this far up. Zero where there is no bar.
 */
val LocalBarSpace = compositionLocalOf { 0.dp }

/** Blur behind glass needs Android 12; older phones get a more solid tint instead. */
val canBlurBackdrop = android.os.Build.VERSION.SDK_INT >= 31

/** Keeps a copy of everything drawn here in [layer], so glass floating above can show it blurred. */
fun Modifier.captureBackdrop(layer: GraphicsLayer) = if (!canBlurBackdrop) this else drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/** Draws the part of [backdrop] that lies at [position] (under this element), blurred by [blur] using [scratch]. */
fun DrawScope.drawBlurred(backdrop: GraphicsLayer, scratch: GraphicsLayer, position: Offset, blur: Float) {
    scratch.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
        translate(-position.x, -position.y) { drawLayer(backdrop) }
    }
    scratch.renderEffect = BlurEffect(blur, blur, TileMode.Clamp)
    drawLayer(scratch)
}
