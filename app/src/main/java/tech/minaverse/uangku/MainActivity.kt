package tech.minaverse.uangku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Controller(val store: Store, private val appContext: android.content.Context? = null) {
    var snap by mutableStateOf(store.snapshot())
        private set

    fun reload() {
        snap = store.snapshot()
        appContext?.let { UangKuWidgetProvider.updateAll(it) }
    }
}

enum class Tab { HOME, TRANSACTIONS, REPORT, PROFILE }

sealed interface Overlay {
    data object None : Overlay
    data class AddTx(val initialType: TxType, val prefillAmount: Long = 0L, val prefillDescription: String = "") : Overlay
    data object Transfer : Overlay
    data class EditTx(val txId: Long) : Overlay
    data object Budget : Overlay
    data object Categories : Overlay
    data object CardTheme : Overlay
    data object Goals : Overlay
    data object Challenges : Overlay
    data object Scan : Overlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        installCrashCapture()
        val store = Store(applicationContext)
        store.generateRecurring()
        ReminderScheduler.schedule(applicationContext)
        setContent {
            val controller = remember { Controller(store, applicationContext) }
            val snap = controller.snap
            // Read unconditionally: a composable call inside a when-branch
            // changes the slot table whenever the theme mode switches.
            val systemDark = isSystemInDarkTheme()
            val dark = when (snap.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }
            val palette = (if (dark) DarkPalette else LightPalette)
                .withGlass(snap.glassEffect)
            val strings = stringsFor(snap.language)
            val view = LocalView.current
            SideEffect {
                // Never let status-bar styling crash the app: the view
                // context is not guaranteed to be the activity itself.
                runCatching {
                    val activity = view.context as? ComponentActivity ?: return@runCatching
                    WindowCompat.getInsetsController(activity.window, view).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
            }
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
                colorScheme = if (dark) darkColorScheme(
                    primary = palette.primary,
                    secondary = palette.violet,
                    background = palette.bg,
                    surface = palette.surface,
                    onBackground = palette.textPrimary,
                    onSurface = palette.textPrimary,
                    outline = palette.border
                ) else lightColorScheme(
                    primary = palette.primary,
                    secondary = PrimaryBlue,
                    background = palette.bg,
                    surface = palette.surface,
                    onBackground = palette.textPrimary,
                    onSurface = palette.textPrimary,
                    outline = palette.border
                )
            ) {
                CompositionLocalProvider(
                    LocalTextStyle provides TextStyle(fontFamily = JakartaFontFamily),
                    LocalPalette provides palette,
                    LocalStrings provides strings,
                    LocalLanguage provides snap.language
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = palette.bg) {
                        // Ambient gradient wash when the Gradient Effect
                        // is on, so translucent glass cards pick up
                        // color; solid bg when off (public style).
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.glassBackgroundBrush())
                        ) {
                            UangKuApp(controller)
                            CrashReportOverlay()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UangKuApp(controller: Controller) {
    val p = LocalPalette.current
    val snap = controller.snap
    var unlocked by remember { mutableStateOf(false) }
    // Hoisted above the early returns so the slot table stays stable when
    // onboarding/PIN state flips.
    var tab by remember { mutableStateOf(Tab.HOME) }
    var overlay by remember { mutableStateOf<Overlay>(Overlay.None) }
    var showPlusSheet by remember { mutableStateOf(false) }
    var focusReminder by remember { mutableStateOf(false) }

    if (snap.pinHash != null && !unlocked) {
        PinLockScreen(expectedHash = snap.pinHash, userName = snap.userName) { unlocked = true }
        return
    }
    if (!snap.onboarded) {
        OnboardingScreen(controller)
        return
    }

    BackHandler(enabled = overlay != Overlay.None) { overlay = Overlay.None }

    // Single source of top/bottom insets: Scaffold applies systemBars
    // padding to content, so screens must NOT add statusBarsPadding()
    // again (that double inset caused the huge empty space at the top).
    Scaffold(
        // Transparent so the ambient glass background (or solid bg
        // when the Gradient Effect is off) shows through.
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.systemBars,
        bottomBar = {
            if (overlay == Overlay.None) {
                BottomBar(
                    tab = tab,
                    onTab = { tab = it },
                    onAdd = { showPlusSheet = true }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = overlay,
                transitionSpec = {
                    // Overlays slide in from the right, back out to the right.
                    val opening = targetState != Overlay.None
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) {
                        if (opening) it / 10 else -it / 10
                    }) togetherWith (fadeOut(tween(140)) + slideOutHorizontally(tween(140)) {
                        if (opening) -it / 10 else it / 10
                    })
                },
                label = "overlayTransition"
            ) { current ->
                when (current) {
                    is Overlay.AddTx -> AddTransactionScreen(
                        controller = controller,
                        initialType = current.initialType,
                        onClose = { overlay = Overlay.None },
                        onTransfer = { overlay = Overlay.Transfer },
                        prefillAmount = current.prefillAmount,
                        prefillDescription = current.prefillDescription
                    )
                    is Overlay.Goals -> GoalsScreen(
                        controller = controller,
                        onClose = { overlay = Overlay.None }
                    )
                    is Overlay.Challenges -> ChallengesScreen(
                        controller = controller,
                        onClose = { overlay = Overlay.None }
                    )
                    is Overlay.Scan -> ScanScreen(
                        controller = controller,
                        onClose = { overlay = Overlay.None },
                        onResult = { amount, merchant ->
                            overlay = Overlay.AddTx(TxType.EXPENSE, amount, merchant)
                        }
                    )
                    is Overlay.Transfer -> TransferScreen(
                        controller = controller,
                        onClose = { overlay = Overlay.None }
                    )
                    is Overlay.Budget -> BudgetScreen(
                        controller = controller,
                        onClose = { overlay = Overlay.None }
                    )
                    is Overlay.Categories -> CategoryManageScreen(
                        controller = controller,
                        onClose = { overlay = Overlay.None }
                    )
                    is Overlay.CardTheme -> CardThemeScreen(
                        controller = controller,
                        onClose = { overlay = Overlay.None }
                    )
                    is Overlay.EditTx -> EditTransactionScreen(
                        controller = controller,
                        txId = current.txId,
                        onClose = { overlay = Overlay.None }
                    )
                    Overlay.None -> AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            val direction =
                                if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(tween(180)) + slideInHorizontally(tween(180)) {
                                direction * it / 12
                            }) togetherWith (fadeOut(tween(140)) + slideOutHorizontally(tween(140)) {
                                -direction * it / 12
                            })
                        },
                        label = "tabTransition"
                    ) { currentTab ->
                        when (currentTab) {
                            Tab.HOME -> HomeScreen(
                                controller = controller,
                                onAddTx = { overlay = Overlay.AddTx(it) },
                                onTransfer = { overlay = Overlay.Transfer },
                                onOpenBudget = { overlay = Overlay.Budget },
                                onSeeAllTransactions = { tab = Tab.TRANSACTIONS },
                                onEditTx = { overlay = Overlay.EditTx(it) },
                                onOpenReport = { tab = Tab.REPORT },
                                onOpenGoals = { overlay = Overlay.Goals },
                                onOpenScan = { overlay = Overlay.Scan },
                                onOpenChallenges = { overlay = Overlay.Challenges },
                                onOpenReminder = {
                                    focusReminder = true
                                    tab = Tab.PROFILE
                                }
                            )
                            Tab.TRANSACTIONS -> TransactionsScreen(
                                controller = controller,
                                onEditTx = { overlay = Overlay.EditTx(it) }
                            )
                            // Report is a tab now; onClose is a no-op until
                            // Report.kt gains a tabMode param to hide its
                            // back chevron.
                            Tab.REPORT -> ReportScreen(
                                controller = controller,
                                onClose = {},
                                tabMode = true
                            )
                            Tab.PROFILE -> ProfileScreen(
                                controller = controller,
                                onOpenCategories = { overlay = Overlay.Categories },
                                onOpenCardTheme = { overlay = Overlay.CardTheme },
                                focusReminder = focusReminder,
                                onFocusReminderHandled = { focusReminder = false }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlusSheet) {
        PlusSheet(
            onDismiss = { showPlusSheet = false },
            onManual = {
                showPlusSheet = false
                overlay = Overlay.AddTx(TxType.EXPENSE)
            },
            onScan = {
                showPlusSheet = false
                overlay = Overlay.Scan
            },
            onTransfer = {
                showPlusSheet = false
                overlay = Overlay.Transfer
            }
        )
    }
}

@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit, onAdd: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Gradient Effect off: solid nav surface, soft shadow, thin
        // border (public style; glassCardBrush is solid surface and
        // glassBorderBrush the solid border). On: translucent liquid
        // glass gradient with bright edge and indigo-tinted shadow.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (p.glassEnabled) 8.dp else 14.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = if (p.glassEnabled) {
                        p.primary.copy(alpha = 0.25f)
                    } else Color.Black,
                    spotColor = if (p.glassEnabled) {
                        p.primary.copy(alpha = 0.45f)
                    } else Color.Black
                )
                .clip(RoundedCornerShape(30.dp))
                .background(p.glassCardBrush())
                .border(
                    if (p.glassEnabled) 1.5.dp else 1.dp,
                    p.glassBorderBrush(),
                    RoundedCornerShape(30.dp)
                )
        ) {
            // Five equal-weight slots: the center + sits at the exact
            // horizontal center regardless of label lengths on either side.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { NavItem(AppIcons.Home, s.home, tab == Tab.HOME) { onTab(Tab.HOME) } }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { NavItem(AppIcons.List, s.transactions, tab == Tab.TRANSACTIONS) { onTab(Tab.TRANSACTIONS) } }
                val addSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                Box(
                    modifier = Modifier
                        .pressScale(addSource)
                        .size(58.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(PrimaryGradient)
                        .then(if (p.glassEnabled) Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape) else Modifier)
                        .clickable(interactionSource = addSource, indication = null) { onAdd() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Plus, contentDescription = s.addTransaction,
                        tint = Color.White, modifier = Modifier.size(30.dp)
                    )
                }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { NavItem(AppIcons.Chart, s.reportTitle, tab == Tab.REPORT) { onTab(Tab.REPORT) } }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { NavItem(AppIcons.User, s.profile, tab == Tab.PROFILE) { onTab(Tab.PROFILE) } }
            }
        }
    }
}

/**
 * Center + menu: choose how to record — manual entry, receipt scan, or
 * moving balance between wallets. Dismisses on scrim tap, back, or swipe;
 * picking an option closes the sheet and opens that overlay.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlusSheet(
    onDismiss: () -> Unit,
    onManual: () -> Unit,
    onScan: () -> Unit,
    onTransfer: () -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = p.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                s.plusSheetTitle, fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold, color = p.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(s.plusSheetSubtitle, color = p.textSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(18.dp))
            PlusOptionCard(
                icon = AppIcons.Pencil,
                iconBg = p.lavender,
                iconTint = p.primary,
                title = s.plusManualTitle,
                subtitle = s.plusManualSubtitle,
                onClick = onManual
            )
            Spacer(Modifier.height(12.dp))
            PlusOptionCard(
                icon = AppIcons.ScanFrame,
                iconBg = null,
                iconTint = Color.White,
                title = s.scanReceipt,
                subtitle = s.plusScanSubtitle,
                badge = s.plusScanBadge,
                highlighted = true,
                onClick = onScan
            )
            Spacer(Modifier.height(12.dp))
            PlusOptionCard(
                icon = AppIcons.Swap,
                iconBg = p.successSoft,
                iconTint = p.success,
                title = s.transfer,
                subtitle = s.plusTransferSubtitle,
                onClick = onTransfer
            )
        }
    }
}

@Composable
private fun PlusOptionCard(
    icon: ImageVector,
    iconBg: Color?,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(p.glassCardBrush())
            .border(
                width = if (highlighted) 1.5.dp else 1.dp,
                brush = if (highlighted) {
                    Brush.linearGradient(listOf(p.primary, p.violet.copy(alpha = 0.55f)))
                } else p.glassBorderBrush(),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .then(
                    // Null background = the highlighted scan option,
                    // which carries the primary gradient instead.
                    if (iconBg != null) Modifier.glassTint(iconBg, RoundedCornerShape(16.dp), strength = 3.4f, flat = iconBg)
                    else Modifier.background(PrimaryGradient)
                        .then(if (p.glassEnabled) Modifier.border(1.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(16.dp)) else Modifier)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon, contentDescription = null,
                tint = iconTint, modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontSize = 16.sp,
                fontWeight = FontWeight.Bold, color = p.textPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = p.textSecondary, fontSize = 13.sp)
        }
        Spacer(Modifier.width(10.dp))
        if (badge != null) {
            Box(
                modifier = Modifier
                    .glassTint(p.primary, RoundedCornerShape(50), strength = 0.65f, flat = p.lavender)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    badge, color = p.primary, fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            Icon(
                imageVector = AppIcons.ChevronRight, contentDescription = null,
                tint = p.textMuted, modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    // Fill the whole (equal-weight) tab slot so the selected pill is
    // the same width in every slot and centered in it, instead of
    // shrinking to each label's width (narrow on Home, wide on
    // Transaksi). The 2.dp inset keeps a small gap to the
    // neighbouring slots / center + button, which is unchanged.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
            .pressScale(source)
            .then(
                if (selected) Modifier.glassTint(p.primary, RoundedCornerShape(20.dp), strength = 0.55f, flat = p.navActive)
                else Modifier.clip(RoundedCornerShape(20.dp))
            )
            .clickable(interactionSource = source, indication = null) { onClick() }
            .padding(horizontal = 1.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon, contentDescription = label,
            tint = if (selected) p.primary else p.textSecondary,
            modifier = Modifier.size(23.dp)
        )
        Text(
            // One size in both modes, full pill width and centered:
            // the longest label (Transaksi) fits without truncation
            // instead of ellipsizing inside a label-width pill.
            label, fontSize = 10.sp, maxLines = 1, softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (selected) p.primary else p.textSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Subtle press feedback: scales the element to 0.97 while [source] is
 * pressed. Pair with clickable(interactionSource = source, indication = null).
 */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(90),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Process-session record for one-shot entrance animations.
 *
 * LazyColumn disposes items that scroll far enough away, so a plain
 * remember inside an item forgets that the item was already shown and
 * replays its fade/slide when it scrolls back into view. Keeping the
 * record outside composition makes every entrance play at most once.
 * The entrance window also closes after the first frame: sections that
 * are first composed later because the user scrolled to them appear
 * instantly instead of animating under the user's finger.
 */
internal object EntranceAnimationSession {
    private val seenKeys = mutableSetOf<String>()
    private var entranceWindowOpen = true

    /** True only for the first composition during the entrance window. */
    fun claimEntrance(key: String): Boolean =
        entranceWindowOpen && seenKeys.add(key)

    /** True only the first time [key] is claimed in this process. */
    fun claimOnce(key: String): Boolean = seenKeys.add(key)

    fun closeEntranceWindow() {
        entranceWindowOpen = false
    }
}

/** Staggered fade/slide-in for list sections; [index] sets the delay. */
@Composable
fun Modifier.staggerIn(index: Int): Modifier {
    val shouldAnimate = remember(index) {
        EntranceAnimationSession.claimEntrance("stagger-$index")
    }
    var shown by remember(index) { mutableStateOf(!shouldAnimate) }
    androidx.compose.runtime.LaunchedEffect(index, shouldAnimate) {
        if (shouldAnimate) {
            shown = true
            // Everything composed for the first frame has claimed its
            // entrance by now; later first compositions are scroll
            // arrivals and must not animate.
            withFrameNanos { }
            EntranceAnimationSession.closeEntranceWindow()
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = 150,
            delayMillis = if (shouldAnimate) index.coerceIn(0, 7) * 20 else 0
        ),
        label = "staggerIn"
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 36f
    }
}

@Composable
private fun OnboardingScreen(controller: Controller) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var walletName by remember(s) { mutableStateOf(s.defaultWalletName) }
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
            if (p.glassEnabled) {
                GradientBubble(size = 120, x = 190, y = -50, alpha = 0.14f)
                GradientBubble(size = 64, x = 252, y = 66, alpha = 0.11f)
            } else {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                )
            }
            Column {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .glassOnGradient(RoundedCornerShape(20.dp), publicAlpha = 0.22f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Wallet, contentDescription = null,
                        tint = Color.White, modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    s.welcomeTitle, fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold, color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    s.welcomeSubtitle,
                    color = Color.White.copy(alpha = 0.88f), fontSize = 14.sp
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OnboardingChip(AppIcons.Lock, s.fullOffline)
                    OnboardingChip(AppIcons.Ban, s.noLogin)
                    OnboardingChip(AppIcons.Smartphone, s.dataOnThisPhone)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        AppCard {
            Text(s.getToKnow, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = p.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                s.getToKnowSubtitle,
                color = p.textSecondary, fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            AppTextField(name, { name = it }, s.yourName)
            Spacer(Modifier.height(12.dp))
            AppTextField(walletName, { walletName = it }, s.firstWalletName)
            Spacer(Modifier.height(14.dp))
            Text(s.walletIcon, color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            IconPicker(selected = walletIcon, choices = WalletIcons) { walletIcon = it }
            Spacer(Modifier.height(14.dp))
            AmountField(
                digits = initialDigits, onDigitsChange = { initialDigits = it },
                label = s.initialBalanceOptional
            )
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error!!, color = p.danger, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        GradientButton(s.startNow, onClick = {
            when {
                name.isBlank() -> error = s.fillNameFirst
                walletName.isBlank() -> error = s.walletNameEmpty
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
            s.dataStoredOnlyHere,
            color = p.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OnboardingChip(icon: ImageVector, text: String) {
    Box(
        modifier = Modifier
            .glassOnGradient(RoundedCornerShape(50))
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
    val p = LocalPalette.current
    val s = LocalStrings.current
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
                .background(PrimaryGradient)
                .then(if (p.glassEnabled) Modifier.border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Lock, contentDescription = null,
                tint = Color.White, modifier = Modifier.size(42.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (userName.isNotBlank()) s.helloName(userName) else s.uangkuLocked,
            fontSize = 24.sp, fontWeight = FontWeight.Bold, color = p.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(s.enterPin, color = p.textSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in 0 until 4) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (i < pin.length) p.primary else p.lavenderDeep)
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
                        error = s.wrongPin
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
            Text(error!!, color = p.danger, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

// ---------------- crash capture (diagnostics) ----------------

private const val CRASH_FILE_NAME = "last_crash.txt"

/**
 * Saves the stack trace of any uncaught exception to filesDir so the next
 * launch can show it (see [CrashReportOverlay]). The previous handler still
 * runs, so crash behavior itself is unchanged.
 */
private fun ComponentActivity.installCrashCapture() {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        runCatching {
            val trace = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            File(filesDir, CRASH_FILE_NAME).writeText(
                "UangKu crash\n$stamp\nThread: ${thread.name}\n\n$trace"
            )
        }
        previous?.uncaughtException(thread, throwable)
    }
}

/** Shows the previous crash's stack trace once, if one was captured. */
@Composable
private fun CrashReportOverlay() {
    val context = LocalContext.current
    val p = LocalPalette.current
    var crashText by remember {
        mutableStateOf(
            runCatching {
                File(context.filesDir, CRASH_FILE_NAME)
                    .takeIf { it.exists() && it.length() > 0L }
                    ?.readText()
            }.getOrNull()
        )
    }
    val text = crashText ?: return
    AlertDialog(
        onDismissRequest = { /* must use the button so the file is cleared */ },
        containerColor = p.surface,
        title = {
            Text(
                "Crash terakhir / Last crash",
                fontWeight = FontWeight.Bold, color = p.textPrimary
            )
        },
        text = {
            Column {
                Text(
                    "Screenshot layar ini lalu kirim ke developer ya. / " +
                        "Please screenshot this and send it to the developer.",
                    color = p.textSecondary, fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surfaceVariant)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text, color = p.textPrimary, fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching { File(context.filesDir, CRASH_FILE_NAME).delete() }
                crashText = null
            }) {
                Text("Tutup & hapus / Close & clear", color = p.primary)
            }
        }
    )
}
