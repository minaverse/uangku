package tech.minaverse.uangku

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = p.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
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
                    .clip(RoundedCornerShape(50))
                    .background(p.lavender)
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
fun AvatarCircle(name: String, size: Int = 48, onGradient: Boolean = false) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .then(
                if (onGradient) Modifier.background(Color.White.copy(alpha = 0.22f))
                else Modifier.background(PrimaryGradient)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initial, color = Color.White,
            fontSize = (size * 0.42f).sp, fontWeight = FontWeight.Bold
        )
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
            .clip(RoundedCornerShape((size * 0.34f).dp))
            .background(categoryColor(categoryId).copy(alpha = 0.14f)),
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
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape).background(background),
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
            modifier = Modifier.size(72.dp).clip(CircleShape).background(p.lavender),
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
                if (enabled) PrimaryGradient
                else Brush.linearGradient(listOf(p.textMuted, p.textMuted))
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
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
            .clip(RoundedCornerShape(16.dp))
            .background(p.lavender)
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
                else Modifier.background(p.chipBg).border(1.dp, p.border, RoundedCornerShape(50))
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
            modifier = Modifier.size(58.dp).clip(CircleShape).background(background),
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
            .background(p.track)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(height.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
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
                        if (icon == selected) p.lavenderDeep else p.track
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
