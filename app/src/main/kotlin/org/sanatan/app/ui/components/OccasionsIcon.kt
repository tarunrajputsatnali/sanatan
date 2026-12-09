package org.sanatan.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Outlined calendar with a star: the Occasions tab icon. Tinted like any Material icon. */
val OccasionsIcon: ImageVector by lazy {
    ImageVector.Builder("Occasions", 24.dp, 24.dp, 24f, 24f).apply {
        // Calendar body with rounded corners.
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(5f, 5f); lineTo(19f, 5f)
            arcTo(2f, 2f, 0f, false, true, 21f, 7f); lineTo(21f, 19f)
            arcTo(2f, 2f, 0f, false, true, 19f, 21f); lineTo(5f, 21f)
            arcTo(2f, 2f, 0f, false, true, 3f, 19f); lineTo(3f, 7f)
            arcTo(2f, 2f, 0f, false, true, 5f, 5f); close()
            // Header line and binder rings.
            moveTo(3f, 9.5f); lineTo(21f, 9.5f)
            moveTo(8f, 3f); lineTo(8f, 7f)
            moveTo(16f, 3f); lineTo(16f, 7f)
        }
        // Five-point star.
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 11.7f); lineTo(12.97f, 14.27f); lineTo(15.71f, 14.39f); lineTo(13.57f, 16.11f); lineTo(14.29f, 18.76f)
            lineTo(12f, 17.25f); lineTo(9.71f, 18.76f); lineTo(10.43f, 16.11f); lineTo(8.29f, 14.39f); lineTo(11.03f, 14.27f); close()
        }
    }.build()
}
