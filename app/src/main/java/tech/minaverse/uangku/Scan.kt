package tech.minaverse.uangku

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
    """(?i)(?:rp\.?\s*)?(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d{4,})(?:\s*,-)?"""
)

private fun parseReceiptNumber(token: String): Long? {
    val value = when {
        // Indonesian decimal tail: 25.000,00 or 25,00
        token.contains(',') && token.substringAfterLast(',').length == 2 ->
            token.substringBeforeLast(',').replace(".", "").replace(",", "")
        // English decimal tail without thousand groups: 25.00
        token.count { it == '.' } == 1 && token.substringAfterLast('.').length == 2 ->
            token.substringBeforeLast('.')
        else -> token.replace(".", "").replace(",", "")
    }
    return value.toLongOrNull()
}

private fun receiptLineRank(lowerLine: String): Int = when {
    "grand" in lowerLine -> 4
    "total" in lowerLine && "sub" !in lowerLine -> 3
    "jumlah" in lowerLine || "tagihan" in lowerLine -> 2
    "bayar" in lowerLine || "tunai" in lowerLine || "cash" in lowerLine -> 1
    else -> 0
}

private fun isExcludedReceiptLine(lowerLine: String): Boolean =
    "kembali" in lowerLine || "change" in lowerLine ||
        "telp" in lowerLine || "telepon" in lowerLine || "phone" in lowerLine ||
        "npwp" in lowerLine || "tanggal" in lowerLine || "date" in lowerLine

private fun receiptMerchant(lines: List<String>): String {
    for (line in lines.take(6)) {
        val lower = line.lowercase()
        val letters = line.count { it.isLetter() }
        val digits = line.count { it.isDigit() }
        if (letters < 3) continue
        if (digits > letters / 2) continue
        if ("total" in lower || "struk" in lower || "receipt" in lower ||
            "kasir" in lower || "telp" in lower || "npwp" in lower
        ) continue
        return line.trim().take(48)
    }
    return ""
}

/**
 * Extracts (total amount, merchant) from OCR text, or null when no plausible
 * amount is found. Prefers amounts on total/grand/bayar lines, otherwise the
 * largest amount; change ("kembali") lines are always excluded.
 */
private fun parseReceiptText(text: String): Pair<Long, String>? {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return null
    val candidates = mutableListOf<ReceiptAmount>()
    for (line in lines) {
        val lower = line.lowercase()
        if (isExcludedReceiptLine(lower)) continue
        val rank = receiptLineRank(lower)
        for (match in ReceiptAmountRegex.findAll(line)) {
            val token = match.groupValues[1]
            val amount = parseReceiptNumber(token) ?: continue
            if (amount < 100L) continue
            // A bare 4-digit year (no separator) is not an amount.
            if (token.length == 4 && amount in 1900L..2099L) continue
            candidates.add(ReceiptAmount(amount, rank))
        }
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

    val recognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    DisposableEffect(recognizer) {
        onDispose { recognizer.close() }
    }

    fun processImage(image: InputImage) {
        scanning = true
        failed = false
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
            .addOnFailureListener { failed = true }
            .addOnCompleteListener { scanning = false }
    }

    fun processUri(uri: Uri) {
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
        if (image == null) {
            failed = true
            scanning = false
        } else {
            processImage(image)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) processUri(uri)
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) processUri(uri)
    }

    fun launchCamera() {
        val uri = runCatching {
            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(context, "tech.minaverse.uangku.fileprovider", file)
        }.getOrNull()
        if (uri == null) {
            failed = true
        } else {
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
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
                    failed -> Row(verticalAlignment = Alignment.CenterVertically) {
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
                    onClick = { launchCamera() }
                )
            }
            SoftButton(
                text = s.scanGallery,
                icon = ScanIcons.Image,
                modifier = Modifier.weight(1f).height(56.dp),
                onClick = { if (!scanning) galleryLauncher.launch("image/*") }
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}
