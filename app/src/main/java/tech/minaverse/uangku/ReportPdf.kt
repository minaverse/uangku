package tech.minaverse.uangku

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * A4 financial report PDF drawn with PdfDocument + Canvas (no new
 * dependencies), mirroring the approved export-pdf mockup: header,
 * summary cards, asset composition table, top-spending bars, then the
 * transaction table with pagination.
 *
 * Numbers are always the real figures: exporting is an explicit user
 * action, so hide-balance does not mask the PDF.
 */
internal object ReportPdf {

    // A4 at 72dpi points.
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 44f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    private val ink = AndroidColor.rgb(0x17, 0x1A, 0x2E)
    private val gray = AndroidColor.rgb(0x6B, 0x72, 0x80)
    private val faint = AndroidColor.rgb(0x9C, 0xA3, 0xAF)
    private val primary = AndroidColor.rgb(0x5B, 0x5B, 0xD6)
    private val lavender = AndroidColor.rgb(0xEE, 0xF0, 0xFF)
    private val cardBg = AndroidColor.rgb(0xF5, 0xF6, 0xFA)
    private val divider = AndroidColor.rgb(0xED, 0xEE, 0xF4)
    private val green = AndroidColor.rgb(0x04, 0x78, 0x57)
    private val red = AndroidColor.rgb(0xB9, 0x1C, 0x1C)

    fun generate(
        context: Context,
        snap: Snapshot,
        periodLabel: String,
        range: PeriodRange,
        stats: PeriodStats,
        assetSlices: List<AssetSlice>,
        assetPositiveTotal: Long,
        expenseByCategory: List<Map.Entry<Long?, Long>>,
        s: AppStrings
    ): ByteArray {
        val bold = typeface(context, R.font.plus_jakarta_sans_extrabold)
        val semi = typeface(context, R.font.plus_jakarta_sans_semibold)
        val doc = PdfDocument()
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0f

        fun paint(
            typeface: Typeface, size: Float, color: Int,
            align: Paint.Align = Paint.Align.LEFT
        ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = size
            this.color = color
            textAlign = align
        }

        fun footer() {
            val c = canvas ?: return
            c.drawText(
                s.pdfFooter, PAGE_W / 2f, PAGE_H - 30f,
                paint(semi, 8.5f, faint, Paint.Align.CENTER)
            )
            c.drawText(
                s.pdfPage(pageNumber), PAGE_W - MARGIN, PAGE_H - 30f,
                paint(semi, 8.5f, faint, Paint.Align.RIGHT)
            )
        }

        fun newPage() {
            page?.let {
                footer()
                doc.finishPage(it)
            }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create()
            page = doc.startPage(info)
            canvas = page!!.canvas
            canvas!!.drawColor(AndroidColor.WHITE)
            y = MARGIN
        }

        fun ensureSpace(height: Float) {
            if (y + height > PAGE_H - 52f) newPage()
        }

        fun ellipsize(text: String, p: Paint, maxWidth: Float): String {
            if (p.measureText(text) <= maxWidth) return text
            var end = p.breakText(text, true, maxWidth - p.measureText("…"), null)
            if (end < 1) end = 1
            return text.substring(0, end).trimEnd() + "…"
        }

        fun sectionTitle(title: String) {
            ensureSpace(34f)
            y += 14f
            canvas!!.drawText(title, MARGIN, y, paint(bold, 14f, ink))
            y += 12f
        }

        fun tableHeader(cells: List<Pair<String, Float>>, rightAligned: Set<Int>) {
            ensureSpace(30f)
            val c = canvas!!
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lavender }
            c.drawRoundRect(
                RectF(MARGIN, y, MARGIN + CONTENT_W, y + 26f), 6f, 6f, bg
            )
            var x = MARGIN
            cells.forEachIndexed { index, (text, width) ->
                val right = index in rightAligned
                c.drawText(
                    text,
                    if (right) x + width - 10f else x + 10f,
                    y + 17f,
                    paint(
                        bold, 10f, AndroidColor.rgb(0x43, 0x38, 0xCA),
                        if (right) Paint.Align.RIGHT else Paint.Align.LEFT
                    )
                )
                x += width
            }
            y += 26f
        }

        fun tableRow(
            cells: List<Pair<String, Float>>,
            rightAligned: Set<Int>,
            colors: List<Int> = emptyList()
        ) {
            ensureSpace(26f)
            val c = canvas!!
            var x = MARGIN
            cells.forEachIndexed { index, (text, width) ->
                val right = index in rightAligned
                val p = paint(
                    semi, 10.5f, colors.getOrElse(index) { ink },
                    if (right) Paint.Align.RIGHT else Paint.Align.LEFT
                )
                c.drawText(
                    ellipsize(text, p, width - 16f),
                    if (right) x + width - 10f else x + 10f,
                    y + 17f, p
                )
                x += width
            }
            y += 25f
            val line = Paint().apply { color = divider; strokeWidth = 0.8f }
            c.drawLine(MARGIN, y, MARGIN + CONTENT_W, y, line)
        }

        try {
            newPage()
            val c = canvas!!

            // ---- header: logo mark + title + period ----
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    MARGIN, y, MARGIN + 44f, y + 44f,
                    AndroidColor.rgb(0x5B, 0x5B, 0xD6),
                    AndroidColor.rgb(0x8B, 0x5C, 0xF6),
                    Shader.TileMode.CLAMP
                )
            }
            c.drawRoundRect(RectF(MARGIN, y, MARGIN + 44f, y + 44f), 12f, 12f, logoPaint)
            c.drawText(
                "U", MARGIN + 22f, y + 31f,
                paint(bold, 21f, AndroidColor.WHITE, Paint.Align.CENTER)
            )
            c.drawText(s.pdfReportTitle, MARGIN + 58f, y + 20f, paint(bold, 19f, ink))
            c.drawText(
                "$periodLabel · ${s.pdfGenerated(formatDate(LocalDate.now(), s.locale))}",
                MARGIN + 58f, y + 39f, paint(semi, 10.5f, gray)
            )
            y += 58f
            val rule = Paint().apply { color = primary; strokeWidth = 2.2f }
            c.drawLine(MARGIN, y, MARGIN + CONTENT_W, y, rule)
            y += 20f

            // ---- summary cards ----
            val cards = listOf(
                Triple(s.totalAssets, formatRupiah(snap.totalBalance), ink),
                Triple(s.income, formatRupiah(stats.income), green),
                Triple(s.expense, formatRupiah(stats.expense), red),
                Triple(
                    s.difference, formatRupiah(stats.net),
                    if (stats.net < 0) red else green
                )
            )
            val gap = 10f
            val cardW = (CONTENT_W - gap * 3) / 4f
            val cardH = 62f
            cards.forEachIndexed { index, (label, value, valueColor) ->
                val x = MARGIN + index * (cardW + gap)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
                c.drawRoundRect(RectF(x, y, x + cardW, y + cardH), 12f, 12f, bg)
                c.drawText(
                    ellipsize(label, paint(semi, 9.5f, gray), cardW - 24f),
                    x + 12f, y + 22f, paint(semi, 9.5f, gray)
                )
                var fontSize = 14.5f
                while (fontSize > 9f &&
                    paint(bold, fontSize, valueColor).measureText(value) > cardW - 24f
                ) {
                    fontSize -= 0.5f
                }
                c.drawText(value, x + 12f, y + 46f, paint(bold, fontSize, valueColor))
            }
            y += cardH + 8f

            // ---- asset composition ----
            sectionTitle(s.assetComposition)
            val assetCols = listOf(
                s.wallet to CONTENT_W * 0.44f,
                s.pdfBalanceCol to CONTENT_W * 0.34f,
                s.pdfShareCol to CONTENT_W * 0.22f
            )
            tableHeader(assetCols, setOf(1, 2))
            if (assetSlices.isEmpty()) {
                tableRow(
                    listOf(s.noWallets to CONTENT_W), emptySet(),
                    listOf(gray)
                )
            } else {
                for (slice in assetSlices) {
                    val balanceText = if (
                        slice.wallet.currency != "IDR" &&
                        slice.wallet.manualRateMilli <= 0L
                    ) {
                        formatMoney(slice.nativeBalance, slice.wallet.currency)
                    } else {
                        formatRupiah(slice.convertedBalance)
                    }
                    tableRow(
                        listOf(
                            slice.wallet.name to assetCols[0].second,
                            balanceText to assetCols[1].second,
                            assetPercentText(
                                slice.convertedBalance, assetPositiveTotal, s
                            ) to assetCols[2].second
                        ),
                        setOf(1, 2)
                    )
                }
            }

            // ---- top spending bars (top 5) ----
            sectionTitle(s.topSpending)
            val top = expenseByCategory.take(5)
            if (top.isEmpty()) {
                ensureSpace(22f)
                canvas!!.drawText(s.noSpending, MARGIN, y + 12f, paint(semi, 10.5f, gray))
                y += 22f
            } else {
                val maxTotal = top.maxOf { it.value }.coerceAtLeast(1L)
                for ((categoryId, total) in top) {
                    ensureSpace(40f)
                    val cc = canvas!!
                    val name = s.categoryName(snap.category(categoryId)?.name ?: s.others)
                    val percent = if (stats.expense > 0) {
                        ((total * 100.0) / stats.expense).roundToInt()
                    } else 0
                    cc.drawText(
                        ellipsize(name, paint(semi, 10.5f, ink), CONTENT_W * 0.55f),
                        MARGIN, y + 12f, paint(semi, 10.5f, ink)
                    )
                    cc.drawText(
                        "${formatRupiah(total)} · $percent%",
                        MARGIN + CONTENT_W, y + 12f,
                        paint(bold, 10.5f, ink, Paint.Align.RIGHT)
                    )
                    val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = divider }
                    cc.drawRoundRect(
                        RectF(MARGIN, y + 19f, MARGIN + CONTENT_W, y + 27f),
                        4f, 4f, track
                    )
                    val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
                    val barW = (CONTENT_W * total.toFloat() / maxTotal.toFloat())
                        .coerceAtLeast(8f)
                    cc.drawRoundRect(
                        RectF(MARGIN, y + 19f, MARGIN + barW, y + 27f),
                        4f, 4f, bar
                    )
                    y += 38f
                }
            }

            // ---- transaction table (paginated) ----
            sectionTitle(s.pdfTxList)
            val txCols = listOf(
                s.pdfDateCol to CONTENT_W * 0.20f,
                s.pdfDescCol to CONTENT_W * 0.36f,
                s.wallet to CONTENT_W * 0.20f,
                s.pdfAmountCol to CONTENT_W * 0.24f
            )
            tableHeader(txCols, setOf(3))
            val txs = snap.transactions.filter {
                range.contains(YearMonth.from(it.date))
            }
            if (txs.isEmpty()) {
                tableRow(
                    listOf(s.pdfNoTransactions to CONTENT_W), emptySet(),
                    listOf(gray)
                )
            } else {
                for (tx in txs) {
                    // Repeat the header when a row starts a fresh page.
                    if (y + 26f > PAGE_H - 52f) {
                        newPage()
                        tableHeader(txCols, setOf(3))
                    }
                    val categoryName = snap.category(tx.categoryId)?.name
                    val description = tx.description.ifBlank {
                        when (tx.type) {
                            TxType.TRANSFER -> s.transfer
                            else -> s.categoryName(categoryName ?: s.others)
                        }
                    }
                    val amountText = when (tx.type) {
                        TxType.INCOME -> "+" + formatRupiah(tx.amount)
                        TxType.EXPENSE -> "-" + formatRupiah(tx.amount)
                        TxType.TRANSFER -> formatRupiah(tx.amount)
                    }
                    val amountColor = when (tx.type) {
                        TxType.INCOME -> green
                        TxType.EXPENSE -> red
                        TxType.TRANSFER -> ink
                    }
                    tableRow(
                        listOf(
                            formatDate(tx.date, s.locale) to txCols[0].second,
                            description to txCols[1].second,
                            (snap.wallet(tx.walletId)?.name ?: "-") to txCols[2].second,
                            amountText to txCols[3].second
                        ),
                        setOf(3),
                        listOf(ink, ink, gray, amountColor)
                    )
                }
            }

            page?.let {
                footer()
                doc.finishPage(it)
                page = null
            }
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            return out.toByteArray()
        } finally {
            doc.close()
        }
    }

    private fun typeface(context: Context, resId: Int): Typeface =
        runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
}
