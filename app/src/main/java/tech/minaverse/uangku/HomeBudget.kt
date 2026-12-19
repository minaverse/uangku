package tech.minaverse.uangku

import android.os.Handler
import android.os.Looper

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    onOpenReport: () -> Unit,
    onOpenGoals: () -> Unit = {},
    onOpenScan: () -> Unit = {},
    onOpenChallenges: () -> Unit = {},
    onOpenReminder: () -> Unit = {},
    onOpenBills: () -> Unit = {}
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    // Read straight from the persisted setting so hiding survives tab
    // switches and app restarts, and stays in sync with Profile/widget.
    val hideBalance = snap.hideBalanceDefault
    val cardWallpaper = if (snap.balanceCardTheme == BalanceCardTheme.CUSTOM) {
        rememberCardWallpaper(snap.balanceCardWallpaper)
    } else null
    var walletDialog by remember { mutableStateOf<Wallet?>(null) }
    var showAddWallet by remember { mutableStateOf(false) }

    val currentYm = remember { YearMonth.now() }
    // Aggregates cached per snapshot: recomposition (scroll/animation)
    // must not re-filter/re-sum the whole transaction list.
    val monthTxs = remember(snap) {
        snap.transactions.filter { YearMonth.from(it.date) == currentYm }
    }
    val monthIncome = remember(monthTxs) {
        monthTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    }
    val monthExpense = remember(monthTxs) {
        monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    }
    val monthNet = monthIncome - monthExpense

    val expenseByCategory = remember(monthTxs) {
        monthTxs.filter { it.type == TxType.EXPENSE }
            .groupBy { it.categoryId }
            .map { (categoryId, txs) -> categoryId to txs.sumOf { it.amount } }
            .sortedByDescending { it.second }
    }

    // Entrance animations: balance counts up, donut sweeps in. They run
    // only on the first Home visit of the process; returning to the tab
    // (which recreates this composition) shows final values instantly.
    // Scrolling never replayed them because this state lives above the
    // LazyColumn, unlike the per-item staggerIn sections.
    val animateEntrance = remember {
        EntranceAnimationSession.claimOnce("home-entrance")
    }
    var entered by remember { mutableStateOf(!animateEntrance) }
    LaunchedEffect(Unit) { entered = true }
    val animatedBalance by animateFloatAsState(
        targetValue = if (entered) snap.totalBalance.toFloat() else 0f,
        animationSpec = tween(350),
        label = "balanceCountUp"
    )
    // Float loses precision on large balances; snap to the exact total
    // once the animation lands on its target.
    val shownBalance =
        if (animatedBalance == snap.totalBalance.toFloat()) snap.totalBalance
        else animatedBalance.toLong()
    val donutProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(400),
        label = "donutSweep"
    )

    val greeting = when (LocalTime.now().hour) {
        in 4..10 -> s.greetingMorning
        in 11..14 -> s.greetingAfternoon
        in 15..18 -> s.greetingEvening
        else -> s.greetingNight
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.staggerIn(0),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarCircle(snap.userName, size = 52, avatar = snap.avatar)
                Spacer(Modifier.width(12.dp))
                // One-line greeting with the name bold, date below.
                // The column keeps the avatar's 52.dp height with the
                // greeting pinned to the avatar's top edge, but the
                // date sits just under the greeting (5.dp gap) rather
                // than flush with the avatar's bottom edge.
                Column(
                    modifier = Modifier.weight(1f).height(52.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        buildAnnotatedString {
                            // Arabic: Arabic comma + bidi-isolated name so
                            // "ليلة سعيدة، Karina" orders/punctuates right.
                            if (s.language.isRtl) {
                                append("$greeting\u060C \u2068")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                    append(snap.userName)
                                }
                                append("\u2069")
                            } else {
                                append("$greeting, ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                    append(snap.userName)
                                }
                            }
                        },
                        color = p.textPrimary,
                        fontSize = 20.sp, lineHeight = 24.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        formatWeekdayDate(LocalDate.now(), s.locale),
                        color = p.textSecondary, fontSize = 13.sp, lineHeight = 17.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                // Bell only exists while the daily reminder is active;
                // tapping it opens the reminder settings in Profile.
                if (snap.reminderEnabled) {
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .glassTint(p.primary, RoundedCornerShape(50), strength = 0.35f, flat = p.surface)
                            .then(if (p.glassEnabled) Modifier else Modifier.border(1.dp, p.border, CircleShape))
                            .clickable { onOpenReminder() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Bell,
                            contentDescription = s.reminderTitle,
                            tint = if (p.glassEnabled) p.primary else p.textSecondary, modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .staggerIn(1)
                    .fillMaxWidth()
                    .shadow(
                        16.dp, RoundedCornerShape(28.dp),
                        ambientColor = if (p.glassEnabled) snap.balanceCardTheme.colors.last() else Color.Black,
                        spotColor = if (p.glassEnabled) snap.balanceCardTheme.colors.last() else Color.Black
                    )
                    .clip(RoundedCornerShape(28.dp))
                    // Gradient stays as fallback (also when the custom
                    // wallpaper file is missing, e.g. after a restore).
                    .background(snap.balanceCardTheme.brush)
                    .then(
                        if (p.glassEnabled || cardWallpaper != null) Modifier.border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            ),
                            RoundedCornerShape(28.dp)
                        ) else Modifier
                    )
                                ) {
                if (cardWallpaper != null) {
                    Image(
                        bitmap = cardWallpaper,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    // Dark transparent gradient overlay so white text
                    // and glass pills stay readable on any photo.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.42f),
                                        Color.Black.copy(alpha = 0.18f),
                                        Color.Black.copy(alpha = 0.52f)
                                    )
                                )
                            )
                    )
                }
                // Bubble/orb accents + sheen, public style: flat
                // white circles, clearly visible. Gradient Effect
                // toggle off = clean card (helpers draw nothing).
                GradientSheen()
                // Decoration is anchored to the physical right (art
                // bottom-right); in Arabic RTL the label moves to the
                // right/start side, so mirror decoration to the left
                // to keep it clear of the text.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            scaleX = if (s.language.isRtl) -1f else 1f
                        }
                ) {
                    GradientBubble(size = 170, x = 152, y = -48, alpha = if (p.glassEnabled) 0.14f else 0.10f)
                    GradientBubble(size = 110, x = 232, y = 82, alpha = if (p.glassEnabled) 0.11f else 0.08f)
                    if (p.glassEnabled) GradientBubble(size = 56, x = 36, y = 118, alpha = 0.10f)
                    // Illustrated themes draw their artwork over the
                    // bubbles, behind the text; always shown, even
                    // with the Gradient Effect off. Other themes
                    // draw nothing, keeping the flat public look.
                    CardThemeArt(
                        snap.balanceCardTheme,
                        Modifier.matchParentSize()
                    )
                }
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            s.totalBalance, color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp, fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .glassOnGradient(RoundedCornerShape(50))
                                .clickable {
                                    controller.store.setMeta(
                                        "hide_balance_default",
                                        if (hideBalance) "0" else "1"
                                    )
                                    controller.reload()
                                }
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
                                .glassOnGradient(RoundedCornerShape(50))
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
                        if (hideBalance) "Rp ••••••••" else formatRupiah(shownBalance),
                        color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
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
                        Text(
                            netText, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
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
            AppCard(modifier = Modifier.staggerIn(2)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    HomeQuickAction(AppIcons.ArrowUpCircle, s.expense, p.dangerSoft, p.danger, Modifier.weight(1f)) { onAddTx(TxType.EXPENSE) }
                    HomeQuickAction(AppIcons.ArrowDownCircle, s.income, p.successSoft, p.success, Modifier.weight(1f)) { onAddTx(TxType.INCOME) }
                    HomeQuickAction(AppIcons.Swap, s.transfer, p.lavender, p.primary, Modifier.weight(1f)) { onTransfer() }
                    HomeQuickAction(AppIcons.Pie, s.budget, p.warningSoft, p.warning, Modifier.weight(1f)) { onOpenBudget() }
                }
            }
        }
        nearestBill(snap.bills)?.let { bill ->
            item {
                Box(modifier = Modifier.staggerIn(3)) {
                    NearestBillCard(
                        bill = bill,
                        walletName = snap.wallet(bill.walletId)?.name,
                        onClick = onOpenBills
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.staggerIn(3)) {
                SectionTitle(s.myWallets, s.addPlus, actionPlus = true) { showAddWallet = true }
                Spacer(Modifier.height(12.dp))
                if (snap.wallets.isEmpty()) {
                    AppCard {
                        EmptyState(
                            AppIcons.Wallet, s.noWallets, s.addFirstWallet,
                            ctaText = s.addWalletPlus, ctaPlus = true
                        ) { showAddWallet = true }
                    }
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        snap.wallets.forEachIndexed { index, wallet ->
                            val cardSource = remember(wallet.id) { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .pressScale(cardSource)
                                    .width(208.dp)
                                    .shadow(8.dp, RoundedCornerShape(24.dp))
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(WalletGradients[index % WalletGradients.size])
                                    .clickable(
                                        interactionSource = cardSource, indication = null
                                    ) { walletDialog = wallet }
                                    .padding(18.dp)
                            ) {
                                GradientBubble(size = 90, x = 120, y = -40, alpha = if (p.glassEnabled) 0.16f else 0.12f)
                                if (p.glassEnabled) GradientBubble(size = 44, x = 150, y = 52, alpha = 0.12f)
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .glassOnGradient(RoundedCornerShape(50), publicAlpha = 0.24f),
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
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        s.balance,
                                        color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp
                                    )
                                    Text(
                                        if (hideBalance) "Rp ••••••"
                                        else formatMoney(snap.walletBalance(wallet.id), wallet.currency),
                                        color = Color.White, fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(128.dp)
                                .glassTint(p.primary, RoundedCornerShape(24.dp), strength = 0.35f, flat = p.surface)
                                .then(if (p.glassEnabled) Modifier else Modifier.border(1.dp, p.border, RoundedCornerShape(24.dp)))
                                .clickable { showAddWallet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .requiredSize(44.dp)
                                        .clip(CircleShape)
                                        .background(p.lavender),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Plus,
                                        contentDescription = null,
                                        tint = p.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(s.add, color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item {
            AppCard(modifier = Modifier.staggerIn(4)) {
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
                            // Scale slices by the sweep progress and pad
                            // with a track-colored remainder so the total
                            // (and therefore the sweep) stays proportional.
                            val scaledSlices = expenseByCategory.map { (categoryId, total) ->
                                (total * donutProgress).toLong() to categoryColor(categoryId)
                            }
                            val remainder = (monthExpense -
                                scaledSlices.sumOf { it.first }).coerceAtLeast(0L)
                            DonutChart(
                                slices = scaledSlices + (remainder to p.track)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                DonutCenterAmount(
                                    amount = monthExpense,
                                    hidden = hideBalance,
                                    english = s.language != AppLanguage.ID && s.language != AppLanguage.JV,
                                    donutSizeDp = 150,
                                    color = p.textPrimary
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
                                            fontSize = 11.sp, color = p.textSecondary,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "$percent%", fontSize = 13.sp, color = p.textPrimary,
                                        fontWeight = FontWeight.Bold, maxLines = 1,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.widthIn(min = 42.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val reportSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .staggerIn(5)
                    .pressScale(reportSource)
                    .fillMaxWidth()
                    .glassPanel()
                    .clickable(
                        interactionSource = reportSource, indication = null
                    ) { onOpenReport() }
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SoftIconCircle(AppIcons.Chart, p.surface, size = 48)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.reportCardTitle, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 15.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.reportCardSubtitle,
                            color = p.textSecondary, fontSize = 12.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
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
            Row(
                modifier = Modifier.fillMaxWidth().staggerIn(6),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val goalsSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(goalsSource)
                        .glassPanel()
                        .clickable(interactionSource = goalsSource, indication = null) { onOpenGoals() }
                        .padding(18.dp)
                ) {
                    Column {
                        SoftIconCircle(AppIcons.Target, p.surface, size = 44)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            s.goalsTitle, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.goalsSubtitle, color = p.textSecondary, fontSize = 11.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val scanSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(scanSource)
                        .glassPanel()
                        .clickable(interactionSource = scanSource, indication = null) { onOpenScan() }
                        .padding(18.dp)
                ) {
                    Column {
                        SoftIconCircle(ScanIcons.ScanLine, p.surface, size = 44)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            s.scanReceipt, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.scanHint, color = p.textSecondary, fontSize = 11.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        item {
            // Tantangan Hemat entry, moved here from the Budget page.
            // Deliberately symmetric with the Laporan Keuangan panel
            // above: same lavender glassPanel, 20.dp padding, 48.dp
            // surface icon circle, title/subtitle sizes, chevron and
            // press-scale feedback.
            val challengeSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .staggerIn(7)
                    .pressScale(challengeSource)
                    .fillMaxWidth()
                    .glassPanel()
                    .clickable(
                        interactionSource = challengeSource, indication = null
                    ) { onOpenChallenges() }
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SoftIconCircle(ChallengeIcons.Flame, p.surface, size = 48)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.challengesTitle, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 15.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.noChallengesHint, color = p.textSecondary, fontSize = 12.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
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
            AppCard(modifier = Modifier.staggerIn(8)) {
                SectionTitle(s.latestTransactions, s.seeAll) { onSeeAllTransactions() }
                Spacer(Modifier.height(6.dp))
                if (snap.transactions.isEmpty()) {
                    EmptyState(
                        AppIcons.Bill, s.noTransactions, s.startRecording,
                        ctaText = s.recordTransactionPlus, ctaPlus = true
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

/** Quick action with press-scale feedback (Util's QuickAction has none). */
@Composable
private fun HomeQuickAction(
    icon: ImageVector,
    label: String,
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(source)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = source, indication = null) { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.requiredSize(58.dp).clip(CircleShape).background(background),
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

@Composable
private fun BalanceMiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .glassOnGradient(RoundedCornerShape(16.dp), publicAlpha = 0.16f)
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
                fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    var currency by remember { mutableStateOf(wallet?.currency ?: "IDR") }
    var rateDigits by remember {
        mutableStateOf(
            wallet?.manualRateMilli?.takeIf { it > 0L }
                ?.let { ((it + 500L) / 1000L).toString() } ?: ""
        )
    }
    // Exact milli rate behind the whole-rupiah field, so saving without
    // touching the field keeps an online rate's precision. A manual edit
    // switches back to the typed whole-rupiah value.
    var rateMilliExact by remember { mutableStateOf(wallet?.manualRateMilli ?: 0L) }
    var rateManuallyEdited by remember { mutableStateOf(false) }
    var fetchingRateCode by remember { mutableStateOf<String?>(null) }
    var rateFetchFailed by remember { mutableStateOf(false) }

    fun pickCurrency(code: String) {
        if (code == currency) return
        currency = code
        rateManuallyEdited = false
        rateFetchFailed = false
        if (code == "IDR") {
            rateDigits = ""
            rateMilliExact = 0L
            fetchingRateCode = null
            return
        }
        val stored = storedOnlineRateMilli(controller.store, code)
        if (stored != null) {
            rateMilliExact = stored
            rateDigits = ((stored + 500L) / 1000L).toString()
            fetchingRateCode = null
            return
        }
        // No stored online rate yet: fetch just this currency code.
        rateDigits = ""
        rateMilliExact = 0L
        fetchingRateCode = code
        Thread {
            val result = runCatching { fetchOnlineRates(listOf(code)) }
            Handler(Looper.getMainLooper()).post {
                if (fetchingRateCode == code) fetchingRateCode = null
                result.onSuccess { rates ->
                    saveOnlineRates(controller.store, rates)
                    val milli = rates.ratesMilli[code]
                    // Never overwrite a rate the user typed meanwhile.
                    if (milli != null && currency == code && !rateManuallyEdited) {
                        rateMilliExact = milli
                        rateDigits = ((milli + 500L) / 1000L).toString()
                    }
                }.onFailure {
                    if (currency == code && !rateManuallyEdited) rateFetchFailed = true
                }
            }
        }.start()
    }

    fun save() {
        if (name.isBlank()) {
            error = s.walletNameEmpty
        } else {
            val initial = parseAmount(initialDigits) ?: 0L
            val rateMilli = when {
                currency == "IDR" -> 0L
                rateManuallyEdited -> (parseAmount(rateDigits) ?: 0L) * 1000L
                rateMilliExact > 0L -> rateMilliExact
                else -> (parseAmount(rateDigits) ?: 0L) * 1000L
            }
            if (wallet == null) controller.store.addWallet(
                name.trim(), icon, initial, currency, rateMilli
            )
            else controller.store.updateWallet(
                wallet.id, name.trim(), icon, initial, currency, rateMilli
            )
            controller.reload()
            onDismiss()
        }
    }

    // Bottom sheet in the same style as the language / export sheets.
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
                .padding(top = 14.dp, bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(p.lavender),
                    contentAlignment = Alignment.Center
                ) {
                    val previewVector = emojiVectorIcon(icon)
                    if (previewVector != null) {
                        Icon(
                            imageVector = previewVector,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Text(icon, fontSize = 23.sp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (wallet == null) s.addWallet else s.editWallet,
                        fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                        color = p.textPrimary, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        name.ifBlank { s.walletName } + " \u00B7 " + currency,
                        color = p.textSecondary, fontSize = 13.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextField(name, { name = it }, s.walletName)
                IconPicker(selected = icon, choices = WalletIcons) { icon = it }
                AmountField(
                    digits = initialDigits, onDigitsChange = { initialDigits = it },
                    label = s.initialBalanceNotIncome,
                    symbol = currencySymbol(currency)
                )
                Text(
                    s.currencyLabel,
                    fontWeight = FontWeight.ExtraBold, color = p.textPrimary,
                    fontSize = 15.sp
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportedCurrencies.forEach { code ->
                        ChoiceChip(code, selected = currency == code) { pickCurrency(code) }
                    }
                }
                if (currency != "IDR") {
                    AmountField(
                        digits = rateDigits,
                        onDigitsChange = {
                            rateDigits = it
                            rateManuallyEdited = true
                            rateFetchFailed = false
                        },
                        label = s.rateLabel(currency)
                    )
                    Text(
                        when {
                            fetchingRateCode == currency -> s.fetchingRate
                            rateFetchFailed -> s.rateFetchFailed
                            else -> s.rateAutoFilledHint
                        },
                        color = if (rateFetchFailed) p.danger else p.textSecondary,
                        fontSize = 13.sp, lineHeight = 18.sp
                    )
                }
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
            }
            if (wallet != null) {
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                Spacer(Modifier.height(14.dp))
                if (!confirmDelete) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(p.dangerSoft)
                            .border(
                                1.dp, p.danger.copy(alpha = 0.45f),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { confirmDelete = true }
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Trash,
                                contentDescription = null,
                                tint = p.danger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                s.deleteWallet, color = p.danger,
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
                            .border(
                                1.dp, p.danger.copy(alpha = 0.45f),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Trash,
                                contentDescription = null,
                                tint = p.danger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                s.deleteWallet, color = p.danger,
                                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            s.deleteWalletConfirm,
                            fontSize = 13.sp, lineHeight = 18.sp,
                            color = p.textPrimary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { confirmDelete = false },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text(s.cancel) }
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
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.danger
                                ),
                                modifier = Modifier.weight(1f)
                            ) { Text(s.yesDelete) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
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
                        .clickable { onDismiss() }
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        s.cancel, color = p.textPrimary,
                        fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PrimaryGradient)
                        .clickable { save() }
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        s.save, color = Color.White,
                        fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                    )
                }
            }
        }
    }
}

// ---------------- Budget ----------------

@Composable
fun BudgetScreen(controller: Controller, onClose: () -> Unit) {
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
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(p.surface)
                        .border(1.dp, p.border, CircleShape)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.ChevronLeft, contentDescription = s.back,
                        tint = p.textPrimary, modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        s.budget, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                        color = p.textPrimary, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        s.budgetLimitOf(formatMonth(currentYm, s.locale)),
                        color = p.textSecondary, fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        item {
            AppCard {
                SectionTitle(
                    s.monthlyBudget, if (totalBudget == null) s.setPlus else s.change,
                    actionPlus = totalBudget == null
                ) {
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
                    val animatedFraction by animateFloatAsState(
                        targetValue = fraction.coerceIn(0f, 1f),
                        animationSpec = tween(400),
                        label = "budgetProgress"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            // Remainder slice keeps the ring proportional
                            // to the limit while the sweep animates.
                            val shownSpent =
                                (totalBudget.limit * animatedFraction).toLong()
                            DonutChart(
                                slices = listOf(
                                    shownSpent to ringColor,
                                    (totalBudget.limit - shownSpent)
                                        .coerceAtLeast(0L) to p.track
                                ),
                                sizeDp = 124
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AutoShrinkText(
                                    text = "${(fraction * 100).toInt()}%",
                                    maxWidthDp = (124 * 0.56f).toInt(),
                                    baseFontSize = 20.sp,
                                    minFontSize = 11.sp,
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.Bold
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
                    AppProgressBar(animatedFraction, ringColor, height = 12)
                    BudgetHint(spent = totalSpent, limit = totalBudget.limit)
                }
            }
        }
        item {
            // Same structure as Budget Bulanan above: heading and its
            // "Tambah" action lives inside the card via SectionTitle,
            // so both budget sections read uniformly.
            AppCard {
                SectionTitle(s.budgetByCategory, s.addPlus, actionPlus = true) { showAddCategory = true }
                Spacer(Modifier.height(14.dp))
                if (categoryBudgets.isEmpty()) {
                    EmptyState(
                        AppIcons.Pie, s.noCategoryBudget,
                        s.categoryBudgetExample,
                        ctaText = s.addCategoryBudgetPlus, ctaPlus = true
                    ) { showAddCategory = true }
                } else {
                    categoryBudgets.forEachIndexed { index, budget ->
                        // key() keeps each row's progress animation
                        // tied to its budget when the list changes.
                        key(budget.id) {
                            val category = snap.category(budget.categoryId)
                            val spent = monthExpenses
                                .filter { it.categoryId == budget.categoryId }
                                .sumOf { it.amount }
                            val fraction = if (budget.limit > 0)
                                spent.toFloat() / budget.limit.toFloat() else 0f
                            val barColor = budgetColor(fraction, p)
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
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
                                            color = p.textSecondary, fontSize = 12.sp,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .glassTint(barColor, RoundedCornerShape(50), strength = 0.7f, flat = barColor.copy(alpha = 0.13f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            "${(fraction * 100).toInt()}%",
                                            color = barColor, fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp, maxLines = 1
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                val animatedBar by animateFloatAsState(
                                    targetValue = fraction.coerceIn(0f, 1f),
                                    animationSpec = tween(400),
                                    label = "categoryBudgetProgress"
                                )
                                AppProgressBar(animatedBar, barColor)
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
                        if (index < categoryBudgets.lastIndex) {
                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                            Spacer(Modifier.height(16.dp))
                        }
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
        // Bottom sheet in the same style as the language / wallet sheets.
        AppBottomSheet(onDismiss = { showAddCategory = false }) {
            SheetHeader(
                icon = AppIcons.Pie,
                title = s.chooseCategory,
                subtitle = s.budgetByCategory
            )
            Spacer(Modifier.height(14.dp))
            if (available.isEmpty()) {
                Text(
                    s.allCategoriesHaveBudget, color = p.textSecondary,
                    fontSize = 14.sp, lineHeight = 20.sp
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (category in available) {
                        SheetPickerCard(
                            title = s.categoryName(category.name),
                            compact = true,
                            onClick = {
                                editTarget = category.id
                                showAddCategory = false
                                showEdit = true
                            }
                        ) {
                            CategoryIcon(
                                category.icon, category.id, size = 42,
                                categoryName = category.name
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showAddCategory = false }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    s.close, color = p.textSecondary,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
            }
        }
    }

    if (showEdit) {
        val categoryId = if (editTarget == -1L) null else editTarget
        val existing = snap.budgets.firstOrNull { it.categoryId == categoryId }
        val category = categoryId?.let { snap.category(it) }
        val title = if (categoryId == null) s.monthlyBudget
        else s.budgetForCategory(s.categoryName(category?.name ?: ""))
        var digits by remember(editTarget) {
            mutableStateOf(existing?.limit?.toString() ?: "")
        }
        // Bottom sheet in the same style as the language / wallet sheets.
        AppBottomSheet(onDismiss = { showEdit = false }) {
            if (category != null) {
                SheetHeader(
                    title = title,
                    subtitle = s.limitPerMonth
                ) {
                    CategoryIcon(
                        category.icon, category.id, size = 52,
                        categoryName = category.name
                    )
                }
            } else {
                SheetHeader(
                    icon = AppIcons.Target,
                    title = title,
                    subtitle = s.budgetLimitOf(formatMonth(currentYm, s.locale))
                )
            }
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AmountField(digits, { digits = it }, s.limitPerMonth)
                Text(
                    s.clearBudgetHint,
                    color = p.textSecondary, fontSize = 13.sp, lineHeight = 18.sp
                )
            }
            Spacer(Modifier.height(16.dp))
            SheetActionButtons(
                cancelLabel = s.cancel,
                confirmLabel = s.save,
                onCancel = { showEdit = false },
                onConfirm = {
                    controller.store.setBudget(categoryId, parseAmount(digits) ?: 0L)
                    controller.reload()
                    showEdit = false
                }
            )
        }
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
        Text(
            label, color = p.textSecondary, fontSize = 12.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            value, fontWeight = FontWeight.ExtraBold, color = valueColor,
            fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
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
