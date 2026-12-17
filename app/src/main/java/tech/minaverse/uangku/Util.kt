package tech.minaverse.uangku

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

val BgColor = Color(0xFFF6F7FB)
val InkColor = Color(0xFF1B1E2B)
val MutedColor = Color(0xFF8A90A6)
val PrimaryBlue = Color(0xFF4F7CFF)
val PrimaryPurple = Color(0xFF7B5CFF)
val IncomeGreen = Color(0xFF1FA971)
val ExpenseRed = Color(0xFFE5534B)
val WarningOrange = Color(0xFFF59E0B)

val CategoryPalette = listOf(
    Color(0xFF7B5CFF), Color(0xFF4F7CFF), Color(0xFF22B8CF), Color(0xFF1FA971),
    Color(0xFFF59E0B), Color(0xFFE5534B), Color(0xFFEC6BAE), Color(0xFF94A3B8)
)

fun categoryColor(categoryId: Long?): Color =
    CategoryPalette[((categoryId ?: 0L) % CategoryPalette.size).toInt().let { if (it < 0) -it else it }]

private val idLocale = Locale("id", "ID")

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

private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", idLocale)
private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)

fun formatDate(date: LocalDate): String = date.format(dateFormatter)
fun formatMonth(ym: YearMonth): String = ym.atDay(1).format(monthFormatter)

fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Hari ini"
        today.minusDays(1) -> "Kemarin"
        else -> formatDate(date)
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
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun SectionTitle(title: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkColor)
        if (actionText != null && onAction != null) {
            Text(
                actionText, color = PrimaryBlue, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onAction() }.padding(4.dp)
            )
        }
    }
}

@Composable
fun CategoryIcon(icon: String, categoryId: Long?, size: Int = 44) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(categoryColor(categoryId).copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Text(icon, fontSize = (size * 0.45f).sp)
    }
}

@Composable
fun EmptyState(icon: String, title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 40.sp)
        Spacer(Modifier.height(8.dp))
        Text(title, fontWeight = FontWeight.Bold, color = InkColor, textAlign = TextAlign.Center)
        Text(subtitle, color = MutedColor, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

/** Amount text field that shows thousand separators while typing. Value is digits-only. */
@Composable
fun AmountField(
    digits: String,
    onDigitsChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val display = digits.toLongOrNull()?.let { formatNumber(it) } ?: ""
    OutlinedTextField(
        value = display,
        onValueChange = { input ->
            onDigitsChange(input.filter { it.isDigit() }.take(15).trimStart('0').ifEmpty {
                if (input.any { it == '0' }) "0" else ""
            })
        },
        label = { Text(label) },
        prefix = { Text("Rp ") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) PrimaryPurple else Color(0xFFEEF0F7)
    val fg = if (selected) Color.White else InkColor
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Donut chart: slices of (value, color); center label drawn by caller overlay if needed. */
@Composable
fun DonutChart(slices: List<Pair<Long, Color>>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.first }.coerceAtLeast(1L)
    Canvas(modifier = modifier.size(150.dp)) {
        val stroke = 34f
        val inset = stroke / 2f + 4f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)
        // background ring
        drawArc(
            color = Color(0xFFEEF0F7), startAngle = 0f, sweepAngle = 360f,
            useCenter = false, topLeft = topLeft, size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        var start = -90f
        for ((value, color) in slices) {
            if (value <= 0L) continue
            val sweep = (value.toFloat() / total.toFloat()) * 360f
            drawArc(
                color = color, startAngle = start, sweepAngle = sweep,
                useCenter = false, topLeft = topLeft, size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            start += sweep
        }
    }
}

@Composable
fun TxRow(snapshot: Snapshot, tx: Tx, onClick: (() -> Unit)? = null) {
    val category = snapshot.category(tx.categoryId)
    val wallet = snapshot.wallet(tx.walletId)
    val title = when (tx.type) {
        TxType.TRANSFER -> "Pindah Saldo"
        else -> category?.name ?: "Lainnya"
    }
    val subtitle = buildString {
        if (tx.description.isNotBlank()) append(tx.description).append(" · ")
        append(wallet?.name ?: "-")
        if (tx.type == TxType.TRANSFER) {
            append(" → ").append(snapshot.wallet(tx.toWalletId ?: -1L)?.name ?: "-")
        }
    }
    val amountColor = when (tx.type) {
        TxType.INCOME -> IncomeGreen
        TxType.EXPENSE -> ExpenseRed
        TxType.TRANSFER -> MutedColor
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(
            icon = if (tx.type == TxType.TRANSFER) "🔁" else (category?.icon ?: "📦"),
            categoryId = tx.categoryId
        )
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = InkColor, fontSize = 15.sp)
            Text(subtitle, color = MutedColor, fontSize = 12.sp, maxLines = 1)
        }
        Text(
            formatSignedRupiah(tx), color = amountColor,
            fontWeight = FontWeight.Bold, fontSize = 15.sp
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (icon in choices.take(8)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (icon == selected) PrimaryPurple.copy(alpha = 0.2f)
                        else Color(0xFFEEF0F7)
                    )
                    .clickable { onSelect(icon) },
                contentAlignment = Alignment.Center
            ) { Text(icon, fontSize = 18.sp) }
        }
    }
}
