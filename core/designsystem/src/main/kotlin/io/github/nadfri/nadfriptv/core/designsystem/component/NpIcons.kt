package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Line icons of the mockup (24 × 24 viewport, 2 px stroke). Built from SVG path data so the APK
 * carries no icon library. Tint them with `NpIcon` / `Icon(tint = …)`.
 */
object NpIcons {
    val Search by lazy { stroke("Search", "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16zM21 21l-4.3-4.3") }
    val Home by lazy { stroke("Home", "M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z") }
    val Live by lazy {
        stroke(
            "Live",
            "M4 7h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2z" +
                "M17 2l-5 5-5-5",
        )
    }
    val Guide by lazy {
        stroke(
            "Guide",
            "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z" +
                "M3 10h18M8 2v4M16 2v4M8 14h3M13 14h3M8 18h3",
        )
    }
    val Movies by lazy {
        stroke(
            "Movies",
            "M4 2h16a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z" +
                "M7 2v20M17 2v20M2 12h20M2 7h5M2 17h5M17 17h5M17 7h5",
        )
    }
    val Series by lazy { stroke("Series", "M12 2 22 7 12 12 2 7zM2 17l10 5 10-5M2 12l10 5 10-5") }
    val MyList by lazy {
        stroke(
            "MyList",
            "M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2" +
                "-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7z",
        )
    }
    val Settings by lazy {
        stroke("Settings", "M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6")
    }
    val Check by lazy { stroke("Check", "M20 6 9 17l-5-5", width = 3f) }
    val Play by lazy { fill("Play", "M7 4v16l13-8z") }
    val ArrowRight by lazy { stroke("ArrowRight", "M5 12h14M13 6l6 6-6 6", width = 2.4f) }
    val Refresh by lazy { stroke("Refresh", "M21 12a9 9 0 1 1-3-6.7L21 8M21 3v5h-5", width = 2.4f) }
    val Clock by lazy { stroke("Clock", "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2", width = 2.4f) }
    val File by lazy { stroke("File", "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8zM14 3v5h5") }

    private fun stroke(
        name: String,
        path: String,
        width: Float = 2f,
    ) = icon(name) {
        addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    private fun fill(
        name: String,
        path: String,
    ) = icon(name) { addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)) }

    private fun icon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply(block)
            .build()
}
