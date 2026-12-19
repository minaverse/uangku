package tech.minaverse.uangku

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * Home-screen widget: the Home Total Saldo card in the user's selected
 * [BalanceCardTheme] gradient — total balance,
 * net change this month, and income/expense pills. Reads the local
 * database via [Store.snapshot]; tapping opens the app. Fully offline.
 * Amounts are masked while the persisted hide-balance state is on.
 */
class UangKuWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildRemoteViews(context)
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {

        /** Ask the system to refresh every placed UangKu widget. */
        fun updateAll(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, UangKuWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isEmpty()) return
            val intent = Intent(context, UangKuWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
            }
            context.sendBroadcast(intent)
        }

        internal fun buildRemoteViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_uangku)

            var balanceText = "Rp ••••••"
            var netText = ""
            var incomeText = "Rp ••••••"
            var expenseText = "Rp ••••••"
            var balanceLabel = "Total Saldo"
            var incomeLabel = "↓ Pemasukan"
            var expenseLabel = "↑ Pengeluaran"
            var dateText = formatWeekdayDate(LocalDate.now(), idLocale)
            var cardBackground = R.drawable.widget_bg

            val store = Store(context.applicationContext)
            try {
                val snap = store.snapshot()
                cardBackground = when (snap.balanceCardTheme) {
                    BalanceCardTheme.INDIGO -> R.drawable.widget_bg
                    BalanceCardTheme.OCEAN -> R.drawable.widget_bg_ocean
                    BalanceCardTheme.EMERALD -> R.drawable.widget_bg_emerald
                    BalanceCardTheme.SUNSET -> R.drawable.widget_bg_sunset
                    BalanceCardTheme.ROSE -> R.drawable.widget_bg_rose
                    BalanceCardTheme.MIDNIGHT -> R.drawable.widget_bg_midnight
                    // Illustrated themes fall back to their
                    // gradient colors on the widget (no artwork).
                    BalanceCardTheme.FOREST -> R.drawable.widget_bg_forest
                    BalanceCardTheme.BEACH -> R.drawable.widget_bg_beach
                    BalanceCardTheme.SAKURA -> R.drawable.widget_bg_sakura
                    BalanceCardTheme.NINJA -> R.drawable.widget_bg_ninja
                    BalanceCardTheme.CAR -> R.drawable.widget_bg_car
                    BalanceCardTheme.ROBOT -> R.drawable.widget_bg_robot
                    // Widget always stays on a gradient theme.
                    BalanceCardTheme.CUSTOM -> R.drawable.widget_bg
                }
                val strings = stringsFor(snap.language)
                balanceLabel = strings.totalBalance
                incomeLabel = "↓ " + strings.income
                expenseLabel = "↑ " + strings.expense
                dateText = formatWeekdayDate(LocalDate.now(), strings.locale)

                // Same calculation as Home: current month income/expense,
                // transfers excluded, net = income - expense.
                val currentYm = YearMonth.now()
                val monthTxs = snap.transactions
                    .filter { YearMonth.from(it.date) == currentYm }
                val monthIncome = monthTxs
                    .filter { it.type == TxType.INCOME }
                    .sumOf { it.amount }
                val monthExpense = monthTxs
                    .filter { it.type == TxType.EXPENSE }
                    .sumOf { it.amount }
                val monthNet = monthIncome - monthExpense
                val thisMonth = strings.thisMonth

                if (snap.hideBalanceDefault) {
                    balanceText = "Rp ••••••"
                    netText = "••• $thisMonth"
                    incomeText = "Rp ••••••"
                    expenseText = "Rp ••••••"
                } else {
                    balanceText = formatRupiah(snap.totalBalance)
                    val arrow = when {
                        monthNet > 0 -> "↑"
                        monthNet < 0 -> "↓"
                        else -> "—"
                    }
                    netText = "$arrow ${formatRupiah(kotlin.math.abs(monthNet))} $thisMonth"
                    incomeText = formatRupiah(monthIncome)
                    expenseText = formatRupiah(monthExpense)
                }
            } catch (e: Exception) {
                // Keep the masked placeholders above; a widget must never crash the launcher.
            } finally {
                store.close()
            }

            views.setInt(R.id.widget_root, "setBackgroundResource", cardBackground)
            views.setTextViewText(R.id.widget_app_name, "UangKu")
            views.setTextViewText(R.id.widget_date, dateText)
            views.setTextViewText(R.id.widget_balance_label, balanceLabel)
            views.setTextViewText(R.id.widget_balance, balanceText)
            views.setTextViewTextSize(
                R.id.widget_balance, android.util.TypedValue.COMPLEX_UNIT_SP,
                when {
                    balanceText.length <= 13 -> 30f
                    balanceText.length <= 16 -> 26f
                    balanceText.length <= 19 -> 22f
                    else -> 19f
                }
            )
            views.setTextViewText(R.id.widget_net, netText)
            views.setTextViewText(R.id.widget_income_label, incomeLabel)
            views.setTextViewText(R.id.widget_income, incomeText)
            views.setTextViewText(R.id.widget_expense_label, expenseLabel)
            views.setTextViewText(R.id.widget_expense, expenseText)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            return views
        }
    }
}
