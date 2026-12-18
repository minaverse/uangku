package tech.minaverse.uangku

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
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

fun formatWeekdayDate(date: LocalDate, locale: Locale = idLocale): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale))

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

@Composable
fun SectionTitle(title: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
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
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    actionText, color = p.primary, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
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
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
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
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(ctaText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
    icon: ImageVector? = null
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
                Icon(
                    imageVector = icon, contentDescription = null, tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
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

/** Amount text field that shows thousand separators while typing. Value is digits-only. */
@Composable
fun AmountField(
    digits: String,
    onDigitsChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    val display = digits.toLongOrNull()?.let { formatNumber(it) } ?: ""
    OutlinedTextField(
        value = display,
        onValueChange = { input ->
            onDigitsChange(input.filter { it.isDigit() }.take(15).trimStart('0').ifEmpty {
                if (input.any { it == '0' }) "0" else ""
            })
        },
        label = { Text(label) },
        prefix = { Text("Rp ", color = p.textSecondary, fontWeight = FontWeight.SemiBold) },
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

@Composable
fun QuickAction(
    icon: ImageVector,
    label: String,
    background: Color,
    tint: Color = PrimaryIndigo,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Column(
        modifier = Modifier.clickable { onClick() }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .glassTint(background, RoundedCornerShape(50), strength = 3.4f, flat = background),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon, contentDescription = null, tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (icon in choices.take(8)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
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
