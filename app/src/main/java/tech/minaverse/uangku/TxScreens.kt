package tech.minaverse.uangku

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

// ---------------- Transactions list ----------------

@Composable
fun TransactionsScreen(controller: Controller, onEditTx: (Long) -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val context = LocalContext.current
    var typeFilter by remember { mutableStateOf<TxType?>(null) }
    var monthFilter by remember { mutableStateOf<YearMonth?>(null) }
    var categoryFilter by remember { mutableStateOf<Long?>(null) }
    var search by remember { mutableStateOf("") }
    var newestFirst by remember { mutableStateOf(true) }
    var openPanel by remember { mutableStateOf<TxFilterPanel?>(null) }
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

    val months = snap.transactions.map { YearMonth.from(it.date) }.distinct().sortedDescending()
    val filtered = snap.transactions.filter { tx ->
        (typeFilter == null || tx.type == typeFilter) &&
            (monthFilter == null || YearMonth.from(tx.date) == monthFilter) &&
            (categoryFilter == null || tx.categoryId == categoryFilter) &&
            (search.isBlank() ||
                tx.description.contains(search, ignoreCase = true) ||
                (snap.category(tx.categoryId)?.name?.let {
                    it.contains(search, ignoreCase = true) ||
                        s.categoryName(it).contains(search, ignoreCase = true)
                } == true) ||
                (snap.wallet(tx.walletId)?.name?.contains(search, ignoreCase = true) == true))
    }.let { list ->
        if (newestFirst) list
        else list.sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))
    }
    val grouped = filtered.groupBy { it.date }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        s.transactions, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                        color = p.textPrimary, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        s.transactionsShown(filtered.size),
                        color = p.textSecondary, fontSize = 13.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.lavender)
                        .clickable {
                            pendingCsv = buildCsv(snap, filtered, s)
                            csvLauncher.launch("uangku-transaksi.csv")
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Download, contentDescription = null,
                            tint = p.primary, modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("CSV", color = p.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                placeholder = { Text(s.searchTransactions, color = p.textMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Search, contentDescription = null,
                        tint = p.textMuted, modifier = Modifier.size(19.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                colors = appFieldColors()
            )
        }
        item {
            // One row of three expandable filter chips (type / time /
            // category); tapping one opens its option panel below and
            // closes any other, tapping it again collapses the panel.
            // Chip labels are fixed (Tipe / Tanggal / Kategori) so the
            // three filters never all read "Semua"; the current
            // selection is shown inside the expanded panel, and a
            // non-default selection gets the gradient look.
            Column(
                modifier = Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TxFilterChip(
                        label = s.filterType,
                        icon = AppIcons.List,
                        active = typeFilter != null,
                        expanded = openPanel == TxFilterPanel.TYPE,
                        modifier = Modifier.weight(1f)
                    ) {
                        openPanel =
                            if (openPanel == TxFilterPanel.TYPE) null else TxFilterPanel.TYPE
                    }
                    TxFilterChip(
                        label = s.filterDate,
                        icon = AppIcons.Calendar,
                        active = monthFilter != null || !newestFirst,
                        expanded = openPanel == TxFilterPanel.TIME,
                        modifier = Modifier.weight(1f)
                    ) {
                        openPanel =
                            if (openPanel == TxFilterPanel.TIME) null else TxFilterPanel.TIME
                    }
                    TxFilterChip(
                        label = s.category,
                        icon = AppIcons.Tag,
                        active = categoryFilter != null,
                        expanded = openPanel == TxFilterPanel.CATEGORY,
                        modifier = Modifier.weight(1f)
                    ) {
                        openPanel = if (openPanel == TxFilterPanel.CATEGORY) null
                        else TxFilterPanel.CATEGORY
                    }
                }
                val panel = openPanel
                if (panel != null) {
                    AppCard {
                        key(panel) {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 340.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                when (panel) {
                                    TxFilterPanel.TYPE -> {
                                        TxFilterOption(
                                            s.all, typeFilter == null,
                                            AppIcons.List, p.primary
                                        ) { typeFilter = null }
                                        HorizontalDivider(color = p.divider)
                                        TxFilterOption(
                                            s.income, typeFilter == TxType.INCOME,
                                            AppIcons.ArrowDownCircle, p.success
                                        ) { typeFilter = TxType.INCOME }
                                        HorizontalDivider(color = p.divider)
                                        TxFilterOption(
                                            s.expense, typeFilter == TxType.EXPENSE,
                                            AppIcons.ArrowUpCircle, p.danger
                                        ) { typeFilter = TxType.EXPENSE }
                                        HorizontalDivider(color = p.divider)
                                        TxFilterOption(
                                            s.transfer, typeFilter == TxType.TRANSFER,
                                            AppIcons.Swap, p.primary
                                        ) { typeFilter = TxType.TRANSFER }
                                    }
                                    TxFilterPanel.TIME -> {
                                        TxFilterOption(
                                            s.allMonths, monthFilter == null,
                                            AppIcons.Calendar, p.primary
                                        ) { monthFilter = null }
                                        for (ym in months) {
                                            HorizontalDivider(color = p.divider)
                                            TxFilterOption(
                                                formatMonth(ym, s.locale),
                                                monthFilter == ym,
                                                AppIcons.Calendar, p.primary
                                            ) { monthFilter = ym }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        HorizontalDivider(color = p.divider)
                                        TxFilterOption(
                                            s.newest, newestFirst,
                                            AppIcons.List, p.primary
                                        ) { newestFirst = true }
                                        HorizontalDivider(color = p.divider)
                                        TxFilterOption(
                                            s.oldest, !newestFirst,
                                            AppIcons.List, p.primary
                                        ) { newestFirst = false }
                                    }
                                    TxFilterPanel.CATEGORY -> {
                                        TxFilterOption(
                                            s.allCategories, categoryFilter == null,
                                            AppIcons.Tag, p.primary
                                        ) { categoryFilter = null }
                                        for (category in snap.categories.filter { !it.hidden }) {
                                            HorizontalDivider(color = p.divider)
                                            TxFilterOption(
                                                s.categoryName(category.name),
                                                categoryFilter == category.id,
                                                categoryVectorIcon(category.name)
                                                    ?: emojiVectorIcon(category.icon)
                                                    ?: AppIcons.Tag,
                                                categoryColor(category.id)
                                            ) { categoryFilter = category.id }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        AppIcons.Inbox, s.noTransactionsFound,
                        s.adjustFilterHint
                    )
                }
            }
        } else {
            for ((date, txs) in grouped) {
                val dayNet = txs.sumOf {
                    when (it.type) {
                        TxType.INCOME -> it.amount
                        TxType.EXPENSE -> -it.amount
                        TxType.TRANSFER -> 0L
                    }
                }
                item(key = "day-$date") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            dayLabel(date, s), fontWeight = FontWeight.Bold,
                            color = p.textPrimary, fontSize = 15.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (dayNet >= 0) p.successSoft else p.dangerSoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                (if (dayNet >= 0) "+" else "-") + formatRupiah(kotlin.math.abs(dayNet)),
                                color = if (dayNet >= 0) p.success else p.danger,
                                fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                item(key = "card-$date") {
                    AppCard {
                        txs.forEachIndexed { index, tx ->
                            TxRow(snap, tx) { onEditTx(tx.id) }
                            if (index < txs.lastIndex) {
                                HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Which transaction filter panel is expanded (at most one). */
private enum class TxFilterPanel { TYPE, TIME, CATEGORY }

/**
 * Expandable filter chip, styled like [ChoiceChip]: gradient with
 * white text when a non-default filter is active, otherwise the
 * glassTint/lavender flat look (Gradient OFF = public flat chip).
 * The chevron flips while its panel is open; an open but inactive
 * chip also gets a primary outline so the open state reads clearly.
 */
@Composable
private fun TxFilterChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (active) Modifier.background(PrimaryGradient)
                    .border(1.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(50))
                else Modifier.glassTint(
                    p.primary, RoundedCornerShape(50), strength = 0.45f, flat = p.lavender
                )
            )
            .then(
                if (expanded && !active) Modifier.border(1.dp, p.primary, RoundedCornerShape(50))
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon, contentDescription = null,
                tint = if (active) Color.White else p.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label, color = if (active) Color.White else p.textPrimary,
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = AppIcons.ChevronDown, contentDescription = null,
                tint = if (active) Color.White else p.textSecondary,
                modifier = Modifier.size(15.dp).rotate(if (expanded) 180f else 0f)
            )
        }
    }
}

/**
 * One option row inside an expanded filter panel. The selected
 * option carries a gradient circle with a white check; unselected
 * options show a hollow circle so the single-choice list reads at
 * a glance. Panel surface itself is [AppCard], so Gradient OFF
 * stays the public flat card and ON gets the liquid-glass card.
 */
@Composable
private fun TxFilterOption(
    label: String,
    selected: Boolean,
    icon: ImageVector?,
    iconTint: Color,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon, contentDescription = null,
                tint = iconTint, modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            label, color = p.textPrimary, fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.background(PrimaryGradient)
                        .border(1.dp, Color.White.copy(alpha = 0.40f), CircleShape)
                    else Modifier.border(
                        1.5.dp, p.textMuted.copy(alpha = 0.55f), CircleShape
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

private fun buildCsv(snap: Snapshot, txs: List<Tx>, s: AppStrings): String {
    val sb = StringBuilder()
    sb.append(s.csvHeader)
    for (tx in txs) {
        fun esc(value: String) = "\"" + value.replace("\"", "\"\"") + "\""
        val jenis = when (tx.type) {
            TxType.INCOME -> s.income
            TxType.EXPENSE -> s.expense
            TxType.TRANSFER -> s.transfer
        }
        sb.append(tx.date.toString()).append(',')
            .append(esc(jenis)).append(',')
            .append(esc(snap.category(tx.categoryId)?.name?.let { s.categoryName(it) } ?: "")).append(',')
            .append(esc(snap.wallet(tx.walletId)?.name ?: "")).append(',')
            .append(esc(tx.toWalletId?.let { snap.wallet(it)?.name } ?: "")).append(',')
            .append(esc(tx.description)).append(',')
            .append(tx.amount.toString()).append('\n')
    }
    return sb.toString()
}

// ---------------- Add / edit transaction ----------------

class EntryState(initialType: TxType, walletId: Long) {
    var type by mutableStateOf(initialType)
    var digits by mutableStateOf("")
    var description by mutableStateOf("")
    var categoryId by mutableStateOf<Long?>(null)
    var walletId by mutableStateOf(walletId)
    var date by mutableStateOf(LocalDate.now())
    var recurring by mutableStateOf(false)
}

@Composable
fun AddTransactionScreen(
    controller: Controller,
    initialType: TxType,
    onClose: () -> Unit,
    onTransfer: () -> Unit,
    prefillAmount: Long = 0L,
    prefillDescription: String = ""
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val entries = remember {
        mutableStateListOf(
            EntryState(initialType, snap.wallets.firstOrNull()?.id ?: -1L).apply {
                if (prefillAmount > 0) digits = prefillAmount.toString()
                if (prefillDescription.isNotBlank()) description = prefillDescription
            }
        )
    }
    var error by remember { mutableStateOf<String?>(null) }
    val total = entries.sumOf { parseAmount(it.digits) ?: 0L }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(s.addTransaction, onClose)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(s.transfer, false, icon = AppIcons.Swap) { onTransfer() }
            }
            entries.forEachIndexed { index, entry ->
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            s.transactionNumber(index + 1), fontWeight = FontWeight.Bold,
                            color = p.textPrimary, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (entries.size > 1) {
                            TextButton(onClick = { entries.removeAt(index) }) {
                                Text(s.delete, color = p.danger)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    EntryForm(controller, entry, showRecurring = true)
                }
            }
            OutlinedButton(
                onClick = {
                    entries.add(
                        EntryState(
                            entries.last().type,
                            snap.wallets.firstOrNull()?.id ?: -1L
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) { PlusLabel(s.addTransactionPlus, fontWeight = FontWeight.Bold) }
            if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
        }
        Column(modifier = Modifier.padding(20.dp)) {
            GradientButton(
                text = if (total > 0) s.saveAmount(formatRupiah(total)) else s.save,
                onClick = {
                    val invalid = entries.firstOrNull { entry ->
                        (parseAmount(entry.digits) ?: 0L) <= 0L ||
                            entry.categoryId == null || entry.walletId == -1L
                    }
                    if (invalid != null) {
                        error = s.completeAllTransactions
                    } else {
                        for (entry in entries) {
                            controller.store.addTransaction(
                                type = entry.type,
                                amount = parseAmount(entry.digits) ?: 0L,
                                categoryId = entry.categoryId,
                                walletId = entry.walletId,
                                toWalletId = null,
                                description = entry.description.trim(),
                                date = entry.date,
                                recurringMonthly = entry.recurring
                            )
                        }
                        controller.reload()
                        onClose()
                    }
                }
            )
        }
    }
}

@Composable
fun EditTransactionScreen(controller: Controller, txId: Long, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val tx = snap.transactions.firstOrNull { it.id == txId }
    if (tx == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(s.editTransaction, onClose)
            EmptyState(AppIcons.Inbox, s.transactionNotFound, s.maybeDeleted)
        }
        return
    }
    if (tx.type == TxType.TRANSFER) {
        TransferForm(controller, existing = tx, onClose = onClose)
        return
    }
    val entry = remember(txId) {
        EntryState(tx.type, tx.walletId).apply {
            digits = tx.amount.toString()
            description = tx.description
            categoryId = tx.categoryId
            date = tx.date
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(s.editTransaction, onClose)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppCard { EntryForm(controller, entry, showRecurring = false) }
            if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
            if (!confirmDelete) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Trash, contentDescription = null,
                        tint = p.danger, modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(s.deleteTransaction, color = p.danger)
                }
            } else {
                AppCard {
                    Text(s.deleteTransactionConfirm, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmDelete = false }) { Text(s.cancel) }
                        Button(
                            onClick = {
                                controller.store.deleteTransaction(tx.id)
                                controller.reload()
                                onClose()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                        ) { Text(s.yesDelete) }
                    }
                }
            }
        }
        Column(modifier = Modifier.padding(20.dp)) {
            GradientButton(
                text = s.saveChanges,
                onClick = {
                    val amount = parseAmount(entry.digits) ?: 0L
                    if (amount <= 0L || entry.categoryId == null || entry.walletId == -1L) {
                        error = s.completeTransaction
                    } else {
                        controller.store.updateTransaction(
                            id = tx.id, type = entry.type, amount = amount,
                            categoryId = entry.categoryId, walletId = entry.walletId,
                            toWalletId = null, description = entry.description.trim(),
                            date = entry.date
                        )
                        controller.reload()
                        onClose()
                    }
                }
            )
        }
    }
}

@Composable
fun ScreenHeader(title: String, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(p.surface)
                .border(1.dp, p.border, CircleShape)
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.ChevronLeft, contentDescription = s.back,
                tint = p.textPrimary, modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            title, fontSize = 21.sp, fontWeight = FontWeight.Bold,
            color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryForm(controller: Controller, entry: EntryState, showRecurring: Boolean) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var showCalculator by remember { mutableStateOf(false) }
    var categorySearch by remember { mutableStateOf("") }
    var showNewCategory by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Wallet first: choosing where the money moves comes before
        // amount, description and category.
        Text(s.chooseWallet, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 14.sp)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (wallet in snap.wallets) {
                ChoiceChip(
                    wallet.name, entry.walletId == wallet.id,
                    icon = emojiVectorIcon(wallet.icon) ?: AppIcons.Wallet
                ) {
                    entry.walletId = wallet.id
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(p.lavender)
                .padding(5.dp)
        ) {
            TypeToggle(s.expense, entry.type == TxType.EXPENSE, p.danger, Modifier.weight(1f)) {
                entry.type = TxType.EXPENSE
                entry.categoryId = null
            }
            TypeToggle(s.income, entry.type == TxType.INCOME, p.success, Modifier.weight(1f)) {
                entry.type = TxType.INCOME
                entry.categoryId = null
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (entry.type == TxType.EXPENSE) s.expenseAmount else s.incomeAmount,
                color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                formatRupiah(parseAmount(entry.digits) ?: 0L),
                fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = if (entry.type == TxType.EXPENSE) p.danger else p.success,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                AmountField(entry.digits, { entry.digits = it }, s.amount)
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.lavender)
                    .clickable { showCalculator = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Calculator, contentDescription = s.calculator,
                    tint = p.primary, modifier = Modifier.size(26.dp)
                )
            }
        }
        AppTextField(entry.description, { entry.description = it }, s.descriptionOptional)
        Text(s.category, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 14.sp)
        OutlinedTextField(
            value = categorySearch, onValueChange = { categorySearch = it },
            placeholder = { Text(s.searchCategory, color = p.textMuted) }, singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = AppIcons.Search, contentDescription = null,
                    tint = p.textMuted, modifier = Modifier.size(19.dp)
                )
            },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = appFieldColors()
        )
        val categories = snap.categories.filter { category ->
            category.type == entry.type && !category.hidden &&
                (categorySearch.isBlank() ||
                    category.name.contains(categorySearch, ignoreCase = true) ||
                    s.categoryName(category.name).contains(categorySearch, ignoreCase = true))
        }
        if (categories.isEmpty()) {
            Text(s.noMatchingCategory, color = p.textSecondary, fontSize = 13.sp)
        }
        CategoryPickerGrid(
            categories = categories,
            selectedId = entry.categoryId,
            onSelect = { entry.categoryId = it },
            onNewCategory = { showNewCategory = true }
        )
        DateField(entry.date) { entry.date = it }
        if (showRecurring) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(p.surfaceVariant)
                    .border(1.dp, p.border, RoundedCornerShape(20.dp))
                    .clickable { entry.recurring = !entry.recurring }
                    .padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .requiredSize(48.dp)
                        .clip(CircleShape)
                        .background(p.lavender),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Repeat, contentDescription = null,
                        tint = p.primary, modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        s.recurringMonthly,
                        color = p.textPrimary, fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        s.recurringMonthlyHint,
                        color = p.textSecondary, fontSize = 12.5.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                GradientSwitch(
                    checked = entry.recurring,
                    onCheckedChange = { entry.recurring = it }
                )
            }
        }
    }

    if (showCalculator) {
        CalculatorDialog(
            onDismiss = { showCalculator = false },
            onResult = { value ->
                entry.digits = value.toString()
                showCalculator = false
            }
        )
    }
    if (showNewCategory) {
        NewCategoryDialog(
            controller = controller,
            type = entry.type,
            onDismiss = { showNewCategory = false },
            onCreated = { id ->
                entry.categoryId = id
                showNewCategory = false
            }
        )
    }
}

/**
 * Gradient switch for the recurring card: PrimaryGradient track when on,
 * lavenderDeep when off, white knob sliding toward the end edge (mirrors
 * in RTL). Material Switch cannot paint a gradient track.
 */
@Composable
private fun GradientSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        label = "recurringSwitchKnob"
    )
    Box(
        modifier = Modifier
            .requiredSize(width = 54.dp, height = 32.dp)
            .clip(RoundedCornerShape(99.dp))
            .then(
                if (checked) Modifier.background(PrimaryGradient)
                else Modifier.background(p.lavenderDeep)
            )
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = if (rtl) -knobOffset else knobOffset)
                .requiredSize(24.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Category tiles for the transaction form (add/edit share EntryForm):
 * original compact tile metrics, with a dashed "new category" tile as
 * the last grid item instead of the old text link.
 */
@Composable
private fun CategoryPickerGrid(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    onNewCategory: () -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val tileShape = RoundedCornerShape(16.dp)
    // Null slot = the dashed new-category tile, always last.
    val slots: List<Category?> = categories + listOf(null)
    // Fixed tile width so a partial last row (often just the dashed
    // new-category tile) centers at the same tile size instead of
    // stretching or hugging the start edge.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val tileWidth = (maxWidth - 24.dp) / 4
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (rowSlots in slots.chunked(4)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(
                    8.dp, Alignment.CenterHorizontally
                )
            ) {
                for (category in rowSlots) {
                    if (category == null) {
                        val dashColor = p.primary.copy(alpha = 0.55f)
                        Column(
                            modifier = Modifier
                                .width(tileWidth)
                                .fillMaxHeight()
                                .clip(tileShape)
                                .drawBehind {
                                    drawRoundRect(
                                        color = dashColor,
                                        cornerRadius = CornerRadius(16.dp.toPx()),
                                        style = Stroke(
                                            width = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(
                                                floatArrayOf(7.dp.toPx(), 5.dp.toPx())
                                            )
                                        )
                                    )
                                }
                                .clickable { onNewCategory() }
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Plus,
                                contentDescription = s.newCategoryPlus,
                                tint = p.primary, modifier = Modifier.size(27.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                s.newCategoryShort, fontSize = 11.sp,
                                lineHeight = 13.sp,
                                color = p.primary, fontWeight = FontWeight.Bold,
                                maxLines = 2, softWrap = true,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        val selected = selectedId == category.id
                        Column(
                            modifier = Modifier
                                .width(tileWidth)
                                .fillMaxHeight()
                                .clip(tileShape)
                                .background(if (selected) p.lavender else p.bg)
                                .then(
                                    if (selected) Modifier.border(
                                        2.dp, p.primary, tileShape
                                    ) else Modifier.border(
                                        1.dp, p.border, tileShape
                                    )
                                )
                                .clickable { onSelect(category.id) }
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val categoryVector = categoryVectorIcon(category.name)
                                ?: emojiVectorIcon(category.icon)
                            if (categoryVector != null) {
                                Icon(
                                    imageVector = categoryVector,
                                    contentDescription = null,
                                    tint = categoryColor(category.id),
                                    modifier = Modifier.size(27.dp)
                                )
                            } else {
                                // Custom category: keep the user's stored emoji.
                                Text(category.icon, fontSize = 24.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                s.categoryName(category.name), fontSize = 11.sp,
                                lineHeight = 13.sp,
                                color = p.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 2, softWrap = true,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun TypeToggle(
    label: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) color else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            color = if (selected) Color.White else p.textSecondary
        )
    }
}

@Composable
fun DateField(date: LocalDate, onDateChange: (LocalDate) -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var showPicker by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(p.surface)
            .border(1.dp, p.border, RoundedCornerShape(16.dp))
            .clickable { showPicker = true }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.Calendar, contentDescription = null,
                tint = p.primary, modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                formatDate(date, s.locale), color = p.textPrimary,
                fontWeight = FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = AppIcons.ChevronRight, contentDescription = null,
                tint = p.textMuted, modifier = Modifier.size(20.dp)
            )
        }
    }
    if (showPicker) {
        DatePickerSheet(
            title = s.pickDate,
            initialDate = date,
            fallbackDate = date,
            showQuickChips = true,
            onDismiss = { showPicker = false },
            onSelect = { picked ->
                picked?.let { onDateChange(it) }
                showPicker = false
            }
        )
    }
}

@Composable
fun NewCategoryDialog(
    controller: Controller,
    type: TxType,
    onDismiss: () -> Unit,
    onCreated: (Long) -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("📦") }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        if (name.isBlank()) {
            error = s.categoryNameEmpty
        } else {
            val id = controller.store.addCategory(name.trim(), icon, type)
            controller.reload()
            onCreated(id)
        }
    }

    // Bottom sheet in the same style as the language / wallet sheets.
    AppBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (type == TxType.INCOME) s.newIncomeCategory
            else s.newExpenseCategory,
            subtitle = name.ifBlank { s.categoryName }
        ) {
            val previewVector = emojiVectorIcon(icon)
            if (previewVector != null) {
                Icon(
                    imageVector = previewVector, contentDescription = null,
                    tint = p.primary, modifier = Modifier.size(26.dp)
                )
            } else {
                Text(icon, fontSize = 23.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppTextField(name, { name = it }, s.categoryName)
            for (rowIcons in CategoryIconChoices.chunked(5)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (choice in rowIcons) {
                        // weight(1f) cell so the 5 circles spread across
                        // the full sheet width instead of clustering left.
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                        Box(
                            modifier = Modifier
                                .requiredSize(52.dp)
                                .clip(CircleShape)
                                .background(
                                    if (choice == icon) p.lavenderDeep else p.track
                                )
                                .then(
                                    if (choice == icon) {
                                        Modifier.border(2.dp, p.primary, CircleShape)
                                    } else Modifier
                                )
                                .clickable { icon = choice },
                            contentAlignment = Alignment.Center
                        ) {
                            val choiceVector = emojiVectorIcon(choice)
                            if (choiceVector != null) {
                                Icon(
                                    imageVector = choiceVector, contentDescription = null,
                                    tint = p.primary, modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text(choice, fontSize = 21.sp)
                            }
                        }
                        }
                    }
                    repeat(5 - rowIcons.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        SheetActionButtons(
            cancelLabel = s.cancel,
            confirmLabel = s.save,
            onCancel = onDismiss,
            onConfirm = { save() }
        )
    }
}

@Composable
private fun CalculatorDialog(onDismiss: () -> Unit, onResult: (Long) -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var expression by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val keys = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("0", "000", "⌫", "+"),
        listOf("(", ")", "C", "=")
    )

    // Bottom sheet in the same style as the language / wallet sheets.
    AppBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            icon = AppIcons.Calculator,
            title = s.calculator,
            subtitle = s.calculatorExample
        )
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = expression, onValueChange = { expression = it },
                label = { Text(s.calculatorExample) }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = appFieldColors()
            )
            val preview = evalExpression(expression)
            Text(
                if (preview != null) "= ${formatRupiah(kotlin.math.round(preview).toLong())}"
                else " ",
                color = p.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
            )
            for (rowKeys in keys) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (key in rowKeys) {
                        val isOperator = key in listOf("÷", "×", "-", "+", "=", "C", "⌫")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        key == "=" -> PrimaryIndigo
                                        isOperator -> p.lavender
                                        else -> p.bg
                                    }
                                )
                                .clickable {
                                    error = null
                                    when (key) {
                                        "C" -> expression = ""
                                        "⌫" -> expression = expression.dropLast(1)
                                        "=" -> {
                                            val value = evalExpression(expression)
                                            if (value == null) error = s.invalidCalculation
                                            else expression =
                                                kotlin.math.round(value).toLong().toString()
                                        }
                                        else -> expression += key
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (key == "⌫") {
                                Icon(
                                    imageVector = AppIcons.Backspace,
                                    contentDescription = s.delete,
                                    tint = p.primary, modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    key, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                    color = when {
                                        key == "=" -> Color.White
                                        isOperator -> p.primary
                                        else -> p.textPrimary
                                    }
                                )
                            }
                        }
                    }
                }
            }
            if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        SheetActionButtons(
            cancelLabel = s.cancel,
            confirmLabel = s.use,
            onCancel = onDismiss,
            onConfirm = {
                val value = evalExpression(expression)
                if (value == null || value <= 0) error = s.invalidCalculation
                else onResult(kotlin.math.round(value).toLong())
            }
        )
    }
}

// ---------------- Transfer ----------------

@Composable
fun TransferScreen(controller: Controller, onClose: () -> Unit) {
    TransferForm(controller, existing = null, onClose = onClose)
}

@Composable
private fun TransferForm(controller: Controller, existing: Tx?, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var fromId by remember { mutableStateOf(existing?.walletId ?: snap.wallets.firstOrNull()?.id ?: -1L) }
    var toId by remember {
        mutableStateOf(
            existing?.toWalletId
                ?: snap.wallets.firstOrNull { it.id != fromId }?.id
                ?: -1L
        )
    }
    var digits by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(if (existing == null) s.transfer else s.editTransfer, onClose)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (snap.wallets.size < 2) {
                AppCard {
                    EmptyState(
                        AppIcons.Wallet, s.needTwoWallets,
                        s.addAnotherWalletHint
                    )
                }
            } else {
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(s.fromWallet, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (wallet in snap.wallets) {
                                ChoiceChip(
                                    wallet.name, fromId == wallet.id,
                                    icon = emojiVectorIcon(wallet.icon) ?: AppIcons.Wallet
                                ) {
                                    fromId = wallet.id
                                }
                            }
                        }
                        Text(s.toWallet, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (wallet in snap.wallets) {
                                ChoiceChip(
                                    wallet.name, toId == wallet.id,
                                    icon = emojiVectorIcon(wallet.icon) ?: AppIcons.Wallet
                                ) {
                                    toId = wallet.id
                                }
                            }
                        }
                        AmountField(digits, { digits = it }, s.amount)
                        AppTextField(description, { description = it }, s.descriptionOptional)
                        DateField(date) { date = it }
                        Text(
                            s.transferNote,
                            color = p.textSecondary, fontSize = 12.sp
                        )
                    }
                }
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
                if (existing != null) {
                    if (!confirmDelete) {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Trash, contentDescription = null,
                                tint = p.danger, modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(s.delete, color = p.danger)
                        }
                    } else {
                        AppCard {
                            Text(s.deleteTransferConfirm, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { confirmDelete = false }) { Text(s.cancel) }
                                Button(
                                    onClick = {
                                        controller.store.deleteTransaction(existing.id)
                                        controller.reload()
                                        onClose()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                                ) { Text(s.yesDelete) }
                            }
                        }
                    }
                }
            }
        }
        if (snap.wallets.size >= 2) {
            Column(modifier = Modifier.padding(20.dp)) {
                GradientButton(
                    text = s.saveTransfer,
                    onClick = {
                        val amount = parseAmount(digits) ?: 0L
                        when {
                            amount <= 0L -> error = s.fillAmountFirst
                            fromId == -1L || toId == -1L -> error = s.chooseWallets
                            fromId == toId -> error = s.walletsMustDiffer
                            else -> {
                                if (existing == null) {
                                    controller.store.addTransaction(
                                        type = TxType.TRANSFER, amount = amount, categoryId = null,
                                        walletId = fromId, toWalletId = toId,
                                        description = description.trim(), date = date,
                                        recurringMonthly = false
                                    )
                                } else {
                                    controller.store.updateTransaction(
                                        id = existing.id, type = TxType.TRANSFER, amount = amount,
                                        categoryId = null, walletId = fromId, toWalletId = toId,
                                        description = description.trim(), date = date
                                    )
                                }
                                controller.reload()
                                onClose()
                            }
                        }
                    }
                )
            }
        }
    }
}
