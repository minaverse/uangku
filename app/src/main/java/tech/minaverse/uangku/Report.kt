package tech.minaverse.uangku

import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import java.io.File

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberModalBottomSheetState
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

internal enum class ReportPeriod(val stepMonths: Long) {
    MONTH(1),
    QUARTER(3),
    YEAR(12)
}

internal data class PeriodRange(val start: YearMonth, val end: YearMonth) {
    fun contains(ym: YearMonth): Boolean = !ym.isBefore(start) && !ym.isAfter(end)
    fun shifted(months: Long): PeriodRange =
        PeriodRange(start.plusMonths(months), end.plusMonths(months))
}

internal data class PeriodStats(val income: Long, val expense: Long) {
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

internal fun statsFor(snap: Snapshot, range: PeriodRange): PeriodStats {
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

/** One wallet's slice of total assets, in converted IDR terms. */
internal data class AssetSlice(
    val wallet: Wallet,
    val nativeBalance: Long,
    // IDR value using the same conversion as Snapshot.totalBalance
    // (foreign wallet without a manual rate converts to 0 = excluded).
    val convertedBalance: Long,
    val color: Color
)

internal val AssetColors = listOf(
    Color(0xFF8B8BF0), Color(0xFF38BDF8), Color(0xFFFBBF24),
    Color(0xFF34D399), Color(0xFFFB7185), Color(0xFFA78BFA),
    Color(0xFF2DD4BF), Color(0xFFF97316), Color(0xFF60A5FA),
    Color(0xFFE879F9)
)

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

@OptIn(ExperimentalMaterial3Api::class)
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
    var pendingPdf by remember { mutableStateOf<ByteArray?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf(false) }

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

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val pdf = pendingPdf
        if (uri != null && pdf != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pdf)
                }
            } catch (_: Exception) {
                exportError = true
            }
        }
        pendingPdf = null
    }

    val range = remember(period, anchor) { rangeFor(period, anchor) }
    val stats = remember(snap, range) { statsFor(snap, range) }
    val prevStats = remember(snap, range, period) {
        statsFor(snap, range.shifted(-period.stepMonths))
    }
    val label = periodLabel(period, range, s)
    val canGoNext = range.end.isBefore(currentYm)

    // Asset composition across wallets, largest converted balance first.
    // Conversion mirrors Snapshot.totalBalance (used on Home), so the
    // Total Aset figure always matches the Home total.
    val assetSlices = remember(snap) {
        snap.wallets.map { wallet ->
            val native = snap.walletBalance(wallet.id)
            val converted = when {
                wallet.currency == "IDR" -> native
                wallet.manualRateMilli > 0 -> native * wallet.manualRateMilli / 1000L
                else -> 0L
            }
            Triple(wallet, native, converted)
        }.sortedWith(
            compareByDescending<Triple<Wallet, Long, Long>> { it.third }
                .thenByDescending { it.second }
                .thenBy { it.first.name.lowercase() }
        ).mapIndexed { index, (wallet, native, converted) ->
            AssetSlice(wallet, native, converted, AssetColors[index % AssetColors.size])
        }
    }
    // Donut/percent denominator: positive assets only, so a negative
    // wallet balance cannot overflow the ring. Equals the total in
    // the normal all-positive case.
    val assetPositiveTotal = assetSlices.sumOf { it.convertedBalance.coerceAtLeast(0L) }
    val hasExcludedForeign = assetSlices.any {
        it.wallet.currency != "IDR" && it.wallet.manualRateMilli <= 0L &&
            it.nativeBalance != 0L
    }
    val hideBalance = snap.hideBalanceDefault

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
                ReportCircleButton(AppIcons.Download, s.exportReportTitle) {
                    showExportDialog = true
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
            AppCard {
                Text(
                    "${s.totalAssets} · ${s.walletCount(snap.wallets.size)}",
                    color = p.textSecondary, fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (hideBalance) "Rp ••••••••" else formatRupiah(snap.totalBalance),
                    color = p.textPrimary, fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    s.assetSubtitle, color = p.textMuted, fontSize = 13.sp
                )
                if (hasExcludedForeign) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        s.assetExcludedForeign, color = p.warning, fontSize = 12.sp
                    )
                }
            }
        }
        item {
            AppCard {
                Text(
                    s.assetComposition, color = p.textPrimary, fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        DonutChart(
                            slices = assetSlices.map {
                                it.convertedBalance.coerceAtLeast(0L) to it.color
                            },
                            sizeDp = 148
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${snap.wallets.size}", color = p.textPrimary,
                                fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                s.walletsWord(snap.wallets.size),
                                color = p.textMuted, fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.width(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (assetSlices.isEmpty()) {
                            Text(
                                s.noWallets, color = p.textSecondary, fontSize = 14.sp
                            )
                        }
                        assetSlices.forEachIndexed { index, slice ->
                            AssetRow(
                                slice = slice,
                                trailing = assetPercentText(
                                    slice.convertedBalance, assetPositiveTotal, s
                                ),
                                trailingColor = p.textMuted,
                                trailingSize = 13
                            )
                            if (index < assetSlices.lastIndex) {
                                HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
                if (assetSlices.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    assetSlices.forEachIndexed { index, slice ->
                        AssetRow(
                            slice = slice,
                            trailing = when {
                                hideBalance -> "Rp ••••••"
                                // No manual rate: excluded from the total,
                                // so show the real native balance instead
                                // of a misleading Rp 0.
                                slice.wallet.currency != "IDR" &&
                                    slice.wallet.manualRateMilli <= 0L ->
                                    formatMoney(slice.nativeBalance, slice.wallet.currency)
                                else -> formatRupiah(slice.convertedBalance)
                            },
                            trailingColor = p.textPrimary,
                            trailingSize = 14
                        )
                        if (index < assetSlices.lastIndex) {
                            HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                        }
                    }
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

    if (showExportDialog) {
        // Real numbers even when hide-balance is on: exporting is an
        // explicit user action (see ReportPdf).
        fun generatePdf(onReady: (ByteArray) -> Unit) {
            showExportDialog = false
            Thread {
                val bytes = runCatching {
                    ReportPdf.generate(
                        context, snap, label, range, stats,
                        assetSlices, assetPositiveTotal, expenseByCategory, s
                    )
                }.getOrNull()
                Handler(Looper.getMainLooper()).post {
                    if (bytes == null) {
                        exportError = true
                        showExportDialog = true
                    } else onReady(bytes)
                }
            }.start()
        }
        ModalBottomSheet(
            onDismissRequest = { showExportDialog = false },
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
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 24.dp)
            ) {
                Text(
                    s.exportReportTitle, fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold, color = p.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    s.exportSheetSubtitle(label),
                    color = p.textSecondary, fontSize = 13.sp
                )
                if (exportError) {
                    Spacer(Modifier.height(10.dp))
                    Text(s.exportFailed, color = p.danger, fontSize = 13.sp)
                }
                Spacer(Modifier.height(18.dp))
                ExportOptionCard(
                    tileText = "PDF", icon = null,
                    gradient = listOf(Color(0xFF5B5BD6), Color(0xFF8B5CF6)),
                    title = s.sharePdf, description = s.sharePdfDesc,
                    onClick = {
                        exportError = false
                        generatePdf { bytes ->
                            try {
                                val dir = File(context.cacheDir, "reports")
                                    .apply { mkdirs() }
                                val file = File(dir, "uangku-laporan.pdf")
                                file.writeBytes(bytes)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    context.packageName + ".fileprovider",
                                    file
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, s.sharePdf)
                                )
                            } catch (_: Exception) {
                                exportError = true
                                showExportDialog = true
                            }
                        }
                    }
                )
                Spacer(Modifier.height(12.dp))
                ExportOptionCard(
                    tileText = null, icon = AppIcons.Download,
                    gradient = listOf(Color(0xFF0369A1), Color(0xFF0EA5E9)),
                    title = s.savePdf, description = s.savePdfDesc,
                    onClick = {
                        exportError = false
                        generatePdf { bytes ->
                            pendingPdf = bytes
                            pdfLauncher.launch("uangku-laporan.pdf")
                        }
                    }
                )
                Spacer(Modifier.height(12.dp))
                ExportOptionCard(
                    tileText = "CSV", icon = null,
                    gradient = listOf(Color(0xFF047857), Color(0xFF10B981)),
                    title = s.exportCsv, description = s.exportCsvDesc,
                    onClick = {
                        showExportDialog = false
                        pendingCsv = buildReportCsv(
                            snap, label, stats, expenseByCategory, s
                        )
                        csvLauncher.launch("uangku-laporan.csv")
                    }
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showExportDialog = false }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        s.cancel, color = p.textSecondary,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                }
            }
        }
    }
}


@Composable
private fun ExportOptionCard(
    tileText: String?,
    icon: ImageVector?,
    gradient: List<Color>,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(p.surfaceVariant)
            .border(1.dp, p.border, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(gradient)),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(23.dp)
                )
            } else {
                Text(
                    tileText ?: "", color = Color.White,
                    fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, fontSize = 16.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(description, color = p.textSecondary, fontSize = 13.sp)
        }
        Icon(
            imageVector = AppIcons.ChevronRight, contentDescription = null,
            tint = p.textMuted, modifier = Modifier.size(20.dp)
        )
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

/** One-decimal percent in the app locale (comma for ID, dot for EN). */
internal fun assetPercentText(value: Long, positiveTotal: Long, s: AppStrings): String {
    val percent = if (positiveTotal > 0) value * 100.0 / positiveTotal else 0.0
    return "%.1f%%".format(s.locale, percent)
}

@Composable
private fun AssetRow(
    slice: AssetSlice,
    trailing: String,
    trailingColor: Color,
    trailingSize: Int
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(12.dp)
                .clip(RoundedCornerShape(4.dp)).background(slice.color)
        )
        Spacer(Modifier.width(11.dp))
        Text(
            slice.wallet.name, color = p.textPrimary, fontSize = 15.sp,
            fontWeight = FontWeight.Bold, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            trailing, color = trailingColor, fontSize = trailingSize.sp,
            fontWeight = if (trailingSize >= 14) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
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
