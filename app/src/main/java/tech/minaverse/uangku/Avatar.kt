package tech.minaverse.uangku

import kotlin.math.roundToInt

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.FileOutputStream

/** One truly minimalist preset: flat soft 2-stop gradient + single clean motif. */
class AvatarOption(
    val id: String,
    val colors: List<Color>,
    val kind: String,
    val accent: Color
)

object AvatarPackage {
    const val INITIAL = "initial"
    const val PHOTO_PREFIX = "photo:"

    val options: List<AvatarOption> = listOf(
        AvatarOption("wallet", listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)), "wallet", Color.White),
        AvatarOption("coin", listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)), "coin", Color.White),
        AvatarOption("piggy", listOf(Color(0xFFEC4899), Color(0xFFF472B6)), "piggy", Color.White),
        AvatarOption("sprout", listOf(Color(0xFF10B981), Color(0xFF34D399)), "sprout", Color.White),
        AvatarOption("cat", listOf(Color(0xFF8B5CF6), Color(0xFFA78BFA)), "cat", Color.White),
        AvatarOption("bear", listOf(Color(0xFFD97706), Color(0xFFF59E0B)), "bear", Color.White),
        AvatarOption("owl", listOf(Color(0xFF4F46E5), Color(0xFF6366F1)), "owl", Color.White),
        AvatarOption("fox", listOf(Color(0xFFF97316), Color(0xFFFB923C)), "fox", Color.White),
        AvatarOption("panda", listOf(Color(0xFF14B8A6), Color(0xFF2DD4BF)), "panda", Color.White),
        AvatarOption("bunny", listOf(Color(0xFFD946EF), Color(0xFFF472B6)), "bunny", Color.White),
        AvatarOption("rocket", listOf(Color(0xFF6D28D9), Color(0xFF8B5CF6)), "rocket", Color.White),
        AvatarOption("crown", listOf(Color(0xFFDB2777), Color(0xFFF472B6)), "crown", Color.White)
    )

    // Legacy preset ids from the first avatar package keep working.
    private val aliases = mapOf(
        "astro" to "rocket", "queen" to "crown", "frog" to "sprout",
        "star" to "crown", "heart" to "bunny", "sparkles" to "owl",
        "target" to "fox", "gift" to "panda", "robot" to "rocket"
    )

    fun option(id: String): AvatarOption? =
        options.firstOrNull { it.id == (aliases[id] ?: id) }
    fun isPhoto(value: String): Boolean = value.startsWith(PHOTO_PREFIX)
    fun isValid(value: String): Boolean =
        value == INITIAL || option(value) != null ||
            (isPhoto(value) && value.removePrefix(PHOTO_PREFIX).toLongOrNull() != null)

    fun brush(option: AvatarOption): Brush = Brush.linearGradient(option.colors)

    fun photoFile(context: Context): File = File(context.filesDir, "avatar_photo.jpg")

    /**
     * Save a gallery photo as avatar: EXIF-aware, center-cropped square,
     * downscaled to 512px JPEG in filesDir. The photo itself is NOT in
     * the JSON backup (only the choice string is); restoring "photo:..."
     * without the file falls back to the initial letter.
     */
    fun savePhoto(context: Context, uri: Uri): Boolean = runCatching {
        val bitmap = PhotoDecode.decode("avatar.savePhoto", context, uri) { w, h ->
            var sample = 1
            while (w / (sample * 2) >= 512 && h / (sample * 2) >= 512) sample *= 2
            sample
        } ?: return false
        val side = minOf(bitmap.width, bitmap.height)
        val cropped = Bitmap.createBitmap(
            bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
        val scaled = if (side > 512)
            Bitmap.createScaledBitmap(cropped, 512, 512, true) else cropped
        FileOutputStream(photoFile(context)).use {
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, it)
        }
        true
    }.onFailure { PhotoDecode.logFailure("avatar.savePhoto", context, uri, it) }
        .getOrDefault(false)
}

/**
 * Truly minimalist artwork: one clean white motif, refined stroke,
 * generous whitespace. No orbit, orb, sparkle, or layered scene.
 * Coordinates normalized to 100x100; motif sits inside 30..70.
 */
@Composable
fun AvatarArtwork(option: AvatarOption, size: Int) {
    Canvas(Modifier.size(size.dp)) {
        val u = this.size.minDimension / 100f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        val ink = Color.White
        fun circ(x: Float, y: Float, r: Float) = drawCircle(ink, r * u, o(x, y))
        fun ring(x: Float, y: Float, r: Float, w: Float = 3.4f) =
            drawCircle(ink, r * u, o(x, y), style = Stroke(w * u))
        fun ellRing(x: Float, y: Float, w: Float, h: Float, sw: Float = 3.4f) =
            drawOval(ink, o(x - w / 2, y - h / 2), Size(w * u, h * u), style = Stroke(sw * u))
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 3.4f) =
            drawLine(ink, o(x1, y1), o(x2, y2), w * u, StrokeCap.Round)
        fun path(w: Float = 3.4f, block: Path.() -> Unit) =
            drawPath(Path().apply(block), ink, style = Stroke(w * u, cap = StrokeCap.Round))
        fun tri(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) =
            path { moveTo(x1*u,y1*u); lineTo(x2*u,y2*u); lineTo(x3*u,y3*u); close() }
        fun eyes(y: Float, dx: Float) { circ(50f-dx,y,2.4f); circ(50f+dx,y,2.4f) }

        when (option.kind) {
            "wallet" -> {
                drawRoundRect(ink, o(30f,36f), Size(40f*u,28f*u),
                    CornerRadius(7f*u,7f*u), style = Stroke(3.4f*u))
                circ(62f,50f,2.6f)
            }
            "coin" -> { ring(50f,50f,17f); line(50f,41f,50f,59f) }
            "piggy" -> {
                ellRing(48f,52f,40f,30f); ring(62f,53f,6f,3f)
                circ(42f,48f,2.4f); line(42f,37f,54f,37f,3f)
            }
            "sprout" -> {
                line(50f,68f,50f,44f)
                path { moveTo(50f*u,48f*u); cubicTo(40f*u,48f*u,33f*u,41f*u,32f*u,31f*u)
                    cubicTo(42f*u,32f*u,49f*u,39f*u,50f*u,48f*u) }
                path { moveTo(50f*u,42f*u); cubicTo(59f*u,40f*u,66f*u,33f*u,67f*u,24f*u)
                    cubicTo(58f*u,25f*u,51f*u,32f*u,50f*u,42f*u) }
            }
            "cat" -> {
                tri(34f,44f,37f,28f,47f,37f); tri(66f,44f,63f,28f,53f,37f)
                ring(50f,56f,18f); eyes(54f,7f)
            }
            "bear" -> {
                ring(35f,36f,7f); ring(65f,36f,7f); ring(50f,57f,19f); eyes(55f,7f)
            }
            "owl" -> {
                ellRing(50f,52f,34f,42f); ring(43f,47f,5.5f,3f); ring(57f,47f,5.5f,3f)
                circ(43f,47f,1.8f); circ(57f,47f,1.8f)
            }
            "fox" -> {
                tri(34f,44f,37f,27f,47f,37f); tri(66f,44f,63f,27f,53f,37f)
                path { moveTo(35f*u,44f*u); cubicTo(37f*u,60f*u,43f*u,68f*u,50f*u,72f*u)
                    cubicTo(57f*u,68f*u,63f*u,60f*u,65f*u,44f*u) }
                eyes(52f,7f)
            }
            "panda" -> {
                circ(34f,35f,7f); circ(66f,35f,7f); ring(50f,57f,19f); eyes(55f,7f)
            }
            "bunny" -> {
                ellRing(41f,34f,11f,30f); ellRing(59f,34f,11f,30f)
                ring(50f,63f,16f); eyes(61f,6f)
            }
            "rocket" -> {
                path { moveTo(50f*u,28f*u); cubicTo(59f*u,37f*u,61f*u,48f*u,59f*u,60f*u)
                    lineTo(41f*u,60f*u); cubicTo(39f*u,48f*u,41f*u,37f*u,50f*u,28f*u) }
                ring(50f,45f,5f,3f); line(45f,66f,50f,73f,3f); line(55f,66f,50f,73f,3f)
            }
            else -> { // crown
                path { moveTo(32f*u,62f*u); lineTo(35f*u,40f*u); lineTo(44f*u,52f*u)
                    lineTo(50f*u,36f*u); lineTo(56f*u,52f*u); lineTo(65f*u,40f*u)
                    lineTo(68f*u,62f*u); close() }
                line(34f,69f,66f,69f)
            }
        }
    }
}

/**
 * Save editor crop as 512px square avatar JPEG. Frame is square.
 * Uses the same integer [CropGeometry] layout the editor rendered,
 * on the same normalized bitmap (CardWallpaper.decodeForEdit), so
 * the saved square is the visible square. The visible interval can
 * differ by at most 1 bitmap px between axes (integer displayed
 * size); the square is centered inside it, shifting framing by at
 * most 0.5 bitmap px instead of the old independent round+clamp,
 * which shifted more on small bitmaps and at maximum pan.
 */
fun AvatarPackage.saveCropped(
    context: Context, bitmap: Bitmap,
    framePx: Float, zoom: Float, offsetXPx: Float, offsetYPx: Float
): Boolean = runCatching {
    if (framePx <= 0f) return false
    val frame = framePx.roundToInt()
    val crop = CropGeometry.layout(
        bitmap.width, bitmap.height, frame, frame, zoom, offsetXPx, offsetYPx
    ).crop
    val side = minOf(crop.width, crop.height)
    val x = crop.x + (crop.width - side) / 2
    val y = crop.y + (crop.height - side) / 2
    val cropped = Bitmap.createBitmap(bitmap, x, y, side, side)
    val scaled = Bitmap.createScaledBitmap(cropped, 512, 512, true)
    FileOutputStream(photoFile(context)).use {
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, it)
    }
    true
}.getOrDefault(false)

/**
 * Custom avatar crop editor: square frame with circle guide, drag to
 * pan, pinch or slider to zoom. Reuses CardWallpaper.decodeForEdit
 * (EXIF-aware decode) and the wallpaper editor interaction pattern.
 */
@Composable
fun AvatarCropEditor(uri: Uri, onCancel: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val p = LocalPalette.current
    val bitmap = remember(uri) { CardWallpaper.decodeForEdit(context, uri) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var framePx by remember { mutableFloatStateOf(0f) }

    // Snap pan state to the integer layout actually rendered (and
    // later saved), clamping at the bitmap edges.
    fun clampOffsets() {
        if (bitmap == null || framePx <= 0f) return
        val frame = framePx.roundToInt()
        val layout = CropGeometry.layout(
            bitmap.width, bitmap.height, frame, frame, zoom, offsetX, offsetY
        )
        offsetX = layout.offsetX(frame)
        offsetY = layout.offsetY(frame)
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = p.bg) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(s.cropAvatarTitle, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, color = p.textPrimary)
                Text(s.cropAvatarHint, fontSize = 13.sp, color = p.textSecondary)
                if (bitmap == null) {
                    Text(s.cropWallpaperFailed, color = p.danger)
                } else {
                    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                            .clip(CircleShape).background(Color.Black)
                            .onSizeChanged { framePx = it.width.toFloat() }
                            .pointerInput(bitmap) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                    offsetX += pan.x
                                    offsetY += pan.y
                                    clampOffsets()
                                }
                            }
                    ) {
                        if (framePx > 0f) {
                            // Integer layout shared with saveCropped.
                            val frame = framePx.roundToInt()
                            val layout = CropGeometry.layout(
                                bitmap.width, bitmap.height, frame, frame,
                                zoom, offsetX, offsetY
                            )
                            val density = LocalDensity.current
                            // requiredSize: plain size() would be coerced to the frame
                            // constraints, stretching the photo (FillBounds).
                            Image(
                                bitmap = imageBitmap, contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .requiredSize(
                                        with(density) { layout.dispW.toDp() },
                                        with(density) { layout.dispH.toDp() })
                                    .offset {
                                        IntOffset(layout.left, layout.top)
                                    }
                            )
                        }
                        Box(Modifier.matchParentSize()
                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.cropWallpaperZoom, color = p.textSecondary,
                            fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Slider(value = zoom,
                            onValueChange = { zoom = it; clampOffsets() },
                            valueRange = 1f..4f, modifier = Modifier.weight(1f))
                        Text("${(zoom * 100).toInt()}%", color = p.textPrimary,
                            fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onCancel,
                        modifier = Modifier.weight(1f)) { Text(s.cancel) }
                    Button(
                        onClick = {
                            if (bitmap != null && AvatarPackage.saveCropped(
                                    context, bitmap, framePx, zoom, offsetX, offsetY)
                            ) onSaved() else onCancel()
                        },
                        enabled = bitmap != null && framePx > 0f,
                        modifier = Modifier.weight(1f)
                    ) { Text(s.save) }
                }
            }
        }
    }
}
