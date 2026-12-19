package tech.minaverse.uangku

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * Graphic artwork for the illustrated card themes (Hutan, Pantai,
 * Sakura, Ninja, Mobil, Future Robot), drawn as vector Canvas shapes
 * so it adds no APK size. Coordinates live in the mockup's 340x200
 * space and are scaled "slice" style anchored to the bottom-right
 * (like the SVG's preserveAspectRatio="xMaxYMax slice"), keeping the
 * art on the right/bottom and clear of the left-hand balance text.
 * The original gradient themes and CUSTOM draw nothing here; their
 * bubble decorations stay as they were. Art is always shown for the
 * illustrated themes, independent of the Gradient Effect toggle.
 * Call inside the card's Box, before the content column.
 */
@Composable
fun CardThemeArt(theme: BalanceCardTheme, modifier: Modifier = Modifier) {
    if (!theme.hasArt) return
    Canvas(modifier = modifier) {
        val scale = maxOf(size.width / 340f, size.height / 200f)
        val art = ArtSpace(
            originX = size.width - 340f * scale,
            originY = size.height - 200f * scale,
            scale = scale
        )
        clipRect {
            when (theme) {
                BalanceCardTheme.FOREST -> drawForest(art)
                BalanceCardTheme.BEACH -> drawBeach(art)
                BalanceCardTheme.SAKURA -> drawSakura(art)
                BalanceCardTheme.NINJA -> drawNinja(art)
                BalanceCardTheme.CAR -> drawCar(art)
                BalanceCardTheme.ROBOT -> drawRobot(art)
                else -> Unit
            }
        }
    }
}

/** Maps mockup 340x200 coordinates onto the canvas. */
private class ArtSpace(
    private val originX: Float,
    private val originY: Float,
    private val scale: Float
) {
    fun x(value: Float): Float = originX + value * scale
    fun y(value: Float): Float = originY + value * scale
    fun s(value: Float): Float = value * scale
    fun point(x: Float, y: Float): Offset = Offset(x(x), y(y))
}

private fun DrawScope.artCircle(
    art: ArtSpace, cx: Float, cy: Float, radius: Float,
    color: Color, alpha: Float = 1f
) {
    drawCircle(color, art.s(radius), art.point(cx, cy), alpha)
}

private fun DrawScope.artPath(
    art: ArtSpace, color: Color, alpha: Float = 1f,
    block: Path.(ArtSpace) -> Unit
) {
    drawPath(Path().apply { block(art) }, color, alpha)
}

private fun DrawScope.artStroke(
    art: ArtSpace, color: Color, width: Float, alpha: Float = 1f,
    dash: FloatArray? = null, block: Path.(ArtSpace) -> Unit
) {
    drawPath(
        Path().apply { block(art) }, color, alpha,
        style = Stroke(
            width = art.s(width), cap = StrokeCap.Round,
            pathEffect = dash?.let {
                PathEffect.dashPathEffect(
                    floatArrayOf(art.s(it[0]), art.s(it[1]))
                )
            }
        )
    )
}

private fun DrawScope.artRoundRect(
    art: ArtSpace, x: Float, y: Float, width: Float, height: Float,
    radius: Float, color: Color, alpha: Float = 1f
) {
    drawRoundRect(
        color = color,
        topLeft = art.point(x, y),
        size = Size(art.s(width), art.s(height)),
        cornerRadius = CornerRadius(art.s(radius)),
        alpha = alpha
    )
}

/** Pine silhouettes, leaves and sun. */
private fun DrawScope.drawForest(art: ArtSpace) {
    val dark = Color(0xFF052E16)
    for ((baseX, apexX, apexY) in listOf(
        Triple(250f, 285f, 90f),
        Triple(290f, 325f, 70f),
        Triple(210f, 240f, 110f)
    )) {
        artPath(art, dark, alpha = 0.55f) {
            moveTo(it.x(baseX), it.y(200f))
            lineTo(it.x(apexX), it.y(apexY))
            lineTo(it.x(baseX + 70f), it.y(200f))
            close()
        }
    }
    val leaf = Color(0xFF22C55E)
    for ((cx, cy, r) in listOf(
        Triple(285f, 82f, 22f),
        Triple(315f, 58f, 18f)
    )) {
        artPath(art, leaf, alpha = 0.8f) {
            moveTo(it.x(cx), it.y(cy - r))
            quadraticBezierTo(
                it.x(cx + r * 0.8f), it.y(cy),
                it.x(cx), it.y(cy + r)
            )
            quadraticBezierTo(
                it.x(cx - r * 0.8f), it.y(cy),
                it.x(cx), it.y(cy - r)
            )
            close()
        }
    }
    artCircle(art, 300f, 42f, 16f, Color(0xFFFDE68A), alpha = 0.9f)
}

/** Sun, waves, sand and a palm. */
private fun DrawScope.drawBeach(art: ArtSpace) {
    artCircle(art, 292f, 46f, 24f, Color(0xFFFDE68A))
    // Sand along the bottom edge.
    artPath(art, Color(0xFFFDE68A), alpha = 0.85f) {
        moveTo(it.x(0f), it.y(150f))
        quadraticBezierTo(it.x(60f), it.y(125f), it.x(120f), it.y(150f))
        quadraticBezierTo(it.x(180f), it.y(175f), it.x(240f), it.y(150f))
        quadraticBezierTo(it.x(300f), it.y(125f), it.x(360f), it.y(150f))
        lineTo(it.x(360f), it.y(200f))
        lineTo(it.x(0f), it.y(200f))
        close()
    }
    // Wave band above the sand.
    artPath(art, Color(0xFF7DD3FC), alpha = 0.8f) {
        moveTo(it.x(0f), it.y(132f))
        quadraticBezierTo(it.x(60f), it.y(108f), it.x(120f), it.y(132f))
        quadraticBezierTo(it.x(180f), it.y(156f), it.x(240f), it.y(132f))
        quadraticBezierTo(it.x(300f), it.y(108f), it.x(360f), it.y(132f))
        lineTo(it.x(360f), it.y(160f))
        quadraticBezierTo(it.x(300f), it.y(140f), it.x(240f), it.y(158f))
        quadraticBezierTo(it.x(180f), it.y(176f), it.x(120f), it.y(158f))
        quadraticBezierTo(it.x(60f), it.y(140f), it.x(0f), it.y(158f))
        close()
    }
    // Palm trunk and fronds.
    artStroke(art, Color(0xFF065F46), width = 7f) {
        moveTo(it.x(268f), it.y(128f))
        quadraticBezierTo(it.x(274f), it.y(94f), it.x(298f), it.y(80f))
        moveTo(it.x(298f), it.y(80f))
        quadraticBezierTo(it.x(276f), it.y(68f), it.x(260f), it.y(78f))
        moveTo(it.x(298f), it.y(80f))
        quadraticBezierTo(it.x(318f), it.y(64f), it.x(334f), it.y(72f))
        moveTo(it.x(298f), it.y(80f))
        quadraticBezierTo(it.x(300f), it.y(56f), it.x(284f), it.y(46f))
    }
}

/** Sakura branch with blossoms and falling petals. */
private fun DrawScope.drawSakura(art: ArtSpace) {
    artStroke(art, Color(0xFF500724), width = 10f) {
        moveTo(it.x(340f), it.y(0f))
        quadraticBezierTo(it.x(270f), it.y(30f), it.x(250f), it.y(90f))
    }
    val blossom = Color(0xFFFBCFE8)
    for ((cx, cy, r) in listOf(
        Triple(300f, 28f, 17f),
        Triple(272f, 52f, 14f),
        Triple(322f, 58f, 13f),
        Triple(252f, 82f, 11f)
    )) {
        artCircle(art, cx, cy, r, blossom)
    }
    val center = Color(0xFFFDE68A)
    for ((cx, cy, r) in listOf(
        Triple(300f, 28f, 5f),
        Triple(272f, 52f, 4f),
        Triple(322f, 58f, 4f)
    )) {
        artCircle(art, cx, cy, r, center)
    }
    val petal = Color(0xFFF9A8D4)
    for ((cx, cy, angle) in listOf(
        Triple(210f, 60f, 30f),
        Triple(240f, 110f, -20f),
        Triple(180f, 100f, 45f),
        Triple(285f, 140f, 15f)
    )) {
        rotate(angle, art.point(cx, cy)) {
            drawOval(
                color = petal,
                topLeft = art.point(cx - 9f, cy - 6f),
                size = Size(art.s(18f), art.s(12f)),
                alpha = 0.9f
            )
        }
    }
}

/** Crescent moon, rooftops, torii gate and shuriken. */
private fun DrawScope.drawNinja(art: ArtSpace) {
    artCircle(art, 292f, 52f, 30f, Color(0xFFF8FAFC))
    // Offset disc in the card's mid tone carves out the crescent.
    artCircle(art, 280f, 44f, 27f, Color(0xFF111827))
    artPath(art, Color(0xFF030712), alpha = 0.8f) {
        moveTo(it.x(0f), it.y(200f))
        lineTo(it.x(90f), it.y(130f))
        lineTo(it.x(170f), it.y(175f))
        lineTo(it.x(250f), it.y(120f))
        lineTo(it.x(340f), it.y(170f))
        lineTo(it.x(340f), it.y(200f))
        close()
    }
    val torii = Color(0xFFDC2626)
    artRoundRect(art, 238f, 96f, 72f, 10f, 5f, torii)
    artRoundRect(art, 252f, 84f, 10f, 34f, 5f, torii)
    artRoundRect(art, 286f, 84f, 10f, 34f, 5f, torii)
    rotate(45f, art.point(196f, 62f)) {
        val star = Color(0xFFE5E7EB)
        artPath(art, star) {
            moveTo(it.x(196f), it.y(46f))
            lineTo(it.x(201f), it.y(62f))
            lineTo(it.x(196f), it.y(78f))
            lineTo(it.x(191f), it.y(62f))
            close()
        }
        artPath(art, star) {
            moveTo(it.x(180f), it.y(62f))
            lineTo(it.x(196f), it.y(67f))
            lineTo(it.x(212f), it.y(62f))
            lineTo(it.x(196f), it.y(57f))
            close()
        }
    }
}

/** Car on a road with dashed lane markings and speed lines. */
private fun DrawScope.drawCar(art: ArtSpace) {
    artPath(art, Color(0xFF111827), alpha = 0.85f) {
        moveTo(it.x(0f), it.y(200f))
        lineTo(it.x(340f), it.y(200f))
        lineTo(it.x(340f), it.y(168f))
        quadraticBezierTo(it.x(170f), it.y(150f), it.x(0f), it.y(172f))
        close()
    }
    artStroke(
        art, Color(0xFFFDE68A), width = 6f,
        dash = floatArrayOf(26f, 20f)
    ) {
        moveTo(it.x(0f), it.y(186f))
        lineTo(it.x(340f), it.y(186f))
    }
    // Body silhouette.
    artPath(art, Color(0xFFF8FAFC)) {
        moveTo(it.x(196f), it.y(150f))
        quadraticBezierTo(it.x(206f), it.y(124f), it.x(240f), it.y(120f))
        lineTo(it.x(258f), it.y(104f))
        quadraticBezierTo(it.x(264f), it.y(98f), it.x(276f), it.y(98f))
        lineTo(it.x(310f), it.y(98f))
        quadraticBezierTo(it.x(322f), it.y(98f), it.x(330f), it.y(108f))
        lineTo(it.x(342f), it.y(122f))
        quadraticBezierTo(it.x(368f), it.y(126f), it.x(372f), it.y(150f))
        close()
    }
    // Window band in the card's mid tone.
    artPath(art, Color(0xFF991B1B)) {
        moveTo(it.x(262f), it.y(112f))
        lineTo(it.x(306f), it.y(112f))
        lineTo(it.x(320f), it.y(128f))
        lineTo(it.x(254f), it.y(128f))
        close()
    }
    for (cx in listOf(232f, 330f)) {
        artCircle(art, cx, 152f, 15f, Color(0xFF111827))
        artCircle(art, cx, 152f, 7f, Color(0xFFD1D5DB))
    }
    artStroke(art, Color(0xFFFCA5A5), width = 5f) {
        moveTo(it.x(150f), it.y(118f))
        lineTo(it.x(184f), it.y(118f))
        moveTo(it.x(138f), it.y(134f))
        lineTo(it.x(178f), it.y(134f))
    }
}

/** Robot head with circuit traces and nodes. */
private fun DrawScope.drawRobot(art: ArtSpace) {
    val circuit = Color(0xFF22D3EE)
    artStroke(art, circuit, width = 3f, alpha = 0.65f) {
        moveTo(it.x(340f), it.y(40f))
        lineTo(it.x(286f), it.y(40f))
        lineTo(it.x(286f), it.y(84f))
        lineTo(it.x(248f), it.y(84f))
        moveTo(it.x(340f), it.y(120f))
        lineTo(it.x(300f), it.y(120f))
        lineTo(it.x(300f), it.y(160f))
        moveTo(it.x(250f), it.y(200f))
        lineTo(it.x(250f), it.y(150f))
        lineTo(it.x(210f), it.y(150f))
    }
    for ((cx, cy) in listOf(248f to 84f, 300f to 160f, 210f to 150f)) {
        artCircle(art, cx, cy, 6f, circuit)
    }
    // Antenna.
    artStroke(art, Color(0xFFE0F2FE), width = 5f) {
        moveTo(it.x(291f), it.y(34f))
        lineTo(it.x(291f), it.y(18f))
    }
    artCircle(art, 291f, 14f, 6f, circuit)
    // Head, eyes and mouth.
    artRoundRect(art, 262f, 34f, 58f, 48f, 14f, Color(0xFFE0F2FE))
    val face = Color(0xFF0369A1)
    artRoundRect(art, 276f, 52f, 12f, 10f, 5f, face)
    artRoundRect(art, 296f, 52f, 12f, 10f, 5f, face)
    artRoundRect(art, 280f, 70f, 22f, 5f, 2.5f, face)
}
