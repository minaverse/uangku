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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.TextStyle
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
            val baseTypography = Typography()
            MaterialTheme(
                typography = Typography(
                    displayLarge = baseTypography.displayLarge.copy(fontFamily = JakartaFontFamily),
                    displayMedium = baseTypography.displayMedium.copy(fontFamily = JakartaFontFamily),
                    displaySmall = baseTypography.displaySmall.copy(fontFamily = JakartaFontFamily),
                    headlineLarge = baseTypography.headlineLarge.copy(fontFamily = JakartaFontFamily),
                    headlineMedium = baseTypography.headlineMedium.copy(fontFamily = JakartaFontFamily),
                    headlineSmall = baseTypography.headlineSmall.copy(fontFamily = JakartaFontFamily),
                    titleLarge = baseTypography.titleLarge.copy(fontFamily = JakartaFontFamily),
                    titleMedium = baseTypography.titleMedium.copy(fontFamily = JakartaFontFamily),
                    titleSmall = baseTypography.titleSmall.copy(fontFamily = JakartaFontFamily),
                    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = JakartaFontFamily),
                    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = JakartaFontFamily),
                    bodySmall = baseTypography.bodySmall.copy(fontFamily = JakartaFontFamily),
                    labelLarge = baseTypography.labelLarge.copy(fontFamily = JakartaFontFamily),
                    labelMedium = baseTypography.labelMedium.copy(fontFamily = JakartaFontFamily),
                    labelSmall = baseTypography.labelSmall.copy(fontFamily = JakartaFontFamily)
                ),
                colorScheme = lightColorScheme(
                    primary = PrimaryIndigo,
                    secondary = PrimaryBlue,
                    background = BgColor,
                    surface = Color.White,
                    onBackground = InkColor,
                    onSurface = InkColor,
                    outline = BorderColor
                )
            ) {
                CompositionLocalProvider(
                    LocalTextStyle provides TextStyle(fontFamily = JakartaFontFamily)
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = BgColor) {
                        UangKuApp(remember { Controller(store) })
                    }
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
        PinLockScreen(expectedHash = snap.pinHash, userName = snap.userName) { unlocked = true }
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
                        onTransfer = { overlay = Overlay.Transfer },
                        onOpenBudget = { tab = Tab.BUDGET },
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(30.dp),
            shadowElevation = 14.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                NavItem(AppIcons.Home, "Home", tab == Tab.HOME) { onTab(Tab.HOME) }
                NavItem(AppIcons.List, "Transaksi", tab == Tab.TRANSACTIONS) { onTab(Tab.TRANSACTIONS) }
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(PrimaryGradient)
                        .clickable { onAdd() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Plus, contentDescription = "Tambah transaksi",
                        tint = Color.White, modifier = Modifier.size(30.dp)
                    )
                }
                NavItem(AppIcons.Pie, "Budget", tab == Tab.BUDGET) { onTab(Tab.BUDGET) }
                NavItem(AppIcons.User, "Profil", tab == Tab.PROFILE) { onTab(Tab.PROFILE) }
            }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) LavenderSurface else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon, contentDescription = label,
            tint = if (selected) PrimaryIndigo else MutedColor,
            modifier = Modifier.size(23.dp)
        )
        Text(
            label, fontSize = 11.sp,
            color = if (selected) PrimaryIndigo else MutedColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(PrimaryGradient)
                .padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
            )
            Column {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Wallet, contentDescription = null,
                        tint = Color.White, modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Selamat datang di UangKu", fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold, color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Catat keuanganmu dengan tenang dan rapi, langsung dari HP ini.",
                    color = Color.White.copy(alpha = 0.88f), fontSize = 14.sp
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OnboardingChip(AppIcons.Lock, "Full offline")
                    OnboardingChip(AppIcons.Ban, "Tanpa login")
                    OnboardingChip(AppIcons.Smartphone, "Data di HP ini")
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        AppCard {
            Text("Kenalan dulu yuk", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = InkColor)
            Spacer(Modifier.height(4.dp))
            Text(
                "Nama dan dompet pertamamu, setelah itu langsung bisa mencatat.",
                color = MutedColor, fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            AppTextField(name, { name = it }, "Nama kamu")
            Spacer(Modifier.height(12.dp))
            AppTextField(walletName, { walletName = it }, "Nama dompet pertama")
            Spacer(Modifier.height(14.dp))
            Text("Ikon dompet", color = MutedColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            IconPicker(selected = walletIcon, choices = WalletIcons) { walletIcon = it }
            Spacer(Modifier.height(14.dp))
            AmountField(
                digits = initialDigits, onDigitsChange = { initialDigits = it },
                label = "Saldo awal (opsional, tidak dihitung pemasukan)"
            )
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error!!, color = ExpenseRed, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        GradientButton("Mulai Sekarang", onClick = {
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
        })
        Spacer(Modifier.height(12.dp))
        Text(
            "Semua data tersimpan di HP ini saja, tanpa internet.",
            color = MutedColor, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OnboardingChip(icon: ImageVector, text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.20f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon, contentDescription = null, tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.size(5.dp))
            Text(text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PinLockScreen(expectedHash: String, userName: String, onUnlocked: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .background(PrimaryGradient),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Lock, contentDescription = null,
                tint = Color.White, modifier = Modifier.size(42.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (userName.isNotBlank()) "Halo, $userName" else "UangKu terkunci",
            fontSize = 24.sp, fontWeight = FontWeight.Bold, color = InkColor
        )
        Spacer(Modifier.height(4.dp))
        Text("Masukkan PIN 4 digit untuk membuka UangKu.", color = MutedColor, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in 0 until 4) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (i < pin.length) PrimaryIndigo else LavenderDeep)
                )
            }
        }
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
            shape = RoundedCornerShape(16.dp),
            colors = appFieldColors()
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, color = ExpenseRed, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}
