package tech.minaverse.uangku

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

// ---------------- Transactions list ----------------

@Composable
fun TransactionsScreen(controller: Controller, onEditTx: (Long) -> Unit) {
    val snap = controller.snap
    val context = LocalContext.current
    var typeFilter by remember { mutableStateOf<TxType?>(null) }
    var monthFilter by remember { mutableStateOf<YearMonth?>(null) }
    var categoryFilter by remember { mutableStateOf<Long?>(null) }
    var search by remember { mutableStateOf("") }
    var newestFirst by remember { mutableStateOf(true) }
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
                (snap.category(tx.categoryId)?.name?.contains(search, ignoreCase = true) == true) ||
                (snap.wallet(tx.walletId)?.name?.contains(search, ignoreCase = true) == true))
    }.let { list ->
        if (newestFirst) list
        else list.sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))
    }
    val grouped = filtered.groupBy { it.date }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Transaksi", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = InkColor)
                    Text(
                        "${filtered.size} transaksi ditampilkan",
                        color = MutedColor, fontSize = 13.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LavenderSurface)
                        .clickable {
                            pendingCsv = buildCsv(snap, filtered)
                            csvLauncher.launch("uangku-transaksi.csv")
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Download, contentDescription = null,
                            tint = PrimaryIndigo, modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("CSV", color = PrimaryIndigo, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                placeholder = { Text("Cari deskripsi, kategori, atau dompet", color = FaintColor) },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Search, contentDescription = null,
                        tint = FaintColor, modifier = Modifier.size(19.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                colors = appFieldColors()
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoiceChip("Semua", typeFilter == null) { typeFilter = null }
                ChoiceChip("Pemasukan", typeFilter == TxType.INCOME) { typeFilter = TxType.INCOME }
                ChoiceChip("Pengeluaran", typeFilter == TxType.EXPENSE) { typeFilter = TxType.EXPENSE }
                ChoiceChip("Pindah Saldo", typeFilter == TxType.TRANSFER) { typeFilter = TxType.TRANSFER }
                ChoiceChip(if (newestFirst) "Terbaru" else "Terlama", false, icon = AppIcons.List) {
                    newestFirst = !newestFirst
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoiceChip("Semua Bulan", monthFilter == null) { monthFilter = null }
                for (ym in months) {
                    ChoiceChip(formatMonth(ym), monthFilter == ym) { monthFilter = ym }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoiceChip("Semua Kategori", categoryFilter == null) { categoryFilter = null }
                for (category in snap.categories.filter { !it.hidden }) {
                    ChoiceChip(
                        category.name,
                        categoryFilter == category.id,
                        icon = categoryVectorIcon(category.name) ?: emojiVectorIcon(category.icon)
                    ) { categoryFilter = category.id }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        AppIcons.Inbox, "Tidak ada transaksi",
                        "Coba ubah filter, atau catat transaksi baru lewat tombol +."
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(dayLabel(date), fontWeight = FontWeight.Bold, color = InkColor, fontSize = 15.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (dayNet >= 0) IncomeSoft else ExpenseSoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                (if (dayNet >= 0) "+" else "-") + formatRupiah(kotlin.math.abs(dayNet)),
                                color = if (dayNet >= 0) IncomeGreen else ExpenseRed,
                                fontWeight = FontWeight.Bold, fontSize = 12.sp
                            )
                        }
                    }
                }
                item(key = "card-$date") {
                    AppCard {
                        txs.forEachIndexed { index, tx ->
                            TxRow(snap, tx) { onEditTx(tx.id) }
                            if (index < txs.lastIndex) {
                                HorizontalDivider(color = BorderColor.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

private fun buildCsv(snap: Snapshot, txs: List<Tx>): String {
    val sb = StringBuilder()
    sb.append("Tanggal,Jenis,Kategori,Dompet,Ke Dompet,Deskripsi,Jumlah\n")
    for (tx in txs) {
        fun esc(value: String) = "\"" + value.replace("\"", "\"\"") + "\""
        val jenis = when (tx.type) {
            TxType.INCOME -> "Pemasukan"
            TxType.EXPENSE -> "Pengeluaran"
            TxType.TRANSFER -> "Pindah Saldo"
        }
        sb.append(tx.date.toString()).append(',')
            .append(esc(jenis)).append(',')
            .append(esc(snap.category(tx.categoryId)?.name ?: "")).append(',')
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
    onTransfer: () -> Unit
) {
    val snap = controller.snap
    val entries = remember {
        mutableStateListOf(EntryState(initialType, snap.wallets.firstOrNull()?.id ?: -1L))
    }
    var error by remember { mutableStateOf<String?>(null) }
    val total = entries.sumOf { parseAmount(it.digits) ?: 0L }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Tambah Transaksi", onClose)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Pindah Saldo", false, icon = AppIcons.Swap) { onTransfer() }
            }
            entries.forEachIndexed { index, entry ->
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Transaksi #${index + 1}", fontWeight = FontWeight.Bold, color = InkColor
                        )
                        if (entries.size > 1) {
                            TextButton(onClick = { entries.removeAt(index) }) {
                                Text("Hapus", color = ExpenseRed)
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
            ) { Text("+ Transaksi", fontWeight = FontWeight.Bold) }
            if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
        }
        Column(modifier = Modifier.padding(20.dp)) {
            GradientButton(
                text = if (total > 0) "Simpan ${formatRupiah(total)}" else "Simpan",
                onClick = {
                    val invalid = entries.firstOrNull { entry ->
                        (parseAmount(entry.digits) ?: 0L) <= 0L ||
                            entry.categoryId == null || entry.walletId == -1L
                    }
                    if (invalid != null) {
                        error = "Lengkapi jumlah, kategori, dan dompet di semua transaksi ya."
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
    val snap = controller.snap
    val tx = snap.transactions.firstOrNull { it.id == txId }
    if (tx == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader("Edit Transaksi", onClose)
            EmptyState(AppIcons.Inbox, "Transaksi tidak ditemukan", "Mungkin sudah dihapus.")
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
        ScreenHeader("Edit Transaksi", onClose)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppCard { EntryForm(controller, entry, showRecurring = false) }
            if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
            if (!confirmDelete) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Trash, contentDescription = null,
                        tint = ExpenseRed, modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("Hapus Transaksi", color = ExpenseRed)
                }
            } else {
                AppCard {
                    Text("Hapus transaksi ini?", fontWeight = FontWeight.Bold, color = InkColor)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmDelete = false }) { Text("Batal") }
                        Button(
                            onClick = {
                                controller.store.deleteTransaction(tx.id)
                                controller.reload()
                                onClose()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                        ) { Text("Ya, hapus") }
                    }
                }
            }
        }
        Column(modifier = Modifier.padding(20.dp)) {
            GradientButton(
                text = "Simpan Perubahan",
                onClick = {
                    val amount = parseAmount(entry.digits) ?: 0L
                    if (amount <= 0L || entry.categoryId == null || entry.walletId == -1L) {
                        error = "Lengkapi jumlah, kategori, dan dompet ya."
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, BorderColor, CircleShape)
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.ChevronLeft, contentDescription = "Kembali",
                tint = InkColor, modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = InkColor)
    }
}

@Composable
private fun EntryForm(controller: Controller, entry: EntryState, showRecurring: Boolean) {
    val snap = controller.snap
    var showCalculator by remember { mutableStateOf(false) }
    var categorySearch by remember { mutableStateOf("") }
    var showNewCategory by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(LavenderSurface)
                .padding(5.dp)
        ) {
            TypeToggle("Pengeluaran", entry.type == TxType.EXPENSE, ExpenseRed, Modifier.weight(1f)) {
                entry.type = TxType.EXPENSE
                entry.categoryId = null
            }
            TypeToggle("Pemasukan", entry.type == TxType.INCOME, IncomeGreen, Modifier.weight(1f)) {
                entry.type = TxType.INCOME
                entry.categoryId = null
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (entry.type == TxType.EXPENSE) "Jumlah Pengeluaran" else "Jumlah Pemasukan",
                color = MutedColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                formatRupiah(parseAmount(entry.digits) ?: 0L),
                fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = if (entry.type == TxType.EXPENSE) ExpenseRed else IncomeGreen,
                maxLines = 1
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                AmountField(entry.digits, { entry.digits = it }, "Jumlah")
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(LavenderSurface)
                    .clickable { showCalculator = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Calculator, contentDescription = "Kalkulator",
                    tint = PrimaryIndigo, modifier = Modifier.size(26.dp)
                )
            }
        }
        AppTextField(entry.description, { entry.description = it }, "Deskripsi (opsional)")
        Text("Kategori", fontWeight = FontWeight.SemiBold, color = InkColor, fontSize = 14.sp)
        OutlinedTextField(
            value = categorySearch, onValueChange = { categorySearch = it },
            placeholder = { Text("Cari kategori", color = FaintColor) }, singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = AppIcons.Search, contentDescription = null,
                    tint = FaintColor, modifier = Modifier.size(19.dp)
                )
            },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = appFieldColors()
        )
        val categories = snap.categories.filter { category ->
            category.type == entry.type && !category.hidden &&
                (categorySearch.isBlank() ||
                    category.name.contains(categorySearch, ignoreCase = true))
        }
        if (categories.isEmpty()) {
            Text("Tidak ada kategori yang cocok.", color = MutedColor, fontSize = 13.sp)
        } else {
            for (rowCategories in categories.chunked(4)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (category in rowCategories) {
                        val selected = entry.categoryId == category.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) LavenderSurface else Color(0xFFF7F8FC)
                                )
                                .then(
                                    if (selected) Modifier.border(
                                        2.dp, PrimaryIndigo, RoundedCornerShape(16.dp)
                                    ) else Modifier.border(
                                        1.dp, BorderColor, RoundedCornerShape(16.dp)
                                    )
                                )
                                .clickable { entry.categoryId = category.id }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val categoryVector = categoryVectorIcon(category.name)
                                ?: emojiVectorIcon(category.icon)
                            if (categoryVector != null) {
                                Icon(
                                    imageVector = categoryVector, contentDescription = null,
                                    tint = categoryColor(category.id),
                                    modifier = Modifier.size(27.dp)
                                )
                            } else {
                                Text(category.icon, fontSize = 24.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                category.name, fontSize = 11.sp, color = InkColor,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 2
                            )
                        }
                    }
                    repeat(4 - rowCategories.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        TextButton(onClick = { showNewCategory = true }) { Text("+ Kategori Baru") }
        Text("Dompet", fontWeight = FontWeight.SemiBold, color = InkColor, fontSize = 14.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
        DateField(entry.date) { entry.date = it }
        if (showRecurring) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LavenderSurface)
                    .clickable { entry.recurring = !entry.recurring }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = entry.recurring, onCheckedChange = { entry.recurring = it })
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Repeat, contentDescription = null,
                            tint = PrimaryIndigo, modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Transaksi berulang setiap bulan",
                            color = InkColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        "Otomatis tercatat lagi bulan depan. Bisa diubah di Profil.",
                        color = MutedColor, fontSize = 11.sp
                    )
                }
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

@Composable
private fun TypeToggle(
    label: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit
) {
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
            color = if (selected) Color.White else MutedColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(date: LocalDate, onDateChange: (LocalDate) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
            .clickable { showPicker = true }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.Calendar, contentDescription = null,
                tint = PrimaryIndigo, modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(formatDate(date), color = InkColor, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = AppIcons.ChevronRight, contentDescription = null,
                tint = FaintColor, modifier = Modifier.size(20.dp)
            )
        }
    }
    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onDateChange(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        )
                    }
                    showPicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun NewCategoryDialog(
    controller: Controller,
    type: TxType,
    onDismiss: () -> Unit,
    onCreated: (Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("📦") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Text(
                if (type == TxType.INCOME) "Kategori Pemasukan Baru"
                else "Kategori Pengeluaran Baru",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(name, { name = it }, "Nama kategori")
                for (rowIcons in CategoryIconChoices.chunked(5)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (choice in rowIcons) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (choice == icon) LavenderDeep
                                        else Color(0xFFEEF0F7)
                                    )
                                    .clickable { icon = choice },
                                contentAlignment = Alignment.Center
                            ) {
                                val choiceVector = emojiVectorIcon(choice)
                                if (choiceVector != null) {
                                    Icon(
                                        imageVector = choiceVector, contentDescription = null,
                                        tint = PrimaryIndigo, modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(choice, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }
                if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Nama kategori tidak boleh kosong."
                    } else {
                        val id = controller.store.addCategory(name.trim(), icon, type)
                        controller.reload()
                        onCreated(id)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun CalculatorDialog(onDismiss: () -> Unit, onResult: (Long) -> Unit) {
    var expression by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val keys = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("0", "000", "⌫", "+"),
        listOf("(", ")", "C", "=")
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = { Text("Kalkulator", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = expression, onValueChange = { expression = it },
                    label = { Text("Contoh: 25000+15000×2") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = appFieldColors()
                )
                val preview = evalExpression(expression)
                Text(
                    if (preview != null) "= ${formatRupiah(kotlin.math.round(preview).toLong())}"
                    else " ",
                    color = MutedColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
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
                                            isOperator -> LavenderSurface
                                            else -> Color(0xFFF7F8FC)
                                        }
                                    )
                                    .clickable {
                                    error = null
                                    when (key) {
                                        "C" -> expression = ""
                                        "⌫" -> expression = expression.dropLast(1)
                                        "=" -> {
                                            val value = evalExpression(expression)
                                            if (value == null) error = "Hitungan tidak valid."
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
                                        contentDescription = "Hapus",
                                        tint = PrimaryIndigo, modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        key, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                        color = when {
                                            key == "=" -> Color.White
                                            isOperator -> PrimaryIndigo
                                            else -> InkColor
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = evalExpression(expression)
                    if (value == null || value <= 0) error = "Hitungan tidak valid."
                    else onResult(kotlin.math.round(value).toLong())
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
            ) { Text("Pakai") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

// ---------------- Transfer ----------------

@Composable
fun TransferScreen(controller: Controller, onClose: () -> Unit) {
    TransferForm(controller, existing = null, onClose = onClose)
}

@Composable
private fun TransferForm(controller: Controller, existing: Tx?, onClose: () -> Unit) {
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
        ScreenHeader(if (existing == null) "Pindah Saldo" else "Edit Pindah Saldo", onClose)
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
                        AppIcons.Wallet, "Butuh minimal 2 dompet",
                        "Tambahkan dompet lain dulu di halaman Home ya."
                    )
                }
            } else {
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Dari dompet", fontWeight = FontWeight.SemiBold, color = InkColor)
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
                        Text("Ke dompet", fontWeight = FontWeight.SemiBold, color = InkColor)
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
                        AmountField(digits, { digits = it }, "Jumlah")
                        AppTextField(description, { description = it }, "Deskripsi (opsional)")
                        DateField(date) { date = it }
                        Text(
                            "Pindah saldo tidak mengubah total saldo dan tidak dihitung pemasukan/pengeluaran.",
                            color = MutedColor, fontSize = 12.sp
                        )
                    }
                }
                if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
                if (existing != null) {
                    if (!confirmDelete) {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Trash, contentDescription = null,
                                tint = ExpenseRed, modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text("Hapus", color = ExpenseRed)
                        }
                    } else {
                        AppCard {
                            Text("Hapus pindah saldo ini?", fontWeight = FontWeight.Bold, color = InkColor)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { confirmDelete = false }) { Text("Batal") }
                                Button(
                                    onClick = {
                                        controller.store.deleteTransaction(existing.id)
                                        controller.reload()
                                        onClose()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                                ) { Text("Ya, hapus") }
                            }
                        }
                    }
                }
            }
        }
        if (snap.wallets.size >= 2) {
            Column(modifier = Modifier.padding(20.dp)) {
                GradientButton(
                    text = "Simpan Pindah Saldo",
                    onClick = {
                        val amount = parseAmount(digits) ?: 0L
                        when {
                            amount <= 0L -> error = "Isi jumlahnya dulu ya."
                            fromId == -1L || toId == -1L -> error = "Pilih dompet asal dan tujuan."
                            fromId == toId -> error = "Dompet asal dan tujuan tidak boleh sama."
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
