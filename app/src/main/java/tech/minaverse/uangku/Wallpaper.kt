package tech.minaverse.uangku

import kotlin.math.roundToInt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.FileOutputStream


/**
 * Shared picked-photo decoding for wallpaper + avatar.
 *
 * EXIF orientation is strictly best-effort: ExifInterface throws
 * IOException for formats it does not parse (e.g. AVIF/GIF/BMP and
 * some PNG/WebP variants), and that must never fail an otherwise
 * decodable photo. If BitmapFactory cannot decode the image at all
 * (HEIC/HEIF/AVIF on some devices), fall back to ImageDecoder,
 * which handles those formats and applies EXIF orientation itself,
 * so the fallback result must NOT be rotated again. Every failure
 * is logged (tag UangKuPhoto, with uri + mime) instead of being
 * swallowed silently by runCatching.
 */
internal object PhotoDecode {
    private const val TAG = "UangKuPhoto"

    fun logFailure(op: String, context: Context, uri: Uri, error: Throwable? = null) {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val message = "$op failed uri=$uri mime=$mime"
        if (error != null) Log.e(TAG, message, error) else Log.e(TAG, message)
    }

    /**
     * EXIF orientation matrix for ALL 8 orientations, null when normal
     * or unreadable. Never throws. Handling only the 90/180/270
     * rotations (the old code) left flipped/transposed photos (common
     * for front-camera selfies, orientations 2/4/5/7) mirrored in the
     * editor and the saved file, while the ImageDecoder fallback
     * applied the flip itself -- so the same photo framed differently
     * depending on format/decoder. Both paths now agree.
     */
    private fun exifMatrix(context: Context, uri: Uri): Matrix? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            when (ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL ->
                    Matrix().apply { setScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_180 ->
                    Matrix().apply { setRotate(180f) }
                ExifInterface.ORIENTATION_FLIP_VERTICAL ->
                    Matrix().apply { setRotate(180f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_TRANSPOSE ->
                    Matrix().apply { setRotate(90f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_90 ->
                    Matrix().apply { setRotate(90f) }
                ExifInterface.ORIENTATION_TRANSVERSE ->
                    Matrix().apply { setRotate(270f); postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_ROTATE_270 ->
                    Matrix().apply { setRotate(270f) }
                else -> null
            }
        }
    }.onFailure {
        // Best-effort only: log and keep the unrotated bitmap.
        logFailure("exifMatrix", context, uri, it)
    }.getOrNull()

    /**
     * Decode [uri] sampled by [sampleFor] (given source width/height)
     * with EXIF orientation applied, or null (logged) on failure.
     */
    fun decode(
        op: String, context: Context, uri: Uri,
        sampleFor: (width: Int, height: Int) -> Int
    ): Bitmap? {
        val resolver = context.contentResolver

        // Primary path: BitmapFactory + best-effort EXIF rotation.
        val factoryError = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sampleFor(bounds.outWidth, bounds.outHeight)
                        .coerceAtLeast(1)
                }
                val bitmap = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                }
                if (bitmap != null) {
                    val matrix = exifMatrix(context, uri)
                    return if (matrix != null) {
                        Bitmap.createBitmap(
                            bitmap, 0, 0, bitmap.width, bitmap.height,
                            matrix, true
                        )
                    } else bitmap
                }
            }
            null
        }.exceptionOrNull()

        // Fallback: ImageDecoder (HEIC/HEIF/AVIF/WebP). It applies
        // EXIF orientation itself, so no manual rotation here.
        // ALLOCATOR_SOFTWARE keeps the bitmap croppable/compressible.
        return runCatching {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val sample = sampleFor(info.size.width, info.size.height)
                if (sample > 1) decoder.setTargetSampleSize(sample)
            }
        }.onFailure {
            logFailure(op, context, uri, it)
            if (factoryError != null) {
                logFailure("$op (BitmapFactory)", context, uri, factoryError)
            }
        }.getOrNull()
    }
}

/**
 * Single source of truth for crop-editor geometry, shared by the
 * wallpaper and avatar editors AND their save paths.
 *
 * Why this exists: the old code computed the editor display in
 * fractional pixels (then Compose rounded the requiredSize and the
 * IntOffset for layout) while save recomputed the crop from the
 * unrounded floats, rounded crop size and origin independently, and
 * clamped the origin afterwards. Each step is sub-pixel to ~1 bitmap
 * px, but the relative error grows as the decoded bitmap gets
 * smaller, and at maximum pan the post-hoc clamp shifted the saved
 * crop away from the edge the editor was showing. The wallpaper
 * save additionally derived crop height from TARGET_ASPECT while
 * the editor showed frameHeightPx, and scaled to 1200x545
 * (aspect 2.2018, not 2.2), so ContentScale.Crop in the 2.2-aspect
 * preview trimmed the sides again. Net effect: framing drift that
 * depended on source resolution and frame size.
 *
 * Here the layout is integer-exact by construction: [layout] first
 * fixes the displayed bitmap size and its integer offset inside the
 * frame (exactly what the editor renders), then derives the crop
 * rectangle in bitmap pixels from that same integer rectangle via
 * per-axis rational mapping of the visible interval endpoints.
 * Editor and save call this with the same inputs on the same
 * normalized bitmap, so the saved interval is the visible interval
 * (endpoint rounding < 0.5 bitmap px; edges exact at maximum pan).
 */
internal object CropGeometry {

    data class CropRect(val x: Int, val y: Int, val width: Int, val height: Int)

    data class Layout(
        /** Displayed bitmap size in frame pixels (integer, as rendered). */
        val dispW: Int,
        val dispH: Int,
        /** Displayed bitmap top-left inside the frame (integer, <= 0). */
        val left: Int,
        val top: Int,
        /** Visible region in bitmap pixels: exactly what save crops. */
        val crop: CropRect
    ) {
        /** Pan offsets that reproduce [left]/[top] exactly. */
        fun offsetX(frameW: Int): Float = left - (frameW - dispW) / 2f
        fun offsetY(frameH: Int): Float = top - (frameH - dispH) / 2f
    }

    fun layout(
        bitmapW: Int, bitmapH: Int,
        frameW: Int, frameH: Int,
        zoom: Float, offsetXPx: Float, offsetYPx: Float
    ): Layout {
        val bw = bitmapW.coerceAtLeast(1)
        val bh = bitmapH.coerceAtLeast(1)
        val fw = frameW.coerceAtLeast(1)
        val fh = frameH.coerceAtLeast(1)
        val baseScale = maxOf(fw.toFloat() / bw, fh.toFloat() / bh)
        val totalScale = baseScale * zoom.coerceIn(1f, 4f)
        // Integer displayed size, never smaller than the frame
        // (cover), with the second axis derived from the first so
        // the displayed aspect stays the bitmap aspect (rounding
        // both axes independently from totalScale skews it).
        var dispW = maxOf(fw, (bw * totalScale).roundToInt())
        var dispH = (dispW.toFloat() * bh / bw).roundToInt()
        if (dispH < fh) {
            dispH = fh
            dispW = maxOf(fw, (dispH.toFloat() * bw / bh).roundToInt())
        }
        // Integer top-left, clamped so the frame is always covered;
        // at maximum pan the bitmap edge aligns with the frame edge.
        val left = ((fw - dispW) / 2f + offsetXPx).roundToInt()
            .coerceIn(fw - dispW, 0)
        val top = ((fh - dispH) / 2f + offsetYPx).roundToInt()
            .coerceIn(fh - dispH, 0)
        // Visible interval endpoints mapped back to bitmap pixels.
        // left == 0 -> x0 == 0; left == fw - dispW with dispW == fw
        // (cover-limiting axis) -> x1 == bw. No post-hoc shifting.
        var x0 = (-left.toDouble() * bw / dispW).roundToInt()
            .coerceIn(0, bw - 1)
        var x1 = ((fw - left).toDouble() * bw / dispW).roundToInt()
            .coerceIn(x0 + 1, bw)
        var y0 = (-top.toDouble() * bh / dispH).roundToInt()
            .coerceIn(0, bh - 1)
        var y1 = ((fh - top).toDouble() * bh / dispH).roundToInt()
            .coerceIn(y0 + 1, bh)
        // Degenerate tiny bitmaps: keep a non-empty rect inside.
        if (x1 - x0 < 1) { x0 = (bw - 1).coerceAtLeast(0); x1 = bw }
        if (y1 - y0 < 1) { y0 = (bh - 1).coerceAtLeast(0); y1 = bh }
        return Layout(dispW, dispH, left, top,
            CropRect(x0, y0, x1 - x0, y1 - y0))
    }
}

/**
 * Custom wallpaper for the Total Saldo card.
 *
 * The picked photo is center-cropped to the card aspect, downscaled and
 * stored as a single JPEG in filesDir. Like the avatar photo it is
 * embedded base64 in the JSON backup ("cardWallpaper" + the
 * "balance_card_wallpaper" meta timestamp), so restore after
 * reinstall brings it back; old backups without it keep whatever
 * wallpaper file already exists. The home-screen widget always
 * stays on a gradient theme.
 */
object CardWallpaper {
    private const val FILE_NAME = "card_wallpaper.jpg"
    // Fallback aspect only. The Home balance card is NOT 2.2: its
    // height is content-driven (padding + balance + net row + mini
    // stats, ~221dp) while its width follows the screen, so on a
    // typical phone it is ~1.6. The old code cropped/saved at 2.2
    // and the Tema Kartu preview was forced to 2.2, but Home then
    // displayed the 2.2 JPEG with ContentScale.Crop in a ~1.6 box,
    // trimming ~27% of the width the editor had shown -- the main
    // preview-vs-applied mismatch. Now CardThemeScreen measures a
    // preview built with the exact Home card metrics and passes
    // that aspect to the editor, and saveCropped writes a JPEG of
    // exactly the cropped aspect, so Crop on Home/preview (same
    // width, same content height) shows the whole saved frame.
    const val TARGET_ASPECT = 2.2f // fallback if unmeasured
    private const val TARGET_WIDTH = 1210
    private const val TARGET_HEIGHT = 550 // fallback output height
    // Canonical long edge of the one bitmap shared by editor + save.
    private const val MAX_EDIT_DIM = 2400

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun exists(context: Context): Boolean =
        file(context).let { it.exists() && it.length() > 0 }

    fun delete(context: Context) {
        runCatching { file(context).delete() }
    }

    /** Decode + crop + compress the picked image. Returns success. */
    fun saveFromUri(context: Context, uri: Uri): Boolean = runCatching {
        val bitmap = PhotoDecode.decode("wallpaper.saveFromUri", context, uri) { w, _ ->
            var sample = 1
            while (w / (sample * 2) >= TARGET_WIDTH) sample *= 2
            sample
        } ?: return false

        // Center-crop to the exact card aspect, then scale to the
        // exact output size (never leave a non-2.2 JPEG behind for
        // Crop surfaces to re-trim, whatever the source resolution).
        val cropWidth: Int
        val cropHeight: Int
        if (bitmap.width.toFloat() / bitmap.height > TARGET_ASPECT) {
            cropHeight = bitmap.height
            cropWidth = (cropHeight * TARGET_ASPECT).roundToInt()
                .coerceIn(1, bitmap.width)
        } else {
            cropWidth = bitmap.width
            cropHeight = (cropWidth / TARGET_ASPECT).roundToInt()
                .coerceIn(1, bitmap.height)
        }
        val x = (bitmap.width - cropWidth) / 2
        val y = (bitmap.height - cropHeight) / 2
        val cropped = Bitmap.createBitmap(bitmap, x, y, cropWidth, cropHeight)
        val scaled = Bitmap.createScaledBitmap(
            cropped, TARGET_WIDTH, TARGET_HEIGHT, true
        )

        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        FileOutputStream(tmp).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        val target = file(context)
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    }.onFailure { PhotoDecode.logFailure("wallpaper.save", context, uri, it) }
        .getOrDefault(false)


    /**
     * Decode picked photo for editing: EXIF applied, then normalized
     * to ONE canonical bitmap (long edge exactly [MAX_EDIT_DIM] when
     * the source is larger, untouched when smaller) that both the
     * editor display and saveCropped use.
     *
     * Normalization matters because power-of-two downsampling alone
     * is resolution-dependent: a 4799px source decoded at sample 1
     * while a 4800px source decoded at sample 2 (2400px), and
     * BitmapFactory vs the ImageDecoder fallback round sampled
     * dimensions differently, so the same photo could enter the
     * editor with different dimensions/aspect depending on its exact
     * resolution and format. The sample step below only bounds the
     * decode (result long edge in [MAX_EDIT_DIM, 2*MAX_EDIT_DIM); the exact
     * scale to the canonical size removes that variance. Sample is
     * chosen on max(w, h), which EXIF rotation/flips do not change,
     * so orientation cannot change the sampling either. Small images
     * are never upscaled here; geometry handles them as-is.
     */
    fun decodeForEdit(context: Context, uri: Uri): Bitmap? {
        val decoded = PhotoDecode.decode("decodeForEdit", context, uri) { w, h ->
            var sample = 1
            while (maxOf(w, h) / (sample * 2) >= MAX_EDIT_DIM) sample *= 2
            sample
        } ?: return null
        val longEdge = maxOf(decoded.width, decoded.height)
        if (longEdge <= MAX_EDIT_DIM) return decoded
        val scale = MAX_EDIT_DIM.toFloat() / longEdge
        val w = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val h = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(decoded, w, h, true)
    }

    /**
     * Save the editor crop. [frameWidthPx]/[frameHeightPx] is the card
     * frame on screen, [zoom] >= 1, offsets are pan in frame pixels.
     * Output is scaled to [TARGET_WIDTH] JPEG as before.
     */
    fun saveCropped(
        context: Context, bitmap: Bitmap,
        frameWidthPx: Float, frameHeightPx: Float,
        zoom: Float, offsetXPx: Float, offsetYPx: Float
    ): Boolean = runCatching {
        if (frameWidthPx <= 0f || frameHeightPx <= 0f) return false
        // Same integer layout the editor rendered, on the same
        // normalized bitmap: crop == visible interval by construction.
        // (Frame size arrives as Float for API compatibility but is
        // always the integer pixel size from onSizeChanged.)
        val crop = CropGeometry.layout(
            bitmap.width, bitmap.height,
            frameWidthPx.roundToInt(), frameHeightPx.roundToInt(),
            zoom, offsetXPx, offsetYPx
        ).crop
        val cropped = Bitmap.createBitmap(
            bitmap, crop.x, crop.y, crop.width, crop.height
        )
        // Output aspect == cropped aspect exactly (height derived
        // from the crop, not a fixed 550): no re-trim by Crop when
        // Home/preview display it at the measured card aspect.
        val outHeight = (TARGET_WIDTH.toFloat() * crop.height /
            crop.width).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(
            cropped, TARGET_WIDTH, outHeight, true
        )
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        FileOutputStream(tmp).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        val target = file(context)
        if (target.exists()) target.delete()
        check(tmp.renameTo(target)) { "rename wallpaper tmp failed" }
        true
    }.onFailure {
        Log.e("UangKuPhoto", "wallpaper.saveCropped failed", it)
    }.getOrDefault(false)

    fun loadBitmap(context: Context): ImageBitmap? = runCatching {
        val f = file(context)
        if (!f.exists() || f.length() == 0L) return null
        BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
    }.getOrNull()
}

/** Remembered wallpaper bitmap; [version] busts the cache on change. */
@Composable
fun rememberCardWallpaper(version: String?): ImageBitmap? {
    val context = LocalContext.current
    return remember(version) {
        if (version == null) null else CardWallpaper.loadBitmap(context)
    }
}

/**
 * Full-screen wallpaper crop editor: card-ratio frame, drag to pan,
 * pinch or slider to zoom, dark overlay + sample card text so the
 * user can judge readability before saving.
 */
@Composable
fun WallpaperCropEditor(
    uri: Uri,
    // Measured Home-card aspect (width/height) from CardThemeScreen;
    // the editor frame must match the applied card, not a constant.
    aspect: Float = CardWallpaper.TARGET_ASPECT,
    totalBalanceText: String,
    incomeLabel: String,
    incomeText: String,
    expenseLabel: String,
    expenseText: String,
    onCancel: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val p = LocalPalette.current
    val bitmap = remember(uri) { CardWallpaper.decodeForEdit(context, uri) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var frameW by remember { mutableFloatStateOf(0f) }
    var frameH by remember { mutableFloatStateOf(0f) }

    // Snap pan state to the integer layout actually rendered (and
    // later saved), clamping at the bitmap edges. Display and save
    // recompute this same layout, so they cannot drift apart.
    fun clampOffsets() {
        if (bitmap == null || frameW <= 0f || frameH <= 0f) return
        val fw = frameW.roundToInt()
        val fh = frameH.roundToInt()
        val layout = CropGeometry.layout(
            bitmap.width, bitmap.height, fw, fh, zoom, offsetX, offsetY
        )
        offsetX = layout.offsetX(fw)
        offsetY = layout.offsetY(fh)
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = p.bg) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    s.cropWallpaperTitle, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, color = p.textPrimary
                )
                Text(
                    s.cropWallpaperHint, fontSize = 13.sp,
                    color = p.textSecondary
                )
                if (bitmap == null) {
                    Text(s.cropWallpaperFailed, color = p.danger)
                } else {
                    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.Black)
                            .onSizeChanged {
                                frameW = it.width.toFloat()
                                frameH = it.height.toFloat()
                            }
                            .pointerInput(bitmap) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                    offsetX += pan.x
                                    offsetY += pan.y
                                    clampOffsets()
                                }
                            }
                    ) {
                        if (frameW > 0f && frameH > 0f) {
                            // Integer layout shared with saveCropped,
                            // drawn pixel-exact on Canvas (the old
                            // Image+requiredSize path round-tripped
                            // the display size px -> dp -> px and
                            // could render a pixel size different
                            // from the layout saveCropped used).
                            val layout = CropGeometry.layout(
                                bitmap.width, bitmap.height,
                                frameW.roundToInt(),
                                frameH.roundToInt(),
                                zoom, offsetX, offsetY
                            )
                            Canvas(Modifier.matchParentSize()) {
                                drawImage(
                                    image = imageBitmap,
                                    dstOffset = IntOffset(
                                        layout.left, layout.top
                                    ),
                                    dstSize = IntSize(
                                        layout.dispW, layout.dispH
                                    )
                                )
                            }
                        }
                        // Readability overlay, same as the real card.
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.42f),
                                            Color.Black.copy(alpha = 0.18f),
                                            Color.Black.copy(alpha = 0.52f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                s.totalBalance,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 14.sp, fontWeight = FontWeight.Medium
                            )
                            Text(
                                totalBalanceText, color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold, maxLines = 1
                            )
                            // 8 + net row (~18) + 18: pills sit where Home puts them.
                            Spacer(Modifier.height(44.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                for ((label, amount) in listOf(
                                    incomeLabel to incomeText,
                                    expenseLabel to expenseText
                                )) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .glassOnGradient(RoundedCornerShape(16.dp))
                                            .padding(
                                                horizontal = 14.dp, vertical = 12.dp
                                            )
                                    ) {
                                        Column {
                                            Text(
                                                label,
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 12.sp, maxLines = 1
                                            )
                                            Text(
                                                amount, color = Color.White,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .border(
                                    2.dp, Color.White.copy(alpha = 0.7f),
                                    RoundedCornerShape(24.dp)
                                )
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            s.cropWallpaperZoom, color = p.textSecondary,
                            fontSize = 13.sp, fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = zoom,
                            onValueChange = {
                                zoom = it
                                clampOffsets()
                            },
                            valueRange = 1f..4f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${(zoom * 100).toInt()}%",
                            color = p.textPrimary, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f)
                    ) { Text(s.cancel) }
                    Button(
                        onClick = {
                            if (bitmap != null && CardWallpaper.saveCropped(
                                    context, bitmap, frameW, frameH,
                                    zoom, offsetX, offsetY
                                )
                            ) onSaved() else onCancel()
                        },
                        enabled = bitmap != null && frameW > 0f && frameH > 0f,
                        modifier = Modifier.weight(1f)
                    ) { Text(s.save) }
                }
            }
        }
    }
}
