package tech.minaverse.uangku

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// ---------------------------------------------------------------------------
// Next phase: statement import, biometric unlock,
// edit wallet + multi-currency. Detected or imported rows are NEVER saved
// without explicit user confirmation. The only network use in the app is
// manual (update check + exchange rates, see Online.kt).
// ---------------------------------------------------------------------------

val SupportedCurrencies = listOf("IDR", "USD", "SGD", "MYR", "JPY", "EUR", "AUD", "GBP")

fun currencySymbol(code: String): String = when (code.uppercase()) {
    "IDR" -> "Rp"; "USD" -> "$"; "SGD" -> "S$"; "MYR" -> "RM"; "JPY" -> "¥"
    "EUR" -> "€"; "AUD" -> "A$"; "GBP" -> "£"; else -> code.uppercase()
}

fun formatMoney(value: Long, currency: String): String =
    currencySymbol(currency) + " " + formatNumber(value)

/** Category suggestion from free text; returns a default category name. */
fun suggestCategoryName(text: String, type: TxType): String {
    val t = text.lowercase()
    if (type == TxType.INCOME) return when {
        listOf("gaji", "salary", "payroll").any { it in t } -> "Gaji"
        listOf("freelance", "invoice", "project").any { it in t } -> "Freelance"
        listOf("dividen", "bunga", "invest").any { it in t } -> "Investasi"
        else -> "Lainnya"
    }
    return when {
        listOf("qris", "warung", "kopi", "makan", "resto", "gofood", "grabfood", "shopeefood")
            .any { it in t } -> "Makan & Minum"
        listOf("gojek", "goride", "gocar", "gosend", "grab", "ojek", "bensin", "pertamina", "parkir", "tol", "kereta", "bus")
            .any { it in t } -> "Transport"
        listOf("listrik", "pln", "air", "pdam", "internet", "telkom", "pulsa", "tagihan", "bpjs")
            .any { it in t } -> "Tagihan"
        listOf("tokopedia", "shopee", "lazada", "belanja", "alfamart", "indomaret")
            .any { it in t } -> "Belanja"
        listOf("apotek", "rs ", "rumah sakit", "klinik", "obat").any { it in t } -> "Kesehatan"
        listOf("sekolah", "kuliah", "kursus", "buku").any { it in t } -> "Pendidikan"
        listOf("netflix", "spotify", "game", "bioskop", "steam").any { it in t } -> "Hiburan"
        else -> "Lainnya"
    }
}

private val amountRegex = Regex(
    """(?:rp|idr|\$)\.?\s*([0-9][0-9.,]*)|([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{2})?)|(?<![0-9])([0-9]{5,})(?![0-9])""",
    RegexOption.IGNORE_CASE
)

/** "1.250.000" / "45.000,00" / "1,250.00" -> whole units Long. */
fun parseMoneyToken(raw: String): Long? {
    var s = raw.trim().trim('.', ',')
    if (s.isEmpty()) return null
    // Drop trailing cents: ,00 or .00 at the very end.
    s = s.replace(Regex("""[.,]00$"""), "")
    val digits = s.filter { it.isDigit() }
    if (digits.isEmpty()) return null
    // A lone decimal like 45.5 is not a bank amount; require grouping or >=4 digits.
    return digits.toLongOrNull()?.takeIf { it > 0L }
}

/**
 * Amount from notification/statement text. Prefers Rp/IDR-prefixed amounts,
 * skips VA/account/reference numbers and running-balance figures, and
 * understands "20rb" / "1,5 juta" style amounts.
 */
fun extractAmount(text: String): Long? {
    val multiplier = Regex(
        """(?i)(?:rp|idr)?\s*([0-9]+(?:[.,][0-9]+)?)\s*(rb|ribu|jt|juta)\b"""
    ).find(text)
    if (multiplier != null) {
        val base = multiplier.groupValues[1].replace(',', '.').toDoubleOrNull()
        val factor = if (multiplier.groupValues[2].lowercase() in listOf("rb", "ribu")) {
            1_000.0
        } else {
            1_000_000.0
        }
        if (base != null && base in 0.1..999_999.0) {
            return (base * factor).toLong().takeIf { it > 0L }
        }
    }
    class Candidate(val amount: Long, val prefixed: Boolean, val balance: Boolean)
    val candidates = mutableListOf<Candidate>()
    for (m in amountRegex.findAll(text)) {
        val token = m.groupValues[1].ifEmpty { m.groupValues[2] }.ifEmpty { m.groupValues[3] }
        val amount = parseMoneyToken(token) ?: continue
        if (amount > 999_999_999_999L) continue // VA / account / reference number
        val before = text.substring(maxOf(0, m.range.first - 32), m.range.first).lowercase()
        if (listOf("virtual account", "va ", "nomor", "no.", "rekening", "ref", "id transaksi")
                .any { it in before } && m.groupValues[1].isEmpty()
        ) continue
        candidates.add(
            Candidate(
                amount = amount,
                prefixed = m.groupValues[1].isNotEmpty(),
                balance = listOf("saldo", "sisa", "balance").any { it in before }
            )
        )
    }
    if (candidates.isEmpty()) return null
    val pool = candidates.filter { it.prefixed }.ifEmpty { candidates }
    return (pool.firstOrNull { !it.balance } ?: pool.first()).amount
}

// ------------------------- biometric unlock -------------------------

fun biometricAvailable(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(BiometricManager::class.java)
    manager?.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
    ) == BiometricManager.BIOMETRIC_SUCCESS
}.getOrDefault(false)

/** Framework BiometricPrompt (no extra dependency); PIN stays as fallback. */
fun promptBiometric(
    context: Context, title: String, subtitle: String, cancelText: String,
    onSuccess: () -> Unit, onError: (String) -> Unit
) {
    runCatching {
        val executor = context.mainExecutor
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton(cancelText, executor) { _, _ -> onError(cancelText) }
            .build()
        prompt.authenticate(
            CancellationSignal(), executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult?
                ) = onSuccess()

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onError(errString?.toString() ?: "Biometric error")
                }
            }
        )
    }.onFailure { onError(it.message ?: "Biometric unavailable") }
}

// ------------------------- bank statement import -------------------------

data class StatementRow(
    val date: LocalDate,
    val description: String,
    val type: TxType,
    val amount: Long,
    val suggestedCategory: String,
    val duplicate: Boolean = false,
    val selected: Boolean = true
)

private val datePatterns = listOf(
    "dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd", "dd/MM/yy", "dd MMM yyyy",
    "dd-MMM-yyyy", "MM/dd/yyyy"
)

// Indonesian + English month names/abbreviations (BNI prints e.g. "01 Nov 2026",
// other banks use Agu/Des/Mei, and OCR may expand or mangle the locale form).
private val statementMonthNames = mapOf(
    "jan" to 1, "januari" to 1, "january" to 1,
    "feb" to 2, "februari" to 2, "february" to 2,
    "mar" to 3, "maret" to 3, "march" to 3,
    "apr" to 4, "april" to 4,
    "mei" to 5, "may" to 5,
    "jun" to 6, "juni" to 6, "june" to 6,
    "jul" to 7, "juli" to 7, "july" to 7,
    "agu" to 8, "agt" to 8, "aug" to 8, "agustus" to 8, "august" to 8,
    "sep" to 9, "sept" to 9, "september" to 9,
    "okt" to 10, "oct" to 10, "oktober" to 10, "october" to 10,
    "nov" to 11, "november" to 11,
    "des" to 12, "dec" to 12, "desember" to 12, "december" to 12
)

private fun statementDate(day: Int, month: Int, year: Int): LocalDate? = runCatching {
    LocalDate.of(if (year < 100) 2000 + year else year, month, day)
}.getOrNull()

fun parseStatementDate(token: String): LocalDate? {
    val clean = token.trim().trim(',', ';', '"')
    // dd MMM yyyy with an explicit month map, so locale/OCR variants parse.
    Regex("""^(\d{1,2})[\s\-/]([A-Za-z]+)\.?[\s\-/](\d{2,4})$""")
        .matchEntire(clean)?.let { m ->
            val month = statementMonthNames[m.groupValues[2].lowercase()]
            if (month != null) {
                return statementDate(
                    m.groupValues[1].toInt(), month, m.groupValues[3].toInt()
                )
            }
        }
    for (pattern in datePatterns) {
        runCatching {
            return LocalDate.parse(
                clean, DateTimeFormatter.ofPattern(pattern, Locale("id", "ID"))
            )
        }
        runCatching {
            return LocalDate.parse(clean, DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
        }
    }
    // dd/MM without year -> current year.
    Regex("""^(\d{1,2})/(\d{1,2})$""").matchEntire(clean)?.let { m ->
        return runCatching {
            LocalDate.of(
                LocalDate.now().year,
                m.groupValues[2].toInt(), m.groupValues[1].toInt()
            )
        }.getOrNull()
    }
    return null
}

private data class LeadingDate(val date: LocalDate, val rest: String)

/**
 * Date at the start of a statement line, with the remainder of the line.
 * This must run before any CSV splitting: BNI amounts are comma-grouped
 * ("01 Nov 2026 Transfer +3,115,900 21,070,852"), so splitting on commas
 * first destroys both the date cell and the amounts.
 */
private fun leadingStatementDate(line: String): LeadingDate? {
    Regex("""^(\d{1,2})[\s\-/]([A-Za-z]+)\.?[\s\-/](\d{2,4})(?![0-9])[ ,;|:\-]*(.*)$""")
        .matchEntire(line)?.let { m ->
            val month = statementMonthNames[m.groupValues[2].lowercase()]
            if (month != null) {
                statementDate(m.groupValues[1].toInt(), month, m.groupValues[3].toInt())
                    ?.let { return LeadingDate(it, m.groupValues[4]) }
            }
        }
    Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})(?![0-9])[ ,;|:\-]*(.*)$""")
        .matchEntire(line)?.let { m ->
            statementDate(
                m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt()
            )?.let { return LeadingDate(it, m.groupValues[4]) }
        }
    Regex("""^(\d{1,2})[/-](\d{1,2})[/-](\d{2,4})(?![0-9])[ ,;|:\-]*(.*)$""")
        .matchEntire(line)?.let { m ->
            statementDate(
                m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()
            )?.let { return LeadingDate(it, m.groupValues[4]) }
        }
    Regex("""^(\d{1,2})[/-](\d{1,2})(?![0-9])[ ,;|:\-]*(.*)$""")
        .matchEntire(line)?.let { m ->
            statementDate(
                m.groupValues[1].toInt(), m.groupValues[2].toInt(), LocalDate.now().year
            )?.let { return LeadingDate(it, m.groupValues[3]) }
        }
    return null
}

private fun splitCsvLine(line: String): List<String> {
    val delimiter = when {
        ';' in line -> ';'; '\t' in line -> '\t'; else -> ','
    }
    val out = mutableListOf<String>()
    var current = StringBuilder()
    var quoted = false
    for (ch in line) {
        when {
            ch == '"' -> quoted = !quoted
            ch == delimiter && !quoted -> { out.add(current.toString()); current = StringBuilder() }
            else -> current.append(ch)
        }
    }
    out.add(current.toString())
    return out.map { it.trim().trim('"') }
}

// Signed or unsigned grouped/plain amount: +3,115,900 / -1.250.000,00 / 50000.
// The sign is captured separately so a signed mutation wins over the unsigned
// running-balance figure that follows it.
private val statementAmountRegex = Regex(
    """([+-])?\s*(?:rp|idr)?\s*([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{2})?|[0-9]{4,15})(?![0-9])""",
    RegexOption.IGNORE_CASE
)

private data class StatementAmount(
    val value: Long, val sign: Int, val rpPrefixed: Boolean = false
)

private fun parseStatementAmountToken(token: String): Long? {
    // Drop trailing cents (",00" / ".50") before flattening the grouping.
    val whole = token.replace(Regex("""[.,][0-9]{2}$"""), "")
    val digits = whole.filter { it.isDigit() }
    if (digits.isEmpty() || digits.length > 12) return null
    return digits.toLongOrNull()?.takeIf { it > 0L }
}

private fun normalizeStatementAmounts(raw: String): String {
    // OCR often splits grouped amounts: "+3, 115, 900" or "3 .115.900".
    var text = raw
    repeat(3) {
        text = text.replace(Regex("""([0-9])[.,]\s+([0-9]{3}\b)"""), "$1.$2")
        text = text.replace(Regex("""([0-9])\s+([.,][0-9]{3}\b)"""), "$1$2")
    }
    return text
}

private fun statementAmounts(raw: String): List<StatementAmount> {
    val text = normalizeStatementAmounts(raw)
    val out = mutableListOf<StatementAmount>()
    for (m in statementAmountRegex.findAll(text)) {
        val value = parseStatementAmountToken(m.groupValues[2]) ?: continue
        val sign = when (m.groupValues[1]) {
            "+" -> 1; "-" -> -1; else -> 0
        }
        val rpPrefixed = Regex("""(?i)\b(?:rp|idr)\b|(?i)(?:rp|idr)(?=[0-9])""")
            .containsMatchIn(m.value)
        if (!rpPrefixed) {
            // Transaction/order IDs are not amounts: in "RB-1234567" or
            // "F-1234567890" (Gojek) the dash is part of the ID, not a minus
            // sign, and the digits are glued to a letter. A real signed
            // mutation ("-1.250.000", "+3,115,900") is preceded by a space
            // or line start, never by a letter/digit.
            // The match may start on whitespace before the sign/number;
            // judge glued-ness by the character before the first
            // non-space character of the match.
            val effectiveStart = m.range.first +
                m.value.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            val before = text.getOrNull(effectiveStart - 1)
            if (before != null && (before.isLetterOrDigit())) continue
            // Bare long digit strings (>= 8, no thousand separators) are
            // reference/order numbers (e.g. the second half of a Gojek ID
            // wrapped onto the next line), not money. Real amounts that
            // large are grouped ("15.500.000") or Rp-prefixed.
            val token = m.groupValues[2]
            if (token.none { it == '.' || it == ',' } && token.length >= 8) continue
        }
        if (sign == 0) {
            // A bare 4-digit year in the description is not an amount.
            if (m.groupValues[2].length == 4 && value in 1900L..2100L &&
                !m.value.lowercase().contains("rp")
            ) continue
            // Skip reference / VA / account numbers in the description.
            val before = text.substring(maxOf(0, m.range.first - 28), m.range.first)
                .lowercase()
            if (listOf("virtual account", "va ", "nomor", "no.", "rekening", "ref")
                    .any { it in before }
            ) continue
        }
        out.add(StatementAmount(value, sign, rpPrefixed))
    }
    return out
}

private fun cleanStatementDescription(raw: String): String {
    var s = normalizeStatementAmounts(raw).replace(statementAmountRegex, " ")
    // Zero debit/credit column ("0.00") is never a mutation amount; the
    // amount regex does not match it, so it used to leak into descriptions.
    s = s.replace(Regex("""\b0[.,]00\b"""), " ")
    // Leftover transaction/order IDs ("RB-1234567-87654321", "F-1234567890").
    s = s.replace(Regex("""\b[A-Za-z]{1,4}-\d[\d-]*\b"""), " ")
    s = s.replace(Regex("""\b(DB|CR)\b"""), " ")
    s = s.replace(Regex("""\d{1,2}:\d{2}(:\d{2})?"""), " ")
    s = s.replace(Regex("""[;|,]+"""), " ")
    return s.replace(Regex("\\s+"), " ").trim(' ', '-', '+', ',', ';', '.', ':')
}

private fun isStatementNoise(line: String): Boolean {
    val lower = line.lowercase()
    return listOf(
        "saldo awal", "saldo akhir", "total debit", "total kredit",
        "total mutasi", "halaman", "dicetak", "e-statement",
        "rekening koran", "tanggal keterangan", "keterangan jumlah",
        "jumlah saldo", "mutasi rekening", "nama nasabah",
        "nomor rekening", "no. rekening", "mata uang",
        "bank negara", "kantor cabang", "www.", "http"
    ).any { it in lower } || Regex("""^page \d+""").containsMatchIn(lower)
}

/**
 * Parse statement text from CSV, PDF OCR, or image OCR. Handles common
 * Indonesian bank layouts, including BNI e-statement rows:
 *   01 Nov 2026 Transfer +3,115,900 21,070,852
 *   13:45:01 Transfer dari ...
 * i.e. dd MMM yyyy, a signed comma-grouped mutation amount, an unsigned
 * running balance after it (ignored), and the detail on the next line.
 * OCR line splits are tolerated: the amount and/or description may sit on
 * following lines. Nothing is imported here; rows are preview-only.
 */
fun parseStatementText(text: String, existing: List<Tx>): List<StatementRow> {
    val gopay = parseGoPayStatementRows(text, existing)
    if (gopay.isNotEmpty()) return gopay
    val bri = parseBriStatementRows(text, existing)
    if (bri.isNotEmpty()) return bri
    val gojek = parseGojekStatementRows(text, existing)
    if (gojek.isNotEmpty()) return gojek
    val rows = parseStatementTextRows(text, existing)
    return rows.ifEmpty { parseStatementColumns(text, existing) }
}

private val gojekServices = listOf(
    "GoRide", "GoCar", "GoFood", "GoSend", "GoMart", "GoShop",
    "GoTagihan", "GoPulsa", "GoTransit", "GoBluebird"
)

/**
 * Gojek "Riwayat transaksi" PDF rows (wkhtmltopdf, embedded text). Columns
 * flatten to one line per transaction, e.g. (anonymized):
 *   18/12/2026 RB-1234567- GoRide <Dari> <Tujuan> GoPay Rp15.500
 *   09:38:34 AM 87654321 CEPAAAT Tabungan
 *   12/12/2026 F-1234567890 GoFood <Resto> <Tujuan> GoPay Rp71.200
 * The amount is the rightmost Rp-prefixed figure ("Total dibayar"); the
 * RB-/F- transaction number must never be read as money. Dari and Tujuan
 * arrive as separate columns with no delimiter once flattened, so the
 * description keeps both place names after the service name. Only runs
 * when the Gojek header or an RB-/F- ID is present, so GoPay/BNI statement
 * rows mentioning a service name still go through the generic parser.
 */
private fun parseGojekStatementRows(
    text: String, existing: List<Tx>
): List<StatementRow> {
    val lower = text.lowercase()
    val hasHeader = "total dibayar" in lower &&
        ("riwayat transaksi" in lower || "no. transaksi" in lower ||
            "layanan" in lower)
    val hasId = Regex("""\b(?:RB|F)-\d{6,}""").containsMatchIn(text)
    if (!hasHeader && !hasId) return emptyList()

    val serviceRegex = Regex(
        """\b(${gojekServices.joinToString("|")})\b""", RegexOption.IGNORE_CASE
    )
    val paymentRegex = Regex(
        """\b(GoPay|Tunai|OVO|DANA|Kartu|Coins|Tabungan)\b""",
        RegexOption.IGNORE_CASE
    )
    val rows = mutableListOf<StatementRow>()
    val lines = text.lines().map { it.trim() }.filter { it.length >= 3 }
    for ((index, line) in lines.withIndex()) {
        if (rows.size >= 500) break
        val leading = leadingStatementDate(line) ?: continue
        val rest = leading.rest
        val serviceMatch = serviceRegex.find(rest) ?: continue
        val service = gojekServices.first {
            it.equals(serviceMatch.value, ignoreCase = true)
        }
        // Total dibayar is the rightmost Rp figure on the row; if extraction
        // pushed it to a following line, look ahead past undated lines only.
        var amount = statementAmounts(rest).lastOrNull { it.rpPrefixed }?.value
        if (amount == null) {
            for (ahead in 1..2) {
                val next = lines.getOrNull(index + ahead) ?: break
                if (leadingStatementDate(next) != null) break
                amount = statementAmounts(next)
                    .lastOrNull { it.rpPrefixed }?.value
                if (amount != null) break
            }
        }
        if (amount == null) continue

        var middle = rest.substring(serviceMatch.range.last + 1)
        val cut = listOfNotNull(
            paymentRegex.find(middle)?.range?.first,
            Regex("""(?i)\brp\.?\s*[0-9]""").find(middle)?.range?.first
        ).minOrNull()
        if (cut != null) middle = middle.substring(0, cut)
        middle = cleanStatementDescription(middle)
            .replace(Regex("""(?i)^cepa+at\b"""), "")
            .replace(Regex("""\s+"""), " ").trim()
        val description = if (middle.isBlank()) service
            else "$service $middle"
        val category = when (service) {
            "GoFood" -> "Makan & Minum"
            "GoRide", "GoCar", "GoSend", "GoTransit", "GoBluebird" ->
                "Transport"
            else -> suggestCategoryName(description, TxType.EXPENSE)
        }
        val duplicate = existing.any { tx ->
            tx.amount == amount && tx.type == TxType.EXPENSE &&
                abs(tx.date.toEpochDay() - leading.date.toEpochDay()) <= 1L
        } || rows.any {
            it.amount == amount && it.date == leading.date &&
                it.type == TxType.EXPENSE
        }
        rows.add(
            StatementRow(
                date = leading.date,
                description = description.take(120),
                type = TxType.EXPENSE,
                amount = amount,
                suggestedCategory = category,
                duplicate = duplicate,
                selected = !duplicate
            )
        )
    }
    return rows
}

/**
 * GoPay e-statement PDF rows (openhtmltopdf, embedded text). Columns
 * flatten to one line per transaction, e.g. (anonymized):
 *   30/11/2026 <Transaksi> 0320261130033813hFf6o Tabungan by Jago -Rp20.000
 *   10:38 DRRakID
 *   28/11/2026 GoPay Tabungan top up 1220261128130908wK14 Tabungan by Jago Rp60.000
 *   29/11/2026 Mini App Cashback 1220261129115722pw6C GoPay Coins 10
 * Sign convention is GoPay's own: "-Rp" is money out, unsigned "Rp" is
 * money in (top up, bunga, cashback) -- the generic parser read unsigned
 * top-ups as expenses. Small amounts ("Rp10", "-Rp2") are real rows, so
 * the amount regex here accepts any digit count after Rp. Coins-only rows
 * (Metode "GoPay Coins", plain number, no Rp) are skipped: coins are not
 * rupiah and would corrupt balances. Mixed rows (Tabungan + GoPay Coins)
 * keep their Rp figure. Description is the Transaksi column only: cut at
 * the long alphanumeric ID transaksi / payment method / amount, whichever
 * comes first. Gated on the GoPay header markers so BNI/Gojek/generic
 * rows are untouched.
 */
private fun parseGoPayStatementRows(
    text: String, existing: List<Tx>
): List<StatementRow> {
    val lower = text.lowercase()
    if (!("id transaksi" in lower && "metode pembayaran" in lower &&
            "gopay" in lower)
    ) return emptyList()

    val amountRegex = Regex(
        """([+-])?\s*rp\.?\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]+)""",
        RegexOption.IGNORE_CASE
    )
    // ID transaksi: long alphanumeric token (>= 14 chars, contains a digit),
    // e.g. a timestamp glued to random letters. Merchant words have no
    // digits, so they never match.
    val idRegex = Regex("""\b(?=[A-Za-z0-9]{14,}\b)(?=[A-Za-z0-9]*\d)[A-Za-z0-9]+\b""")
    val paymentRegex = Regex(
        """\b(Tabungan by Jago|GoPay Coins|GoPay Saldo|Saldo GoPay)\b""",
        RegexOption.IGNORE_CASE
    )
    val rows = mutableListOf<StatementRow>()
    val lines = text.lines().map { it.trim() }.filter { it.length >= 3 }
    for ((index, line) in lines.withIndex()) {
        if (rows.size >= 500) break
        val leading = leadingStatementDate(line) ?: continue
        val rest = leading.rest
        // Jumlah is the rightmost Rp figure. No Rp figure means a
        // coins-only row (plain coin count) -- skip, not rupiah. If
        // extraction pushed Jumlah to a following line, look ahead past
        // undated lines only (a coins row's next lines carry no Rp, and
        // the next dated row stops the search).
        var amountMatch = amountRegex.findAll(rest).lastOrNull()
        if (amountMatch == null) {
            for (ahead in 1..2) {
                val next = lines.getOrNull(index + ahead) ?: break
                if (leadingStatementDate(next) != null) break
                amountMatch = amountRegex.findAll(next).lastOrNull()
                if (amountMatch != null) break
            }
        }
        if (amountMatch == null) continue
        val amountInRest = amountRegex.findAll(rest).lastOrNull()
        val amount = amountMatch.groupValues[2].filter { it.isDigit() }
            .toLongOrNull()?.takeIf { it > 0L } ?: continue
        val type = if (amountMatch.groupValues[1] == "-") {
            TxType.EXPENSE
        } else {
            TxType.INCOME
        }
        val cut = listOfNotNull(
            idRegex.find(rest)?.range?.first,
            paymentRegex.find(rest)?.range?.first,
            amountInRest?.range?.first
        ).minOrNull() ?: rest.length
        // Drop leftover ID fragments (tokens mixing digits and letters)
        // in case extraction split the ID across spaces.
        val description = rest.substring(0, cut)
            .replace(Regex("""\d{1,2}:\d{2}(:\d{2})?"""), " ")
            .split(Regex("""\s+"""))
            .filter { token ->
                token.isNotBlank() &&
                    !(token.any { it.isDigit() } && token.any { it.isLetter() })
            }
            .joinToString(" ")
            .trim(' ', '-', '+', ',', ';', '.', ':')
        if (description.isBlank()) continue
        val d = description.lowercase()
        val category = when {
            type == TxType.INCOME && "cashback" in d -> "Lainnya"
            type == TxType.EXPENSE && listOf(
                "tip ke driver", "stasiun", "goride", "gocar", "gojek",
                "kereta"
            ).any { it in d } -> "Transport"
            type == TxType.EXPENSE && listOf(
                "mie ", "warkop", "resto", "warung", "kopi", "makan",
                "gofood"
            ).any { it in d } -> "Makan & Minum"
            else -> suggestCategoryName(description, type)
        }
        val duplicate = existing.any { tx ->
            tx.amount == amount && tx.type == type &&
                abs(tx.date.toEpochDay() - leading.date.toEpochDay()) <= 1L
        } || rows.any {
            it.amount == amount && it.date == leading.date && it.type == type
        }
        rows.add(
            StatementRow(
                date = leading.date,
                description = description.take(120),
                type = type,
                amount = amount,
                suggestedCategory = category,
                duplicate = duplicate,
                selected = !duplicate
            )
        )
    }
    return rows
}

/**
 * BRI / BRImo e-statement rows ("LAPORAN TRANSAKSI FINANSIAL"). Columns
 * flatten to one line per transaction, e.g. (anonymized):
 *   04/12/26 19:50:53 Transfer BI-Fast dari BANK CONTOH - PT 8888001 0.00 15,000,000.00 15,056,408.00
 *   (PERSERO - 1234567890 - Nama Penerima
 *   04/12/26 19:55:53 Pembayaran BRIVA ke PT Contoh 8888002 15,000,000.00 0.00 56,408.00
 *   16/12/26 23:59:59 Admin Fee 8,000.00 0.00 48,408.00
 * There is no sign: direction lives in the Debet/Kredit columns, the
 * opposite column prints "0.00", and Saldo (running balance) follows.
 * The generic parser took the first unsigned figure as an expense, so a
 * credit row collided with the equal debit row after it and vanished as
 * a "duplicate", and "0.00" leaked into descriptions. Here the last
 * three decimal figures on the row are Debet, Kredit, Saldo: non-zero
 * Debet is money out, non-zero Kredit is money in, Saldo is ignored.
 * Amounts are English-grouped ("15,000,000.00"); Indonesian grouping
 * ("15.000.000,00") is accepted too. Wrapped Uraian lines follow the
 * row; only the part before any account/reference number is kept, so
 * descriptions stay concise. Gated on BRI header markers so BNI/GoPay/
 * Gojek/generic rows are untouched.
 */
private fun parseBriStatementRows(
    text: String, existing: List<Tx>
): List<StatementRow> {
    val lower = text.lowercase()
    val hasHeader = "laporan transaksi finansial" in lower ||
        ("uraian transaksi" in lower && "debet" in lower &&
            "kredit" in lower && "saldo" in lower) ||
        ("brimo" in lower && "debet" in lower && "kredit" in lower)
    if (!hasHeader) return emptyList()

    // Decimal money figure incl. the zero column: 0.00 / 8,000.00 /
    // 15.000.000,00. Plain digit runs (Teller User ID, account numbers)
    // have no decimal tail and never match.
    val amountRegex = Regex(
        """(?<![0-9.,])(?:0[.,]00|[0-9]{1,3}(?:[.,][0-9]{3})+[.,][0-9]{2}|[0-9]+[.,][0-9]{2})(?![0-9])"""
    )
    fun amountValue(token: String): Long? {
        // Drop the decimal tail, then flatten the grouping separators.
        val whole = token.replace(Regex("""[.,][0-9]{2}$"""), "")
        val digits = whole.filter { it.isDigit() }
        if (digits.isEmpty() || digits.length > 12) return null
        return digits.toLongOrNull()
    }
    // Lines that end the transaction table (totals, repeated header,
    // footer) so they are never swallowed as wrapped Uraian. Deliberately
    // NOT isStatementNoise(): its "bank negara" / "kantor cabang" markers
    // match legitimate Uraian text ("Transfer BI-Fast dari BANK NEGARA
    // INDONESIA ..."), which is exactly how the generic parser dropped
    // the credit row.
    fun isTableEnd(line: String): Boolean {
        val l = line.lowercase()
        return listOf(
            "saldo awal", "saldo akhir", "total transaksi", "total debet",
            "total kredit", "opening balance", "closing balance",
            "total debit", "total credit", "laporan transaksi",
            "tanggal transaksi", "uraian transaksi",
            "transaction description", "periode transaksi",
            "tanggal laporan", "halaman", "dicetak"
        ).any { it in l }
    }
    // Wrapped Uraian continuation: keep the words before the first
    // account/reference number, e.g. "(PERSERO - 1234567890 - Nama"
    // contributes "(PERSERO" and "via BRImo" contributes itself.
    fun continuationText(line: String): String {
        val kept = mutableListOf<String>()
        for (token in line.split(Regex("""\s+"""))) {
            if (token.isBlank()) continue
            if (token.count { it.isDigit() } >= 5) break
            if (token.any { it.isDigit() } && token.any { it.isLetter() } &&
                token.length >= 10
            ) break
            kept.add(token)
        }
        return kept.joinToString(" ")
            .trim(' ', '-', '+', ',', ';', '.', ':', '(', ')')
    }

    val rows = mutableListOf<StatementRow>()
    val lines = text.lines().map { it.trim() }.filter { it.length >= 3 }
    var i = 0
    while (i < lines.size && rows.size < 500) {
        val leading = leadingStatementDate(lines[i])
        if (leading == null || isTableEnd(lines[i])) { i++; continue }
        // Row block: dated line plus wrapped Uraian lines up to the next
        // dated row or the end of the table.
        val blockLines = mutableListOf(leading.rest)
        var consumed = 0
        while (i + 1 + consumed < lines.size) {
            val next = lines[i + 1 + consumed]
            if (leadingStatementDate(next) != null || isTableEnd(next)) break
            blockLines.add(next)
            consumed++
        }
        i += 1 + consumed

        val firstLine = blockLines.first()
            .replace(Regex("""^\d{1,2}:\d{2}(:\d{2})?\s+"""), "")
        val amountMatches = amountRegex.findAll(firstLine).toList()
        // Debet, Kredit, Saldo are the last three decimal figures. With
        // only two (Saldo lost to OCR) they are Debet and Kredit.
        if (amountMatches.size < 2) continue
        val columns = amountMatches.takeLast(3)
        val debit = amountValue(columns[0].value) ?: continue
        val credit = amountValue(columns[1].value) ?: continue
        if (debit == 0L && credit == 0L) continue
        val (amount, type) = when {
            debit > 0L && credit == 0L -> debit to TxType.EXPENSE
            credit > 0L && debit == 0L -> credit to TxType.INCOME
            // Both columns filled is not a BRI layout; trust the larger.
            debit >= credit -> debit to TxType.EXPENSE
            else -> credit to TxType.INCOME
        }

        // Uraian is everything before the Debet column, minus the Teller
        // User ID (trailing plain digit token) and any account/reference
        // numbers embedded in it.
        var description = firstLine.substring(0, columns[0].range.first)
            .split(Regex("""\s+"""))
            .filter { token ->
                token.isNotBlank() && !amountRegex.matches(token) &&
                    !(token.all { it.isDigit() } && token.length >= 5) &&
                    !(token.any { it.isDigit() } &&
                        token.any { it.isLetter() } && token.length >= 10)
            }
            .joinToString(" ")
            .trim(' ', '-', '+', ',', ';', '.', ':')
        for (extra in blockLines.drop(1)) {
            val part = continuationText(extra)
            if (part.isNotBlank() &&
                part.lowercase() !in description.lowercase()
            ) {
                description = "$description $part".trim()
            }
            if (description.length >= 110) break
        }
        if (description.isBlank()) description = "Mutasi BRI"
        val d = description.lowercase()
        val category = when {
            type == TxType.EXPENSE && listOf(
                "admin fee", "monthly fee", "biaya admin", "biaya atm",
                "biaya transfer", "fee atm"
            ).any { it in d } -> "Lainnya"
            else -> suggestCategoryName(description, type)
        }
        val duplicate = existing.any { tx ->
            tx.amount == amount && tx.type == type &&
                abs(tx.date.toEpochDay() - leading.date.toEpochDay()) <= 1L
        } || rows.any {
            it.amount == amount && it.date == leading.date && it.type == type
        }
        rows.add(
            StatementRow(
                date = leading.date,
                description = description.take(120),
                type = type,
                amount = amount,
                suggestedCategory = category,
                duplicate = duplicate,
                selected = !duplicate
            )
        )
    }
    return rows
}

private fun parseStatementTextRows(
    text: String, existing: List<Tx>
): List<StatementRow> {
    val rows = mutableListOf<StatementRow>()
    val lines = text.lines().map { it.trim() }.filter { it.length >= 3 }
    var i = 0
    while (i < lines.size && rows.size < 500) {
        val line = lines[i]
        if (isStatementNoise(line)) { i++; continue }
        // Leading date first; CSV date-cell scan only as a fallback for
        // layouts where the date is not the first column.
        val leading = leadingStatementDate(line) ?: run {
            val cells = splitCsvLine(line)
            var found: LeadingDate? = null
            for ((index, cell) in cells.withIndex()) {
                val date = parseStatementDate(cell) ?: continue
                found = LeadingDate(
                    date,
                    cells.filterIndexed { j, _ -> j != index }.joinToString(" ")
                )
                break
            }
            found
        }
        if (leading == null) { i++; continue }
        val date = leading.date
        if (isStatementNoise(leading.rest)) { i++; continue }

        // Collect following lines until an amount shows up (OCR splits the
        // amount onto its own line, or the description precedes it).
        var block = leading.rest
        var consumed = 0
        while (statementAmounts(block).isEmpty() && consumed < 3) {
            val next = lines.getOrNull(i + 1 + consumed) ?: break
            if (leadingStatementDate(next) != null || isStatementNoise(next)) break
            block += " " + next
            consumed++
        }
        val amounts = statementAmounts(block)
        if (amounts.isEmpty()) { i += 1 + consumed; continue }

        // Detail on the next line: BNI prints "HH:MM:SS <detail>" under each
        // row. A balance-only line is consumed and ignored; a plain text
        // continuation is appended when the row label is still generic.
        var extraDescription = ""
        val next = lines.getOrNull(i + 1 + consumed)
        if (next != null && leadingStatementDate(next) == null &&
            !isStatementNoise(next)
        ) {
            val timed = Regex("""^(\d{1,2}:\d{2}(?::\d{2})?)\s+(.*)$""")
                .matchEntire(next)
            when {
                timed != null -> {
                    extraDescription = timed.groupValues[2]
                    consumed++
                }
                statementAmounts(next).isNotEmpty() &&
                    cleanStatementDescription(next).isEmpty() -> consumed++
                statementAmounts(next).isEmpty() &&
                    cleanStatementDescription(block).length < 30 -> {
                    extraDescription = next
                    consumed++
                }
            }
        }

        // A signed amount is the mutation; the unsigned figure after it is
        // the running balance. Without a sign, the first amount is the
        // mutation and any later one is the balance.
        val signed = amounts.firstOrNull { it.sign != 0 }
        // Without a sign, an Rp-prefixed figure is the money column; bare
        // numbers around it are references, postal codes, etc.
        val amount = (signed ?: amounts.firstOrNull { it.rpPrefixed }
            ?: amounts.first()).value
        val lower = block.lowercase()
        val type = when {
            signed != null -> if (signed.sign > 0) TxType.INCOME else TxType.EXPENSE
            Regex("""\bCR\b""").containsMatchIn(block) -> TxType.INCOME
            Regex("""\bDB\b""").containsMatchIn(block) -> TxType.EXPENSE
            listOf("masuk", "diterima", "menerima", "kredit", "credit")
                .any { it in lower } &&
                listOf("keluar", "debit", "bayar", "pembayaran")
                    .none { it in lower } -> TxType.INCOME
            else -> TxType.EXPENSE
        }

        var description = cleanStatementDescription(block)
        val extra = cleanStatementDescription(extraDescription)
        if (extra.isNotBlank() && extra.lowercase() !in description.lowercase()) {
            // BNI row label + detail often repeat the first word
            // ("Transfer" / "Transfer dari ..."): keep the detail only.
            val label = description.substringBefore(' ')
            description = when {
                description.isBlank() -> extra
                description == label &&
                    extra.lowercase().startsWith(label.lowercase() + " ") -> extra
                else -> "$description $extra"
            }
        }
        if (description.isBlank()) description = "Mutasi bank"

        val duplicate = existing.any { tx ->
            tx.amount == amount && tx.type == type &&
                abs(tx.date.toEpochDay() - date.toEpochDay()) <= 1L
        } || rows.any { it.amount == amount && it.date == date && it.type == type }
        rows.add(
            StatementRow(
                date = date,
                description = description.take(120),
                type = type,
                amount = amount,
                suggestedCategory = suggestCategoryName(description, type),
                duplicate = duplicate,
                selected = !duplicate
            )
        )
        i += 1 + consumed
    }
    return rows
}


/**
 * Fallback for column-separated statement text: date-only lines, description
 * lines, and signed-amount lines arrive as separate columns (ML Kit block
 * order, or a text layer without positions). Zip them by index, rebuild
 * normal rows, and let the row parser validate them. Only used when the
 * row parser found nothing, so a false zip cannot shadow a good parse.
 */
private fun parseStatementColumns(text: String, existing: List<Tx>): List<StatementRow> {
    val lines = text.lines().map { it.trim() }.filter { it.length >= 3 }
    val dates = mutableListOf<LocalDate>()
    val labels = mutableListOf<String>()
    val details = mutableListOf<String>()
    val signedAmounts = mutableListOf<StatementAmount>()
    for (line in lines) {
        if (isStatementNoise(line)) continue
        val lower = line.lowercase()
        if (listOf("tanggal", "rincian", "nominal", "keterangan", "waktu")
                .any { it in lower } && statementAmounts(line).isEmpty()
        ) continue
        val leading = leadingStatementDate(line)
        val amounts = statementAmounts(line)
        val timed = Regex("""^(\d{1,2}:\d{2}(?::\d{2})?)\s+(.*)$""").matchEntire(line)
        when {
            leading != null && amounts.isEmpty() -> {
                dates.add(leading.date)
                val rest = cleanStatementDescription(leading.rest)
                if (rest.isNotBlank()) labels.add(rest)
            }
            timed != null -> details.add(timed.groupValues[2])
            amounts.isNotEmpty() && cleanStatementDescription(line).isEmpty() -> {
                amounts.firstOrNull { it.sign != 0 }?.let { signedAmounts.add(it) }
            }
            amounts.isEmpty() -> labels.add(cleanStatementDescription(line))
        }
    }
    if (dates.size < 2 || signedAmounts.size < dates.size) return emptyList()
    val monthAbbrev = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    fun grouped(value: Long): String =
        value.toString().reversed().chunked(3).joinToString(",").reversed()
    val rebuilt = StringBuilder()
    for (index in dates.indices) {
        val date = dates[index]
        val amount = signedAmounts[index]
        val label = labels.getOrNull(index) ?: "Mutasi bank"
        rebuilt.appendLine(
            "%02d %s %d %s %s%s".format(
                date.dayOfMonth, monthAbbrev[date.monthValue - 1], date.year,
                label, if (amount.sign > 0) "+" else "-", grouped(amount.value)
            )
        )
        details.getOrNull(index)?.let { rebuilt.appendLine("00:00:00 $it") }
    }
    return parseStatementTextRows(rebuilt.toString(), existing)
}


// ------------------- OCR row reconstruction -------------------

private data class OcrFragment(
    val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int
) {
    val centerY: Int get() = (top + bottom) / 2
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

/**
 * ML Kit returns text block-by-block, which for a bank statement table means
 * column-by-column: all dates, then all descriptions, then all amounts.
 * Rebuild visual rows from bounding boxes instead: group fragments whose
 * vertical centers overlap, sort each row left-to-right, rows top-to-bottom.
 */
fun reconstructOcrText(result: com.google.mlkit.vision.text.Text): String {
    val fragments = mutableListOf<OcrFragment>()
    for (block in result.textBlocks) {
        for (line in block.lines) {
            val box = line.boundingBox
            val text = line.text.trim()
            if (box != null && text.isNotBlank()) {
                fragments.add(OcrFragment(text, box.left, box.top, box.right, box.bottom))
            } else {
                for (element in line.elements) {
                    val eBox = element.boundingBox ?: continue
                    val eText = element.text.trim()
                    if (eText.isNotBlank()) {
                        fragments.add(
                            OcrFragment(eText, eBox.left, eBox.top, eBox.right, eBox.bottom)
                        )
                    }
                }
            }
        }
    }
    if (fragments.isEmpty()) return result.text
    val rows = mutableListOf<MutableList<OcrFragment>>()
    for (fragment in fragments.sortedWith(compareBy({ it.centerY }, { it.left }))) {
        val row = rows.lastOrNull()
        val rowCenterY = row?.map { it.centerY }?.average()
        val rowHeight = row?.maxOf { it.height } ?: fragment.height
        val tolerance = maxOf(10.0, minOf(fragment.height, rowHeight) * 0.55)
        if (row != null && rowCenterY != null &&
            abs(fragment.centerY - rowCenterY) <= tolerance
        ) {
            row.add(fragment)
        } else {
            rows.add(mutableListOf(fragment))
        }
    }
    return rows
        .sortedBy { row -> row.minOf { it.top } }
        .joinToString("\n") { row ->
            row.sortedBy { it.left }.joinToString(" ") { it.text }
        }
}

// ------------------- embedded PDF text extraction -------------------

private data class PdfTextFragment(
    val x: Double, val y: Double, val seq: Int, val raw: String
)

private fun inflatePdfStream(bytes: ByteArray): ByteArray? = runCatching {
    val inflater = java.util.zip.Inflater()
    inflater.setInput(bytes)
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (!inflater.finished()) {
        val count = inflater.inflate(buffer)
        if (count == 0) {
            if (inflater.needsInput() || inflater.needsDictionary()) break
        } else {
            out.write(buffer, 0, count)
        }
        if (out.size() > 20_000_000) break
    }
    inflater.end()
    out.toByteArray().takeIf { it.isNotEmpty() }
}.getOrNull()

/** Parse a PDF literal string starting at '('; returns text to next index. */
private fun parsePdfLiteral(content: String, start: Int): Pair<String, Int> {
    val sb = StringBuilder()
    var i = start + 1
    var depth = 1
    while (i < content.length && depth > 0) {
        val ch = content[i]
        when {
            ch == '\\' && i + 1 < content.length -> {
                val next = content[i + 1]
                when {
                    next in '0'..'7' -> {
                        var j = i + 1
                        var value = 0
                        var digits = 0
                        while (j < content.length && digits < 3 &&
                            content[j] in '0'..'7'
                        ) {
                            value = value * 8 + (content[j] - '0')
                            j++; digits++
                        }
                        sb.append((value and 0xFF).toChar())
                        i = j
                    }
                    next == 'n' -> { sb.append('\n'); i += 2 }
                    next == 'r' -> { sb.append('\r'); i += 2 }
                    next == 't' -> { sb.append('\t'); i += 2 }
                    next == '\n' || next == '\r' -> {
                        i += 2
                        if (next == '\r' && i < content.length && content[i] == '\n') i++
                    }
                    else -> { sb.append(next); i += 2 }
                }
            }
            ch == '(' -> { depth++; sb.append(ch); i++ }
            ch == ')' -> {
                depth--
                if (depth > 0) sb.append(ch)
                i++
            }
            else -> { sb.append(ch); i++ }
        }
    }
    return sb.toString() to i
}

private fun parsePdfHex(content: String, start: Int): Pair<String, Int> {
    val end = content.indexOf('>', start).let { if (it < 0) content.length else it }
    val hex = content.substring(start + 1, end).filter { !it.isWhitespace() }
    val sb = StringBuilder()
    var i = 0
    while (i + 1 < hex.length) {
        val value = hex.substring(i, i + 2).toIntOrNull(16) ?: break
        sb.append(value.toChar())
        i += 2
    }
    return sb.toString() to minOf(end + 1, content.length)
}

/**
 * Extract Tj/TJ text-showing operations with their Td/Tm positions from one
 * content stream. Coordinates are PDF points, origin bottom-left.
 */
private fun pdfContentFragments(content: String, seqStart: Int): List<PdfTextFragment> {
    val fragments = mutableListOf<PdfTextFragment>()
    var seq = seqStart
    var lineX = 0.0
    var lineY = 0.0
    val numbers = mutableListOf<Double>()
    var lastString: String? = null
    var i = 0
    while (i < content.length) {
        val ch = content[i]
        when {
            ch.isWhitespace() -> i++
            ch == '%' -> {
                while (i < content.length && content[i] != '\n') i++
            }
            ch == '(' -> {
                val (text, next) = parsePdfLiteral(content, i)
                lastString = text
                i = next
            }
            ch == '<' && i + 1 < content.length && content[i + 1] != '<' -> {
                val (text, next) = parsePdfHex(content, i)
                lastString = text
                i = next
            }
            ch == '[' -> {
                val sb = StringBuilder()
                i++
                while (i < content.length && content[i] != ']') {
                    when {
                        content[i] == '(' -> {
                            val (text, next) = parsePdfLiteral(content, i)
                            sb.append(text)
                            i = next
                        }
                        content[i] == '<' && i + 1 < content.length &&
                            content[i + 1] != '<' -> {
                            val (text, next) = parsePdfHex(content, i)
                            sb.append(text)
                            i = next
                        }
                        content[i].isWhitespace() -> i++
                        else -> {
                            var j = i
                            while (j < content.length &&
                                !content[j].isWhitespace() && content[j] != ']'
                            ) j++
                            val kerning = content.substring(i, j).toDoubleOrNull()
                            if (kerning != null && kerning < -200) sb.append(' ')
                            i = j
                        }
                    }
                }
                i++
                lastString = sb.toString()
            }
            ch == ']' || ch == '>' -> i++
            else -> {
                var j = i
                while (j < content.length && !content[j].isWhitespace() &&
                    content[j] !in "()<>[]{}/%"
                ) j++
                if (j == i) { i++; continue }
                val token = content.substring(i, j)
                i = j
                val number = token.toDoubleOrNull()
                if (number != null) {
                    numbers.add(number)
                    continue
                }
                when (token) {
                    "BT" -> { lineX = 0.0; lineY = 0.0 }
                    "Td", "TD" -> {
                        if (numbers.size >= 2) {
                            lineX += numbers[numbers.size - 2]
                            lineY += numbers[numbers.size - 1]
                        }
                    }
                    "Tm" -> {
                        if (numbers.size >= 6) {
                            lineX = numbers[numbers.size - 2]
                            lineY = numbers[numbers.size - 1]
                        }
                    }
                    "Tj", "'", "\"", "TJ" -> {
                        lastString?.takeIf { it.isNotBlank() }?.let { text ->
                            fragments.add(PdfTextFragment(lineX, lineY, seq++, text))
                        }
                        lastString = null
                    }
                }
                numbers.clear()
            }
        }
    }
    return fragments
}

private fun decodePdfRawText(raw: String, shift: Int): String {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        val code = ch.code
        when {
            // Some subset fonts (BNI e-statement) encode the space glyph as
            // byte 4 while every other glyph is shifted by a constant.
            code == 4 -> sb.append(' ')
            // UTF-16BE-style glyph pairs (0x00 + shifted byte) and literal
            // newlines between glyphs carry no text of their own.
            code == 0 || code == 10 || code == 13 -> Unit
            code == 9 -> sb.append(' ')
            else -> {
                val decoded = code + shift
                sb.append(
                    if (decoded in 32..126 || decoded >= 160) decoded.toChar() else ' '
                )
            }
        }
    }
    return sb.toString()
}

private fun pdfTextScore(text: String): Int {
    val lower = text.lowercase()
    var score = 0
    for (keyword in listOf(
        "saldo", "transfer", "tanggal", "nominal", "mutasi", "rekening",
        "pembayaran", "biaya", "qris", "ewallet", "virtual account",
        "keterangan", "rincian", "periode", "bank"
    )) {
        score += (lower.split(keyword).size - 1).coerceAtMost(20) * 10
    }
    score += Regex(
        """\b\d{1,2}\s+(jan|feb|mar|apr|mei|may|jun|jul|agu|agt|aug|sep|okt|oct|nov|des|dec)\s+\d{4}\b"""
    ).findAll(lower).count() * 25
    score += Regex("""[+-]\s*\d{1,3}(?:[.,]\d{3})+""")
        .findAll(text).count() * 20
    return score
}

/**
 * Try the PDF text layer before OCR. BNI e-statements embed subset-font text
 * whose glyph bytes are shifted by a constant (no ToUnicode map), so score
 * candidate byte shifts against statement keywords/dates/amounts and keep
 * the best. Fragments are regrouped into visual rows by their y position.
 * Returns null when there is no usable text layer.
 */
fun extractEmbeddedPdfText(context: Context, uri: Uri): String? = runCatching {
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            out.write(buffer, 0, count)
            if (out.size() > 25_000_000) return@runCatching null
        }
        out.toByteArray()
    } ?: return@runCatching null
    val latin = String(bytes, Charsets.ISO_8859_1)
    val streamRegex = Regex("""stream\r?\n(.*?)endstream""", RegexOption.DOT_MATCHES_ALL)
    val pages = mutableListOf<List<PdfTextFragment>>()
    var seq = 0
    for (match in streamRegex.findAll(latin)) {
        val rawStream = match.groupValues[1]
            .trimEnd('\r', '\n')
            .toByteArray(Charsets.ISO_8859_1)
        val inflated = inflatePdfStream(rawStream)
        val content = when {
            inflated != null -> String(inflated, Charsets.ISO_8859_1)
            rawStream.size < 5_000_000 -> String(rawStream, Charsets.ISO_8859_1)
            else -> continue
        }
        if (!content.contains("Tj") && !content.contains("TJ")) continue
        val fragments = pdfContentFragments(content, seq)
        if (fragments.isNotEmpty()) {
            seq += fragments.size
            pages.add(fragments)
        }
    }
    if (pages.isEmpty() || pages.sumOf { it.size } < 10) return@runCatching null

    fun render(shift: Int): String = pages.joinToString("\n") { fragments ->
        val rows = mutableListOf<MutableList<PdfTextFragment>>()
        for (fragment in fragments.sortedWith(
            compareByDescending<PdfTextFragment> { it.y }.thenBy { it.x }
        )) {
            val row = rows.lastOrNull()
            if (row != null && abs(fragment.y - row.first().y) <= 2.5) {
                row.add(fragment)
            } else {
                rows.add(mutableListOf(fragment))
            }
        }
        rows.joinToString("\n") { row ->
            row.sortedWith(compareBy({ it.x }, { it.seq }))
                .joinToString(" ") { decodePdfRawText(it.raw, shift).trim() }
                .replace(Regex("""\s+"""), " ").trim()
        }
    }

    var bestText: String? = null
    var bestScore = 0
    for (shift in -60..60) {
        val text = render(shift)
        val score = pdfTextScore(text)
        if (score > bestScore) {
            bestScore = score
            bestText = text
        }
    }
    bestText?.takeIf { bestScore >= 50 }
}.getOrNull()

/**
 * Extract text from a PDF statement: embedded text layer first (BNI and most
 * bank e-statements have one), rendering + on-device OCR as fallback.
 */
fun ocrPdfStatement(
    context: Context, uri: Uri, onText: (String) -> Unit, onError: (String) -> Unit
) {
    Thread {
        val embedded = extractEmbeddedPdfText(context, uri)
        if (embedded != null &&
            parseStatementText(embedded, emptyList()).isNotEmpty()
        ) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                onText(embedded)
            }
            return@Thread
        }
        var pfd: ParcelFileDescriptor? = null
        try {
            pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw IllegalStateException("PDF tidak bisa dibuka")
            val renderer = PdfRenderer(pfd)
            val pageCount = minOf(renderer.pageCount, 10)
            val bitmaps = mutableListOf<android.graphics.Bitmap>()
            for (i in 0 until pageCount) {
                val page = renderer.openPage(i)
                val scale = 2400f / page.width.coerceAtLeast(1)
                val bmp = android.graphics.Bitmap.createBitmap(
                    2400, (page.height * scale).toInt().coerceAtLeast(1),
                    android.graphics.Bitmap.Config.ARGB_8888
                )
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmaps.add(bmp)
            }
            renderer.close()
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val pageTexts = arrayOfNulls<String>(bitmaps.size)
            var remaining = bitmaps.size
            if (remaining == 0) {
                onError("PDF kosong"); return@Thread
            }
            bitmaps.forEachIndexed { index, bmp ->
                recognizer.process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { result ->
                        synchronized(pageTexts) {
                            pageTexts[index] = reconstructOcrText(result)
                            remaining--
                            if (remaining == 0) {
                                onText(pageTexts.filterNotNull().joinToString("\n"))
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        synchronized(pageTexts) {
                            remaining--
                            if (remaining == 0) {
                                val collected = pageTexts.filterNotNull()
                                    .joinToString("\n")
                                if (collected.isBlank()) {
                                    onError(e.message ?: "OCR gagal")
                                } else {
                                    onText(collected)
                                }
                            }
                        }
                    }
            }
        } catch (e: Exception) {
            onError(e.message ?: "PDF gagal dibaca")
        } finally {
            runCatching { pfd?.close() }
        }
    }.start()
}

fun ocrImageStatement(
    context: Context, uri: Uri, onText: (String) -> Unit, onError: (String) -> Unit
) {
    runCatching {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Gambar tidak bisa dibuka")
        val bitmap = input.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalStateException("Gambar tidak valid")
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            .process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { onText(reconstructOcrText(it)) }
            .addOnFailureListener { onError(it.message ?: "OCR gagal") }
    }.onFailure { onError(it.message ?: "Gambar gagal dibaca") }
}

// ------------------------- shared UI bits -------------------------

@Composable
private fun NextHeader(title: String, subtitle: String, onClose: () -> Unit) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape)
                .background(p.surface).clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.ChevronLeft, contentDescription = null, tint = p.primary,
                modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = p.textSecondary)
        }
    }
}

@Composable
private fun WalletPicker(
    snap: Snapshot, selectedId: Long?, onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        snap.wallets.forEach { wallet ->
            ChoiceChip(
                label = "${wallet.name} · ${wallet.currency}",
                selected = wallet.id == selectedId
            ) { onSelect(wallet.id) }
        }
    }
}

private fun categoryIdFor(snap: Snapshot, name: String, type: TxType): Long? =
    snap.categories.firstOrNull { it.name == name && it.type == type }?.id
        ?: snap.categories.firstOrNull { it.type == type && !it.hidden }?.id

/** Real file name for a picked document; lastPathSegment is often "msf:123". */
private fun displayNameForUri(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    cursor.getString(index)?.takeIf { it.isNotBlank() }
                        ?.let { return it }
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')
        ?.takeIf { it.isNotBlank() && !it.startsWith("msf:") } ?: "mutasi"
}

// ------------------------- statement import screen -------------------------

@Composable
fun StatementImportScreen(controller: Controller, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<StatementRow>>(emptyList()) }
    var fileName by remember { mutableStateOf<String?>(null) }
    var walletId by remember(snap.wallets) { mutableStateOf(snap.wallets.firstOrNull()?.id) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun handleText(text: String) {
        val parsed = parseStatementText(text, controller.snap.transactions)
        rows = parsed
        busy = false
        message = if (parsed.isEmpty()) {
            val readLines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val preview = readLines.take(3).joinToString(" | ") { it.take(80) }
            s.noTxInFile + "\nDebug: " + s.linesRead(readLines.size) +
                if (preview.isBlank()) "" else ": " + preview
        } else null
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        message = null
        fileName = displayNameForUri(context, uri)
        val type = context.contentResolver.getType(uri) ?: ""
        when {
            type.contains("pdf") -> ocrPdfStatement(
                context, uri,
                onText = { handleText(it) },
                onError = { busy = false; message = it }
            )
            type.startsWith("image") -> ocrImageStatement(
                context, uri,
                onText = { handleText(it) },
                onError = { busy = false; message = it }
            )
            else -> Thread {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                }.getOrDefault("")
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    handleText(text)
                }
            }.start()
        }
    }

    val selectedCount = rows.count { it.selected }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NextHeader(
                s.importStatement,
                "PDF · CSV · " + s.imageWord,
                onClose
            )
        }
        item {
            AppCard {
                Text(
                    s.importStatementHint,
                    color = p.textSecondary, fontSize = 13.sp
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    when {
                        busy -> s.readingFile
                        fileName != null -> fileName!!
                        else -> s.pickStatementFile
                    },
                    icon = AppIcons.Upload,
                    enabled = !busy,
                    onClick = {
                        picker.launch(
                            arrayOf(
                                "application/pdf", "text/csv", "text/plain",
                                "image/*", "*/*"
                            )
                        )
                    }
                )
            }
        }
        if (message != null) {
            item { Text(message!!, color = p.danger, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
        if (rows.isNotEmpty()) {
            item {
                Column {
                    Text(
                        s.importToWalletFound(rows.size),
                        fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 14.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    WalletPicker(snap, walletId) { walletId = it }
                }
            }
            items(rows.indices.toList(), key = { it }) { index ->
                val row = rows[index]
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape)
                                .background(if (row.selected) p.primary else p.surfaceVariant)
                                .clickable {
                                    rows = rows.toMutableList().also {
                                        it[index] = row.copy(selected = !row.selected)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (row.selected) {
                                Icon(AppIcons.Check, contentDescription = null,
                                    tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                row.description, fontWeight = FontWeight.Bold,
                                color = p.textPrimary, fontSize = 14.sp, maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${formatDate(row.date, s.locale)} · ${s.categoryName(row.suggestedCategory)}" +
                                    if (row.duplicate) {
                                        " · " + s.duplicateWord
                                    } else "",
                                color = if (row.duplicate) p.warning else p.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (row.duplicate) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        Text(
                            (if (row.type == TxType.INCOME) "+" else "-") +
                                formatNumber(row.amount),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (row.type == TxType.INCOME) p.success else p.danger,
                            fontSize = 14.sp
                        )
                    }
                }
            }
            item {
                GradientButton(
                    s.importCountTx(selectedCount),
                    enabled = selectedCount > 0 && walletId != null,
                    onClick = {
                        val target = walletId ?: return@GradientButton
                        rows.filter { it.selected }.forEach { row ->
                            controller.store.addTransaction(
                                row.type, row.amount,
                                categoryIdFor(snap, row.suggestedCategory, row.type),
                                target, null, row.description, row.date,
                                recurringMonthly = false
                            )
                        }
                        controller.reload()
                        rows = emptyList()
                        fileName = null
                        message = null
                        onClose()
                    }
                )
            }
        }
    }
}

// ------------------------- wallet manage (edit + currency) -------------------------

private fun currencyName(code: String, s: AppStrings): String = when (code.uppercase()) {
    "USD" -> s.currencyNameUsd
    "SGD" -> s.currencyNameSgd
    "MYR" -> s.currencyNameMyr
    "JPY" -> s.currencyNameJpy
    "EUR" -> "Euro"
    "AUD" -> s.currencyNameAud
    "GBP" -> s.currencyNameGbp
    else -> code.uppercase()
}

private fun formatRateTimestamp(epochMillis: Long, locale: Locale): String {
    return DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
}

/** Balance in IDR for a foreign wallet; split multiplication avoids overflow. */
private fun convertedIdr(balance: Long, rateMilli: Long): Long =
    balance * (rateMilli / 1000L) + balance * (rateMilli % 1000L) / 1000L

@Composable
fun WalletManageScreen(controller: Controller, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val snap = controller.snap
    var editing by remember { mutableStateOf<Wallet?>(null) }
    var adding by remember { mutableStateOf(false) }
    var updatingRates by remember { mutableStateOf(false) }
    var ratesMessage by remember { mutableStateOf<String?>(null) }
    var ratesFailed by remember { mutableStateOf(false) }

    val foreignCodes = SupportedCurrencies.filter { code ->
        code != "IDR" && snap.wallets.any { it.currency.equals(code, ignoreCase = true) }
    }
    val storedRates = storedOnlineRates(controller.store, foreignCodes)
    val ratesUpdatedAt = controller.store.getMeta(META_RATES_UPDATED_AT)?.toLongOrNull()
    val ratesSource = controller.store.getMeta(META_RATES_SOURCE)

    fun updateRatesOnline() {
        if (updatingRates || foreignCodes.isEmpty()) return
        updatingRates = true
        ratesMessage = null
        ratesFailed = false
        val wallets = snap.wallets
        val codes = foreignCodes
        Thread {
            val result = runCatching { fetchOnlineRates(codes) }
            Handler(Looper.getMainLooper()).post {
                updatingRates = false
                result.onSuccess { rates ->
                    saveOnlineRates(controller.store, rates)
                    applyOnlineRatesToWallets(controller.store, wallets, rates)
                    controller.reload()
                    ratesMessage = s.ratesUpdated
                }.onFailure {
                    ratesFailed = true
                    ratesMessage = s.ratesUpdateFailed
                }
            }
        }.start()
    }

    val hideBalance = snap.hideBalanceDefault
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NextHeader(
                s.manageWallets,
                s.manageWalletsSubtitle,
                onClose
            )
        }
        // Total across wallets first, as a gradient hero card.
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(PrimaryGradient)
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                // Decorative bubbles anchored to the end side so they
                // mirror cleanly in RTL instead of sliding off-card.
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 42.dp, y = (-56).dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 14.dp, y = 34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                )
                Column {
                    Text(
                        s.totalAcrossWallets,
                        color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (hideBalance) "Rp \u2022\u2022\u2022\u2022\u2022\u2022"
                        else formatRupiah(snap.totalBalance),
                        fontSize = 29.sp, fontWeight = FontWeight.ExtraBold,
                        color = Color.White, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        s.walletCount(snap.wallets.size) +
                            if (foreignCodes.isNotEmpty()) {
                                " \u00B7 " + s.foreignConvertHint
                            } else "",
                        color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp
                    )
                }
            }
        }
        items(snap.wallets, key = { it.id }) { wallet ->
            AppCard(modifier = Modifier.clickable { editing = wallet }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(p.lavender),
                        contentAlignment = Alignment.Center
                    ) {
                        val walletVector = emojiVectorIcon(wallet.icon)
                        if (walletVector != null) {
                            Icon(
                                imageVector = walletVector,
                                contentDescription = null,
                                tint = p.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Text(wallet.icon, fontSize = 23.sp)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            wallet.name, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            wallet.currency + if (wallet.currency != "IDR" &&
                                wallet.manualRateMilli > 0
                            ) {
                                " \u00B7 " + s.rateWord + " " +
                                    formatRupiah(wallet.manualRateMilli / 1000L)
                            } else "",
                            color = p.textSecondary, fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (hideBalance) "\u2022\u2022\u2022\u2022\u2022\u2022"
                            else formatMoney(
                                snap.walletBalance(wallet.id), wallet.currency
                            ),
                            fontWeight = FontWeight.ExtraBold, color = p.textPrimary,
                            fontSize = 16.sp, maxLines = 1
                        )
                        if (wallet.currency != "IDR" && !hideBalance) {
                            if (wallet.manualRateMilli > 0) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "\u2248 " + formatRupiah(
                                        convertedIdr(
                                            snap.walletBalance(wallet.id),
                                            wallet.manualRateMilli
                                        )
                                    ),
                                    color = p.textSecondary, fontSize = 13.sp,
                                    maxLines = 1
                                )
                            } else {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    s.rateNotSet,
                                    color = p.warning, fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = s.edit,
                        tint = p.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        item {
            val dashColor = p.primary.copy(alpha = 0.55f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .drawBehind {
                        val stroke = 1.5.dp.toPx()
                        drawRoundRect(
                            color = dashColor,
                            cornerRadius = CornerRadius(24.dp.toPx()),
                            style = Stroke(
                                width = stroke,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(7.dp.toPx(), 5.dp.toPx())
                                )
                            )
                        )
                    }
                    .clickable { adding = true }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                PlusLabel(s.addWalletPlus)
            }
        }
        if (foreignCodes.isNotEmpty()) {
            item {
                AppCard {
                    SectionTitle(s.currencyRatesTitle)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        ratesUpdatedAt?.let {
                            s.ratesLastUpdated(formatRateTimestamp(it, s.locale))
                        } ?: s.ratesNeverUpdated,
                        color = p.textSecondary, fontSize = 12.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    foreignCodes.forEachIndexed { index, code ->
                        if (index > 0) Spacer(Modifier.height(10.dp))
                        // Stored online rate wins; before the first fetch,
                        // fall back to a wallet's manually entered rate.
                        val rateMilli = storedRates[code]
                            ?: snap.wallets.firstOrNull {
                                it.currency.equals(code, ignoreCase = true) &&
                                    it.manualRateMilli > 0
                            }?.manualRateMilli
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(p.lavender),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    code, color = p.primary,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 13.sp
                                )
                            }
                            Spacer(Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    currencyName(code, s),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = p.textPrimary, fontSize = 15.sp
                                )
                                Text(
                                    if (rateMilli != null) {
                                        "1 $code = " + formatRupiah(rateMilli / 1000L)
                                    } else {
                                        "1 $code = \u2014"
                                    },
                                    color = p.textSecondary, fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    GradientButton(
                        if (updatingRates) s.updatingRates else s.updateRatesOnline,
                        icon = AppIcons.Refresh,
                        enabled = !updatingRates,
                        onClick = { updateRatesOnline() }
                    )
                    if (ratesMessage != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            ratesMessage!!,
                            color = if (ratesFailed) p.danger else p.success,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        s.ratesPrivacyNote,
                        color = p.textMuted, fontSize = 12.sp, lineHeight = 17.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (ratesSource != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            s.rateSource(ratesSource),
                            color = p.textMuted, fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().then(
                                if (ratesSource == "ExchangeRate-API") {
                                    Modifier.clickable {
                                        openExternalUrl(
                                            context, "https://www.exchangerate-api.com"
                                        )
                                    }
                                } else Modifier
                            )
                        )
                    }
                }
            }
        }
    }
    if (adding) {
        WalletDialog(controller, wallet = null, onDismiss = { adding = false })
    }
    editing?.let { wallet ->
        WalletDialog(controller, wallet = wallet, onDismiss = { editing = null })
    }
}
