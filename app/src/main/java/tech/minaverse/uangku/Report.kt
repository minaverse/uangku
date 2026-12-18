package tech.minaverse.uangku

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ReportPeriod(val stepMonths: Long) {
    MONTH(1),
    QUARTER(3),
    YEAR(12)
}

private data class PeriodRange(val start: YearMonth, val end: YearMonth) {
    fun contains(ym: YearMonth): Boolean = !ym.isBefore(start) && !ym.isAfter(end)
    fun shifted(months: Long): PeriodRange =
        PeriodRange(start.plusMonths(months), end.plusMonths(months))
}

private data class PeriodStats(val income: Long, val expense: Long) {
    val net: Long get() = income - expense
    val savingRate: Int? get() =
        if (income > 0) ((net * 100.0) / income).roundToInt() else null
}

private fun rangeFor(period: ReportPeriod, anchor: YearMonth): PeriodRange = when (period) {
    ReportPeriod.MONTH -> PeriodRange(anchor, anchor)
    ReportPeriod.QUARTER -> {
        val startMonth = ((anchor.monthValue - 1) / 3) * 3 + 1
        val start = YearMonth.of(anchor.year, startMonth)
        PeriodRange(start, start.plusMonths(2))
    }
    ReportPeriod.YEAR -> PeriodRange(
        YearMonth.of(anchor.year, 1), YearMonth.of(anchor.year, 12)
    )
}

private fun periodLabel(period: ReportPeriod, range: PeriodRange, s: AppStrings): String =
    when (period) {
        ReportPeriod.MONTH -> formatMonth(range.start, s.locale)
        ReportPeriod.QUARTER ->
            s.quarterLabel(((range.start.monthValue - 1) / 3) + 1, range.start.year)
        ReportPeriod.YEAR -> range.start.year.toString()
    }

private fun previousLabel(period: ReportPeriod, s: AppStrings): String = when (period) {
    ReportPeriod.MONTH -> s.lastMonth
    ReportPeriod.QUARTER -> s.lastQuarter
    ReportPeriod.YEAR -> s.lastYear
}

private fun statsFor(snap: Snapshot, range: PeriodRange): PeriodStats {
    var income = 0L
    var expense = 0L
    for (tx in snap.transactions) {
        if (!range.contains(YearMonth.from(tx.date))) continue
        when (tx.type) {
            TxType.INCOME -> income += tx.amount
            TxType.EXPENSE -> expense += tx.amount
            TxType.TRANSFER -> Unit // transfers never count as income/expense
        }
    }
    return PeriodStats(income, expense)
}

/** Percent change vs previous value; null when previous is 0 (no meaningful base). */
private fun percentChange(current: Long, previous: Long): Int? =
    if (previous == 0L) null
    else (((current - previous) * 100.0) / previous).roundToInt()

private fun changeText(
    change: Int?,
    period: ReportPeriod,
    current: Long,
    s: AppStrings
): String = when {
    change == null -> if (current > 0) s.newThisPeriod else s.noDataYet
    change > 0 -> s.changeUp(change, previousLabel(period, s))
    change < 0 -> s.changeDown(abs(change), previousLabel(period, s))
    else -> s.changeSame(previousLabel(period, s))
}

@Composable
fun ReportScreen(controller: Controller, onClose: () -> Unit, tabMode: Boolean = false) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val context = LocalContext.current
    val currentYm = remember { YearMonth.now() }
    var period by remember { mutableStateOf(ReportPeriod.MONTH) }
    var anchor by remember { mutableStateOf(currentYm) }
    var showAllCategories by remember(period, anchor) { mutableStateOf(false) }
    var pendingCsv by remember { mutableStateOf<String?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingCsv
        if (uri != null && csv != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
            } catch (_: Exception) {
                // User picked an unwritable location; nothing else sensible to do offline.
            }
        }
        pendingCsv = null
    }

    val range = remember(period, anchor) { rangeFor(period, anchor) }
    val stats = remember(snap, range) { statsFor(snap, range) }
    val prevStats = remember(snap, range, period) {
        statsFor(snap, range.shifted(-period.stepMonths))
    }
    val label = periodLabel(period, range, s)
    val canGoNext = range.end.isBefore(currentYm)

    // Expense breakdown per category in the selected period, largest first.
    val expenseByCategory = remember(snap, range) {
        snap.transactions
            .filter { it.type == TxType.EXPENSE && range.contains(YearMonth.from(it.date)) }
            .groupBy { it.categoryId }
            .mapValues { (_, txs) -> txs.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
    }

    // Six months ending at the period end (never into the future).
    val chartEnd = if (range.end.isAfter(currentYm)) currentYm else range.end
    val chartMonths = (5 downTo 0).map { chartEnd.minusMonths(it.toLong()) }
    val chartStats = remember(snap, chartEnd) {
        chartMonths.map { statsFor(snap, PeriodRange(it, it)) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (tabMode) Spacer(Modifier.size(44.dp))
                else ReportCircleButton(AppIcons.ChevronLeft, s.back) { onClose() }
                Text(s.reportTitle, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                ReportCircleButton(AppIcons.Download, s.exportCsv) {
                    pendingCsv = buildReportCsv(snap, label, stats, expenseByCategory, s)
                    csvLauncher.launch("uangku-laporan.csv")
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.divider)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (option in ReportPeriod.entries) {
                    val selected = option == period
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) p.primary else Color.Transparent)
                            .clickable { period = option }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when (option) {
                                ReportPeriod.MONTH -> s.periodMonth
                                ReportPeriod.QUARTER -> s.periodQuarter
                                ReportPeriod.YEAR -> s.periodYear
                            },
                            color = if (selected) Color.White else p.textSecondary,
                            fontSize = 13.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ReportNavArrow(AppIcons.ChevronLeft, s.previousPeriod, enabled = true) {
                    anchor = anchor.minusMonths(period.stepMonths)
                }
                Text(label, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                ReportNavArrow(AppIcons.ChevronRight, s.nextPeriod, enabled = canGoNext) {
                    if (canGoNext) anchor = anchor.plusMonths(period.stepMonths)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard(
                        title = s.income,
                        value = formatRupiah(stats.income),
                        valueColor = p.success,
                        subtitle = changeText(
                            percentChange(stats.income, prevStats.income), period, stats.income, s
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = s.expense,
                        value = formatRupiah(stats.expense),
                        valueColor = p.danger,
                        subtitle = changeText(
                            percentChange(stats.expense, prevStats.expense), period, stats.expense, s
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard(
                        title = s.difference,
                        value = formatRupiah(stats.net),
                        valueColor = p.primary,
                        subtitle = when {
                            stats.net > 0 -> s.cashflowPositive
                            stats.net < 0 -> s.cashflowNegative
                            else -> s.cashflowBalanced
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = s.savingRate,
                        value = stats.savingRate?.let { "$it%" } ?: "-",
                        valueColor = p.violet,
                        subtitle = if (stats.income > 0) s.ofIncome
                        else s.noIncomeYet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            AppCard {
                SectionTitle(s.cashflow6Months)
                Spacer(Modifier.height(16.dp))
                CashflowChart(chartMonths, chartStats)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    LegendDot(p.success, s.income)
                    LegendDot(p.violet, s.expense)
                }
            }
        }
        item {
            AppCard {
                SectionTitle(
                    s.topSpending,
                    actionText = when {
                        expenseByCategory.size <= 3 -> null
                        showAllCategories -> s.showLess
                        else -> s.allCategories
                    }
                ) { showAllCategories = !showAllCategories }
                Spacer(Modifier.height(8.dp))
                if (expenseByCategory.isEmpty()) {
                    EmptyState(
                        AppIcons.Sprout, s.noSpending,
                        s.noSpendingHint
                    )
                } else {
                    val visible = if (showAllCategories) expenseByCategory
                    else expenseByCategory.take(3)
                    visible.forEachIndexed { index, (categoryId, total) ->
                        val category = snap.category(categoryId)
                        val percent = if (stats.expense > 0)
                            ((total * 100.0) / stats.expense).roundToInt() else 0
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIcon(
                                icon = category?.icon ?: "📦",
                                categoryId = categoryId,
                                size = 44,
                                categoryName = category?.name
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    s.categoryName(category?.name ?: s.others),
                                    fontWeight = FontWeight.SemiBold, color = p.textPrimary,
                                    fontSize = 14.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                AppProgressBar(
                                    fraction = if (stats.expense > 0)
                                        total.toFloat() / stats.expense.toFloat() else 0f,
                                    color = categoryColor(categoryId),
                                    height = 8
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    formatRupiah(total), fontWeight = FontWeight.ExtraBold,
                                    color = p.textPrimary, fontSize = 13.sp
                                )
                                Text("$percent%", color = p.textSecondary, fontSize = 11.sp)
                            }
                        }
                        if (index < visible.lastIndex) {
                            HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(p.lavender)
                    .padding(20.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Sparkles, contentDescription = null,
                            tint = p.primary, modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            s.insightTitle, fontWeight = FontWeight.ExtraBold,
                            color = p.primary, fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        buildInsight(snap, period, range, stats, prevStats, expenseByCategory, s),
                        color = p.textPrimary, fontSize = 13.sp, lineHeight = 19.sp
                    )
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun ReportCircleButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(p.surface)
            .border(1.dp, p.border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon, contentDescription = description,
            tint = p.textPrimary, modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun ReportNavArrow(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (enabled) p.lavender else Color.Transparent)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon, contentDescription = description,
            tint = if (enabled) p.primary else p.textMuted.copy(alpha = 0.5f),
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    valueColor: Color,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(p.surface)
            .border(1.dp, p.border, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Column {
            Text(title, color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                value, color = valueColor, fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = p.textSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color)
        )
        Spacer(Modifier.width(7.dp))
        Text(label, color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CashflowChart(months: List<YearMonth>, stats: List<PeriodStats>) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val maxValue = stats.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0L
    val chartHeight = 118
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        months.forEachIndexed { index, ym ->
            val month = stats[index]
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChartBar(month.income, maxValue, chartHeight, p.success)
                    ChartBar(month.expense, maxValue, chartHeight, p.violet)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    s.monthShort[ym.monthValue - 1],
                    color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ChartBar(value: Long, maxValue: Long, chartHeight: Int, color: Color) {
    val p = LocalPalette.current
    val fraction = if (maxValue > 0) value.toFloat() / maxValue.toFloat() else 0f
    val barHeight = if (value > 0) (fraction * chartHeight).coerceAtLeast(6f) else 3f
    Box(
        modifier = Modifier
            .width(13.dp)
            .height(barHeight.dp)
            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
            .background(
                if (value > 0) Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.65f), color)
                ) else Brush.verticalGradient(
                    listOf(p.track, p.track)
                )
            )
    )
}

/** Rule-based insight computed from the real snapshot; no invented numbers. */
private fun buildInsight(
    snap: Snapshot,
    period: ReportPeriod,
    range: PeriodRange,
    stats: PeriodStats,
    prevStats: PeriodStats,
    expenseByCategory: List<Map.Entry<Long?, Long>>,
    s: AppStrings
): String {
    if (stats.income == 0L && stats.expense == 0L) {
        return s.insightEmpty
    }
    val sentences = mutableListOf<String>()

    if (stats.expense > stats.income && stats.income > 0) {
        sentences += s.insightOverIncome(formatRupiah(stats.expense - stats.income))
    } else {
        stats.savingRate?.let { rate ->
            sentences += when {
                rate >= 20 -> s.insightSavingGood(rate)
                rate > 0 -> s.insightSavingLow(rate)
                else -> s.insightSavingNegative(rate)
            }
        } ?: run {
            sentences += s.insightNoIncome
        }
    }

    val top = expenseByCategory.firstOrNull()
    if (top != null && stats.expense > 0) {
        val name = s.categoryName(snap.category(top.key)?.name ?: s.others)
        val percent = ((top.value * 100.0) / stats.expense).roundToInt()
        val prevRange = range.shifted(-period.stepMonths)
        val prevTop = snap.transactions
            .filter {
                it.type == TxType.EXPENSE && it.categoryId == top.key &&
                    prevRange.contains(YearMonth.from(it.date))
            }
            .sumOf { it.amount }
        val change = percentChange(top.value, prevTop)
        sentences += when {
            change == null ->
                s.insightTopCategory(name, formatRupiah(top.value), percent)
            change > 0 ->
                s.insightTopUp(name, percent, change, previousLabel(period, s))
            change < 0 ->
                s.insightTopDown(name, percent, abs(change), previousLabel(period, s))
            else ->
                s.insightTopSame(name, percent, previousLabel(period, s))
        }
    }

    percentChange(stats.expense, prevStats.expense)?.let { change ->
        if (sentences.size < 3 && change != 0) {
            sentences += if (change > 0)
                s.insightExpenseUp(change, previousLabel(period, s))
            else
                s.insightExpenseDown(abs(change), previousLabel(period, s))
        }
    }

    return sentences.take(3).joinToString(" ")
}

private fun buildReportCsv(
    snap: Snapshot,
    label: String,
    stats: PeriodStats,
    expenseByCategory: List<Map.Entry<Long?, Long>>,
    s: AppStrings
): String {
    fun esc(value: String) = "\"" + value.replace("\"", "\"\"") + "\""
    val sb = StringBuilder()
    sb.append(s.csvReportTitle)
    sb.append(s.csvPeriod).append(esc(label)).append('\n')
    sb.append(s.csvIncome).append(stats.income).append('\n')
    sb.append(s.csvExpense).append(stats.expense).append('\n')
    sb.append(s.csvDifference).append(stats.net).append('\n')
    sb.append(s.csvSavingRate)
        .append(stats.savingRate?.toString() ?: "").append('\n')
    sb.append('\n')
    sb.append(s.csvCategoryHeader)
    for ((categoryId, total) in expenseByCategory) {
        val percent = if (stats.expense > 0)
            ((total * 100.0) / stats.expense).roundToInt() else 0
        sb.append(esc(s.categoryName(snap.category(categoryId)?.name ?: s.others))).append(',')
            .append(total).append(',')
            .append(percent).append('\n')
    }
    return sb.toString()
}
