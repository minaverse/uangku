package tech.minaverse.uangku

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime
import java.time.YearMonth

@Composable
fun HomeScreen(
    controller: Controller,
    onAddTx: (TxType) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onEditTx: (Long) -> Unit
) {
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
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..18 -> "Selamat sore"
        else -> "Selamat malam"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column {
                Text("$greeting,", color = MutedColor, fontSize = 14.sp)
                Text(
                    "${snap.userName} 👋", fontSize = 24.sp,
                    fontWeight = FontWeight.Bold, color = InkColor
                )
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(PrimaryBlue, PrimaryPurple)))
                    .padding(20.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Total Saldo", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (hideBalance) "🙈" else "👁️", fontSize = 16.sp,
                            modifier = Modifier.clickable { hideBalance = !hideBalance }.padding(4.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (hideBalance) "Rp •••••••" else formatRupiah(snap.totalBalance),
                        color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    val netText = when {
                        hideBalance -> "Arus kas bulan ini tersembunyi"
                        monthNet >= 0 -> "▲ ${formatRupiah(monthNet)} bulan ini"
                        else -> "▼ ${formatRupiah(-monthNet)} bulan ini"
                    }
                    Text(netText, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { onAddTx(TxType.INCOME) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                ) { Text("↙ Pemasukan", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { onAddTx(TxType.EXPENSE) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) { Text("↗ Pengeluaran", fontWeight = FontWeight.Bold) }
            }
        }
        item {
            AppCard {
                SectionTitle("Dompet Saya", "+ Tambah") { showAddWallet = true }
                Spacer(Modifier.height(8.dp))
                if (snap.wallets.isEmpty()) {
                    EmptyState("👛", "Belum ada dompet", "Tambahkan dompet pertamamu ya.")
                } else {
                    for (wallet in snap.wallets) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { walletDialog = wallet }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryPurple.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) { Text(wallet.icon, fontSize = 20.sp) }
                            Spacer(Modifier.size(12.dp))
                            Text(
                                wallet.name, modifier = Modifier.weight(1f),
                                fontWeight = FontWeight.SemiBold, color = InkColor
                            )
                            Text(
                                if (hideBalance) "Rp ••••••"
                                else formatRupiah(snap.walletBalance(wallet.id)),
                                fontWeight = FontWeight.Bold, color = InkColor
                            )
                            Text("  ›", color = MutedColor, fontSize = 18.sp)
                        }
                    }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Pengeluaran ${formatMonth(currentYm)}")
                Spacer(Modifier.height(12.dp))
                if (expenseByCategory.isEmpty()) {
                    EmptyState("🌱", "Belum ada pengeluaran bulan ini", "Catatan pertamamu akan muncul di sini.")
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
                                    fontWeight = FontWeight.Bold, color = InkColor, fontSize = 15.sp
                                )
                                Text("Total Keluar", color = MutedColor, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.size(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        snap.category(categoryId)?.name ?: "Lainnya",
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13.sp, color = InkColor, maxLines = 1
                                    )
                                    Text("$percent%", fontSize = 13.sp, color = MutedColor)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Transaksi Terakhir", "Lihat Semua") { onSeeAllTransactions() }
                Spacer(Modifier.height(4.dp))
                if (snap.transactions.isEmpty()) {
                    EmptyState("🧾", "Belum ada transaksi", "Yuk mulai catat keuanganmu.")
                } else {
                    for (tx in snap.transactions.take(5)) {
                        TxRow(snap, tx) { onEditTx(tx.id) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showAddWallet) {
        WalletDialog(controller, wallet = null) { showAddWallet = false }
    }
    walletDialog?.let { wallet ->
        WalletDialog(controller, wallet = wallet) { walletDialog = null }
    }
}

@Composable
fun WalletDialog(controller: Controller, wallet: Wallet?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(wallet?.name ?: "") }
    var icon by remember { mutableStateOf(wallet?.icon ?: "👛") }
    var initialDigits by remember {
        mutableStateOf(wallet?.initialBalance?.takeIf { it != 0L }?.toString() ?: "")
    }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (wallet == null) "Tambah Dompet" else "Edit Dompet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Nama dompet") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                IconPicker(selected = icon, choices = WalletIcons) { icon = it }
                AmountField(
                    digits = initialDigits, onDigitsChange = { initialDigits = it },
                    label = "Saldo awal (tidak dihitung pemasukan)"
                )
                if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
                if (wallet != null) {
                    if (!confirmDelete) {
                        TextButton(onClick = { confirmDelete = true }) {
                            Text("Hapus dompet", color = ExpenseRed)
                        }
                    } else {
                        Text(
                            "Hapus dompet ini? Dompet yang sudah punya transaksi tidak bisa dihapus.",
                            fontSize = 13.sp, color = InkColor
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { confirmDelete = false }) { Text("Batal") }
                            Button(
                                onClick = {
                                    if (controller.store.deleteWallet(wallet.id)) {
                                        controller.reload()
                                        onDismiss()
                                    } else {
                                        error = "Dompet ini sudah punya transaksi, jadi tidak bisa dihapus."
                                        confirmDelete = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                            ) { Text("Ya, hapus") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Nama dompet tidak boleh kosong."
                    } else {
                        val initial = parseAmount(initialDigits) ?: 0L
                        if (wallet == null) controller.store.addWallet(name.trim(), icon, initial)
                        else controller.store.updateWallet(wallet.id, name.trim(), icon, initial)
                        controller.reload()
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

// ---------------- Budget ----------------

@Composable
fun BudgetScreen(controller: Controller) {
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Column {
                Text("Budget", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = InkColor)
                Text(formatMonth(currentYm), color = MutedColor, fontSize = 14.sp)
            }
        }
        item {
            AppCard {
                SectionTitle("Budget Bulanan", if (totalBudget == null) "+ Atur" else "Ubah") {
                    editTarget = -1L
                    showEdit = true
                }
                Spacer(Modifier.height(12.dp))
                if (totalBudget == null) {
                    EmptyState("🎯", "Belum ada budget bulanan", "Atur batas pengeluaran bulan ini biar lebih terkendali.")
                } else {
                    BudgetProgress(spent = totalSpent, limit = totalBudget.limit)
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Budget per Kategori", "+ Tambah") { showAddCategory = true }
                Spacer(Modifier.height(8.dp))
                if (categoryBudgets.isEmpty()) {
                    EmptyState("📊", "Belum ada budget kategori", "Misalnya batasi Makan & Minum per bulan.")
                } else {
                    for (budget in categoryBudgets) {
                        val category = snap.category(budget.categoryId)
                        val spent = monthExpenses
                            .filter { it.categoryId == budget.categoryId }
                            .sumOf { it.amount }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editTarget = budget.categoryId
                                    showEdit = true
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryIcon(category?.icon ?: "📦", budget.categoryId, size = 36)
                                Spacer(Modifier.size(10.dp))
                                Text(
                                    category?.name ?: "Lainnya",
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold, color = InkColor
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            BudgetProgress(spent = spent, limit = budget.limit)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showAddCategory) {
        val available = snap.categories.filter { category ->
            category.type == TxType.EXPENSE && !category.hidden &&
                categoryBudgets.none { it.categoryId == category.id }
        }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("Pilih Kategori") },
            text = {
                if (available.isEmpty()) {
                    Text("Semua kategori pengeluaran sudah punya budget.", color = MutedColor)
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        for (category in available) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editTarget = category.id
                                        showAddCategory = false
                                        showEdit = true
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIcon(category.icon, category.id, size = 36)
                                Spacer(Modifier.size(10.dp))
                                Text(category.name, color = InkColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddCategory = false }) { Text("Tutup") } }
        )
    }

    if (showEdit) {
        val categoryId = if (editTarget == -1L) null else editTarget
        val existing = snap.budgets.firstOrNull { it.categoryId == categoryId }
        val title = if (categoryId == null) "Budget Bulanan"
        else "Budget ${snap.category(categoryId)?.name ?: ""}"
        var digits by remember(editTarget) {
            mutableStateOf(existing?.limit?.toString() ?: "")
        }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmountField(digits, { digits = it }, "Batas per bulan")
                    Text(
                        "Kosongkan atau isi 0 lalu simpan untuk menghapus budget ini.",
                        color = MutedColor, fontSize = 12.sp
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
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun BudgetProgress(spent: Long, limit: Long) {
    val fraction = if (limit > 0) (spent.toFloat() / limit.toFloat()) else 0f
    val percent = (fraction * 100).toInt()
    val barColor = when {
        fraction >= 1f -> ExpenseRed
        fraction >= 0.8f -> WarningOrange
        else -> PrimaryPurple
    }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text("Terpakai", color = MutedColor, fontSize = 12.sp)
                Text(formatRupiah(spent), fontWeight = FontWeight.Bold, color = InkColor, fontSize = 17.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("dari ${formatRupiah(limit)}", color = MutedColor, fontSize = 12.sp)
                Text(
                    "$percent%", fontWeight = FontWeight.Bold,
                    color = barColor, fontSize = 15.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
            color = barColor,
            trackColor = Color(0xFFEEF0F7)
        )
        if (fraction >= 1f) {
            Spacer(Modifier.height(6.dp))
            Text(
                "⚠️ Sudah melewati budget sebesar ${formatRupiah(spent - limit)}.",
                color = ExpenseRed, fontSize = 12.sp
            )
        } else if (fraction >= 0.8f) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Hampir mencapai budget, sisa ${formatRupiah(limit - spent)}.",
                color = WarningOrange, fontSize = 12.sp
            )
        }
    }
}

