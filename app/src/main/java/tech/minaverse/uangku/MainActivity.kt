package tech.minaverse.uangku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class Controller(val store: Store) {
    var snap by mutableStateOf(store.snapshot())
        private set

    fun reload() {
        snap = store.snapshot()
    }
}

enum class Tab { HOME, TRANSACTIONS, BUDGET, PROFILE }

sealed interface Overlay {
    data object None : Overlay
    data class AddTx(val initialType: TxType) : Overlay
    data object Transfer : Overlay
    data class EditTx(val txId: Long) : Overlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(applicationContext)
        store.generateRecurring()
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = PrimaryPurple,
                    secondary = PrimaryBlue,
                    background = BgColor,
                    surface = Color.White,
                    onBackground = InkColor,
                    onSurface = InkColor
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgColor) {
                    UangKuApp(remember { Controller(store) })
                }
            }
        }
    }
}

@Composable
fun UangKuApp(controller: Controller) {
    val snap = controller.snap
    var unlocked by remember { mutableStateOf(false) }

    if (snap.pinHash != null && !unlocked) {
        PinLockScreen(expectedHash = snap.pinHash, onUnlocked = { unlocked = true })
        return
    }
    if (!snap.onboarded) {
        OnboardingScreen(controller)
        return
    }

    var tab by remember { mutableStateOf(Tab.HOME) }
    var overlay by remember { mutableStateOf<Overlay>(Overlay.None) }

    BackHandler(enabled = overlay != Overlay.None) { overlay = Overlay.None }

    Scaffold(
        containerColor = BgColor,
        bottomBar = {
            if (overlay == Overlay.None) {
                BottomBar(
                    tab = tab,
                    onTab = { tab = it },
                    onAdd = { overlay = Overlay.AddTx(TxType.EXPENSE) }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val current = overlay) {
                is Overlay.AddTx -> AddTransactionScreen(
                    controller = controller,
                    initialType = current.initialType,
                    onClose = { overlay = Overlay.None },
                    onTransfer = { overlay = Overlay.Transfer }
                )
                is Overlay.Transfer -> TransferScreen(
                    controller = controller,
                    onClose = { overlay = Overlay.None }
                )
                is Overlay.EditTx -> EditTransactionScreen(
                    controller = controller,
                    txId = current.txId,
                    onClose = { overlay = Overlay.None }
                )
                Overlay.None -> when (tab) {
                    Tab.HOME -> HomeScreen(
                        controller = controller,
                        onAddTx = { overlay = Overlay.AddTx(it) },
                        onSeeAllTransactions = { tab = Tab.TRANSACTIONS },
                        onEditTx = { overlay = Overlay.EditTx(it) }
                    )
                    Tab.TRANSACTIONS -> TransactionsScreen(
                        controller = controller,
                        onEditTx = { overlay = Overlay.EditTx(it) }
                    )
                    Tab.BUDGET -> BudgetScreen(controller)
                    Tab.PROFILE -> ProfileScreen(controller)
                }
            }
        }
    }
}

@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit) {
    Surface(color = Color.White, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavItem("🏠", "Home", tab == Tab.HOME) { onTab(Tab.HOME) }
            NavItem("🧾", "Transaksi", tab == Tab.TRANSACTIONS) { onTab(Tab.TRANSACTIONS) }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(PrimaryBlue, PrimaryPurple)))
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
            NavItem("📊", "Budget", tab == Tab.BUDGET) { onTab(Tab.BUDGET) }
            NavItem("👤", "Profil", tab == Tab.PROFILE) { onTab(Tab.PROFILE) }
        }
    }
}

@Composable
private fun NavItem(icon: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 20.sp)
        Text(
            label, fontSize = 11.sp,
            color = if (selected) PrimaryPurple else MutedColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun OnboardingScreen(controller: Controller) {
    var name by remember { mutableStateOf("") }
    var walletName by remember { mutableStateOf("Dompet Utama") }
    var walletIcon by remember { mutableStateOf("👛") }
    var initialDigits by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("💜", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text("Selamat datang di UangKu", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = InkColor)
        Text(
            "Catat keuanganmu dengan tenang. Semua data tersimpan di HP ini saja, tanpa login dan tanpa internet.",
            color = MutedColor, fontSize = 14.sp
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Nama kamu") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = walletName, onValueChange = { walletName = it },
            label = { Text("Nama dompet pertama") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text("Ikon dompet", color = MutedColor, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        IconPicker(selected = walletIcon, choices = WalletIcons) { walletIcon = it }
        Spacer(Modifier.height(12.dp))
        AmountField(
            digits = initialDigits, onDigitsChange = { initialDigits = it },
            label = "Saldo awal (opsional, tidak dihitung pemasukan)"
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error!!, color = ExpenseRed, fontSize = 13.sp)
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                when {
                    name.isBlank() -> error = "Isi nama kamu dulu ya."
                    walletName.isBlank() -> error = "Nama dompet tidak boleh kosong."
                    else -> {
                        controller.store.addWallet(
                            walletName.trim(), walletIcon, parseAmount(initialDigits) ?: 0L
                        )
                        controller.store.setMeta("user_name", name.trim())
                        controller.store.setMeta("onboarded", "1")
                        controller.reload()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
        ) {
            Text("Mulai", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun PinLockScreen(expectedHash: String, onUnlocked: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🔒", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text("UangKu terkunci", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = InkColor)
        Text("Masukkan PIN 4 digit kamu.", color = MutedColor, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { input ->
                pin = input.filter { it.isDigit() }.take(4)
                error = null
                if (pin.length == 4) {
                    if (hashPin(pin) == expectedHash) onUnlocked()
                    else {
                        error = "PIN salah, coba lagi ya."
                        pin = ""
                    }
                }
            },
            label = { Text("PIN") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error!!, color = ExpenseRed, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}
