package tech.minaverse.uangku

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.WeekFields
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------- design tokens ----------------

/** Plus Jakarta Sans (SIL OFL 1.1, see PLUS_JAKARTA_SANS_LICENSE.txt). */
val JakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold)
)

val BgColor = Color(0xFFF7F8FC)
val InkColor = Color(0xFF171A2E)
val MutedColor = Color(0xFF7C8299)
val FaintColor = Color(0xFFA6ABC0)
val BorderColor = Color(0xFFE7E9F4)
val LavenderSurface = Color(0xFFEEF0FF)
val LavenderDeep = Color(0xFFDFE3FF)
val PrimaryBlue = Color(0xFF4F6BFF)
val PrimaryIndigo = Color(0xFF5B5BD6)
val PrimaryPurple = Color(0xFF7C5CFF)
val IncomeGreen = Color(0xFF12A150)
val IncomeSoft = Color(0xFFE4F6EC)
val ExpenseRed = Color(0xFFE5484D)
val ExpenseSoft = Color(0xFFFDECEC)
val WarningOrange = Color(0xFFF59E0B)
val WarningSoft = Color(0xFFFEF3DF)

val PrimaryGradient = Brush.linearGradient(
    listOf(Color(0xFF3E63DD), Color(0xFF5B5BD6), Color(0xFF8B5CF6))
)

val WalletGradients = listOf(
    Brush.linearGradient(listOf(Color(0xFF4F6BFF), Color(0xFF7C5CFF))),
    Brush.linearGradient(listOf(Color(0xFF0EA5A4), Color(0xFF22B8CF))),
    Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFF97316))),
    Brush.linearGradient(listOf(Color(0xFFEC6BAE), Color(0xFF8B5CF6))),
    Brush.linearGradient(listOf(Color(0xFF12A150), Color(0xFF4ADE80))),
    Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF64748B)))
)

val CategoryPalette = listOf(
    Color(0xFF7C5CFF), Color(0xFF4F6BFF), Color(0xFF22B8CF), Color(0xFF12A150),
    Color(0xFFF59E0B), Color(0xFFE5484D), Color(0xFFEC6BAE), Color(0xFF94A3B8)
)

fun categoryColor(categoryId: Long?): Color =
    CategoryPalette[((categoryId ?: 0L) % CategoryPalette.size).toInt().let { if (it < 0) -it else it }]

val idLocale = Locale("id", "ID")

/** 1234567 -> "1.234.567" */
fun formatNumber(value: Long): String {
    val negative = value < 0
    val digits = kotlin.math.abs(value).toString()
    val sb = StringBuilder()
    for ((index, ch) in digits.withIndex()) {
        if (index > 0 && (digits.length - index) % 3 == 0) sb.append('.')
        sb.append(ch)
    }
    return (if (negative) "-" else "") + sb.toString()
}

fun formatRupiah(value: Long): String = "Rp " + formatNumber(value)

/**
 * Compact rupiah for tight spots (donut centers): "Rp 1,25 jt" /
 * "Rp 1.25M". Only used when the full amount cannot fit even shrunk;
 * the exact figure stays visible in the legend/list next to it.
 * Indonesian units: rb (ribu), jt (juta), M (miliar), T (triliun).
 * English units: K, M, B, T. Values below 1.000 stay exact.
 */
fun formatRupiahCompact(value: Long, english: Boolean = false): String {
    val sign = if (value < 0) "-" else ""
    val abs = kotlin.math.abs(value).toDouble()
    if (abs < 1_000.0) return sign + formatRupiah(kotlin.math.abs(value))
    val units = if (english) {
        listOf(1e12 to "T", 1e9 to "B", 1e6 to "M", 1e3 to "K")
    } else {
        listOf(1e12 to "T", 1e9 to "M", 1e6 to "jt", 1e3 to "rb")
    }
    var index = units.indexOfFirst { abs >= it.first }
    while (true) {
        val (divisor, suffix) = units[index]
        val scaled = abs / divisor
        val decimals = when {
            scaled < 10.0 -> 2
            scaled < 100.0 -> 1
            else -> 0
        }
        val factor = when (decimals) { 2 -> 100.0; 1 -> 10.0; else -> 1.0 }
        val rounded = kotlin.math.round(scaled * factor) / factor
        // 999.999 -> "1.000 rb" reads worse than promoting to "1 jt".
        if (rounded >= 1_000.0 && index > 0) {
            index--
            continue
        }
        var number = "%.${decimals}f".format(java.util.Locale.US, rounded)
        if (number.contains('.')) {
            number = number.trimEnd('0').trimEnd('.')
        }
        if (!english) number = number.replace('.', ',')
        return "${sign}Rp $number $suffix"
    }
}

// ---------------- card surfaces + gradient-card accents ----------------
// Gradient Effect toggle (Karina's pick):
//  OFF = public-version look: plain cards are SOLID surface with a
//        soft shadow and thin border, gradient cards are clean.
//  ON  = plain cards become translucent liquid glass: a clearly
//        visible indigo/violet/sky gradient (thick, not the old
//        near-invisible tint), specular sheen + bubbles inside,
//        bright glass edge border, ambient gradient behind the app
//        so the translucency reads. Gradient cards keep bubbles.

/**
 * Plain-card fill. OFF: solid surface (public style). ON: translucent
 * multi-stop gradient with saturated pastel (light) / deep indigo
 * (dark) stops, alpha 0.72-0.92 so the ambient background tints
 * through while text stays readable (see withGlass text darkening).
 */
fun Palette.glassCardBrush(): Brush =
    if (!glassEnabled) Brush.verticalGradient(listOf(surface, surface))
    else if (!isDark) Brush.linearGradient(
        listOf(
            Color(0xFFDCE6FF).copy(alpha = 0.88f),
            Color(0xFFC9D4FF).copy(alpha = 0.72f),
            Color(0xFFE2D9FF).copy(alpha = 0.78f),
            Color(0xFFD8F1FF).copy(alpha = 0.84f)
        )
    ) else Brush.linearGradient(
        listOf(
            Color(0xFF2E3568).copy(alpha = 0.92f),
            Color(0xFF232B57).copy(alpha = 0.88f),
            Color(0xFF382C66).copy(alpha = 0.90f),
            Color(0xFF1D2A52).copy(alpha = 0.92f)
        )
    )

/**
 * Plain-card border. OFF: solid thin palette border. ON: bright glass
 * edge — near-white specular at the top-left fading through primary
 * and violet, like light catching a glass rim.
 */
fun Palette.glassBorderBrush(): Brush =
    if (!glassEnabled) Brush.linearGradient(listOf(border, border))
    else if (!isDark) Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.95f),
            primary.copy(alpha = 0.38f),
            violet.copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.60f)
        )
    ) else Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.42f),
            primary.copy(alpha = 0.50f),
            violet.copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.20f)
        )
    )

/**
 * Ambient app background. OFF: solid palette bg (public style). ON: a
 * soft indigo/violet/sky wash behind everything, so translucent glass
 * cards pick up color and visibly float over it while scrolling.
 */
fun Palette.glassBackgroundBrush(): Brush =
    if (!glassEnabled) Brush.verticalGradient(listOf(bg, bg))
    else if (!isDark) Brush.linearGradient(
        listOf(
            Color(0xFFF2F4FF), Color(0xFFE3E9FF),
            Color(0xFFF1EAFE), Color(0xFFE2F3FF)
        )
    ) else Brush.linearGradient(
        listOf(
            Color(0xFF0F1222), Color(0xFF181D3D),
            Color(0xFF201638), Color(0xFF0E1B33)
        )
    )

/** Frosted pill/stat sitting on a saturated gradient card. */
@Composable
fun Modifier.glassOnGradient(
    shape: RoundedCornerShape,
    publicAlpha: Float = 0.20f
): Modifier =
    if (!LocalPalette.current.glassEnabled) {
        // Exact public pill: flat white alpha, no border.
        this.clip(shape)
            .background(Color.White.copy(alpha = publicAlpha))
    } else this.clip(shape)
        .background(
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.26f),
                    Color.White.copy(alpha = 0.12f)
                )
            )
        )
        .border(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.38f),
                    Color.White.copy(alpha = 0.12f)
                )
            ),
            shape
        )

/**
 * Pastel tint for icon wells/chips on plain surfaces. [strength]
 * scales the tint alpha (1f = icon-well strength). OFF: flat solid
 * tint (public style). ON: slightly deeper tint with a bright glass
 * rim so wells read as frosted glass on the gradient cards.
 */
@Composable
fun Modifier.glassTint(
    tint: Color,
    shape: RoundedCornerShape,
    strength: Float = 1f,
    flat: Color? = null
): Modifier {
    val p = LocalPalette.current
    return if (!p.glassEnabled) {
        // OFF must match public exactly: callers pass the public flat
        // color (lavender / surface / navActive / soft tint).
        this.clip(shape)
            .background(flat ?: tint.copy(alpha = (0.14f * strength).coerceIn(0f, 1f)))
    } else {
        this.clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = (0.30f * strength).coerceIn(0f, 1f)),
                        tint.copy(alpha = (0.16f * strength).coerceIn(0f, 1f))
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (p.isDark) 0.30f else 0.65f),
                        tint.copy(alpha = 0.35f)
                    )
                ),
                shape
            )
    }
}

/**
 * Lavender panel (report/goals/scan style cards). OFF: solid lavender,
 * public style. ON: deeper translucent indigo/violet/sky glass with
 * the bright glass edge, matching AppCard but more saturated.
 */
@Composable
fun Modifier.glassPanel(shape: RoundedCornerShape = RoundedCornerShape(24.dp)): Modifier {
    val p = LocalPalette.current
    return if (!p.glassEnabled) {
        this.clip(shape)
            .background(p.lavender)
    } else {
        this.clip(shape)
            .background(
                if (!p.isDark) Brush.linearGradient(
                    listOf(
                        Color(0xFFD3DCFF).copy(alpha = 0.90f),
                        Color(0xFFE6DCFF).copy(alpha = 0.85f),
                        Color(0xFFCDEBFF).copy(alpha = 0.88f)
                    )
                ) else Brush.linearGradient(
                    listOf(
                        Color(0xFF333B73).copy(alpha = 0.92f),
                        Color(0xFF3D2F6E).copy(alpha = 0.90f),
                        Color(0xFF1E3460).copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.5.dp, p.glassBorderBrush(), shape)
    }
}

/**
 * One bubble/orb accent on a gradient card, public style: a flat
 * white circle at a clearly visible alpha (the old radial fade to
 * ~0.01 was too thin to see). Always drawn on gradient cards in
 * both toggle modes, like public 0.4.0; the Gradient Effect toggle
 * only controls white-card liquid glass, background and nav.
 */
@Composable
fun GradientBubble(size: Int, x: Int, y: Int, alpha: Float = 0.14f) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .offset(x = x.dp, y = y.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = alpha))
    )
}

/**
 * Soft sheen across the top of a gradient card, always drawn like
 * the bubbles. Call inside the card's Box, before
 * the content column.
 */
@Composable
fun BoxScope.GradientSheen() {
    if (!LocalPalette.current.glassEnabled) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.55f)
            .align(Alignment.TopCenter)
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                )
            )
    )
}

fun formatSignedRupiah(tx: Tx): String = when (tx.type) {
    TxType.INCOME -> "+" + formatRupiah(tx.amount)
    TxType.EXPENSE -> "-" + formatRupiah(tx.amount)
    TxType.TRANSFER -> formatRupiah(tx.amount)
}

fun formatDate(date: LocalDate, locale: Locale = idLocale): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))

fun formatMonth(ym: YearMonth, locale: Locale = idLocale): String =
    ym.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

fun formatWeekdayDate(date: LocalDate, locale: Locale = idLocale): String {
    // Arabic comma so the weekday/date order punctuates correctly RTL.
    val pattern = if (locale.language == "ar") "EEEE\u060C d MMMM yyyy"
        else "EEEE, d MMMM yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

fun dayLabel(date: LocalDate, strings: AppStrings = IdStrings): String {
    val today = LocalDate.now()
    return when (date) {
        today -> strings.today
        today.minusDays(1) -> strings.yesterday
        else -> formatDate(date, strings.locale)
    }
}

/** Parse digits-only text to Long, null if empty. */
fun parseAmount(text: String): Long? {
    val digits = text.filter { it.isDigit() }
    if (digits.isEmpty()) return null
    return digits.take(15).toLongOrNull()
}

/**
 * Safe arithmetic evaluator for the calculator: + - * / parentheses.
 * Returns null on any invalid expression or division by zero.
 */
fun evalExpression(input: String): Double? {
    val s = input.replace("×", "*").replace("÷", "/").replace(",", ".")
        .replace(".", "").replace(" ", "")
    if (s.isEmpty()) return null
    val parser = ExprParser(s)
    val result = parser.parseExpr() ?: return null
    if (!parser.atEnd()) return null
    if (result.isNaN() || result.isInfinite()) return null
    return result
}

private class ExprParser(private val s: String) {
    private var pos = 0
    fun atEnd(): Boolean = pos >= s.length
    private fun peek(): Char? = if (pos < s.length) s[pos] else null

    fun parseExpr(): Double? {
        var value = parseTerm() ?: return null
        while (true) {
            when (peek()) {
                '+' -> { pos++; val rhs = parseTerm() ?: return null; value += rhs }
                '-' -> { pos++; val rhs = parseTerm() ?: return null; value -= rhs }
                else -> return value
            }
        }
    }

    private fun parseTerm(): Double? {
        var value = parseFactor() ?: return null
        while (true) {
            when (peek()) {
                '*' -> { pos++; val rhs = parseFactor() ?: return null; value *= rhs }
                '/' -> {
                    pos++
                    val rhs = parseFactor() ?: return null
                    if (rhs == 0.0) return null
                    value /= rhs
                }
                else -> return value
            }
        }
    }

    private fun parseFactor(): Double? {
        return when (val ch = peek()) {
            null -> null
            '(' -> {
                pos++
                val value = parseExpr() ?: return null
                if (peek() != ')') return null
                pos++
                value
            }
            '-' -> { pos++; val value = parseFactor() ?: return null; -value }
            '+' -> { pos++; parseFactor() }
            else -> {
                if (!ch.isDigit()) return null
                val start = pos
                while (peek()?.isDigit() == true) pos++
                s.substring(start, pos).toDoubleOrNull()
            }
        }
    }
}

// ---------------- shared UI pieces ----------------

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    if (!p.glassEnabled) {
        // Gradient OFF = public 0.4.0 verbatim: Material Card,
        // solid surface, 1.dp border, 1.dp elevation.
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = p.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) { content() }
        }
        return
    }
    // OFF: public-version card — solid surface, soft shadow, thin
    // border. ON: translucent liquid-glass gradient with sheen and
    // bubbles inside and a bright glass edge. Plain Box (not Material
    // Card) in both modes; the glass shadow is indigo-tinted and
    // shallow so it never shows through the translucent fill as the
    // old gray frame.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = when {
                    // Public AppCard is a Material Card at 1.dp elevation;
                    // a plain Box shadow renders far heavier, so OFF stays
                    // at 1.dp with faint shadow colors below for flat look.
                    !p.glassEnabled -> 1.dp
                    p.isDark -> 2.dp
                    else -> 5.dp
                },
                shape = RoundedCornerShape(24.dp),
                ambientColor = if (p.glassEnabled) {
                    p.primary.copy(alpha = 0.25f)
                } else Color.Black.copy(alpha = 0.04f),
                spotColor = if (p.glassEnabled) {
                    p.primary.copy(alpha = 0.45f)
                } else Color.Black.copy(alpha = 0.06f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(p.glassCardBrush())
            .border(
                if (p.glassEnabled) 1.5.dp else 1.dp,
                p.glassBorderBrush(),
                RoundedCornerShape(24.dp)
            )
    ) {
        if (p.glassEnabled) {
            // Specular sheen across the top half.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.5f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(
                                    alpha = if (p.isDark) 0.16f else 0.45f
                                ),
                                Color.Transparent
                            )
                        )
                    )
            )
            // Bubbles behind the content, clipped by the card shape.
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 42.dp, y = (-52).dp)
                    .clip(CircleShape)
                    .background(
                        Color.White.copy(alpha = if (p.isDark) 0.08f else 0.32f)
                    )
            )
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-30).dp, y = 40.dp)
                    .clip(CircleShape)
                    .background(
                        p.primary.copy(alpha = if (p.isDark) 0.20f else 0.12f)
                    )
            )
        }
        Column(modifier = Modifier.padding(20.dp)) { content() }
    }
}

/**
 * Add-action label: Plus vector centered in a small tinted circle left of
 * clean text (no "+ " text prefix). Lavender circle + primary icon on
 * light/dashed buttons; white translucent circle on gradient buttons.
 * RTL-safe: Row start/end semantics mirror the circle to the start side.
 */
@Composable
fun PlusLabel(
    text: String,
    color: Color? = null,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    circleSize: Dp = 30.dp,
    onGradient: Boolean = false,
    circleBackground: Color? = null
) {
    val p = LocalPalette.current
    val contentColor = color ?: if (onGradient) Color.White else p.primary
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .requiredSize(circleSize)
                .clip(CircleShape)
                .background(
                    circleBackground
                        ?: if (onGradient) Color.White.copy(alpha = 0.20f) else p.lavender
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Plus, contentDescription = null,
                tint = contentColor, modifier = Modifier.size(circleSize * 0.5f)
            )
        }
        Spacer(Modifier.width(if (circleSize <= 22.dp) 6.dp else 11.dp))
        Text(text, color = contentColor, fontSize = fontSize, fontWeight = fontWeight)
    }
}

@Composable
fun SectionTitle(
    title: String, actionText: String? = null,
    actionPlus: Boolean = false, onAction: (() -> Unit)? = null
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.textPrimary)
        if (actionText != null && onAction != null) {
            Box(
                modifier = Modifier
                    .glassTint(p.primary, RoundedCornerShape(50), strength = 0.65f, flat = p.lavender)
                    .clickable { onAction() }
                    .padding(
                        start = if (actionPlus) 6.dp else 12.dp, end = 12.dp,
                        top = if (actionPlus) 5.dp else 6.dp,
                        bottom = if (actionPlus) 5.dp else 6.dp
                    )
            ) {
                if (actionPlus) {
                    PlusLabel(
                        actionText, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, circleSize = 20.dp,
                        circleBackground = Color.White.copy(
                            alpha = if (p.isDark) 0.16f else 0.65f
                        )
                    )
                } else {
                    Text(
                        actionText, color = p.primary, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AvatarCircle(
    name: String, size: Int = 48, onGradient: Boolean = false,
    avatar: String = AvatarPackage.INITIAL
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    val option = AvatarPackage.option(avatar)
    val context = androidx.compose.ui.platform.LocalContext.current
    val photo = remember(avatar) {
        if (AvatarPackage.isPhoto(avatar)) {
            runCatching<androidx.compose.ui.graphics.ImageBitmap?> {
                android.graphics.BitmapFactory.decodeFile(
                    AvatarPackage.photoFile(context).absolutePath
                )?.asImageBitmap()
            }.getOrNull()
        } else null
    }
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .then(
                when {
                    photo != null -> Modifier
                    option != null -> Modifier.background(AvatarPackage.brush(option))
                    onGradient -> Modifier.glassOnGradient(RoundedCornerShape(50), publicAlpha = 0.22f)
                    else -> Modifier.background(PrimaryGradient)
                }
            )
            .then(if (LocalPalette.current.glassEnabled) Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        when {
            photo != null -> androidx.compose.foundation.Image(
                bitmap = photo, contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                modifier = Modifier.size(size.dp)
            )
            option != null -> AvatarArtwork(option, size)
            else -> Text(
                initial, color = Color.White,
                fontSize = (size * 0.42f).sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CategoryIcon(
    icon: String,
    categoryId: Long?,
    size: Int = 46,
    categoryName: String? = null
) {
    val p = LocalPalette.current
    val vector = categoryVectorIcon(categoryName) ?: emojiVectorIcon(icon)
    Box(
        modifier = Modifier
            .size(size.dp)
            .glassTint(
                categoryColor(categoryId),
                RoundedCornerShape((size * 0.34f).dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (vector != null) {
            Icon(
                imageVector = vector, contentDescription = null,
                tint = categoryColor(categoryId),
                modifier = Modifier.size((size * 0.52f).dp)
            )
        } else {
            // Custom category: keep the user's stored emoji.
            Text(icon, fontSize = (size * 0.44f).sp)
        }
    }
}

@Composable
fun SoftIconCircle(
    icon: ImageVector,
    background: Color,
    size: Int = 44,
    tint: Color = PrimaryIndigo
) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier
            .size(size.dp)
            // Surface-white wells stay mostly opaque so they still read
            // as a raised disc on lavender panels; tinted wells go glassy.
            .glassTint(
                background, RoundedCornerShape(50),
                strength = if (background == p.surface) 3.8f else 3.6f,
                flat = background
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon, contentDescription = null, tint = tint,
            modifier = Modifier.size((size * 0.5f).dp)
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaText: String? = null,
    ctaPlus: Boolean = false,
    onCta: (() -> Unit)? = null
) {
    val p = LocalPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .glassTint(p.primary, RoundedCornerShape(50), strength = 0.8f, flat = p.lavender),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon, contentDescription = null, tint = p.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(title, fontWeight = FontWeight.Bold, color = p.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle, color = p.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        if (ctaText != null && onCta != null) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PrimaryGradient)
                    .border(1.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(50))
                    .clickable { onCta() }
                    .padding(
                        start = if (ctaPlus) 8.dp else 20.dp,
                        end = if (ctaPlus) 18.dp else 20.dp,
                        top = if (ctaPlus) 7.dp else 10.dp,
                        bottom = if (ctaPlus) 7.dp else 10.dp
                    )
            ) {
                if (ctaPlus) {
                    PlusLabel(
                        ctaText, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, circleSize = 26.dp,
                        onGradient = true
                    )
                } else {
                    Text(ctaText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    iconInCircle: Boolean = false
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(if (enabled) 10.dp else 0.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                when {
                    !enabled -> Brush.linearGradient(listOf(p.textMuted, p.textMuted))
                    else -> PrimaryGradient
                }
            )
            .then(
                if (p.glassEnabled) Modifier.border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f))
                    ),
                    RoundedCornerShape(18.dp)
                ) else Modifier
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // Glass sheen across the top half.
        if (p.glassEnabled) Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                if (iconInCircle) {
                    Box(
                        modifier = Modifier
                            .requiredSize(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon, contentDescription = null,
                            tint = Color.White, modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                } else {
                    Icon(
                        imageVector = icon, contentDescription = null, tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
            }
            Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = PrimaryIndigo,
    icon: ImageVector? = null
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .height(50.dp)
            .glassTint(p.primary, RoundedCornerShape(16.dp), strength = 0.7f, flat = p.lavender)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon, contentDescription = null, tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
fun appFieldColors(): androidx.compose.material3.TextFieldColors {
    val p = LocalPalette.current
    return OutlinedTextFieldDefaults.colors(
    focusedBorderColor = p.primary,
    unfocusedBorderColor = p.border,
    focusedContainerColor = p.inputBgFocused,
    unfocusedContainerColor = p.inputBg,
    focusedLabelColor = p.primary,
    unfocusedLabelColor = p.textSecondary,
    cursorColor = p.primary
    )
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null
) {
    val p = LocalPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, color = p.textMuted) }
        } else null,
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = appFieldColors()
    )
}

/**
 * Amount text field that shows thousand separators while typing. Value is digits-only.
 *
 * The field state is a [TextFieldValue] so the cursor survives reformatting:
 * on every edit the selection is remapped by counting digits before it in the
 * raw input and placing it after the same number of digits in the formatted
 * text. That keeps the cursor put when a separator appears/disappears
 * (e.g. typing the 4th digit turns "131" into "1.317" with the cursor still
 * at the end) and when editing in the middle of the amount.
 */
@Composable
fun AmountField(
    digits: String,
    onDigitsChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    symbol: String = "Rp"
) {
    val p = LocalPalette.current
    val display = digits.toLongOrNull()?.let { formatNumber(it) } ?: ""
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(display, TextRange(display.length)))
    }
    // Own edits already match [display]; a mismatch means the value changed
    // externally (preset from scan/calculator, reset, another entry), so
    // show the new amount with the cursor at the end.
    val value = if (fieldValue.text == display) fieldValue
        else TextFieldValue(display, TextRange(display.length))
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.text == value.text) {
                // Selection-only change: keep the exact tapped position,
                // including right after a thousand separator.
                fieldValue = input
            } else {
                val cappedDigits = input.text.filter { it.isDigit() }.take(15)
                val normalizedDigits = cappedDigits.trimStart('0').ifEmpty {
                    if (cappedDigits.isNotEmpty()) "0" else ""
                }
                val formatted = if (normalizedDigits.isEmpty()) ""
                    else formatNumber(normalizedDigits.toLong())
                // Digits dropped from the front by trimStart('0') shift the
                // digit index of the cursor; a lone retained "0" counts as
                // the first typed zero so repeated zeros keep the cursor put.
                val droppedLeadingDigits = cappedDigits.length - normalizedDigits.length
                fun mappedOffset(position: Int): Int {
                    val digitsBefore = input.text
                        .take(position.coerceIn(0, input.text.length))
                        .count { it.isDigit() }
                    val normalizedDigitsBefore = if (normalizedDigits == "0") {
                        minOf(digitsBefore, 1)
                    } else {
                        (digitsBefore - droppedLeadingDigits)
                            .coerceIn(0, normalizedDigits.length)
                    }
                    if (normalizedDigitsBefore == 0) return 0
                    var seenDigits = 0
                    for ((index, ch) in formatted.withIndex()) {
                        if (ch.isDigit()) {
                            seenDigits++
                            if (seenDigits == normalizedDigitsBefore) return index + 1
                        }
                    }
                    return formatted.length
                }
                fieldValue = TextFieldValue(
                    text = formatted,
                    selection = TextRange(
                        mappedOffset(input.selection.start),
                        mappedOffset(input.selection.end)
                    )
                )
                onDigitsChange(normalizedDigits)
            }
        },
        label = { Text(label) },
        prefix = { Text("$symbol ", color = p.textSecondary, fontWeight = FontWeight.SemiBold) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = appFieldColors()
    )
}

@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) Modifier.background(PrimaryGradient)
                    .border(1.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(50))
                else Modifier.glassTint(p.primary, RoundedCornerShape(50), strength = 0.45f, flat = p.lavender)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon, contentDescription = null,
                    tint = if (selected) Color.White else p.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label, color = if (selected) Color.White else p.textPrimary,
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Day-of-month picker: one compact field row — big day number, "every day X"
 * subtitle, calendar icon circle at the end. Tapping the field opens
 * [DayOfMonthPickerSheet], the same bottom-sheet calendar style as the
 * transaction form's [DatePickerSheet]. Shared by the bills form and the
 * recurring edit sheet.
 */
@Composable
fun DayOfMonthField(label: String, day: Int, onDayChange: (Int) -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val safeDay = day.coerceIn(1, 31)
    var showSheet by remember { mutableStateOf(false) }
    Column {
        Text(
            label, fontWeight = FontWeight.ExtraBold,
            color = p.textPrimary, fontSize = 15.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(p.surfaceVariant)
                .border(
                    1.dp,
                    if (showSheet) p.primary.copy(alpha = 0.55f) else p.border,
                    RoundedCornerShape(18.dp)
                )
                .clickable { showSheet = true }
                .semantics { contentDescription = "$label, ${s.everyDayOfMonth(safeDay)}" }
                .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                safeDay.toString(), fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, fontSize = 23.sp, maxLines = 1
            )
            Spacer(Modifier.width(10.dp))
            Text(
                s.everyDayOfMonth(safeDay), color = p.textSecondary,
                fontSize = 13.5.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(p.lavender),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Calendar, contentDescription = null,
                    tint = p.primary, modifier = Modifier.size(22.dp)
                )
            }
        }
    }
    if (showSheet) {
        DayOfMonthPickerSheet(
            title = label,
            initialDay = safeDay,
            onDismiss = { showSheet = false },
            onSelect = {
                onDayChange(it.coerceIn(1, 31))
                showSheet = false
            }
        )
    }
}

/**
 * Day-of-month bottom sheet matching [DatePickerSheet]: SheetHeader with the
 * live "every day X" subtitle, a 1-31 calendar-style grid (7 columns, cells
 * 44dp radius 13dp, selected gradient), Batal/Pilih buttons. No month
 * navigation — the value is a day of every month, clamped 1-31 by callers'
 * existing logic. Rows use Start/End layout only, so the grid mirrors
 * cleanly under RTL.
 */
@Composable
private fun DayOfMonthPickerSheet(
    title: String,
    initialDay: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var selected by remember { mutableStateOf(initialDay.coerceIn(1, 31)) }
    AppBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            icon = AppIcons.Calendar,
            title = title,
            subtitle = s.everyDayOfMonth(selected)
        )
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (week in (1..31).chunked(7)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (d in week) {
                        val isSelected = selected == d
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .then(
                                    if (isSelected) Modifier.background(PrimaryGradient)
                                    else Modifier
                                )
                                .clickable { selected = d }
                                .semantics {
                                    contentDescription = s.everyDayOfMonth(d)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                d.toString(),
                                color = if (isSelected) Color.White else p.textPrimary,
                                fontWeight = if (isSelected) {
                                    FontWeight.ExtraBold
                                } else {
                                    FontWeight.SemiBold
                                },
                                fontSize = 14.sp, maxLines = 1
                            )
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SheetActionButtons(
            cancelLabel = s.cancel,
            confirmLabel = s.select,
            onCancel = onDismiss,
            onConfirm = { onSelect(selected) }
        )
    }
}

/**
 * Custom date picker bottom sheet (replaces Material DatePickerDialog so it
 * matches the language / wallet / bills sheets): SheetHeader with the live
 * selected date, month navigation with mirroring chevrons, weekday row and
 * a real calendar grid for the displayed month. Week starts on the app
 * locale's first day; month/weekday names follow the app language. Rows use
 * Start/End layout only, so the grid mirrors cleanly under RTL.
 *
 * [initialDate] null (goal deadline) preselects [fallbackDate] like the old
 * Material picker did; [clearLabel] adds a chip that clears the selection
 * back to null, confirmed with the Pilih button. [showQuickChips] adds
 * Hari ini / Kemarin shortcuts (transaction form).
 */
@Composable
fun DatePickerSheet(
    title: String,
    initialDate: LocalDate?,
    fallbackDate: LocalDate,
    showQuickChips: Boolean = false,
    clearLabel: String? = null,
    onDismiss: () -> Unit,
    onSelect: (LocalDate?) -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val today = remember { LocalDate.now() }
    var selected by remember { mutableStateOf<LocalDate?>(initialDate ?: fallbackDate) }
    var displayedMonth by remember {
        mutableStateOf(YearMonth.from(initialDate ?: fallbackDate))
    }
    val firstDayOfWeek = remember(s.locale) { WeekFields.of(s.locale).firstDayOfWeek }
    val weekdays = remember(firstDayOfWeek) {
        (0..6).map { firstDayOfWeek.plus(it.toLong()) }
    }
    // Narrow single-letter names where short names are long (ar/ja/zh).
    val weekdayStyle = if (s.locale.language in listOf("ar", "ja", "zh")) {
        JavaTextStyle.NARROW
    } else {
        JavaTextStyle.SHORT
    }
    val firstOfMonth = displayedMonth.atDay(1)
    val leadingDays = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val gridStart = firstOfMonth.minusDays(leadingDays.toLong())

    AppBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            icon = AppIcons.Calendar,
            title = title,
            subtitle = selected?.let { formatWeekdayDate(it, s.locale) }
                ?: clearLabel ?: formatMonth(displayedMonth, s.locale)
        )
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(p.surfaceVariant)
                    .border(1.dp, p.border, CircleShape)
                    .clickable { displayedMonth = displayedMonth.minusMonths(1) }
                    .semantics {
                        contentDescription =
                            formatMonth(displayedMonth.minusMonths(1), s.locale)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.ChevronLeft, contentDescription = null,
                    tint = p.primary, modifier = Modifier.size(22.dp)
                )
            }
            Text(
                formatMonth(displayedMonth, s.locale),
                fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
                color = p.textPrimary, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(p.surfaceVariant)
                    .border(1.dp, p.border, CircleShape)
                    .clickable { displayedMonth = displayedMonth.plusMonths(1) }
                    .semantics {
                        contentDescription =
                            formatMonth(displayedMonth.plusMonths(1), s.locale)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.ChevronRight, contentDescription = null,
                    tint = p.primary, modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (weekday in weekdays) {
                Text(
                    weekday.getDisplayName(weekdayStyle, s.locale),
                    color = p.textMuted, fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (week in 0..5) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (dayIndex in 0..6) {
                        val cellDate = gridStart.plusDays((week * 7 + dayIndex).toLong())
                        val inMonth = YearMonth.from(cellDate) == displayedMonth
                        val isSelected = selected == cellDate
                        val isToday = cellDate == today
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .then(
                                    when {
                                        isSelected -> Modifier.background(PrimaryGradient)
                                        isToday -> Modifier
                                            .background(p.lavender)
                                            .border(
                                                1.dp, p.primary.copy(alpha = 0.55f),
                                                RoundedCornerShape(13.dp)
                                            )
                                        else -> Modifier
                                    }
                                )
                                .then(
                                    if (inMonth) {
                                        Modifier.clickable { selected = cellDate }
                                    } else Modifier
                                )
                                .semantics {
                                    contentDescription = formatDate(cellDate, s.locale)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    cellDate.dayOfMonth.toString(),
                                    color = when {
                                        isSelected -> Color.White
                                        inMonth -> p.textPrimary
                                        else -> p.textMuted.copy(alpha = 0.45f)
                                    },
                                    fontWeight = if (isSelected || isToday) {
                                        FontWeight.ExtraBold
                                    } else {
                                        FontWeight.SemiBold
                                    },
                                    fontSize = 14.sp, maxLines = 1
                                )
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isToday && isSelected -> Color.White
                                                isToday -> p.primary
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showQuickChips || clearLabel != null) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showQuickChips) {
                    ChoiceChip(s.today, selected == today) {
                        selected = today
                        displayedMonth = YearMonth.from(today)
                    }
                    ChoiceChip(s.yesterday, selected == today.minusDays(1)) {
                        selected = today.minusDays(1)
                        displayedMonth = YearMonth.from(today.minusDays(1))
                    }
                }
                if (clearLabel != null) {
                    ChoiceChip(clearLabel, selected == null) { selected = null }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        SheetActionButtons(
            cancelLabel = s.cancel,
            confirmLabel = s.select,
            onCancel = onDismiss,
            onConfirm = { onSelect(selected) }
        )
    }
}

@Composable
fun QuickAction(
    icon: ImageVector,
    label: String,
    background: Color,
    tint: Color = PrimaryIndigo,
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Column(
        modifier = modifier.clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .requiredSize(58.dp)
                .glassTint(background, RoundedCornerShape(50), strength = 3.4f, flat = background),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon, contentDescription = null, tint = tint,
                modifier = Modifier.requiredSize(iconSize)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label, color = p.textPrimary, fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Rounded progress bar with soft track. */
@Composable
fun AppProgressBar(fraction: Float, color: Color, height: Int = 10) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(p.track.copy(alpha = 0.65f), p.track)
                )
            )
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(height.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(color.copy(alpha = 0.72f), color)
                        )
                    )
            )
        }
    }
}

/** Donut chart: slices of (value, color) with small gaps between slices. */
@Composable
fun DonutChart(slices: List<Pair<Long, Color>>, modifier: Modifier = Modifier, sizeDp: Int = 150) {
    val p = LocalPalette.current
    val total = slices.sumOf { it.first }.coerceAtLeast(1L)
    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val stroke = size.minDimension * 0.20f
        val inset = stroke / 2f + 2f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = p.track, startAngle = 0f, sweepAngle = 360f,
            useCenter = false, topLeft = topLeft, size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        var start = -90f
        val visible = slices.filter { it.first > 0L }
        for ((value, color) in visible) {
            val sweep = (value.toFloat() / total.toFloat()) * 360f
            val gap = if (visible.size > 1) 2.5f else 0f
            drawArc(
                color = color, startAngle = start + gap / 2f,
                sweepAngle = (sweep - gap).coerceAtLeast(1f),
                useCenter = false, topLeft = topLeft, size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            start += sweep
        }
    }
}

/**
 * Single-line text that shrinks step by step until it fits [maxWidthDp],
 * then (optionally) falls back to a shorter [fallbackText] at the
 * largest size that fits that. Used for donut centers, where the ring
 * leaves only ~56% of the chart diameter for the amount: a long
 * "Rp 12.345.678" first shrinks 14sp -> 10sp and only then compacts
 * to "Rp 12,35 jt", so it never touches or crosses the ring.
 * [contentDescription] keeps the exact value available to TalkBack
 * even when the compact form is shown.
 */
@Composable
fun AutoShrinkText(
    text: String,
    maxWidthDp: Int,
    baseFontSize: TextUnit,
    minFontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    fallbackText: String? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val (shownText, shownSize) = remember(
        text, fallbackText, maxWidthDp, baseFontSize, minFontSize, fontWeight, density
    ) {
        val maxWidthPx = with(density) { maxWidthDp.dp.toPx() }
        fun fits(candidate: String, size: TextUnit): Boolean {
            val layout = measurer.measure(
                text = AnnotatedString(candidate),
                style = TextStyle(
                    fontSize = size,
                    fontWeight = fontWeight,
                    fontFamily = JakartaFontFamily
                ),
                maxLines = 1,
                softWrap = false
            )
            return layout.size.width <= maxWidthPx
        }
        val sizes = generateSequence(baseFontSize.value) { it - 1f }
            .takeWhile { it >= minFontSize.value }
            .map { it.sp }
            .toList()
            .ifEmpty { listOf(baseFontSize) }
        var result: Pair<String, TextUnit>? = null
        for (candidate in listOfNotNull(text, fallbackText)) {
            val fitting = sizes.firstOrNull { fits(candidate, it) }
            if (fitting != null) {
                result = candidate to fitting
                break
            }
        }
        // Even the fallback at minimum size is too wide (extreme font
        // scale): show it at minimum size and let ellipsis guard it.
        result ?: ((fallbackText ?: text) to sizes.last())
    }
    Text(
        shownText,
        color = color,
        fontSize = shownSize,
        fontWeight = fontWeight,
        fontFamily = JakartaFontFamily,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier
            .width(maxWidthDp.dp)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            )
    )
}

/**
 * Amount centered inside a [DonutChart] of [donutSizeDp]: full rupiah
 * while it fits (shrinking first), compact rupiah as the last resort.
 */
@Composable
fun DonutCenterAmount(
    amount: Long,
    hidden: Boolean,
    english: Boolean,
    donutSizeDp: Int = 150,
    color: Color
) {
    // Ring stroke is 20% of the diameter per side, so the hole is 60%;
    // 56% keeps a small clear gap between text and ring.
    val maxWidthDp = (donutSizeDp * 0.56f).toInt()
    if (hidden) {
        AutoShrinkText(
            text = "Rp \u2022\u2022\u2022",
            maxWidthDp = maxWidthDp,
            baseFontSize = 14.sp,
            minFontSize = 10.sp,
            color = color
        )
    } else {
        AutoShrinkText(
            text = formatRupiah(amount),
            maxWidthDp = maxWidthDp,
            baseFontSize = 14.sp,
            minFontSize = 10.sp,
            color = color,
            fallbackText = formatRupiahCompact(amount, english),
            contentDescription = formatRupiah(amount)
        )
    }
}

@Composable
fun TxRow(snapshot: Snapshot, tx: Tx, onClick: (() -> Unit)? = null) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val category = snapshot.category(tx.categoryId)
    val wallet = snapshot.wallet(tx.walletId)
    val title = when (tx.type) {
        TxType.TRANSFER -> s.transfer
        else -> category?.let { s.categoryName(it.name) } ?: s.others
    }
    val subtitle = buildString {
        if (tx.description.isNotBlank()) append(tx.description).append(" · ")
        append(wallet?.name ?: "-")
        if (tx.type == TxType.TRANSFER) {
            append(" ").append(s.transferTo(snapshot.wallet(tx.toWalletId ?: -1L)?.name ?: "-"))
        }
    }
    val amountColor = when (tx.type) {
        TxType.INCOME -> p.success
        TxType.EXPENSE -> p.textPrimary
        TxType.TRANSFER -> p.textSecondary
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(
            icon = if (tx.type == TxType.TRANSFER) "🔁" else (category?.icon ?: "📦"),
            categoryId = tx.categoryId,
            categoryName = if (tx.type == TxType.TRANSFER) null else category?.name
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                subtitle, color = p.textSecondary, fontSize = 12.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            formatSignedRupiah(tx), color = amountColor,
            fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
        )
    }
}

val WalletIcons = listOf("👛", "🏦", "📱", "💵", "🐷", "💳", "📈", "🎯")
val CategoryIconChoices = listOf(
    "🍔", "🚗", "🎮", "🛍️", "🧾", "🏥", "📚", "📦", "💼", "💻",
    "📈", "🎁", "☕", "🏠", "✈️", "🐶", "💊", "🎓", "⚽", "💄"
)

@Composable
fun IconPicker(selected: String, choices: List<String>, onSelect: (String) -> Unit) {
    val p = LocalPalette.current
    // 8 x 42dp + spacing is wider than a dialog, so the row must scroll:
    // in a plain Row the last item gets squeezed into an oval. requiredSize
    // keeps every selection circle exactly round regardless of constraints.
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        for (icon in choices.take(8)) {
            Box(
                modifier = Modifier
                    .requiredSize(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (icon == selected) {
                                listOf(
                                    p.lavenderDeep.copy(alpha = 0.95f),
                                    p.lavender.copy(alpha = 0.60f)
                                )
                            } else {
                                listOf(
                                    p.track.copy(alpha = 0.80f),
                                    p.track.copy(alpha = 0.45f)
                                )
                            }
                        )
                    )
                    .then(
                        if (icon == selected) Modifier.border(2.dp, p.primary, CircleShape)
                        else Modifier
                    )
                    .clickable { onSelect(icon) },
                contentAlignment = Alignment.Center
            ) {
                val vector = emojiVectorIcon(icon)
                if (vector != null) {
                    Icon(
                        imageVector = vector, contentDescription = null,
                        tint = p.primary, modifier = Modifier.size(21.dp)
                    )
                } else {
                    Text(icon, fontSize = 18.sp)
                }
            }
        }
    }
}


// ---------------- shared bottom-sheet scaffolding ----------------

/**
 * Established sheet style (language / export / wallet / bills sheets):
 * skip-partially-expanded ModalBottomSheet, 28dp top corners, 44x5dp grab
 * handle, 20dp horizontal padding, navigation-bar + IME padding. Content
 * is a Column; callers add SheetHeader, a scrollable form column,
 * optional SheetDeleteSection, then SheetActionButtons.
 */

/**
 * Hard cap for any bottom sheet: 92% of screen height. Sheet form columns
 * use Modifier.weight(1f, fill = false) + verticalScroll inside a column
 * capped at this height, so header, delete section and action buttons
 * always stay on screen and only the form scrolls (also with keyboard).
 */
@Composable
fun sheetMaxHeight(): Dp =
    (LocalConfiguration.current.screenHeightDp * 0.92f).dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = p.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.textMuted.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 24.dp),
            content = content
        )
    }
}

/** Sheet header: 52dp preview circle + ExtraBold title + subtitle. */
@Composable
fun SheetHeader(
    title: String,
    subtitle: String,
    previewBackground: Color? = null,
    preview: @Composable () -> Unit
) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(previewBackground ?: p.lavender),
            contentAlignment = Alignment.Center
        ) { preview() }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle, color = p.textSecondary, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Sheet header with a vector icon in the preview circle. */
@Composable
fun SheetHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color? = null,
    previewBackground: Color? = null
) {
    val p = LocalPalette.current
    SheetHeader(title = title, subtitle = subtitle, previewBackground = previewBackground) {
        Icon(
            imageVector = icon, contentDescription = null,
            tint = iconTint ?: p.primary, modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Batal / Simpan row: cancel surfaceVariant+border weight 1, confirm
 * gradient (or solid danger for destructive confirms) weight 1.4.
 */
@Composable
fun SheetActionButtons(
    cancelLabel: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmDanger: Boolean = false
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(p.surfaceVariant)
                .border(1.dp, p.border, RoundedCornerShape(16.dp))
                .clickable { onCancel() }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                cancelLabel, color = p.textPrimary,
                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(1.4f)
                .clip(RoundedCornerShape(16.dp))
                .then(
                    if (confirmDanger) Modifier.background(p.danger)
                    else Modifier.background(PrimaryGradient)
                )
                .clickable { onConfirm() }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                confirmLabel, color = Color.White,
                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Emphasized delete, same as wallet/bills sheets: divider, then a
 * full-width soft-red card with trash icon; tapping swaps the card to
 * an inline confirmation (cancel / yes-delete side by side).
 */
@Composable
fun SheetDeleteSection(
    label: String,
    confirmText: String,
    cancelLabel: String,
    confirmLabel: String,
    confirming: Boolean,
    onRequest: () -> Unit,
    onCancelConfirm: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = LocalPalette.current
    Spacer(Modifier.height(18.dp))
    HorizontalDivider(color = p.border.copy(alpha = 0.7f))
    Spacer(Modifier.height(14.dp))
    if (!confirming) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(p.dangerSoft)
                .border(1.dp, p.danger.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .clickable { onRequest() }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Trash, contentDescription = null,
                    tint = p.danger, modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    label, color = p.danger,
                    fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(p.dangerSoft)
                .border(1.dp, p.danger.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Trash, contentDescription = null,
                    tint = p.danger, modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    label, color = p.danger,
                    fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                confirmText, fontSize = 13.sp, lineHeight = 18.sp,
                color = p.textPrimary
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCancelConfirm,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(cancelLabel) }
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.danger),
                    modifier = Modifier.weight(1f)
                ) { Text(confirmLabel) }
            }
        }
    }
}

/**
 * Picker option card (language/export style): tinted tile, bold title,
 * optional subtitle, check circle when selected, chevron otherwise.
 * Start/End layout only, so rows mirror cleanly under RTL.
 */
@Composable
fun SheetPickerCard(
    title: String,
    subtitle: String? = null,
    selected: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
    tile: @Composable () -> Unit
) {
    val p = LocalPalette.current
    val radius = if (compact) 18.dp else 20.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(if (selected) p.lavender else p.surfaceVariant)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) p.primary else p.border,
                RoundedCornerShape(radius)
            )
            .clickable { onClick() }
            .padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 10.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tile()
        Spacer(Modifier.width(if (compact) 12.dp else 14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, fontSize = if (compact) 15.sp else 16.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle, color = p.textSecondary, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(p.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Check, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Icon(
                imageVector = AppIcons.ChevronRight, contentDescription = null,
                tint = p.textMuted,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
        }
    }
}
