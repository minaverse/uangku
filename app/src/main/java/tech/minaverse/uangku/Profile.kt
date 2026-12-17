package tech.minaverse.uangku

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProfileScreen(controller: Controller) {
    val snap = controller.snap
    val context = LocalContext.current
    var name by remember(snap.userName) { mutableStateOf(snap.userName) }
    var message by remember { mutableStateOf<String?>(null) }
    var pinDialog by remember { mutableStateOf<String?>(null) } // "set" | "change" | "remove"
    var newCategoryType by remember { mutableStateOf<TxType?>(null) }
    var confirmWipe by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    var editRule by remember { mutableStateOf<RecurringRule?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackup
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                message = "Backup tersimpan."
            } catch (_: Exception) {
                message = "Backup gagal disimpan."
            }
        }
        pendingBackup = null
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: throw IllegalStateException("File kosong")
                controller.store.importJson(text)
                controller.reload()
                message = "Backup berhasil dipulihkan."
            } catch (e: Exception) {
                message = "Gagal memulihkan backup: ${e.message ?: "file tidak valid"}. " +
                    "Data kamu saat ini tidak berubah."
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item { Spacer(Modifier.height(6.dp)) }
        item {
            Text("Profil", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = InkColor)
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(PrimaryGradient)
                    .padding(22.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .offset(x = 190.dp, y = (-60).dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarCircle(snap.userName, size = 64, onGradient = true)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                snap.userName, color = Color.White, fontSize = 22.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AppIcons.Lock, contentDescription = null,
                                    tint = Color.White, modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "Data tersimpan lokal di HP ini",
                                    color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProfileStat("${snap.wallets.size}", "Dompet", Modifier.weight(1f))
                        ProfileStat("${snap.transactions.size}", "Transaksi", Modifier.weight(1f))
                        ProfileStat("${snap.recurringRules.size}", "Berulang", Modifier.weight(1f))
                    }
                }
            }
        }
        if (message != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(LavenderSurface)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Info, contentDescription = null,
                            tint = PrimaryIndigo, modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(message!!, color = InkColor, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = AppIcons.Close, contentDescription = "Tutup",
                            tint = MutedColor,
                            modifier = Modifier
                                .clickable { message = null }
                                .padding(4.dp)
                                .size(18.dp)
                        )
                    }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Nama Pengguna")
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AppTextField(name, { name = it }, "Nama")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                controller.store.setMeta("user_name", name.trim())
                                controller.reload()
                                message = "Nama tersimpan."
                            }
                        },
                        modifier = Modifier.height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
                    ) { Text("Simpan", fontWeight = FontWeight.Bold) }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Transaksi Berulang")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Transaksi yang otomatis tercatat setiap bulan. Ketuk untuk mengubah atau menghentikannya.",
                    color = MutedColor, fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                if (snap.recurringRules.isEmpty()) {
                    EmptyState(
                        AppIcons.Repeat, "Belum ada transaksi berulang",
                        "Centang \"berulang setiap bulan\" saat mencatat gaji atau langganan."
                    )
                } else {
                    snap.recurringRules.forEachIndexed { index, rule ->
                        RecurringRuleRow(snap, rule) { editRule = rule }
                        if (index < snap.recurringRules.lastIndex) {
                            HorizontalDivider(color = BorderColor.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Privasi & Keamanan")
                Spacer(Modifier.height(8.dp))
                SettingSwitchRow(
                    icon = AppIcons.EyeOff, iconBg = LavenderSurface,
                    title = "Sembunyikan saldo",
                    subtitle = "Saldo disembunyikan setiap aplikasi dibuka.",
                    checked = snap.hideBalanceDefault
                ) { checked ->
                    controller.store.setMeta("hide_balance_default", if (checked) "1" else "0")
                    controller.reload()
                }
                HorizontalDivider(color = BorderColor.copy(alpha = 0.7f))
                SettingSwitchRow(
                    icon = AppIcons.Lock, iconBg = WarningSoft, iconTint = WarningOrange,
                    title = "Kunci PIN",
                    subtitle = if (snap.pinHash == null)
                        "Minta PIN 4 digit saat aplikasi dibuka." else "PIN aktif.",
                    checked = snap.pinHash != null
                ) { checked ->
                    pinDialog = if (checked) "set" else "remove"
                }
                if (snap.pinHash != null) {
                    TextButton(onClick = { pinDialog = "change" }) {
                        Text("Ubah PIN", color = PrimaryIndigo, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Kelola Kategori")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Kategori tersembunyi tidak muncul saat mencatat transaksi.",
                    color = MutedColor, fontSize = 12.sp
                )
                Spacer(Modifier.height(14.dp))
                Text("Pengeluaran", fontWeight = FontWeight.Bold, color = InkColor)
                for (category in snap.categories.filter { it.type == TxType.EXPENSE }) {
                    CategoryManageRow(controller, category)
                }
                TextButton(onClick = { newCategoryType = TxType.EXPENSE }) {
                    Text("+ Kategori Pengeluaran", color = PrimaryIndigo, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Pemasukan", fontWeight = FontWeight.Bold, color = InkColor)
                for (category in snap.categories.filter { it.type == TxType.INCOME }) {
                    CategoryManageRow(controller, category)
                }
                TextButton(onClick = { newCategoryType = TxType.INCOME }) {
                    Text("+ Kategori Pemasukan", color = PrimaryIndigo, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Backup Data")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Simpan salinan data sebagai file JSON, atau pulihkan dari file backup UangKu. " +
                        "Backup mencakup dompet, transaksi, budget, dan transaksi berulang. " +
                        "Memulihkan backup akan mengganti semua data saat ini; file yang rusak " +
                        "akan ditolak tanpa mengubah data kamu.",
                    color = MutedColor, fontSize = 12.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        GradientButton("Ekspor", icon = AppIcons.Download, onClick = {
                            pendingBackup = controller.store.exportJson()
                            backupLauncher.launch("uangku-backup.json")
                        })
                    }
                    SoftButton(
                        "Impor",
                        icon = AppIcons.Upload,
                        onClick = {
                            importLauncher.launch(
                                arrayOf("application/json", "text/plain", "*/*")
                            )
                        },
                        modifier = Modifier.weight(1f).height(56.dp)
                    )
                }
            }
        }
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SoftIconCircle(AppIcons.Heart, LavenderSurface, size = 48)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Tentang UangKu", fontWeight = FontWeight.Bold, color = InkColor)
                        Text(
                            "v0.2.1 — pencatat keuangan pribadi yang full offline, tanpa login. " +
                                "Semua data tersimpan di perangkat ini saja.",
                            color = MutedColor, fontSize = 12.sp
                        )
                    }
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ExpenseSoft)
                    .clickable { confirmWipe = true },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Trash, contentDescription = null,
                        tint = ExpenseRed, modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Hapus Semua Data", color = ExpenseRed, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }

    editRule?.let { rule ->
        RecurringRuleDialog(
            controller = controller,
            rule = rule,
            onDismiss = { editRule = null },
            onDone = { text ->
                editRule = null
                message = text
            }
        )
    }

    newCategoryType?.let { type ->
        NewCategoryDialog(
            controller = controller,
            type = type,
            onDismiss = { newCategoryType = null },
            onCreated = { newCategoryType = null }
        )
    }

    pinDialog?.let { mode ->
        PinDialog(
            mode = mode,
            currentHash = snap.pinHash,
            onDismiss = { pinDialog = null },
            onDone = { newHash ->
                controller.store.setMeta("pin_hash", newHash)
                controller.reload()
                pinDialog = null
                message = when (mode) {
                    "remove" -> "Kunci PIN dimatikan."
                    "change" -> "PIN berhasil diubah."
                    else -> "Kunci PIN aktif."
                }
            }
        )
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text("Hapus semua data?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Semua dompet, transaksi, budget, dan pengaturan akan dihapus permanen dari HP ini. " +
                        "Ekspor backup dulu kalau masih dibutuhkan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.store.wipeAll()
                        controller.reload()
                        confirmWipe = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) { Text("Ya, hapus semua") }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color = PrimaryIndigo,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftIconCircle(icon, iconBg, size = 44, tint = iconTint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = InkColor)
            Text(subtitle, color = MutedColor, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryIndigo,
                uncheckedTrackColor = LavenderDeep,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun RecurringRuleRow(snap: Snapshot, rule: RecurringRule, onClick: () -> Unit) {
    val category = snap.category(rule.categoryId)
    val wallet = snap.wallet(rule.walletId)
    val title = rule.description.ifBlank { category?.name ?: "Transaksi berulang" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(category?.icon ?: "🔁", rule.categoryId, categoryName = category?.name)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.SemiBold, color = InkColor,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Repeat, contentDescription = null,
                    tint = MutedColor, modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Setiap tanggal ${rule.dayOfMonth} · ${wallet?.name ?: "-"}",
                    color = MutedColor, fontSize = 12.sp, maxLines = 1
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                (if (rule.type == TxType.INCOME) "+" else "-") + formatRupiah(rule.amount),
                fontWeight = FontWeight.Bold,
                color = if (rule.type == TxType.INCOME) IncomeGreen else InkColor,
                fontSize = 14.sp
            )
            Text("per bulan", color = MutedColor, fontSize = 11.sp)
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = AppIcons.ChevronRight, contentDescription = null,
            tint = FaintColor, modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RecurringRuleDialog(
    controller: Controller,
    rule: RecurringRule,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit
) {
    val snap = controller.snap
    var type by remember(rule.id) { mutableStateOf(rule.type) }
    var digits by remember(rule.id) { mutableStateOf(rule.amount.toString()) }
    var description by remember(rule.id) { mutableStateOf(rule.description) }
    var categoryId by remember(rule.id) { mutableStateOf(rule.categoryId) }
    var walletId by remember(rule.id) { mutableStateOf(rule.walletId) }
    var dayText by remember(rule.id) { mutableStateOf(rule.dayOfMonth.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = { Text("Edit Transaksi Berulang", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(LavenderSurface)
                        .padding(5.dp)
                ) {
                    RuleTypeToggle("Pengeluaran", type == TxType.EXPENSE, ExpenseRed, Modifier.weight(1f)) {
                        type = TxType.EXPENSE
                        categoryId = null
                    }
                    RuleTypeToggle("Pemasukan", type == TxType.INCOME, IncomeGreen, Modifier.weight(1f)) {
                        type = TxType.INCOME
                        categoryId = null
                    }
                }
                AmountField(digits, { digits = it }, "Jumlah per bulan")
                AppTextField(description, { description = it }, "Deskripsi (opsional)")
                Text("Kategori", fontWeight = FontWeight.SemiBold, color = InkColor, fontSize = 14.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (category in snap.categories.filter { it.type == type && !it.hidden }) {
                        ChoiceChip(
                            category.name,
                            categoryId == category.id,
                            icon = categoryVectorIcon(category.name)
                                ?: emojiVectorIcon(category.icon)
                        ) { categoryId = category.id }
                    }
                }
                Text("Dompet", fontWeight = FontWeight.SemiBold, color = InkColor, fontSize = 14.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (wallet in snap.wallets) {
                        ChoiceChip(
                            wallet.name, walletId == wallet.id,
                            icon = emojiVectorIcon(wallet.icon) ?: AppIcons.Wallet
                        ) {
                            walletId = wallet.id
                        }
                    }
                }
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { dayText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Tanggal setiap bulan (1-31)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = appFieldColors()
                )
                Text(
                    "Perubahan berlaku untuk bulan berikutnya. Transaksi yang sudah tercatat tidak berubah.",
                    color = MutedColor, fontSize = 12.sp
                )
                if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
                HorizontalDivider(color = BorderColor.copy(alpha = 0.7f))
                if (!confirmDelete) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Stop, contentDescription = null,
                                tint = ExpenseRed, modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "Hentikan transaksi berulang ini",
                                color = ExpenseRed, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Text(
                        "Hentikan? Transaksi yang sudah tercatat tetap tersimpan, " +
                            "tapi tidak akan tercatat lagi bulan depan.",
                        fontSize = 13.sp, color = InkColor
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmDelete = false }) { Text("Batal") }
                        Button(
                            onClick = {
                                controller.store.deleteRecurringRule(rule.id)
                                controller.reload()
                                onDone("Transaksi berulang dihentikan.")
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                        ) { Text("Ya, hentikan") }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parseAmount(digits) ?: 0L
                    val day = dayText.toIntOrNull()
                    when {
                        amount <= 0L -> error = "Isi jumlahnya dulu ya."
                        categoryId == null -> error = "Pilih kategorinya dulu ya."
                        snap.wallet(walletId) == null -> error = "Pilih dompetnya dulu ya."
                        day == null || day < 1 || day > 31 ->
                            error = "Tanggal harus antara 1 sampai 31."
                        else -> {
                            controller.store.updateRecurringRule(
                                id = rule.id, type = type, amount = amount,
                                categoryId = categoryId, walletId = walletId,
                                description = description.trim(), dayOfMonth = day
                            )
                            controller.reload()
                            onDone("Transaksi berulang diperbarui.")
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun RuleTypeToggle(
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

@Composable
private fun CategoryManageRow(controller: Controller, category: Category) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(category.icon, category.id, size = 38, categoryName = category.name)
        Spacer(Modifier.width(10.dp))
        Text(
            category.name, modifier = Modifier.weight(1f),
            color = if (category.hidden) MutedColor else InkColor,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (category.hidden) LavenderSurface else Color(0xFFF1F3FA))
                .clickable {
                    controller.store.setCategoryHidden(category.id, !category.hidden)
                    controller.reload()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (category.hidden) AppIcons.Eye else AppIcons.EyeOff,
                    contentDescription = null,
                    tint = if (category.hidden) PrimaryIndigo else MutedColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    if (category.hidden) "Tampilkan" else "Sembunyikan",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    color = if (category.hidden) PrimaryIndigo else MutedColor
                )
            }
        }
    }
}

@Composable
private fun PinDialog(
    mode: String,
    currentHash: String?,
    onDismiss: () -> Unit,
    onDone: (String?) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val needsCurrent = mode == "change" || mode == "remove"
    val needsNew = mode == "set" || mode == "change"

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Text(
                when (mode) {
                    "remove" -> "Matikan Kunci PIN"
                    "change" -> "Ubah PIN"
                    else -> "Buat PIN"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (needsCurrent) {
                    PinField(currentPin, { currentPin = it }, "PIN saat ini")
                }
                if (needsNew) {
                    PinField(newPin, { newPin = it }, "PIN baru (4 digit)")
                    PinField(confirmPin, { confirmPin = it }, "Ulangi PIN baru")
                }
                if (error != null) Text(error!!, color = ExpenseRed, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        needsCurrent && hashPin(currentPin) != currentHash ->
                            error = "PIN saat ini salah."
                        needsNew && newPin.length != 4 ->
                            error = "PIN baru harus 4 digit."
                        needsNew && newPin != confirmPin ->
                            error = "Ulangi PIN tidak sama."
                        mode == "remove" -> onDone(null)
                        else -> onDone(hashPin(newPin))
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { ch -> ch.isDigit() }.take(4)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = appFieldColors()
    )
}
