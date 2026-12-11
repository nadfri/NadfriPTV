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
    val Heart by lazy { stroke("Heart", HEART) }

    /** A kept title: the same heart, filled. */
    val HeartFilled by lazy { fill("HeartFilled", HEART) }
    val Settings by lazy {
        stroke("Settings", "M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6")
    }
    val Check by lazy { stroke("Check", "M20 6 9 17l-5-5", width = 3f) }
    val Back by lazy { stroke("Back", "m15 18-6-6 6-6", width = 2.4f) }
    val ChevronDown by lazy { stroke("ChevronDown", "m6 9 6 6 6-6", width = 2.4f) }
    val Play by lazy { fill("Play", "M7 4v16l13-8z") }
    val ArrowRight by lazy { stroke("ArrowRight", "M5 12h14M13 6l6 6-6 6", width = 2.4f) }
    val Refresh by lazy { stroke("Refresh", "M21 12a9 9 0 1 1-3-6.7L21 8M21 3v5h-5", width = 2.4f) }

    /** Nouveautés: a four-pointed star. */
    val Sparkle by lazy { stroke("Sparkle", "M12 3l2 7 7 2-7 2-2 7-2-7-7-2 7-2z") }
    val Clock by lazy { stroke("Clock", "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2", width = 2.4f) }
    val File by lazy { stroke("File", "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8zM14 3v5h5") }

    // Player (Lecteur.dc.html).
    val Pause by lazy { fill("Pause", "M6 4h4v16H6zM14 4h4v16h-4z") }
    val SkipPrevious by lazy { fill("SkipPrevious", "M6 5h2.5v14H6zM20 5v14L9.5 12z") }
    val SkipNext by lazy { fill("SkipNext", "M15.5 5H18v14h-2.5zM4 5v14l10.5-7z") }
    val Rewind by lazy { stroke("Rewind", "M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5", width = 2.4f) }
    val Forward by lazy { stroke("Forward", "M21 12a9 9 0 1 1-3-6.7L21 8M21 3v5h-5", width = 2.4f) }
    val Audio by lazy { stroke("Audio", "M11 5 6 9H2v6h4l5 4zM15.5 8.5a5 5 0 0 1 0 7M19 5a10 10 0 0 1 0 14") }
    val Subtitles by lazy {
        stroke(
            "Subtitles",
            "M4 5h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM7 15h4M13 15h4M7 11h2M11 11h6",
        )
    }
    val Speed by lazy { stroke("Speed", "M12 14l4-4M3.34 19a10 10 0 1 1 17.32 0") }
    val Quality by lazy {
        stroke(
            "Quality",
            "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z" +
                "M7 9v6M11 9v6M7 12h4M14 9h2a3 3 0 0 1 0 6h-2z",
        )
    }
    val Aspect by lazy {
        stroke(
            "Aspect",
            "M8 3H5a2 2 0 0 0-2 2v3M21 8V5a2 2 0 0 0-2-2h-3M3 16v3a2 2 0 0 0 2 2h3M16 21h3a2 2 0 0 0 2-2v-3",
        )
    }
    val OpenWith by lazy {
        stroke("OpenWith", "M15 3h6v6M10 14 21 3M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6")
    }

    val Eye by lazy {
        stroke(
            "Eye",
            "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z",
        )
    }
    val EyeOff by lazy {
        stroke(
            "EyeOff",
            "M3 3l18 18M10.6 5.1A10.9 10.9 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-3.2 4.1M6.6 6.6C3.9 8.4 " +
                "2 12 2 12s3.5 7 10 7a9.7 9.7 0 0 0 5.4-1.6M9.9 9.9a3 3 0 0 0 4.2 4.2",
        )
    }

    /** A microphone: « Recherche vocale ». */
    val Mic by lazy {
        stroke(
            "Mic",
            "M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3zM19 10v2a7 7 0 0 1-14 0v-2M12 19v3M8 22h8",
        )
    }

    /** A screen on its stand: « Lire avec… » another player. */
    val Screen by lazy {
        stroke("Screen", "M5 4h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM8 21h8M12 17v4")
    }

    private const val HEART =
        "M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2" +
            "-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7z"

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
