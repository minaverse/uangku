package tech.minaverse.uangku

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.unit.dp

/**
 * Premium stroke icon set (Lucide-style geometry, drawn from scratch):
 * 24dp viewport, ~1.9 stroke, round caps/joins, no fills except tiny dots.
 * Rendered through Material3 Icon, so the stroke takes the Icon tint.
 */
private fun strokeIcon(
    name: String,
    autoMirror: Boolean = false,
    block: PathBuilder.() -> Unit
): ImageVector =
    ImageVector.Builder(
        name = name,
        autoMirror = autoMirror,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathData(block),
        pathFillType = PathFillType.NonZero,
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

/** Filled brand icon (e.g. GitHub mark); tinted through Material3 Icon like the stroke set. */
private fun filledIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathData(block),
        pathFillType = PathFillType.NonZero,
        fill = SolidColor(Color.Black),
        stroke = null
    ).build()

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(r, r, 0f, true, true, cx + r, cy)
    arcTo(r, r, 0f, true, true, cx - r, cy)
    close()
}

private fun PathBuilder.dot(x: Float, y: Float) {
    moveTo(x, y)
    lineTo(x + 0.01f, y)
}

private fun PathBuilder.rrect(x: Float, y: Float, w: Float, h: Float, r: Float) {
    moveTo(x + r, y)
    horizontalLineTo(x + w - r)
    arcTo(r, r, 0f, false, true, x + w, y + r)
    verticalLineTo(y + h - r)
    arcTo(r, r, 0f, false, true, x + w - r, y + h)
    horizontalLineTo(x + r)
    arcTo(r, r, 0f, false, true, x, y + h - r)
    verticalLineTo(y + r)
    arcTo(r, r, 0f, false, true, x + r, y)
    close()
}

object AppIcons {
    val Home = strokeIcon("home") {
        moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
        moveTo(5f, 9.5f); verticalLineTo(21f); horizontalLineTo(19f); verticalLineTo(9.5f)
        moveTo(9.5f, 21f); verticalLineTo(15f); horizontalLineTo(14.5f); verticalLineTo(21f)
    }
    val List = strokeIcon("list") {
        moveTo(8.5f, 6f); horizontalLineTo(21f)
        moveTo(8.5f, 12f); horizontalLineTo(21f)
        moveTo(8.5f, 18f); horizontalLineTo(21f)
        dot(4f, 6f); dot(4f, 12f); dot(4f, 18f)
    }
    val Pie = strokeIcon("pie") {
        // Full pie: circle outline with a quarter slice marked by
        // radii to the top and right, same footprint as other icons.
        circle(12f, 12f, 9f)
        moveTo(12f, 12f); verticalLineTo(3f)
        moveTo(12f, 12f); horizontalLineTo(21f)
    }
    val User = strokeIcon("user") {
        circle(12f, 8f, 4f)
        moveTo(4f, 21f)
        curveTo(5.5f, 17f, 8.5f, 15.5f, 12f, 15.5f)
        curveTo(15.5f, 15.5f, 18.5f, 17f, 20f, 21f)
    }
    val Plus = strokeIcon("plus") {
        moveTo(12f, 5f); verticalLineTo(19f)
        moveTo(5f, 12f); horizontalLineTo(19f)
    }
    val Wallet = strokeIcon("wallet") {
        rrect(3f, 6f, 18f, 14f, 3f)
        moveTo(3f, 10f); horizontalLineTo(21f)
        dot(17f, 15f)
    }
    val Bank = strokeIcon("bank") {
        moveTo(3f, 9f); lineTo(12f, 4f); lineTo(21f, 9f)
        moveTo(5f, 10f); verticalLineTo(18f)
        moveTo(10f, 10f); verticalLineTo(18f)
        moveTo(14f, 10f); verticalLineTo(18f)
        moveTo(19f, 10f); verticalLineTo(18f)
        moveTo(3f, 21f); horizontalLineTo(21f)
        moveTo(3f, 18f); horizontalLineTo(21f)
    }
    val Chart = strokeIcon("chart") {
        moveTo(4f, 4f); verticalLineTo(20f); horizontalLineTo(20f)
        moveTo(7.5f, 15f); lineTo(11f, 10f); lineTo(14f, 13f); lineTo(18.5f, 7f)
    }
    val Food = strokeIcon("food") {
        moveTo(5f, 3f); verticalLineTo(8f)
        moveTo(8.5f, 3f); verticalLineTo(8f)
        moveTo(5f, 8f)
        curveTo(5f, 10f, 5.8f, 11f, 6.75f, 11f)
        curveTo(7.7f, 11f, 8.5f, 10f, 8.5f, 8f)
        moveTo(6.75f, 11f); verticalLineTo(21f)
        moveTo(17f, 3f); verticalLineTo(21f)
        moveTo(17f, 3f)
        curveTo(14.8f, 3.6f, 13.8f, 6f, 13.8f, 8.8f)
        curveTo(13.8f, 11.2f, 15.2f, 12.8f, 17f, 13f)
    }
    val Car = strokeIcon("car") {
        moveTo(4.5f, 16f); lineTo(6f, 9f)
        curveTo(6.2f, 8f, 7f, 7.5f, 8f, 7.5f)
        horizontalLineTo(16f)
        curveTo(17f, 7.5f, 17.8f, 8f, 18f, 9f)
        lineTo(19.5f, 16f)
        rrect(3f, 15.5f, 18f, 4f, 1.2f)
        circle(7.5f, 19.5f, 0.6f); circle(16.5f, 19.5f, 0.6f)
    }
    val Game = strokeIcon("game") {
        rrect(2f, 8f, 20f, 10f, 5f)
        moveTo(7.5f, 11f); verticalLineTo(15f)
        moveTo(5.5f, 13f); horizontalLineTo(9.5f)
        dot(16f, 12f); dot(18.5f, 14.5f)
    }
    val Bag = strokeIcon("bag") {
        moveTo(5f, 8f); horizontalLineTo(19f); lineTo(18f, 21f); horizontalLineTo(6f); close()
        moveTo(9f, 10f); verticalLineTo(6f)
        arcTo(3f, 3f, 0f, false, true, 15f, 6f)
        verticalLineTo(10f)
    }
    val Bill = strokeIcon("bill") {
        moveTo(6f, 2f); horizontalLineTo(18f); verticalLineTo(22f)
        lineTo(15f, 20f); lineTo(12f, 22f); lineTo(9f, 20f); lineTo(6f, 22f); close()
        moveTo(9f, 7f); horizontalLineTo(15f)
        moveTo(9f, 11f); horizontalLineTo(15f)
    }
    val Heart = strokeIcon("heart") {
        moveTo(12f, 21f)
        curveTo(6f, 16f, 3f, 12.8f, 3f, 9.5f)
        curveTo(3f, 6.8f, 5f, 5f, 7.5f, 5f)
        curveTo(9.5f, 5f, 11f, 6f, 12f, 7.5f)
        curveTo(13f, 6f, 14.5f, 5f, 16.5f, 5f)
        curveTo(19f, 5f, 21f, 6.8f, 21f, 9.5f)
        curveTo(21f, 12.8f, 18f, 16f, 12f, 21f)
        close()
    }
    val Book = strokeIcon("book") {
        moveTo(5f, 3f); horizontalLineTo(20f); verticalLineTo(21f); horizontalLineTo(5f); close()
        moveTo(5f, 3f); verticalLineTo(21f)
        moveTo(9f, 7.5f); horizontalLineTo(16f)
    }
    val Briefcase = strokeIcon("briefcase") {
        rrect(3f, 8f, 18f, 12f, 2f)
        moveTo(9f, 8f); verticalLineTo(6.5f)
        curveTo(9f, 5.1f, 10.1f, 4f, 12f, 4f)
        curveTo(13.9f, 4f, 15f, 5.1f, 15f, 6.5f)
        verticalLineTo(8f)
        moveTo(3f, 13f); horizontalLineTo(21f)
    }
    val Laptop = strokeIcon("laptop") {
        rrect(5f, 4f, 14f, 11f, 2f)
        moveTo(2.5f, 20f); horizontalLineTo(21.5f)
        moveTo(5f, 15f); lineTo(3.5f, 20f)
        moveTo(19f, 15f); lineTo(20.5f, 20f)
    }
    val Gift = strokeIcon("gift") {
        rrect(3f, 8f, 18f, 4f, 1f)
        moveTo(5f, 12f); verticalLineTo(21f); horizontalLineTo(19f); verticalLineTo(12f)
        moveTo(12f, 8f); verticalLineTo(21f)
        moveTo(12f, 8f)
        curveTo(10f, 8f, 8.5f, 7f, 8.5f, 5.5f)
        curveTo(8.5f, 4f, 10f, 3f, 11f, 3.8f)
        curveTo(11.8f, 4.5f, 12f, 6.5f, 12f, 8f)
        curveTo(12f, 6.5f, 12.2f, 4.5f, 13f, 3.8f)
        curveTo(14f, 3f, 15.5f, 4f, 15.5f, 5.5f)
        curveTo(15.5f, 7f, 14f, 8f, 12f, 8f)
    }
    val Box = strokeIcon("box") {
        moveTo(12f, 3f); lineTo(21f, 8f); verticalLineTo(16f)
        lineTo(12f, 21f); lineTo(3f, 16f); verticalLineTo(8f); close()
        moveTo(3f, 8f); lineTo(12f, 13f); lineTo(21f, 8f)
        moveTo(12f, 13f); verticalLineTo(21f)
    }
    val Bell = strokeIcon("bell") {
        moveTo(6f, 9f)
        arcTo(6f, 6f, 0f, false, true, 18f, 9f)
        curveTo(18f, 14f, 20f, 15f, 20f, 15f)
        horizontalLineTo(4f)
        curveTo(4f, 15f, 6f, 14f, 6f, 9f)
        moveTo(10f, 19.5f)
        arcTo(2.2f, 2.2f, 0f, false, false, 14f, 19.5f)
    }
    val Eye = strokeIcon("eye") {
        moveTo(2f, 12f)
        curveTo(4.5f, 7f, 8f, 5.5f, 12f, 5.5f)
        curveTo(16f, 5.5f, 19.5f, 7f, 22f, 12f)
        curveTo(19.5f, 17f, 16f, 18.5f, 12f, 18.5f)
        curveTo(8f, 18.5f, 4.5f, 17f, 2f, 12f)
        close()
        circle(12f, 12f, 3f)
    }
    val EyeOff = strokeIcon("eye-off") {
        moveTo(4f, 4f); lineTo(20f, 20f)
        moveTo(9.9f, 5.9f)
        curveTo(10.6f, 5.7f, 11.3f, 5.5f, 12f, 5.5f)
        curveTo(16f, 5.5f, 19.5f, 7f, 22f, 12f)
        curveTo(20.4f, 15.2f, 18.2f, 17.2f, 15.5f, 18.1f)
        moveTo(6.6f, 6.6f)
        curveTo(4.7f, 8f, 3.2f, 9.8f, 2f, 12f)
        curveTo(4.5f, 17f, 8f, 18.5f, 12f, 18.5f)
        curveTo(13.1f, 18.5f, 14.2f, 18.3f, 15.2f, 18f)
        moveTo(9.9f, 9.9f)
        arcTo(3f, 3f, 0f, false, false, 14.1f, 14.1f)
    }
    val Swap = strokeIcon("swap") {
        moveTo(7f, 4f); lineTo(3f, 8f); lineTo(7f, 12f)
        moveTo(3f, 8f); horizontalLineTo(17f)
        moveTo(17f, 12f); lineTo(21f, 16f); lineTo(17f, 20f)
        moveTo(21f, 16f); horizontalLineTo(7f)
    }
    val ArrowDownCircle = strokeIcon("arrow-down-circle") {
        circle(12f, 12f, 9f)
        moveTo(12f, 7.5f); verticalLineTo(16f)
        moveTo(8.5f, 12.5f); lineTo(12f, 16f); lineTo(15.5f, 12.5f)
    }
    val ArrowUpCircle = strokeIcon("arrow-up-circle") {
        circle(12f, 12f, 9f)
        moveTo(12f, 16.5f); verticalLineTo(8f)
        moveTo(8.5f, 11.5f); lineTo(12f, 8f); lineTo(15.5f, 11.5f)
    }
    val ArrowUp = strokeIcon("arrow-up") {
        moveTo(12f, 19f); verticalLineTo(5f)
        moveTo(5.5f, 11.5f); lineTo(12f, 5f); lineTo(18.5f, 11.5f)
    }
    val ArrowDown = strokeIcon("arrow-down") {
        moveTo(12f, 5f); verticalLineTo(19f)
        moveTo(5.5f, 12.5f); lineTo(12f, 19f); lineTo(18.5f, 12.5f)
    }
    val Search = strokeIcon("search") {
        circle(11f, 11f, 7f)
        moveTo(20.5f, 20.5f); lineTo(16.2f, 16.2f)
    }
    val ChevronRight = strokeIcon("chevron-right", autoMirror = true) {
        moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
    }
    val ChevronDown = strokeIcon("chevron-down") {
        moveTo(5f, 9f); lineTo(12f, 16f); lineTo(19f, 9f)
    }
    val ChevronLeft = strokeIcon("chevron-left", autoMirror = true) {
        moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
    }
    val Close = strokeIcon("close") {
        moveTo(6f, 6f); lineTo(18f, 18f)
        moveTo(18f, 6f); lineTo(6f, 18f)
    }
    val Check = strokeIcon("check") {
        moveTo(4f, 12.5f); lineTo(9.5f, 18f); lineTo(20f, 6.5f)
    }
    val Pencil = strokeIcon("pencil") {
        moveTo(17f, 3.5f)
        curveTo(17.6f, 2.9f, 18.6f, 2.9f, 19.2f, 3.5f)
        lineTo(20.5f, 4.8f)
        curveTo(21.1f, 5.4f, 21.1f, 6.4f, 20.5f, 7f)
        lineTo(8f, 18.5f); lineTo(3.5f, 20f); lineTo(5f, 15.5f); close()
        moveTo(15f, 5.5f); lineTo(18.5f, 9f)
    }
    val ScanFrame = strokeIcon("scan-frame") {
        moveTo(3.5f, 8.5f); verticalLineTo(6f)
        curveTo(3.5f, 4.6f, 4.6f, 3.5f, 6f, 3.5f)
        horizontalLineTo(8.5f)
        moveTo(15.5f, 3.5f); horizontalLineTo(18f)
        curveTo(19.4f, 3.5f, 20.5f, 4.6f, 20.5f, 6f)
        verticalLineTo(8.5f)
        moveTo(20.5f, 15.5f); verticalLineTo(18f)
        curveTo(20.5f, 19.4f, 19.4f, 20.5f, 18f, 20.5f)
        horizontalLineTo(15.5f)
        moveTo(8.5f, 20.5f); horizontalLineTo(6f)
        curveTo(4.6f, 20.5f, 3.5f, 19.4f, 3.5f, 18f)
        verticalLineTo(15.5f)
        moveTo(7f, 12f); horizontalLineTo(17f)
    }
    val Trash = strokeIcon("trash") {
        moveTo(4f, 7f); horizontalLineTo(20f)
        moveTo(9f, 7f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(7f)
        moveTo(6f, 7f); lineTo(7f, 21f); horizontalLineTo(17f); lineTo(18f, 7f)
        moveTo(10f, 11f); verticalLineTo(17f)
        moveTo(14f, 11f); verticalLineTo(17f)
    }
    val Repeat = strokeIcon("repeat") {
        moveTo(17f, 2f); lineTo(21f, 6f); lineTo(17f, 10f)
        moveTo(3f, 11f)
        curveTo(3f, 8.2f, 5.2f, 6f, 8f, 6f)
        horizontalLineTo(21f)
        moveTo(7f, 22f); lineTo(3f, 18f); lineTo(7f, 14f)
        moveTo(21f, 13f)
        curveTo(21f, 15.8f, 18.8f, 18f, 16f, 18f)
        horizontalLineTo(3f)
    }
    val Refresh = strokeIcon("refresh") {
        moveTo(20f, 12f)
        arcTo(8f, 8f, 0f, false, true, 12f, 20f)
        arcTo(8f, 8f, 0f, false, true, 4f, 12f)
        arcTo(8f, 8f, 0f, false, true, 12f, 4f)
        arcTo(8f, 8f, 0f, false, true, 18.5f, 7.5f)
        moveTo(21f, 3f); verticalLineTo(8f); horizontalLineTo(16f)
    }
    val Lock = strokeIcon("lock") {
        rrect(5f, 11f, 14f, 10f, 2f)
        moveTo(8f, 11f); verticalLineTo(7f)
        arcTo(4f, 4f, 0f, false, true, 16f, 7f)
        verticalLineTo(11f)
        dot(12f, 16f)
    }
    val Shield = strokeIcon("shield") {
        moveTo(12f, 3f); lineTo(20f, 6f); verticalLineTo(12f)
        curveTo(20f, 17f, 16.5f, 20f, 12f, 21f)
        curveTo(7.5f, 20f, 4f, 17f, 4f, 12f)
        verticalLineTo(6f); close()
        moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.5f, 9.8f)
    }
    val Download = strokeIcon("download") {
        moveTo(12f, 3f); verticalLineTo(15f)
        moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
        moveTo(4f, 17f); verticalLineTo(20f)
        curveTo(4f, 20.6f, 4.4f, 21f, 5f, 21f)
        horizontalLineTo(19f)
        curveTo(19.6f, 21f, 20f, 20.6f, 20f, 20f)
        verticalLineTo(17f)
    }
    val Upload = strokeIcon("upload") {
        moveTo(12f, 15f); verticalLineTo(3f)
        moveTo(7.5f, 7.5f); lineTo(12f, 3f); lineTo(16.5f, 7.5f)
        moveTo(4f, 17f); verticalLineTo(20f)
        curveTo(4f, 20.6f, 4.4f, 21f, 5f, 21f)
        horizontalLineTo(19f)
        curveTo(19.6f, 21f, 20f, 20.6f, 20f, 20f)
        verticalLineTo(17f)
    }
    val Calendar = strokeIcon("calendar") {
        rrect(3f, 5f, 18f, 16f, 2f)
        moveTo(3f, 10f); horizontalLineTo(21f)
        moveTo(8f, 3f); verticalLineTo(7f)
        moveTo(16f, 3f); verticalLineTo(7f)
    }
    val Calculator = strokeIcon("calculator") {
        rrect(5f, 2f, 14f, 20f, 2f)
        moveTo(8f, 6f); horizontalLineTo(16f)
        dot(8.5f, 11f); dot(12f, 11f); dot(15.5f, 11f)
        dot(8.5f, 15f); dot(12f, 15f); dot(15.5f, 15f)
        dot(8.5f, 19f); dot(12f, 19f); dot(15.5f, 19f)
    }
    val Gear = strokeIcon("gear") {
        circle(12f, 12f, 3.2f)
        moveTo(12f, 2.5f); verticalLineTo(5f)
        moveTo(12f, 19f); verticalLineTo(21.5f)
        moveTo(2.5f, 12f); horizontalLineTo(5f)
        moveTo(19f, 12f); horizontalLineTo(21.5f)
        moveTo(5.3f, 5.3f); lineTo(7f, 7f)
        moveTo(17f, 17f); lineTo(18.7f, 18.7f)
        moveTo(18.7f, 5.3f); lineTo(17f, 7f)
        moveTo(7f, 17f); lineTo(5.3f, 18.7f)
    }
    val Tag = strokeIcon("tag") {
        moveTo(3f, 3f); horizontalLineTo(11f); lineTo(21f, 13f)
        lineTo(13f, 21f); lineTo(3f, 11f); close()
        dot(7.5f, 7.5f)
    }
    val Info = strokeIcon("info") {
        circle(12f, 12f, 9f)
        moveTo(12f, 11f); verticalLineTo(16.5f)
        dot(12f, 7.8f)
    }
    val Warning = strokeIcon("warning") {
        moveTo(12f, 3.5f); lineTo(22f, 20f); horizontalLineTo(2f); close()
        moveTo(12f, 10f); verticalLineTo(14.5f)
        dot(12f, 17.5f)
    }
    val Ban = strokeIcon("ban") {
        circle(12f, 12f, 9f)
        moveTo(5.6f, 5.6f); lineTo(18.4f, 18.4f)
    }
    val Message = strokeIcon("message") {
        rrect(3f, 4f, 18f, 13f, 3f)
        moveTo(8.5f, 21f); lineTo(10f, 17f)
    }
    val Smartphone = strokeIcon("smartphone") {
        rrect(7f, 2f, 10f, 20f, 2f)
        dot(12f, 18f)
    }
    // Gallery/photo frame: rounded frame, sun dot, mountain line.
    val Image = strokeIcon("image") {
        rrect(3f, 3f, 18f, 18f, 3f)
        circle(8.8f, 8.8f, 1.8f)
        moveTo(21f, 15.5f); lineTo(16f, 10.5f); lineTo(5f, 21f)
    }
    val Banknote = strokeIcon("banknote") {
        rrect(2f, 6f, 20f, 12f, 2f)
        circle(12f, 12f, 3f)
        dot(5.5f, 9.5f); dot(18.5f, 14.5f)
    }
    val Piggy = strokeIcon("piggy") {
        circle(12f, 13f, 7f)
        moveTo(7f, 8.5f); lineTo(6f, 5f); lineTo(10f, 6.5f)
        dot(15f, 11f)
        moveTo(9.5f, 6.5f); horizontalLineTo(14.5f)
        moveTo(8.5f, 19.5f); verticalLineTo(21.5f)
        moveTo(15.5f, 19.5f); verticalLineTo(21.5f)
    }
    val Card = strokeIcon("card") {
        rrect(2f, 5f, 20f, 14f, 2f)
        moveTo(2f, 10f); horizontalLineTo(22f)
    }
    val Target = strokeIcon("target") {
        circle(12f, 12f, 9f)
        circle(12f, 12f, 5f)
        dot(12f, 12f)
    }
    val Coffee = strokeIcon("coffee") {
        moveTo(5f, 9f); horizontalLineTo(16f); verticalLineTo(14f)
        curveTo(16f, 17.3f, 13.9f, 19.5f, 11f, 19.5f)
        curveTo(8.1f, 19.5f, 6f, 17.3f, 6f, 14f)
        verticalLineTo(9f)
        moveTo(16f, 10f); horizontalLineTo(17.5f)
        arcTo(2.8f, 2.8f, 0f, false, true, 17.5f, 15.6f)
        horizontalLineTo(16f)
        moveTo(8.5f, 2.5f); verticalLineTo(5.5f)
        moveTo(12.5f, 2.5f); verticalLineTo(5.5f)
    }
    val Plane = strokeIcon("plane") {
        moveTo(22f, 2f); lineTo(11f, 13f)
        moveTo(22f, 2f); lineTo(15f, 22f); lineTo(11f, 13f); lineTo(2f, 9f); close()
    }
    val Paw = strokeIcon("paw") {
        circle(12f, 16f, 4.2f)
        circle(4.8f, 10.5f, 1.9f)
        circle(8.8f, 6.8f, 2f)
        circle(15.2f, 6.8f, 2f)
        circle(19.2f, 10.5f, 1.9f)
    }
    val Pill = strokeIcon("pill") {
        moveTo(12.8f, 4.8f)
        arcTo(4.5f, 4.5f, 0f, false, true, 19.2f, 11.2f)
        lineTo(11.2f, 19.2f)
        arcTo(4.5f, 4.5f, 0f, false, true, 4.8f, 12.8f)
        close()
        moveTo(8.8f, 8.8f); lineTo(15.2f, 15.2f)
    }
    val Graduation = strokeIcon("graduation") {
        moveTo(12f, 4f); lineTo(22f, 9f); lineTo(12f, 14f); lineTo(2f, 9f); close()
        moveTo(6f, 11.3f); verticalLineTo(16f)
        curveTo(6f, 17.7f, 8.7f, 19f, 12f, 19f)
        curveTo(15.3f, 19f, 18f, 17.7f, 18f, 16f)
        verticalLineTo(11.3f)
        moveTo(22f, 9f); verticalLineTo(14f)
    }
    val Ball = strokeIcon("ball") {
        circle(12f, 12f, 9f)
        moveTo(12f, 8f); lineTo(15.2f, 10.3f); lineTo(14f, 14f)
        horizontalLineTo(10f); lineTo(8.8f, 10.3f); close()
        moveTo(12f, 8f); verticalLineTo(3.2f)
        moveTo(15.2f, 10.3f); lineTo(20.6f, 9f)
        moveTo(14f, 14f); lineTo(17f, 19.5f)
        moveTo(10f, 14f); lineTo(7f, 19.5f)
        moveTo(8.8f, 10.3f); lineTo(3.4f, 9f)
    }
    val Sparkles = strokeIcon("sparkles") {
        moveTo(11f, 3f); lineTo(12.8f, 8.2f); lineTo(18f, 10f)
        lineTo(12.8f, 11.8f); lineTo(11f, 17f); lineTo(9.2f, 11.8f)
        lineTo(4f, 10f); lineTo(9.2f, 8.2f); close()
        moveTo(18.5f, 15.5f); lineTo(19.3f, 17.7f); lineTo(21.5f, 18.5f)
        lineTo(19.3f, 19.3f); lineTo(18.5f, 21.5f); lineTo(17.7f, 19.3f)
        lineTo(15.5f, 18.5f); lineTo(17.7f, 17.7f); close()
    }
    val Backspace = strokeIcon("backspace") {
        moveTo(9f, 5f); horizontalLineTo(20f)
        curveTo(20.6f, 5f, 21f, 5.4f, 21f, 6f)
        verticalLineTo(18f)
        curveTo(21f, 18.6f, 20.6f, 19f, 20f, 19f)
        horizontalLineTo(9f); lineTo(3f, 12f); close()
        moveTo(12.5f, 9.5f); lineTo(17.5f, 14.5f)
        moveTo(17.5f, 9.5f); lineTo(12.5f, 14.5f)
    }
    val Stop = strokeIcon("stop") {
        moveTo(8f, 3f); horizontalLineTo(16f); lineTo(21f, 8f)
        verticalLineTo(16f); lineTo(16f, 21f); horizontalLineTo(8f)
        lineTo(3f, 16f); verticalLineTo(8f); close()
        rrect(9f, 9f, 6f, 6f, 1f)
    }
    val Sprout = strokeIcon("sprout") {
        moveTo(12f, 21f); verticalLineTo(11f)
        moveTo(12f, 11f)
        curveTo(12f, 7f, 9.5f, 4.5f, 5f, 4.5f)
        curveTo(5f, 9f, 7.5f, 11.5f, 12f, 11f)
        moveTo(12f, 9f)
        curveTo(12f, 5.5f, 14.5f, 3.5f, 19f, 3.5f)
        curveTo(19f, 8f, 16.5f, 10f, 12f, 9f)
    }
    val Inbox = strokeIcon("inbox") {
        moveTo(3f, 13f); lineTo(5.5f, 5f)
        curveTo(5.7f, 4.4f, 6.3f, 4f, 7f, 4f)
        horizontalLineTo(17f)
        curveTo(17.7f, 4f, 18.3f, 4.4f, 18.5f, 5f)
        lineTo(21f, 13f); verticalLineTo(19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        horizontalLineTo(5f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        verticalLineTo(13f)
        moveTo(3f, 13f); horizontalLineTo(9f); lineTo(10.5f, 15.5f)
        horizontalLineTo(13.5f); lineTo(15f, 13f); horizontalLineTo(21f)
    }
    val Globe = strokeIcon("globe") {
        circle(12f, 12f, 9f)
        moveTo(3f, 12f); horizontalLineTo(21f)
        moveTo(12f, 3f)
        curveTo(15f, 6f, 15f, 18f, 12f, 21f)
        curveTo(9f, 18f, 9f, 6f, 12f, 3f)
    }
    val Sun = strokeIcon("sun") {
        circle(12f, 12f, 4f)
        moveTo(12f, 2f); verticalLineTo(4.5f)
        moveTo(12f, 19.5f); verticalLineTo(22f)
        moveTo(2f, 12f); horizontalLineTo(4.5f)
        moveTo(19.5f, 12f); horizontalLineTo(22f)
        moveTo(4.9f, 4.9f); lineTo(6.7f, 6.7f)
        moveTo(17.3f, 17.3f); lineTo(19.1f, 19.1f)
        moveTo(19.1f, 4.9f); lineTo(17.3f, 6.7f)
        moveTo(6.7f, 17.3f); lineTo(4.9f, 19.1f)
    }
    val Coin = strokeIcon("coin") {
        circle(12f, 12f, 9f)
        circle(12f, 12f, 5f)
        dot(12f, 12f)
    }
    val Cat = strokeIcon("cat") {
        moveTo(5f, 10f); lineTo(4f, 4f); lineTo(9f, 7f)
        moveTo(19f, 10f); lineTo(20f, 4f); lineTo(15f, 7f)
        circle(12f, 13.5f, 7f)
        dot(9.5f, 13f); dot(14.5f, 13f)
        moveTo(10.5f, 16.5f); curveTo(11.2f, 17.2f, 12.8f, 17.2f, 13.5f, 16.5f)
    }
    val Bear = strokeIcon("bear") {
        circle(6.5f, 6.5f, 2.8f); circle(17.5f, 6.5f, 2.8f)
        circle(12f, 13f, 7.5f)
        dot(9.5f, 12f); dot(14.5f, 12f)
        circle(12f, 15.5f, 2.2f); dot(12f, 15f)
    }
    val Star = strokeIcon("star") {
        moveTo(12f, 3f); lineTo(14.7f, 8.8f); lineTo(21f, 9.5f)
        lineTo(16.3f, 13.8f); lineTo(17.8f, 20f); lineTo(12f, 16.7f)
        lineTo(6.2f, 20f); lineTo(7.7f, 13.8f); lineTo(3f, 9.5f)
        lineTo(9.3f, 8.8f); close()
    }
    val Rocket = strokeIcon("rocket") {
        moveTo(12f, 2.5f)
        curveTo(16f, 5.5f, 17.5f, 10f, 16.5f, 15f)
        lineTo(12f, 18f); lineTo(7.5f, 15f)
        curveTo(6.5f, 10f, 8f, 5.5f, 12f, 2.5f)
        circle(12f, 9.5f, 2.2f)
        moveTo(7.5f, 13f); lineTo(4.5f, 17f); lineTo(8f, 17.5f)
        moveTo(16.5f, 13f); lineTo(19.5f, 17f); lineTo(16f, 17.5f)
        moveTo(10.5f, 19.5f); curveTo(11f, 21f, 13f, 21f, 13.5f, 19.5f)
    }
    val Telegram = strokeIcon("telegram") {
        moveTo(21f, 4f); lineTo(3f, 11f); lineTo(9f, 13f)
        lineTo(11f, 19f); lineTo(14f, 15f); lineTo(19f, 19f)
        close()
        moveTo(9f, 13f); lineTo(18f, 6f)
    }
    val Github = filledIcon("github") {
        moveTo(12f, 2f)
        arcToRelative(10f, 10f, 0f, false, false, -3.16f, 19.49f)
        curveToRelative(0.5f, 0.09f, 0.68f, -0.22f, 0.68f, -0.48f)
        verticalLineToRelative(-1.7f)
        curveToRelative(-2.78f, 0.6f, -3.37f, -1.34f, -3.37f, -1.34f)
        curveToRelative(-0.45f, -1.16f, -1.11f, -1.47f, -1.11f, -1.47f)
        curveToRelative(-0.91f, -0.62f, 0.07f, -0.61f, 0.07f, -0.61f)
        curveToRelative(1f, 0.07f, 1.53f, 1.03f, 1.53f, 1.03f)
        curveToRelative(0.9f, 1.53f, 2.34f, 1.09f, 2.91f, 0.83f)
        curveToRelative(0.09f, -0.65f, 0.35f, -1.09f, 0.63f, -1.34f)
        curveToRelative(-2.22f, -0.25f, -4.55f, -1.11f, -4.55f, -4.94f)
        curveToRelative(0f, -1.09f, 0.39f, -1.98f, 1.03f, -2.68f)
        curveToRelative(-0.1f, -0.25f, -0.45f, -1.27f, 0.1f, -2.65f)
        curveToRelative(0f, 0f, 0.84f, -0.27f, 2.75f, 1.03f)
        arcToRelative(9.56f, 9.56f, 0f, false, true, 5f, 0f)
        curveToRelative(1.91f, -1.3f, 2.75f, -1.03f, 2.75f, -1.03f)
        curveToRelative(0.55f, 1.38f, 0.2f, 2.4f, 0.1f, 2.65f)
        curveToRelative(0.64f, 0.7f, 1.03f, 1.59f, 1.03f, 2.68f)
        curveToRelative(0f, 3.84f, -2.34f, 4.68f, -4.57f, 4.68f)
        curveToRelative(-0.36f, 0.31f, -0.68f, 0.92f, -0.68f, 1.85f)
        verticalLineToRelative(2.73f)
        curveToRelative(0f, 0.27f, 0.18f, 0.58f, 0.69f, 0.48f)
        arcTo(10f, 10f, 0f, false, false, 12f, 2f)
        close()
    }
    val Moon = strokeIcon("moon") {
        moveTo(20f, 14.5f)
        curveTo(18.5f, 18f, 15.5f, 20.5f, 12f, 20.5f)
        curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
        curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
        curveTo(11f, 6f, 11.5f, 9f, 13.5f, 11f)
        curveTo(15.5f, 13f, 18f, 13.8f, 20f, 14.5f)
        close()
    }
}

/** Vector icon for a default category name; null for custom categories (emoji fallback). */
fun categoryVectorIcon(name: String?): ImageVector? = when (name) {
    "Makan & Minum" -> AppIcons.Food
    "Transport" -> AppIcons.Car
    "Hiburan" -> AppIcons.Game
    "Belanja" -> AppIcons.Bag
    "Tagihan" -> AppIcons.Bill
    "Kesehatan" -> AppIcons.Heart
    "Pendidikan" -> AppIcons.Book
    "Gaji" -> AppIcons.Briefcase
    "Freelance" -> AppIcons.Laptop
    "Investasi" -> AppIcons.Chart
    "Hadiah" -> AppIcons.Gift
    "Lainnya" -> AppIcons.Box
    else -> null
}

/** Vector icon for a stored emoji choice (wallet/category pickers); null = show emoji text. */
fun emojiVectorIcon(emoji: String): ImageVector? = when (emoji) {
    "👛" -> AppIcons.Wallet
    "🏦" -> AppIcons.Bank
    "📱" -> AppIcons.Smartphone
    "💵" -> AppIcons.Banknote
    "🐷" -> AppIcons.Piggy
    "💳" -> AppIcons.Card
    "📈" -> AppIcons.Chart
    "🎯" -> AppIcons.Target
    "🍔" -> AppIcons.Food
    "🚗" -> AppIcons.Car
    "🎮" -> AppIcons.Game
    "🛍️" -> AppIcons.Bag
    "🧾" -> AppIcons.Bill
    "🏥" -> AppIcons.Heart
    "📚" -> AppIcons.Book
    "📦" -> AppIcons.Box
    "💼" -> AppIcons.Briefcase
    "💻" -> AppIcons.Laptop
    "🎁" -> AppIcons.Gift
    "☕" -> AppIcons.Coffee
    "🏠" -> AppIcons.Home
    "✈️" -> AppIcons.Plane
    "🐶" -> AppIcons.Paw
    "💊" -> AppIcons.Pill
    "🎓" -> AppIcons.Graduation
    "⚽" -> AppIcons.Ball
    "💄" -> AppIcons.Sparkles
    "🔁" -> AppIcons.Repeat
    "💜" -> AppIcons.Heart
    else -> null
}
