package tech.minaverse.uangku

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File

// ---------------- local icons (not in AppIcons) ----------------

private fun scanStrokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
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

private fun PathBuilder.scanCircle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(r, r, 0f, true, true, cx + r, cy)
    arcTo(r, r, 0f, true, true, cx - r, cy)
    close()
}

private fun PathBuilder.scanRrect(x: Float, y: Float, w: Float, h: Float, r: Float) {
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

object ScanIcons {
    val Camera = scanStrokeIcon("camera") {
        scanRrect(2.5f, 7f, 19f, 13.5f, 2.5f)
        moveTo(8.5f, 7f); lineTo(10.2f, 4f); horizontalLineTo(13.8f); lineTo(15.5f, 7f)
        scanCircle(12f, 13.7f, 3.6f)
        moveTo(18.4f, 10.2f); lineTo(18.41f, 10.2f)
    }
    val Image = scanStrokeIcon("image") {
        scanRrect(3f, 4.5f, 18f, 15f, 2.5f)
        scanCircle(8.8f, 9.5f, 1.8f)
        moveTo(4.5f, 18f); lineTo(10f, 12.5f); lineTo(13.5f, 15.8f)
        lineTo(16f, 13.5f); lineTo(19.5f, 17f)
    }
    val ScanLine = scanStrokeIcon("scan-line") {
        moveTo(3.5f, 8f); verticalLineTo(5.5f)
        curveTo(3.5f, 4.4f, 4.4f, 3.5f, 5.5f, 3.5f); horizontalLineTo(8f)
        moveTo(16f, 3.5f); horizontalLineTo(18.5f)
        curveTo(19.6f, 3.5f, 20.5f, 4.4f, 20.5f, 5.5f); verticalLineTo(8f)
        moveTo(20.5f, 16f); verticalLineTo(18.5f)
        curveTo(20.5f, 19.6f, 19.6f, 20.5f, 18.5f, 20.5f); horizontalLineTo(16f)
        moveTo(8f, 20.5f); horizontalLineTo(5.5f)
        curveTo(4.4f, 20.5f, 3.5f, 19.6f, 3.5f, 18.5f); verticalLineTo(16f)
        moveTo(4f, 12f); horizontalLineTo(20f)
    }
}

// ---------------- receipt parsing ----------------

private data class ReceiptAmount(val amount: Long, val rank: Int)

private val ReceiptAmountRegex = Regex(
    """(?i)(?<!\d)(?:rp\.?\s*)?(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d{4,7})(?!\d)(?:\s*,-)?"""
)

private fun parseReceiptNumber(token: String): Long? {
    // Reject long digit strings (reference numbers, phone fragments, IDs):
    // a plausible receipt total has at most 7 digits.
    if (token.count { it.isDigit() } > 7) return null
    val value = when {
        // Indonesian decimal tail: 25.000,00 or 140.200,00
        token.contains(',') && token.substringAfterLast(',').length == 2 ->
            token.substringBeforeLast(',').replace(".", "").replace(",", "")
        // English decimal tail: 25.00 or 140,200.00
        token.count { it == '.' } == 1 && token.substringAfterLast('.').length == 2 ->
            token.substringBeforeLast('.').replace(",", "")
        // Thousand separators, dot or comma: 140.200 / 140,200
        else -> token.replace(".", "").replace(",", "")
    }
    return value.toLongOrNull()
}

private fun receiptLineRank(lowerLine: String): Int = when {
    "grand total" in lowerLine || "total paid" in lowerLine ||
        "total bayar" in lowerLine || "jumlah bayar" in lowerLine ||
        "total pembayaran" in lowerLine -> 5
    "subtotal" in lowerLine || "sub total" in lowerLine -> 1
    "total" in lowerLine -> 4
    "jumlah" in lowerLine || "tagihan" in lowerLine -> 3
    "bayar" in lowerLine || "tunai" in lowerLine || "cash" in lowerLine ||
        "qris" in lowerLine || "debit" in lowerLine || "kredit" in lowerLine -> 2
    else -> 0
}

private val ReceiptDateRegex = Regex("""\d{1,2}[/-]\d{1,2}[/-]\d{2,4}""")
private val ReceiptPhoneRegex = Regex("""\d{3,4}-\d{3,4}-\d{3,4}""")

private fun isExcludedReceiptLine(lowerLine: String): Boolean {
    // Tax breakdown lines (DPP/PPN/PB1) sit right under the total on
    // Indonesian minimarket receipts and must never win over TOTAL.
    val keywords = listOf(
        "dpp", "ppn", "pb1", "pajak", "tax", "nilai lain",
        "changes", "change", "kembali", "kembalian",
        "item sold", "total item", "total qty", "qty", "# item",
        "telp", "telepon", "phone", "wa business", "whatsapp",
        "npwp", "tanggal", "date", "antrian", "queue"
    )
    if (keywords.any { it in lowerLine }) return true
    if (ReceiptPhoneRegex.containsMatchIn(lowerLine)) return true
    // Date/time header lines, unless they also carry a total.
    if (ReceiptDateRegex.containsMatchIn(lowerLine) &&
        receiptLineRank(lowerLine) == 0
    ) return true
    return false
}

private fun receiptAmountsIn(line: String): List<Long> {
    val amounts = mutableListOf<Long>()
    for (match in ReceiptAmountRegex.findAll(line)) {
        val token = match.groupValues[1]
        val amount = parseReceiptNumber(token) ?: continue
        if (amount < 500L) continue
        // A bare 4-digit year (no separator) is not an amount.
        if (token.length == 4 && amount in 1900L..2099L) continue
        amounts.add(amount)
    }
    return amounts
}

private fun cleanMerchantLine(line: String): String =
    line.trim().trimStart { !it.isLetter() }.trim()

private fun receiptMerchant(lines: List<String>): String {
    val head = lines.take(8).map { cleanMerchantLine(it) }.filter { it.isNotEmpty() }
    val storeHints = listOf(
        "mart", "store", "shop", "toko", "minimarket", "supermarket",
        "swalayan", "resto", "cafe", "warung", "kedai", "apotek",
        "indomaret", "alfamart", "familymart", "lawson", "circle k"
    )
    // Prefer an obvious store-name line near the top (e.g. "FamilyMart").
    for (line in head) {
        val lower = line.lowercase()
        if (storeHints.any { it in lower } && line.count { it.isLetter() } >= 3) {
            return line.take(48)
        }
    }
    val skip = listOf(
        "store", "cashier", "kasir", "receipt", "struk", "sales",
        "tanggal", "date", "telp", "npwp", "jalan", "jl.", "no.", "pt "
    )
    for (line in head) {
        val lower = line.lowercase()
        val letters = line.count { it.isLetter() }
        val digits = line.count { it.isDigit() }
        if (letters < 3) continue
        if (digits > letters / 2) continue
        if (":" in line) continue
        if (skip.any { it in lower }) continue
        if (ReceiptDateRegex.containsMatchIn(line)) continue
        return line.take(48)
    }
    return ""
}

/**
 * Extracts (total amount, merchant) from OCR text, or null when no plausible
 * amount is found. Strong priority to amounts on TOTAL / TOTAL PAID /
 * GRAND TOTAL / JUMLAH BAYAR lines; tax (DPP/PPN/PB1), change, item-count,
 * phone and long reference-number lines are excluded.
 */
private fun parseReceiptText(text: String): Pair<Long, String>? {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return null
    val candidates = mutableListOf<ReceiptAmount>()
    for ((index, line) in lines.withIndex()) {
        val lower = line.lowercase()
        if (isExcludedReceiptLine(lower)) continue
        val rank = receiptLineRank(lower)
        val amounts = receiptAmountsIn(line)
        if (amounts.isEmpty() && rank >= 4) {
            // OCR sometimes splits "TOTAL" and its amount onto two lines.
            val next = lines.getOrNull(index + 1) ?: continue
            if (!isExcludedReceiptLine(next.lowercase())) {
                receiptAmountsIn(next).forEach { candidates.add(ReceiptAmount(it, rank)) }
            }
            continue
        }
        amounts.forEach { candidates.add(ReceiptAmount(it, rank)) }
    }
    if (candidates.isEmpty()) return null
    val preferred = candidates.filter { it.rank > 0 }
    val chosen = if (preferred.isNotEmpty()) {
        val bestRank = preferred.maxOf { it.rank }
        preferred.filter { it.rank == bestRank }.maxOf { it.amount }
    } else {
        candidates.maxOf { it.amount }
    }
    return chosen to receiptMerchant(lines)
}

// ---------------- scan screen ----------------

@Composable
fun ScanScreen(
    controller: Controller,
    onClose: () -> Unit,
    onResult: (amount: Long, merchant: String) -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    var scanning by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var foundAmount by remember { mutableStateOf<Long?>(null) }
    var foundMerchant by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var errorDetail by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    val recognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    DisposableEffect(recognizer) {
        onDispose { recognizer.close() }
    }

    // Privacy/storage: receipt photos are sensitive and never kept.
    // Sweep stale capture files (older than 1h, so an in-flight OCR or a
    // just-taken photo is never touched) from current and legacy dirs.
    LaunchedEffect(Unit) {
        val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
        listOf(File(context.filesDir, "receipts"), File(context.cacheDir, "receipts"))
            .forEach { dir ->
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.lastModified() < cutoff) runCatching { f.delete() }
                }
            }
    }

    fun processImage(image: InputImage, cleanupFile: File? = null) {
        scanning = true
        failed = false
        notice = null
        foundAmount = null
        recognizer.process(image)
            .addOnSuccessListener { result ->
                val parsed = parseReceiptText(result.text)
                if (parsed == null) {
                    failed = true
                } else {
                    foundAmount = parsed.first
                    foundMerchant = parsed.second
                }
            }
            .addOnFailureListener { e -> failed = true; errorDetail = e.javaClass.simpleName + ": " + (e.message ?: "") }
            .addOnCompleteListener {
                scanning = false
                // Delete our capture file on success AND failure.
                // Gallery originals never reach here (cleanupFile null).
                cleanupFile?.let { runCatching { it.delete() } }
            }
    }

    fun processUri(uri: Uri, cleanupFile: File? = null) {
        // Downsample to max 2048px longest side before OCR: full-res
        // 12-50MP photos waste memory/time; receipt accuracy is unaffected.
        val image = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 2048) sample *= 2
            if (sample == 1) {
                InputImage.fromFilePath(context, uri)
            } else {
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: error("decode failed")
                val rotation = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        when (ExifInterface(input).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                        )) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270
                            else -> 0
                        }
                    } ?: 0
                }.getOrDefault(0)
                InputImage.fromBitmap(bmp, rotation)
            }
        }.onFailure { e ->
            errorDetail = e.javaClass.simpleName + ": " + (e.message ?: "")
        }.getOrNull()
        if (image == null) {
            failed = true
            scanning = false
            cleanupFile?.let { runCatching { it.delete() } }
        } else {
            processImage(image, cleanupFile)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) processUri(uri)
    }

    fun launchGallery() {
        notice = null
        val launched = runCatching { galleryLauncher.launch("image/*") }
            .onFailure { e -> errorDetail = e.javaClass.simpleName + ": " + (e.message ?: "") }
            .isSuccess
        if (!launched) failed = true
    }

    // READ_MEDIA_IMAGES runtime popup before gallery. Camera needs none:
    // ACTION_IMAGE_CAPTURE delegates to the camera app (see manifest).
    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchGallery() else notice = s.galleryPermissionDenied
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val file = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        if (success && uri != null) {
            processUri(uri, file)
        } else {
            // Cancelled/failed capture: remove the empty/partial file.
            file?.let { runCatching { it.delete() } }
        }
    }

    // Fallback if the full-size capture intent cannot launch on an OEM
    // build (issue #1): OCR the preview bitmap instead of erroring out.
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) processImage(InputImage.fromBitmap(bitmap, 0))
    }

    fun launchCamera() {
        notice = null
        // Delegated ACTION_IMAGE_CAPTURE: no CAMERA permission declared
        // (see manifest). Everything wrapped: some OEM builds throw when
        // launching (no camera app, URI grant refused, ...), and that must
        // surface as a message with detail, never a crash.
        val launched = runCatching {
            val dir = File(context.filesDir, "receipts").apply { mkdirs() }
            val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context, "tech.minaverse.uangku.fileprovider", file
            )
            pendingCameraUri = uri
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        }.onFailure { e ->
            errorDetail = e.javaClass.simpleName + ": " + (e.message ?: "")
        }.isSuccess
        if (!launched) {
            pendingCameraUri = null
            pendingCameraFile?.let { runCatching { it.delete() } }
            pendingCameraFile = null
            val fallback = runCatching { cameraPreviewLauncher.launch(null) }
                .onFailure { e ->
                    errorDetail = e.javaClass.simpleName + ": " + (e.message ?: "")
                }.isSuccess
            if (!fallback) failed = true
        }
    }

    fun onCameraClicked() {
        if (scanning) return
        notice = null
        failed = false
        errorDetail = null
        launchCamera()
    }

    fun onGalleryClicked() {
        if (scanning) return
        notice = null
        failed = false
        if (context.checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            launchGallery()
        } else {
            val asked = runCatching {
                galleryPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES)
            }.isSuccess
            if (!asked) notice = s.galleryPermissionDenied
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(p.surface)
                    .border(1.dp, p.border, CircleShape)
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.ChevronLeft, contentDescription = s.back,
                    tint = p.textPrimary, modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    s.scanReceipt, fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold, color = p.textPrimary
                )
                Text(s.scanHint, color = p.textSecondary, fontSize = 12.sp)
            }
        }

        AppCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(84.dp).clip(CircleShape).background(p.lavender),
                    contentAlignment = Alignment.Center
                ) {
                    if (scanning) {
                        CircularProgressIndicator(
                            color = p.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    } else {
                        Icon(
                            imageVector = ScanIcons.ScanLine, contentDescription = null,
                            tint = p.primary, modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                when {
                    scanning -> Text(
                        s.scanning, color = p.textSecondary,
                        fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                    )
                    foundAmount != null -> {
                        if (foundMerchant.isNotBlank()) {
                            Text(
                                foundMerchant, color = p.textSecondary,
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        Text(
                            formatRupiah(foundAmount!!),
                            fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, textAlign = TextAlign.Center
                        )
                    }
                    notice != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Warning, contentDescription = null,
                            tint = p.danger, modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            notice!!, color = p.danger,
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                        )
                    }
                    failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Warning, contentDescription = null,
                                tint = p.danger, modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                s.scanFailed, color = p.danger,
                                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                            )
                        }
                        if (errorDetail != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                errorDetail!!, color = p.textMuted, fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    else -> Text(
                        s.scanHint, color = p.textSecondary, fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (foundAmount != null && !scanning) {
            GradientButton(
                text = s.useThisAmount,
                icon = AppIcons.Check,
                onClick = { onResult(foundAmount!!, foundMerchant) }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                GradientButton(
                    text = s.scanCamera,
                    icon = ScanIcons.Camera,
                    enabled = !scanning,
                    onClick = { onCameraClicked() }
                )
            }
            SoftButton(
                text = s.scanGallery,
                icon = ScanIcons.Image,
                modifier = Modifier.weight(1f).height(56.dp),
                onClick = { onGalleryClicked() }
            )
        }
        Spacer(Modifier.height(10.dp))
    }

}
