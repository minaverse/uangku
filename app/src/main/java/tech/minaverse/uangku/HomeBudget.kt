package tech.minaverse.uangku

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable
fun HomeScreen(
    controller: Controller,
    onAddTx: (TxType) -> Unit,
    onTransfer: () -> Unit,
    onOpenBudget: () -> Unit,
    onSeeAllTransactions: () -> Unit,
    onEditTx: (Long) -> Unit,
    onOpenReport: () -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var hideBalance by remember(snap.hideBalanceDefault) { mutableStateOf(snap.hideBalanceDefault) }
    var walletDialog by remember { mutableStateOf<Wallet?>(null) }
    var showAddWallet by remember { mutableStateOf(false) }

    val currentYm = YearMonth.now()
    val monthTxs = snap.transactions.filter { YearMonth.from(it.date) == currentYm }
    val monthIncome = monthTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val monthExpense = monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val monthNet = monthIncome - monthExpense

    val expenseByCategory = monthTxs.filter { it.type == TxType.EXPENSE }
        .groupBy { it.categoryId }
        .map { (categoryId, txs) -> categoryId to txs.sumOf { it.amount } }
        .sortedByDescending { it.second }

    val greeting = when (LocalTime.now().hour) {
        in 4..10 -> s.greetingMorning
        in 11..14 -> s.greetingAfternoon
        in 15..18 -> s.greetingEvening
        else -> s.greetingNight
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarCircle(snap.userName, size = 52)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(greeting, color = p.textSecondary, fontSize = 13.sp)
                    Text(
                        snap.userName, fontSize = 21.sp,
                        fontWeight = FontWeight.Bold, color = p.textPrimary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(p.surface)
                            .border(1.dp, p.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Bell, contentDescription = null,
                            tint = p.textSecondary, modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatWeekdayDate(LocalDate.now(), s.locale),
                        color = p.textSecondary, fontSize = 11.sp
                    )
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(PrimaryGradient)
                    .padding(22.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .offset(x = 130.dp, y = (-70).dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                )
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .offset(x = 210.dp, y = 60.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            s.totalBalance, color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp, fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f))
                                .clickable { hideBalance = !hideBalance }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (hideBalance) AppIcons.EyeOff else AppIcons.Eye,
                                contentDescription = if (hideBalance) s.showBalance else s.hideBalanceCd,
                                tint = Color.White, modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.20f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AppIcons.Heart, contentDescription = null,
                                    tint = Color.White, modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "UangKu", color = Color.White,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (hideBalance) "Rp ••••••••" else formatRupiah(snap.totalBalance),
                        color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(8.dp))
                    val netText = when {
                        hideBalance -> s.cashflowHidden
                        monthNet >= 0 -> s.netThisMonth(formatRupiah(monthNet))
                        else -> s.netNegativeThisMonth(formatRupiah(-monthNet))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!hideBalance) {
                            Icon(
                                imageVector = if (monthNet >= 0) AppIcons.ArrowUp else AppIcons.ArrowDown,
                                contentDescription = null, tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(netText, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BalanceMiniStat(
                            icon = AppIcons.ArrowDownCircle,
                            label = s.income,
                            value = if (hideBalance) "Rp ••••••" else formatRupiah(monthIncome),
                            modifier = Modifier.weight(1f)
                        )
                        BalanceMiniStat(
                            icon = AppIcons.ArrowUpCircle,
                            label = s.expense,
                            value = if (hideBalance) "Rp ••••••" else formatRupiah(monthExpense),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        item {
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    QuickAction(AppIcons.ArrowUpCircle, s.expense, p.dangerSoft, p.danger) { onAddTx(TxType.EXPENSE) }
                    QuickAction(AppIcons.ArrowDownCircle, s.income, p.successSoft, p.success) { onAddTx(TxType.INCOME) }
                    QuickAction(AppIcons.Swap, s.transfer, p.lavender, p.primary) { onTransfer() }
                    QuickAction(AppIcons.Pie, s.budget, p.warningSoft, p.warning) { onOpenBudget() }
                }
            }
        }
        item {
            Column {
                SectionTitle(s.myWallets, s.addPlus) { showAddWallet = true }
                Spacer(Modifier.height(12.dp))
                if (snap.wallets.isEmpty()) {
                    AppCard {
                        EmptyState(
                            AppIcons.Wallet, s.noWallets, s.addFirstWallet,
                            ctaText = s.addWalletPlus
                        ) { showAddWallet = true }
                    }
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        snap.wallets.forEachIndexed { index, wallet ->
                            Box(
                                modifier = Modifier
                                    .width(208.dp)
                                    .shadow(8.dp, RoundedCornerShape(24.dp))
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(WalletGradients[index % WalletGradients.size])
                                    .clickable { walletDialog = wallet }
                                    .padding(18.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .offset(x = 120.dp, y = (-40).dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                )
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.24f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val walletVector = emojiVectorIcon(wallet.icon)
                                            if (walletVector != null) {
                                                Icon(
                                                    imageVector = walletVector,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else {
                                                Text(wallet.icon, fontSize = 20.sp)
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            wallet.name, color = Color.White,
                                            fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        s.balance,
                                        color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp
                                    )
                                    Text(
                                        if (hideBalance) "Rp ••••••"
                                        else formatRupiah(snap.walletBalance(wallet.id)),
                                        color = Color.White, fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp, maxLines = 1
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(128.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(p.surface)
                                .border(1.dp, p.border, RoundedCornerShape(24.dp))
                                .clickable { showAddWallet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = AppIcons.Plus, contentDescription = null,
                                    tint = p.primary, modifier = Modifier.size(30.dp)
                                )
                                Text(s.add, color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item {
            AppCard {
                SectionTitle(s.spendingOf(formatMonth(currentYm, s.locale)))
                Spacer(Modifier.height(14.dp))
                if (expenseByCategory.isEmpty()) {
                    EmptyState(
                        AppIcons.Sprout, s.noSpendingThisMonth,
                        s.firstNoteHere,
                        ctaText = s.recordExpense
                    ) { onAddTx(TxType.EXPENSE) }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            DonutChart(
                                slices = expenseByCategory.map { (categoryId, total) ->
                                    total to categoryColor(categoryId)
                                }
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (hideBalance) "Rp •••" else formatRupiah(monthExpense),
                                    fontWeight = FontWeight.ExtraBold, color = p.textPrimary, fontSize = 14.sp
                                )
                                Text(s.totalOut, color = p.textSecondary, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for ((categoryId, total) in expenseByCategory.take(5)) {
                                val percent = if (monthExpense > 0)
                                    (total * 100 / monthExpense).toInt() else 0
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(categoryColor(categoryId))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            snap.category(categoryId)?.let { s.categoryName(it.name) } ?: s.others,
                                            fontSize = 13.sp, color = p.textPrimary, maxLines = 1,
                                            fontWeight = FontWeight.Medium,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (hideBalance) "Rp ••••••" else formatRupiah(total),
                                            fontSize = 11.sp, color = p.textSecondary
                                        )
                                    }
                                    Text(
                                        "$percent%", fontSize = 13.sp, color = p.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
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
                    .clickable { onOpenReport() }
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SoftIconCircle(AppIcons.Chart, p.surface, size = 48)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.reportCardTitle, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 15.sp
                        )
                        Text(
                            s.reportCardSubtitle,
                            color = p.textSecondary, fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = AppIcons.ChevronRight, contentDescription = null,
                        tint = p.primary, modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        item {
            AppCard {
                SectionTitle(s.latestTransactions, s.seeAll) { onSeeAllTransactions() }
                Spacer(Modifier.height(6.dp))
                if (snap.transactions.isEmpty()) {
                    EmptyState(
                        AppIcons.Bill, s.noTransactions, s.startRecording,
                        ctaText = s.recordTransactionPlus
                    ) { onAddTx(TxType.EXPENSE) }
                } else {
                    val latest = snap.transactions.take(5)
                    latest.forEachIndexed { index, tx ->
                        TxRow(snap, tx) { onEditTx(tx.id) }
                        if (index < latest.lastIndex) {
                            HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }

    if (showAddWallet) {
        WalletDialog(controller, wallet = null) { showAddWallet = false }
    }
    walletDialog?.let { wallet ->
        WalletDialog(controller, wallet = wallet) { walletDialog = null }
    }
}

@Composable
private fun BalanceMiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon, contentDescription = null, tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(3.dp))
            Text(
                value, color = Color.White, fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp, maxLines = 1
            )
        }
    }
}

@Composable
fun WalletDialog(controller: Controller, wallet: Wallet?, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var name by remember { mutableStateOf(wallet?.name ?: "") }
    var icon by remember { mutableStateOf(wallet?.icon ?: "👛") }
    var initialDigits by remember {
        mutableStateOf(wallet?.initialBalance?.takeIf { it != 0L }?.toString() ?: "")
    }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = p.surface,
        title = { Text(if (wallet == null) s.addWallet else s.editWallet, fontWeight = FontWeight.Bold, color = p.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(name, { name = it }, s.walletName)
                IconPicker(selected = icon, choices = WalletIcons) { icon = it }
                AmountField(
                    digits = initialDigits, onDigitsChange = { initialDigits = it },
                    label = s.initialBalanceNotIncome
                )
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
                if (wallet != null) {
                    if (!confirmDelete) {
                        TextButton(onClick = { confirmDelete = true }) {
                            Text(s.deleteWallet, color = p.danger)
                        }
                    } else {
                        Text(
                            s.deleteWalletConfirm,
                            fontSize = 13.sp, color = p.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { confirmDelete = false }) { Text(s.cancel) }
                            Button(
                                onClick = {
                                    if (controller.store.deleteWallet(wallet.id)) {
                                        controller.reload()
                                        onDismiss()
                                    } else {
                                        error = s.walletHasTransactions
                                        confirmDelete = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                            ) { Text(s.yesDelete) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = s.walletNameEmpty
                    } else {
                        val initial = parseAmount(initialDigits) ?: 0L
                        if (wallet == null) controller.store.addWallet(name.trim(), icon, initial)
                        else controller.store.updateWallet(wallet.id, name.trim(), icon, initial)
                        controller.reload()
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

// ---------------- Budget ----------------

@Composable
fun BudgetScreen(controller: Controller) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val currentYm = YearMonth.now()
    val monthExpenses = snap.transactions.filter {
        it.type == TxType.EXPENSE && YearMonth.from(it.date) == currentYm
    }
    val totalSpent = monthExpenses.sumOf { it.amount }
    val totalBudget = snap.budgets.firstOrNull { it.categoryId == null }
    val categoryBudgets = snap.budgets.filter { it.categoryId != null }
    var editTarget by remember { mutableStateOf<Long?>(null) } // categoryId, -1 = total
    var showEdit by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }
        item {
            Column {
                Text(s.budget, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    s.budgetLimitOf(formatMonth(currentYm, s.locale)),
                    color = p.textSecondary, fontSize = 14.sp
                )
            }
        }
        item {
            AppCard {
                SectionTitle(s.monthlyBudget, if (totalBudget == null) s.setPlus else s.change) {
                    editTarget = -1L
                    showEdit = true
                }
                Spacer(Modifier.height(14.dp))
                if (totalBudget == null) {
                    EmptyState(
                        AppIcons.Target, s.noMonthlyBudget,
                        s.setMonthlyBudgetHint,
                        ctaText = s.setBudget
                    ) {
                        editTarget = -1L
                        showEdit = true
                    }
                } else {
                    val fraction = if (totalBudget.limit > 0)
                        totalSpent.toFloat() / totalBudget.limit.toFloat() else 0f
                    val ringColor = budgetColor(fraction, p)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            DonutChart(
                                slices = listOf(totalSpent to ringColor),
                                sizeDp = 124
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "${(fraction * 100).toInt()}%",
                                    fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 20.sp
                                )
                                Text(s.used, color = p.textSecondary, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BudgetStatLine(s.usedLabel, formatRupiah(totalSpent), p.textPrimary)
                            BudgetStatLine(s.budgetLimit, formatRupiah(totalBudget.limit), p.textPrimary)
                            if (fraction >= 1f) {
                                BudgetStatLine(
                                    s.overBudget,
                                    formatRupiah(totalSpent - totalBudget.limit), p.danger
                                )
                            } else {
                                BudgetStatLine(
                                    s.remainingBudget,
                                    formatRupiah(totalBudget.limit - totalSpent), p.success
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    AppProgressBar(fraction, ringColor, height = 12)
                    BudgetHint(spent = totalSpent, limit = totalBudget.limit)
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.budgetByCategory, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.textPrimary)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.lavender)
                        .clickable { showAddCategory = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(s.addPlus, color = p.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (categoryBudgets.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        AppIcons.Pie, s.noCategoryBudget,
                        s.categoryBudgetExample,
                        ctaText = s.addCategoryBudgetPlus
                    ) { showAddCategory = true }
                }
            }
        } else {
            for (budget in categoryBudgets) {
                item(key = "budget-${budget.id}") {
                    val category = snap.category(budget.categoryId)
                    val spent = monthExpenses
                        .filter { it.categoryId == budget.categoryId }
                        .sumOf { it.amount }
                    val fraction = if (budget.limit > 0)
                        spent.toFloat() / budget.limit.toFloat() else 0f
                    val barColor = budgetColor(fraction, p)
                    AppCard(
                        modifier = Modifier.clickable {
                            editTarget = budget.categoryId
                            showEdit = true
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIcon(category?.icon ?: "📦", budget.categoryId, size = 44, categoryName = category?.name)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    category?.let { s.categoryName(it.name) } ?: s.others,
                                    fontWeight = FontWeight.SemiBold, color = p.textPrimary,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    s.spentOfLimit(formatRupiah(spent), formatRupiah(budget.limit)),
                                    color = p.textSecondary, fontSize = 12.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(barColor.copy(alpha = 0.13f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    "${(fraction * 100).toInt()}%",
                                    color = barColor, fontWeight = FontWeight.Bold, fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AppProgressBar(fraction, barColor)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                fraction >= 1f ->
                                    s.overBudgetBy(formatRupiah(spent - budget.limit))
                                fraction >= 0.8f ->
                                    s.almostOutRemaining(formatRupiah(budget.limit - spent))
                                else -> s.remainingThisMonth(formatRupiah(budget.limit - spent))
                            },
                            color = when {
                                fraction >= 1f -> p.danger
                                fraction >= 0.8f -> p.warning
                                else -> p.textSecondary
                            },
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }

    if (showAddCategory) {
        val available = snap.categories.filter { category ->
            category.type == TxType.EXPENSE && !category.hidden &&
                categoryBudgets.none { it.categoryId == category.id }
        }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = { Text(s.chooseCategory, fontWeight = FontWeight.Bold, color = p.textPrimary) },
            text = {
                if (available.isEmpty()) {
                    Text(s.allCategoriesHaveBudget, color = p.textSecondary)
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        for (category in available) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        editTarget = category.id
                                        showAddCategory = false
                                        showEdit = true
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIcon(category.icon, category.id, size = 38, categoryName = category.name)
                                Spacer(Modifier.width(10.dp))
                                Text(s.categoryName(category.name), color = p.textPrimary, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.weight(1f))
                                Icon(
                                    imageVector = AppIcons.ChevronRight, contentDescription = null,
                                    tint = p.textMuted, modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddCategory = false }) { Text(s.close) } }
        )
    }

    if (showEdit) {
        val categoryId = if (editTarget == -1L) null else editTarget
        val existing = snap.budgets.firstOrNull { it.categoryId == categoryId }
        val title = if (categoryId == null) s.monthlyBudget
        else s.budgetForCategory(s.categoryName(snap.category(categoryId)?.name ?: ""))
        var digits by remember(editTarget) {
            mutableStateOf(existing?.limit?.toString() ?: "")
        }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = { Text(title, fontWeight = FontWeight.Bold, color = p.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmountField(digits, { digits = it }, s.limitPerMonth)
                    Text(
                        s.clearBudgetHint,
                        color = p.textSecondary, fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.store.setBudget(categoryId, parseAmount(digits) ?: 0L)
                        controller.reload()
                        showEdit = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text(s.cancel) } }
        )
    }
}

private fun budgetColor(fraction: Float, p: Palette): Color = when {
    fraction >= 1f -> p.danger
    fraction >= 0.8f -> p.warning
    else -> p.primary
}

@Composable
private fun BudgetStatLine(label: String, value: String, valueColor: Color) {
    val p = LocalPalette.current
    Column {
        Text(label, color = p.textSecondary, fontSize = 12.sp)
        Text(value, fontWeight = FontWeight.ExtraBold, color = valueColor, fontSize = 16.sp, maxLines = 1)
    }
}

@Composable
private fun BudgetHint(spent: Long, limit: Long) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val fraction = if (limit > 0) spent.toFloat() / limit.toFloat() else 0f
    when {
        fraction >= 1f -> {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Warning, contentDescription = null,
                    tint = p.danger, modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    s.overBudgetWarning(formatRupiah(spent - limit)),
                    color = p.danger, fontSize = 12.sp
                )
            }
        }
        fraction >= 0.8f -> {
            Spacer(Modifier.height(8.dp))
            Text(
                s.almostBudgetWarning(formatRupiah(limit - spent)),
                color = p.warning, fontSize = 12.sp
            )
        }
        else -> {
            Spacer(Modifier.height(8.dp))
            Text(
                s.safeBudgetInfo(formatRupiah(limit - spent)),
                color = p.textSecondary, fontSize = 12.sp
            )
        }
    }
}
