package tech.minaverse.uangku

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
                message = "Gagal memulihkan backup: ${e.message ?: "file tidak valid"}"
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Text("Profil", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = InkColor)
        }
        if (message != null) {
            item {
                AppCard { Text(message!!, color = InkColor, fontSize = 14.sp) }
            }
        }
        item {
            AppCard {
                SectionTitle("Nama Pengguna")
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text("Nama") }, singleLine = true,
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                controller.store.setMeta("user_name", name.trim())
                                controller.reload()
                                message = "Nama tersimpan."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Simpan") }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Privasi & Keamanan")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sembunyikan saldo", fontWeight = FontWeight.SemiBold, color = InkColor)
                        Text(
                            "Saldo disembunyikan setiap aplikasi dibuka.",
                            color = MutedColor, fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = snap.hideBalanceDefault,
                        onCheckedChange = { checked ->
                            controller.store.setMeta(
                                "hide_balance_default", if (checked) "1" else "0"
                            )
                            controller.reload()
                        }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kunci PIN", fontWeight = FontWeight.SemiBold, color = InkColor)
                        Text(
                            if (snap.pinHash == null) "Minta PIN 4 digit saat aplikasi dibuka."
                            else "PIN aktif.",
                            color = MutedColor, fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = snap.pinHash != null,
                        onCheckedChange = { checked ->
                            pinDialog = if (checked) "set" else "remove"
                        }
                    )
                }
                if (snap.pinHash != null) {
                    TextButton(onClick = { pinDialog = "change" }) { Text("Ubah PIN") }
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
                Spacer(Modifier.height(10.dp))
                Text("Pengeluaran", fontWeight = FontWeight.Bold, color = InkColor)
                for (category in snap.categories.filter { it.type == TxType.EXPENSE }) {
                    CategoryManageRow(controller, category)
                }
                TextButton(onClick = { newCategoryType = TxType.EXPENSE }) {
                    Text("+ Kategori Pengeluaran")
                }
                Spacer(Modifier.height(8.dp))
                Text("Pemasukan", fontWeight = FontWeight.Bold, color = InkColor)
                for (category in snap.categories.filter { it.type == TxType.INCOME }) {
                    CategoryManageRow(controller, category)
                }
                TextButton(onClick = { newCategoryType = TxType.INCOME }) {
                    Text("+ Kategori Pemasukan")
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Backup Data")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Simpan salinan data sebagai file JSON, atau pulihkan dari file backup UangKu. " +
                        "Memulihkan backup akan mengganti semua data saat ini.",
                    color = MutedColor, fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            pendingBackup = controller.store.exportJson()
                            backupLauncher.launch("uangku-backup.json")
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) { Text("⬇ Ekspor Backup") }
                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(
                                arrayOf("application/json", "text/plain", "*/*")
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("⬆ Impor Backup") }
                }
            }
        }
        item {
            AppCard {
                SectionTitle("Tentang")
                Spacer(Modifier.height(6.dp))
                Text(
                    "UangKu v0.1.0 — pencatat keuangan pribadi yang full offline, tanpa login. " +
                        "Semua data tersimpan di perangkat ini saja.",
                    color = MutedColor, fontSize = 13.sp
                )
            }
        }
        item {
            OutlinedButton(
                onClick = { confirmWipe = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("🗑️ Hapus Semua Data", color = ExpenseRed, fontWeight = FontWeight.Bold) }
        }
        item { Spacer(Modifier.height(8.dp)) }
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
            title = { Text("Hapus semua data?") },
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
private fun CategoryManageRow(controller: Controller, category: Category) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(category.icon, category.id, size = 36)
        Spacer(Modifier.size(10.dp))
        Text(
            category.name, modifier = Modifier.weight(1f),
            color = if (category.hidden) MutedColor else InkColor,
            fontWeight = FontWeight.SemiBold
        )
        TextButton(onClick = {
            controller.store.setCategoryHidden(category.id, !category.hidden)
            controller.reload()
        }) {
            Text(if (category.hidden) "👁️ Tampilkan" else "🙈 Sembunyikan", fontSize = 13.sp)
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
        title = {
            Text(
                when (mode) {
                    "remove" -> "Matikan Kunci PIN"
                    "change" -> "Ubah PIN"
                    else -> "Buat PIN"
                }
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
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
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
        shape = RoundedCornerShape(14.dp)
    )
}
