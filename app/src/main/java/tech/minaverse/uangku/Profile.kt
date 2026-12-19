package tech.minaverse.uangku

import android.content.Intent
import android.net.Uri
import java.time.LocalDate
import java.time.YearMonth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    controller: Controller,
    onOpenCategories: () -> Unit,
    onOpenCardTheme: () -> Unit,
    onOpenStatementImport: () -> Unit = {},
    onOpenWalletManage: () -> Unit = {},
    onOpenRecurring: () -> Unit = {},
    onOpenBills: () -> Unit = {},
    focusReminder: Boolean = false,
    onFocusReminderHandled: () -> Unit = {}
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val context = LocalContext.current
    var name by remember(snap.userName) { mutableStateOf(snap.userName) }
    var message by remember { mutableStateOf<String?>(null) }
    var pinDialog by remember { mutableStateOf<String?>(null) } // "set" | "change" | "remove"
    var confirmWipe by remember { mutableStateOf(false) }
    var backupExpanded by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showEditName by remember { mutableStateOf(false) }
    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var showReminderTime by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    // Arriving from the Home bell: open the reminder time settings
    // straight away, then clear the request so it does not reopen.
    LaunchedEffect(focusReminder) {
        if (focusReminder) {
            showReminderTime = true
            onFocusReminderHandled()
        }
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            controller.store.setMeta("reminder_enabled", "1")
            controller.reload()
            ReminderScheduler.schedule(context, true, snap.reminderHour, snap.reminderMinute)
        } else {
            message = s.reminderPermissionNeeded
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackup
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                message = s.backupSaved
            } catch (_: Exception) {
                message = s.backupSaveFailed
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
                    ?: throw IllegalStateException(s.emptyFile)
                controller.store.importJson(text)
                controller.reload()
                BillReminderScheduler.schedule(context)
                message = s.backupRestored
            } catch (e: Exception) {
                message = "${s.backupRestoreFailed(e.message ?: s.emptyFile)}. " +
                    s.dataUnchanged
            }
        }
    }

    // Custom avatar photo: gallery pick, then crop editor; save there.
    val avatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pendingAvatarUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(s.profileTitle, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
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
                GradientBubble(size = 140, x = 190, y = -60, alpha = if (p.glassEnabled) 0.14f else 0.10f)
                if (p.glassEnabled) GradientBubble(size = 76, x = 248, y = 84, alpha = 0.11f)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarCircle(snap.userName, size = 64, onGradient = true, avatar = snap.avatar)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    snap.userName, color = Color.White, fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .shadow(4.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .clickable {
                                            name = snap.userName
                                            showEditName = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Pencil,
                                        contentDescription = s.editName,
                                        tint = Color(0xFF4F46E5),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AppIcons.Lock, contentDescription = null,
                                    tint = Color.White, modifier = Modifier.size(10.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    s.dataStoredLocally,
                                    color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProfileStat("${snap.wallets.size}", s.walletsLabel, Modifier.weight(1f))
                        ProfileStat("${snap.transactions.size}", s.transactions, Modifier.weight(1f))
                        ProfileStat("${snap.recurringRules.size}", s.recurringLabel, Modifier.weight(1f))
                    }
                }
            }
        }
        if (message != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassTint(p.primary, RoundedCornerShape(18.dp), strength = 0.6f, flat = p.lavender)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Info, contentDescription = null,
                            tint = p.primary, modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(message!!, color = p.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = AppIcons.Close, contentDescription = s.close,
                            tint = p.textSecondary,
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
                SectionTitle(s.displayGroup)
                Spacer(Modifier.height(8.dp))
                SettingMenuRow(
                    icon = AppIcons.Sparkles,
                    title = s.balanceCardTheme,
                    subtitle = s.balanceCardThemeName(snap.balanceCardTheme)
                ) { onOpenCardTheme() }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCategories() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircle(AppIcons.Tag, p.lavender, size = 48, tint = p.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.manageCategories, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 15.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.categoriesSummary(
                                snap.categories.size,
                                snap.categories.count { it.hidden }
                            ),
                            color = p.textSecondary, fontSize = 12.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = AppIcons.ChevronRight, contentDescription = null,
                        tint = p.textSecondary, modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingMenuRow(
                    icon = AppIcons.Globe,
                    title = s.languageSetting,
                    subtitle = snap.language.nativeName
                ) { showLanguageDialog = true }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingMenuRow(
                    icon = if (p.isDark) AppIcons.Moon else AppIcons.Sun,
                    title = s.appearanceSetting,
                    subtitle = when (snap.themeMode) {
                        ThemeMode.LIGHT -> s.themeLight
                        ThemeMode.DARK -> s.themeDark
                        ThemeMode.SYSTEM -> s.themeSystem
                    }
                ) { showThemeDialog = true }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircle(AppIcons.Bell, p.lavender, size = 48, tint = p.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.reminderTitle, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 15.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.reminderSubtitle,
                            color = p.textSecondary, fontSize = 12.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = snap.reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && ReminderScheduler.needsPermission(context)) {
                                notifPermissionLauncher.launch(
                                    android.Manifest.permission.POST_NOTIFICATIONS
                                )
                            } else {
                                controller.store.setMeta(
                                    "reminder_enabled", if (enabled) "1" else "0"
                                )
                                controller.reload()
                                if (enabled) {
                                    ReminderScheduler.schedule(
                                        context, true, snap.reminderHour, snap.reminderMinute
                                    )
                                } else {
                                    ReminderScheduler.cancel(context)
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = p.primary
                        )
                    )
                }
                if (snap.reminderEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showReminderTime = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            s.reminderTime, color = p.textPrimary, fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "%02d:%02d".format(snap.reminderHour, snap.reminderMinute),
                            color = p.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                    }
                }
            }
        }
        item {
            AppCard {
                SectionTitle(s.walletGroup)
                Spacer(Modifier.height(8.dp))
                SettingMenuRow(
                    icon = AppIcons.Wallet,
                    title = s.manageWallets,
                    subtitle = s.manageWalletsSubtitle
                ) { onOpenWalletManage() }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingMenuRow(
                    icon = AppIcons.Upload,
                    title = s.importStatement,
                    subtitle = "PDF · CSV · " + s.imageWord
                ) { onOpenStatementImport() }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingMenuRow(
                    icon = AppIcons.Repeat,
                    title = s.recurringTransactions,
                    subtitle = if (snap.recurringRules.isEmpty()) {
                        s.noneYet
                    } else {
                        s.activeMonthly(snap.recurringRules.size)
                    }
                ) { onOpenRecurring() }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingMenuRow(
                    icon = AppIcons.Bill,
                    title = s.billsTitle,
                    subtitle = s.billsProfileSubtitle(snap.bills.size)
                ) { onOpenBills() }
            }
        }
        item {
            AppCard {
                SectionTitle(s.privacySecurity)
                Spacer(Modifier.height(8.dp))
                SettingSwitchRow(
                    icon = AppIcons.EyeOff, iconBg = p.lavender,
                    title = s.hideBalanceSetting,
                    subtitle = s.hideBalanceSettingHint,
                    checked = snap.hideBalanceDefault
                ) { checked ->
                    controller.store.setMeta("hide_balance_default", if (checked) "1" else "0")
                    controller.reload()
                }
                HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                SettingSwitchRow(
                    icon = AppIcons.Lock, iconBg = p.warningSoft, iconTint = p.warning,
                    title = s.pinLock,
                    subtitle = if (snap.pinHash == null)
                        s.pinLockHint else s.pinActive,
                    checked = snap.pinHash != null
                ) { checked ->
                    pinDialog = if (checked) "set" else "remove"
                }
                if (snap.pinHash != null) {
                    TextButton(onClick = { pinDialog = "change" }) {
                        Text(s.changePin, color = p.primary, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                    SettingSwitchRow(
                        icon = AppIcons.Lock, iconBg = p.lavender,
                        title = s.biometricUnlock,
                        subtitle = when {
                            !biometricAvailable(context) -> s.biometricNone
                            else -> s.biometricHint
                        },
                        checked = snap.biometricEnabled
                    ) { checked ->
                        if (checked && !biometricAvailable(context)) {
                            message = s.biometricEnrollFirst
                        } else {
                            controller.store.setMeta(
                                "biometric_enabled", if (checked) "1" else "0"
                            )
                            controller.reload()
                        }
                    }
                }
                HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                val chevronRotation by animateFloatAsState(
                    targetValue = if (backupExpanded) 180f else 0f,
                    animationSpec = tween(220),
                    label = "backupChevron"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { backupExpanded = !backupExpanded }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircle(AppIcons.Download, p.lavender, size = 48, tint = p.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.exportImport, fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary, fontSize = 15.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.backupSubtitle,
                            color = p.textSecondary, fontSize = 12.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = AppIcons.ChevronDown, contentDescription = null,
                        tint = p.textSecondary,
                        modifier = Modifier.size(20.dp).rotate(chevronRotation)
                    )
                }
                AnimatedVisibility(
                    visible = backupExpanded,
                    enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220)) + fadeOut(tween(160))
                ) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            s.backupDescription,
                            color = p.textSecondary, fontSize = 12.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                GradientButton(s.export, icon = AppIcons.Download, onClick = {
                                    pendingBackup = controller.store.exportJson()
                                    backupLauncher.launch("uangku-backup.json")
                                })
                            }
                            SoftButton(
                                s.`import`,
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
            }
        }
        item {
            AppCard {
                SectionTitle(s.helpGroup)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAbout = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircle(AppIcons.Heart, p.lavender, size = 48, tint = p.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.aboutUangKu, fontWeight = FontWeight.Bold,
                            color = p.textPrimary, maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.aboutDescription,
                            color = p.textSecondary, fontSize = 12.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = AppIcons.ChevronRight, contentDescription = null,
                        tint = p.textMuted, modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(
                    color = p.border.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openUrl(context, "https://t.me/minaverse_dev") }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftIconCircle(
                        AppIcons.Telegram, Color(0xFFE3F3FC), size = 48,
                        tint = Color(0xFF229ED9)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            s.supportTitle, fontWeight = FontWeight.Bold,
                            color = p.textPrimary, maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.supportSubtitle,
                            color = p.textSecondary, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = AppIcons.ChevronRight, contentDescription = null,
                        tint = p.textMuted, modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .glassTint(p.danger, RoundedCornerShape(18.dp), strength = 0.55f, flat = p.dangerSoft)
                    .clickable { confirmWipe = true },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Trash, contentDescription = null,
                        tint = p.danger, modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(s.deleteAllData, color = p.danger, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }

    if (showAbout) {
        AboutUangKuSheet(controller) { showAbout = false }
    }

    if (showEditName) {
        // Bottom sheet in the same style as the language / wallet sheets.
        AppBottomSheet(onDismiss = { showEditName = false }) {
            SheetHeader(
                title = s.editProfile,
                subtitle = name.ifBlank { snap.userName }
            ) {
                AvatarCircle(
                    name.ifBlank { snap.userName }, size = 52,
                    avatar = snap.avatar
                )
            }
            Spacer(Modifier.height(18.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                // Name first, avatar choices below.
                AppTextField(name, { name = it }, s.nameLabel)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarCircle(name.ifBlank { snap.userName }, size = 40,
                        avatar = snap.avatar)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(s.chooseAvatar, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            color = p.textPrimary)
                        Text(snap.avatar.let {
                            if (AvatarPackage.isPhoto(it)) s.avatarPhoto
                            else AvatarPackage.option(it)?.id
                                ?.replaceFirstChar { c -> c.uppercaseChar() }
                                ?: s.avatarInitial
                        }, color = p.textSecondary, fontSize = 12.sp)
                    }
                }
                // Avatar package grid: initial, presets, custom photo.
                val choices = listOf(AvatarPackage.INITIAL) +
                    AvatarPackage.options.map { it.id } + listOf("photo")
                choices.chunked(5).forEach { rowChoices ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowChoices.forEach { choice ->
                            val selected = if (choice == "photo")
                                AvatarPackage.isPhoto(snap.avatar)
                            else snap.avatar == choice
                            // weight(1f) cell so circles spread across
                            // the full width instead of clustering left.
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                            Box(
                                modifier = Modifier
                                    .requiredSize(44.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (selected) Modifier.border(
                                            2.dp, p.primary, CircleShape)
                                        else Modifier
                                    )
                                    .clickable {
                                        if (choice == "photo") {
                                            avatarLauncher.launch("image/*")
                                        } else {
                                            controller.store.setMeta("avatar", choice)
                                            controller.reload()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (choice == "photo" &&
                                    !AvatarPackage.isPhoto(snap.avatar)) {
                                    // Empty custom-photo slot: lavender
                                    // disc with a dashed ring (reads as
                                    // "add your photo") + gallery icon.
                                    val dashColor = p.primary.copy(alpha = 0.5f)
                                    Box(
                                        modifier = Modifier.size(40.dp)
                                            .clip(CircleShape)
                                            .background(p.lavender)
                                            .drawBehind {
                                                val stroke = 1.5.dp.toPx()
                                                drawCircle(
                                                    color = dashColor,
                                                    radius = size.minDimension / 2f -
                                                        stroke / 2f,
                                                    style = Stroke(
                                                        width = stroke,
                                                        pathEffect =
                                                            PathEffect.dashPathEffect(
                                                                floatArrayOf(
                                                                    5.dp.toPx(),
                                                                    4.dp.toPx()
                                                                )
                                                            )
                                                    )
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Image,
                                            contentDescription = s.avatarPhoto,
                                            tint = p.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else {
                                    AvatarCircle(
                                        name.ifBlank { snap.userName }, size = 40,
                                        avatar = if (choice == "photo")
                                            snap.avatar else choice
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp).clip(CircleShape)
                                            .background(p.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            }
                        }
                        repeat(5 - rowChoices.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
        }
            Spacer(Modifier.height(16.dp))
            SheetActionButtons(
                cancelLabel = s.cancel,
                confirmLabel = s.save,
                onCancel = { showEditName = false },
                onConfirm = {
                    if (name.isNotBlank()) {
                        controller.store.setMeta("user_name", name.trim())
                        controller.reload()
                        message = s.nameSaved
                        showEditName = false
                    }
                }
            )
        }
    }

    pendingAvatarUri?.let { uri ->
        AvatarCropEditor(
            uri = uri,
            onCancel = { pendingAvatarUri = null },
            onSaved = {
                pendingAvatarUri = null
                controller.store.setMeta(
                    "avatar", AvatarPackage.PHOTO_PREFIX + System.currentTimeMillis()
                )
                controller.reload()
            }
        )
    }

    if (showReminderTime) {
        val timeState = androidx.compose.material3.rememberTimePickerState(
            initialHour = snap.reminderHour,
            initialMinute = snap.reminderMinute,
            is24Hour = true
        )
        AppBottomSheet(onDismiss = { showReminderTime = false }) {
            SheetHeader(
                icon = AppIcons.Bell,
                title = s.reminderTime,
                subtitle = snap.reminderHour.toString().padStart(2, '0') + ":" +
                    snap.reminderMinute.toString().padStart(2, '0')
            )
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.material3.TimePicker(state = timeState)
            }
            Spacer(Modifier.height(16.dp))
            SheetActionButtons(
                cancelLabel = s.cancel,
                confirmLabel = s.save,
                onCancel = { showReminderTime = false },
                onConfirm = {
                    controller.store.setMeta("reminder_hour", timeState.hour.toString())
                    controller.store.setMeta("reminder_minute", timeState.minute.toString())
                    controller.reload()
                    ReminderScheduler.schedule(context, true, timeState.hour, timeState.minute)
                    showReminderTime = false
                }
            )
        }
    }
    if (showLanguageDialog) {
        // Same bottom-sheet style as Export Report (Report.kt):
        // grab handle, title + subtitle, option cards, centered cancel.
        ModalBottomSheet(
            onDismissRequest = { showLanguageDialog = false },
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
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 24.dp)
            ) {
                Text(
                    s.languageSetting, fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold, color = p.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    s.languageSettingHint,
                    color = p.textSecondary, fontSize = 13.sp
                )
                Spacer(Modifier.height(18.dp))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        LanguageOptionCard(
                            lang = lang,
                            selected = snap.language == lang
                        ) {
                            controller.store.setMeta("language", lang.code)
                            controller.reload()
                            showLanguageDialog = false
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showLanguageDialog = false }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        s.cancel, color = p.textSecondary,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (showThemeDialog) {
        // Same bottom-sheet style as the language picker above.
        ModalBottomSheet(
            onDismissRequest = { showThemeDialog = false },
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
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 24.dp)
            ) {
                Text(
                    s.appearanceSetting, fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold, color = p.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    s.appearanceSettingHint,
                    color = p.textSecondary, fontSize = 13.sp
                )
                Spacer(Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppearanceOptionCard(
                        mode = ThemeMode.LIGHT,
                        selected = snap.themeMode == ThemeMode.LIGHT
                    ) {
                        controller.store.setMeta("theme", "light")
                        controller.reload()
                        showThemeDialog = false
                    }
                    AppearanceOptionCard(
                        mode = ThemeMode.DARK,
                        selected = snap.themeMode == ThemeMode.DARK
                    ) {
                        controller.store.setMeta("theme", "dark")
                        controller.reload()
                        showThemeDialog = false
                    }
                    AppearanceOptionCard(
                        mode = ThemeMode.SYSTEM,
                        selected = snap.themeMode == ThemeMode.SYSTEM
                    ) {
                        controller.store.setMeta("theme", "system")
                        controller.reload()
                        showThemeDialog = false
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showThemeDialog = false }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        s.cancel, color = p.textSecondary,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                }
            }
        }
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
                    "remove" -> s.pinLockDisabled
                    "change" -> s.pinChanged
                    else -> s.pinLockEnabled
                }
            }
        )
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = {
                Text(
                    s.deleteAllDataConfirmTitle, fontWeight = FontWeight.Bold,
                    color = p.textPrimary
                )
            },
            text = {
                Text(
                    s.deleteAllDataConfirmBody,
                    color = p.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.store.wipeAll()
                        controller.reload()
                        BillReminderScheduler.schedule(context)
                        confirmWipe = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                ) { Text(s.yesDeleteAll) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) {
                    Text(s.cancel, color = p.primary)
                }
            }
        )
    }
}

@Composable
fun RecurringTransactionsScreen(controller: Controller, onClose: () -> Unit) {
    // Detail page opened from the single Recurring Transactions row
    // in Profile's Wallet group; in-Scaffold overlay like CardTheme.
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var editRule by remember { mutableStateOf<RecurringRule?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                    imageVector = AppIcons.ChevronLeft,
                    contentDescription = s.back,
                    tint = p.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                s.recurringTransactions, fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (message != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassTint(p.primary, RoundedCornerShape(18.dp), strength = 0.6f, flat = p.lavender)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Info, contentDescription = null,
                        tint = p.primary, modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(message!!, color = p.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = AppIcons.Close, contentDescription = s.close,
                        tint = p.textSecondary,
                        modifier = Modifier
                            .clickable { message = null }
                            .padding(4.dp)
                            .size(18.dp)
                    )
                }
            }
        }
        AppCard {
            Text(
                s.recurringSectionHint,
                color = p.textSecondary, fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))
            if (snap.recurringRules.isEmpty()) {
                EmptyState(
                    AppIcons.Repeat, s.noRecurring,
                    s.noRecurringHint
                )
            } else {
                snap.recurringRules.forEachIndexed { index, rule ->
                    RecurringRuleRow(snap, rule) { editRule = rule }
                    if (index < snap.recurringRules.lastIndex) {
                        HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                    }
                }
            }
        }
        // Dashed add button, same as Tambah Dompet / Tambah Tagihan.
        // Always shown, so the empty state has it too.
        val dashColor = p.primary.copy(alpha = 0.55f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .drawBehind {
                    val stroke = 1.5.dp.toPx()
                    drawRoundRect(
                        color = dashColor,
                        cornerRadius = CornerRadius(24.dp.toPx()),
                        style = Stroke(
                            width = stroke,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(7.dp.toPx(), 5.dp.toPx())
                            )
                        )
                    )
                }
                .clickable { showAdd = true }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            PlusLabel(s.addRecurring)
        }
    }
    if (showAdd) {
        RecurringRuleDialog(
            controller = controller,
            rule = null,
            onDismiss = { showAdd = false },
            onDone = { text ->
                showAdd = false
                message = text
            }
        )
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
}

@Composable
fun CardThemeScreen(controller: Controller, onClose: () -> Unit) {
    // In-Scaffold overlay like CategoryManageScreen, NOT a Dialog:
    // a Dialog is its own window and kept black status/nav bar
    // strips despite decorFitsSystemWindows/transparent colors.
    // As an overlay it inherits the activity window, transparent
    // bars and Scaffold systemBars insets exactly like Kelola
    // Kategori. Back is handled by UangKuApp's BackHandler.
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val context = LocalContext.current
    var pendingWallpaperUri by remember { mutableStateOf<Uri?>(null) }
    // Measured aspect of the preview below, which replicates the
    // Home balance card metrics exactly (same width padding, same
    // content height), so it equals the applied Home card aspect
    // on this device/font scale. Passed to the crop editor; the
    // old fixed 2.2 frame did not match the ~1.6 Home card and
    // ContentScale.Crop re-cropped the saved photo on Home.
    var cardAspect by remember {
        mutableFloatStateOf(CardWallpaper.TARGET_ASPECT)
    }
    val wallpaperLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pendingWallpaperUri = uri
    }

    pendingWallpaperUri?.let { uri ->
        val ym = YearMonth.now()
        val monthTxs = snap.transactions.filter { YearMonth.from(it.date) == ym }
        WallpaperCropEditor(
            uri = uri,
            aspect = cardAspect,
            totalBalanceText = if (snap.hideBalanceDefault) "Rp ••••••"
                else formatRupiah(snap.totalBalance),
            incomeLabel = s.income,
            incomeText = if (snap.hideBalanceDefault) "Rp ••••••"
                else formatRupiah(
                    monthTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
                ),
            expenseLabel = s.expense,
            expenseText = if (snap.hideBalanceDefault) "Rp ••••••"
                else formatRupiah(
                    monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
                ),
            onCancel = { pendingWallpaperUri = null },
            onSaved = {
                pendingWallpaperUri = null
                controller.store.setMeta(
                    "balance_card_wallpaper", System.currentTimeMillis().toString()
                )
                controller.store.setMeta(
                    "balance_card_theme", BalanceCardTheme.CUSTOM.metaValue
                )
                controller.reload()
            }
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                    imageVector = AppIcons.ChevronLeft,
                    contentDescription = s.back,
                    tint = p.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                s.balanceCardTheme, fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            s.balanceCardThemeHint,
            color = p.textSecondary, fontSize = 12.sp
        )
        // One large live preview of the selected theme at
        // the top; the selectors below are small tiles so
        // the page stays calm instead of repeating the
        // full card for every theme.
        val previewYm = YearMonth.now()
        val previewMonthTxs = snap.transactions.filter {
            YearMonth.from(it.date) == previewYm
        }
        val previewIncome = previewMonthTxs
            .filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val previewExpense = previewMonthTxs
            .filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val customSelected =
            snap.balanceCardTheme == BalanceCardTheme.CUSTOM
        val customBitmap = rememberCardWallpaper(
            snap.balanceCardWallpaper
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // Natural content height with Home card metrics
                // (below), measured for the crop editor. Forcing
                // a fixed aspect here (old 2.2) made preview and
                // editor agree with each other but not with the
                // taller Home card, where Crop trimmed the sides.
                .onSizeChanged {
                    if (it.width > 0 && it.height > 0) {
                        cardAspect = it.width.toFloat() / it.height
                    }
                }
                .clip(RoundedCornerShape(28.dp))
                .background(snap.balanceCardTheme.brush)
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.35f),
                    RoundedCornerShape(28.dp)
                )
        ) {
            if (customSelected && customBitmap != null) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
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
            GradientSheen()
            GradientBubble(size = 150, x = 190, y = -70, alpha = 0.16f)
            GradientBubble(size = 80, x = 270, y = 70, alpha = 0.12f)
            // Illustrated themes show their artwork in the
            // preview too, behind the text.
            CardThemeArt(
                snap.balanceCardTheme,
                Modifier.matchParentSize()
            )
            Column(modifier = Modifier.padding(22.dp)) {
                // Header row height matches Home (eye pill 25dp).
                Row(
                    modifier = Modifier.height(25.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        s.totalBalance,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .glassOnGradient(RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            s.balanceCardThemeName(
                                snap.balanceCardTheme
                            ),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (snap.hideBalanceDefault) "Rp ••••••"
                    else formatRupiah(snap.totalBalance),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                // Net row, same height as Home's (icon 15dp).
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val previewNet = previewIncome - previewExpense
                    if (!snap.hideBalanceDefault) {
                        Icon(
                            imageVector = if (previewNet >= 0)
                                AppIcons.ArrowUp else AppIcons.ArrowDown,
                            contentDescription = null, tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        when {
                            snap.hideBalanceDefault -> s.cashflowHidden
                            previewNet >= 0 -> s.netThisMonth(
                                formatRupiah(previewNet)
                            )
                            else -> s.netNegativeThisMonth(
                                formatRupiah(-previewNet)
                            )
                        },
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 13.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for ((label, amount, icon) in listOf(
                        Triple(
                            s.income, previewIncome,
                            AppIcons.ArrowDownCircle
                        ),
                        Triple(
                            s.expense, previewExpense,
                            AppIcons.ArrowUpCircle
                        )
                    )) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .glassOnGradient(RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column {
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        label,
                                        color = Color.White.copy(
                                            alpha = 0.85f
                                        ),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    if (snap.hideBalanceDefault) "Rp ••••••"
                                    else formatRupiah(amount),
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        // Small selector tiles: Custom Wallpaper first,
        // then the gradient and illustrated themes,
        // three per row.
        val selectorThemes = listOf(BalanceCardTheme.CUSTOM) +
            BalanceCardTheme.entries.filter {
                it != BalanceCardTheme.CUSTOM
            }
        for (rowThemes in selectorThemes.chunked(3)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (theme in rowThemes) {
                    val selected = snap.balanceCardTheme == theme
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(theme.brush)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) p.primary
                                        else p.border,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (theme ==
                                        BalanceCardTheme.CUSTOM
                                    ) {
                                        if (customBitmap != null &&
                                            !selected
                                        ) {
                                            // Re-select the
                                            // saved photo.
                                            controller.store
                                                .setMeta(
                                                    "balance_card_theme",
                                                    theme.metaValue
                                                )
                                            controller.reload()
                                        } else {
                                            // Pick/change photo:
                                            // crop editor opens,
                                            // theme switches
                                            // on save.
                                            wallpaperLauncher
                                                .launch("image/*")
                                        }
                                    } else {
                                        controller.store.setMeta(
                                            "balance_card_theme",
                                            theme.metaValue
                                        )
                                        controller.reload()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (theme == BalanceCardTheme.CUSTOM &&
                                customBitmap != null
                            ) {
                                Image(
                                    bitmap = customBitmap,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            // Mini artwork so illustrated themes
                            // are distinguishable in the grid;
                            // gradient themes draw nothing.
                            CardThemeArt(
                                theme,
                                Modifier.matchParentSize()
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .glassOnGradient(
                                            RoundedCornerShape(50)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            s.balanceCardThemeName(theme),
                            color = if (selected) p.primary
                                else p.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (selected)
                                FontWeight.ExtraBold
                                else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                // Keep the last row's tiles the same width.
                repeat(3 - rowThemes.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        // Custom wallpaper actions stay under the tiles.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                wallpaperLauncher.launch("image/*")
            }) {
                Text(
                    if (customBitmap != null)
                        s.customWallpaperChange
                        else s.customWallpaperPick,
                    color = p.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.weight(1f))
            if (snap.balanceCardWallpaper != null) {
                TextButton(onClick = {
                    CardWallpaper.delete(context)
                    controller.store.setMeta(
                        "balance_card_wallpaper", null
                    )
                    controller.store.setMeta(
                        "balance_card_theme",
                        BalanceCardTheme.INDIGO.metaValue
                    )
                    controller.reload()
                }) {
                    Text(
                        s.customWallpaperRemove,
                        color = p.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Text(
            s.customWallpaperHint,
            color = p.textSecondary, fontSize = 12.sp
        )
        // Glass/transparent-gradient effects across the app;
        // off = clean flat cards. Default on.
        SettingSwitchRow(
            icon = AppIcons.Sparkles,
            iconBg = p.lavender,
            title = s.glassEffect,
            subtitle = s.glassEffectHint,
            checked = snap.glassEffect
        ) { enabled ->
            controller.store.setMeta(
                "glass_effect", if (enabled) "1" else "0"
            )
            controller.reload()
        }
    }
}

@Composable
fun CategoryManageScreen(controller: Controller, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var newCategoryType by remember { mutableStateOf<TxType?>(null) }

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
                        s.manageCategories, fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold, color = p.textPrimary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        s.hiddenCategoryNote,
                        color = p.textSecondary, fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        item {
            AppCard {
                Text(s.expense, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(6.dp))
                for (category in snap.categories.filter { it.type == TxType.EXPENSE }) {
                    CategoryManageRow(controller, category)
                }
                TextButton(onClick = { newCategoryType = TxType.EXPENSE }) {
                    PlusLabel(
                        s.expenseCategoryPlus, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold, circleSize = 26.dp
                    )
                }
            }
        }
        item {
            AppCard {
                Text(s.income, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(6.dp))
                for (category in snap.categories.filter { it.type == TxType.INCOME }) {
                    CategoryManageRow(controller, category)
                }
                TextButton(onClick = { newCategoryType = TxType.INCOME }) {
                    PlusLabel(
                        s.incomeCategoryPlus, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold, circleSize = 26.dp
                    )
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }

    newCategoryType?.let { type ->
        NewCategoryDialog(
            controller = controller,
            type = type,
            onDismiss = { newCategoryType = null },
            onCreated = { newCategoryType = null }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .glassOnGradient(RoundedCornerShape(16.dp), publicAlpha = 0.16f)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value, color = Color.White, fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SettingMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftIconCircle(icon, p.lavender, size = 48, tint = p.primary)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = p.textSecondary, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = AppIcons.ChevronRight, contentDescription = null,
            tint = p.textSecondary, modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Shared bottom-sheet option card, mirroring ExportOptionCard
 * (Report.kt): gradient tile, bold title, small subtitle, and a
 * check circle when selected (chevron otherwise). Start/End layout
 * only, so rows mirror cleanly under RTL.
 */
@Composable
private fun SheetOptionCard(
    gradient: List<Color>,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    tileBackground: Color? = null,
    tileCircular: Boolean = false,
    tileContent: @Composable () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) p.lavender else p.surfaceVariant)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) p.primary else p.border,
                RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (tileCircular) 52.dp else 50.dp)
                .clip(if (tileCircular) CircleShape else RoundedCornerShape(16.dp))
                .background(
                    if (tileBackground != null) Brush.linearGradient(
                        listOf(tileBackground, tileBackground)
                    ) else Brush.linearGradient(gradient)
                ),
            contentAlignment = Alignment.Center
        ) {
            tileContent()
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, fontSize = 16.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = p.textSecondary, fontSize = 13.sp)
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(p.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Check, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Icon(
                imageVector = AppIcons.ChevronRight, contentDescription = null,
                tint = p.textMuted, modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LanguageOptionCard(
    lang: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit
) {
    val englishName = when (lang) {
        AppLanguage.ID -> "Indonesian"
        AppLanguage.EN -> "English"
        AppLanguage.JA -> "Japanese"
        AppLanguage.ZH -> "Chinese (Simplified)"
        AppLanguage.AR -> "Arabic"
        AppLanguage.PT -> "Portuguese"
        AppLanguage.ES -> "Spanish"
        AppLanguage.JV -> "Javanese"
    }
    val gradient = when (lang) {
        AppLanguage.ID -> listOf(Color(0xFF5B5BD6), Color(0xFF8B5CF6))
        AppLanguage.EN -> listOf(Color(0xFF0369A1), Color(0xFF0EA5E9))
        AppLanguage.JA -> listOf(Color(0xFF9D174D), Color(0xFFEC4899))
        AppLanguage.ZH -> listOf(Color(0xFF991B1B), Color(0xFFDC2626))
        AppLanguage.AR -> listOf(Color(0xFF047857), Color(0xFF10B981))
        AppLanguage.PT -> listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
        AppLanguage.ES -> listOf(Color(0xFFB45309), Color(0xFFF59E0B))
        AppLanguage.JV -> listOf(Color(0xFF6D28D9), Color(0xFF9333EA))
    }
    SheetOptionCard(
        gradient = gradient,
        title = lang.nativeName,
        subtitle = englishName,
        selected = selected,
        onClick = onClick
    ) {
        Text(
            lang.code.uppercase(), color = Color.White,
            fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
        )
    }
}

@Composable
private fun AppearanceOptionCard(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    val p = LocalPalette.current
    // Soft circular tinted tiles, like the Profile menu icon circles;
    // tints adapt to light/dark via the palette.
    val tileBackground = when (mode) {
        ThemeMode.LIGHT -> p.warningSoft
        ThemeMode.DARK -> p.lavender
        ThemeMode.SYSTEM -> if (p.isDark) Color(0xFF12303A) else Color(0xFFE0F2FE)
    }
    val title = when (mode) {
        ThemeMode.LIGHT -> s.themeLight
        ThemeMode.DARK -> s.themeDark
        ThemeMode.SYSTEM -> s.themeSystem
    }
    val subtitle = when (mode) {
        ThemeMode.LIGHT -> s.themeLightHint
        ThemeMode.DARK -> s.themeDarkHint
        ThemeMode.SYSTEM -> s.themeSystemHint
    }
    SheetOptionCard(
        gradient = listOf(tileBackground, tileBackground),
        title = title,
        subtitle = subtitle,
        selected = selected,
        onClick = onClick,
        tileBackground = tileBackground,
        tileCircular = true
    ) {
        AppearanceModeIcon(mode)
    }
}

/**
 * Filled appearance icons (approved mockup): amber filled sun with
 * rays, lavender filled crescent with a small pale-yellow star, and a
 * sky smartphone outline with speaker line and filled dot. Drawn on
 * Canvas in a 24-unit viewport so fills/strokes can mix per option.
 */
@Composable
private fun AppearanceModeIcon(mode: ThemeMode) {
    val p = LocalPalette.current
    val amber = p.warning
    val lavender = if (p.isDark) Color(0xFFA5A6F6) else p.primary
    val star = if (p.isDark) Color(0xFFFFE29A) else Color(0xFFFBBF24)
    val sky = if (p.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    Canvas(modifier = Modifier.size(27.dp)) {
        val u = size.minDimension / 24f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        when (mode) {
            ThemeMode.LIGHT -> {
                drawCircle(amber, radius = 4f * u, center = o(12f, 12f))
                val rays = listOf(
                    12f to 2.8f to (12f to 5.2f), 12f to 18.8f to (12f to 21.2f),
                    2.8f to 12f to (5.2f to 12f), 18.8f to 12f to (21.2f to 12f),
                    5.5f to 5.5f to (7.2f to 7.2f), 16.8f to 16.8f to (18.5f to 18.5f),
                    18.5f to 5.5f to (16.8f to 7.2f), 7.2f to 16.8f to (5.5f to 18.5f)
                )
                rays.forEach { (a, b) ->
                    drawLine(
                        amber, o(a.first, a.second), o(b.first, b.second),
                        strokeWidth = 2.1f * u, cap = StrokeCap.Round
                    )
                }
            }
            ThemeMode.DARK -> {
                val crescent = Path().apply {
                    arcTo(
                        Rect(o(3.1f, 3.1f), Size(17.8f * u, 17.8f * u)),
                        startAngleDegrees = 19f, sweepAngleDegrees = -233f,
                        forceMoveTo = true
                    )
                    quadraticBezierTo(11f * u, 12f * u, 20.6f * u, 14.9f * u)
                    close()
                }
                drawPath(crescent, lavender)
                val starPath = Path().apply {
                    moveTo(17.8f * u, 3.2f * u)
                    lineTo(18.35f * u, 4.75f * u)
                    lineTo(19.9f * u, 5.3f * u)
                    lineTo(18.35f * u, 5.85f * u)
                    lineTo(17.8f * u, 7.4f * u)
                    lineTo(17.25f * u, 5.85f * u)
                    lineTo(15.7f * u, 5.3f * u)
                    lineTo(17.25f * u, 4.75f * u)
                    close()
                }
                drawPath(starPath, star)
            }
            ThemeMode.SYSTEM -> {
                drawRoundRect(
                    color = sky,
                    topLeft = o(7f, 2.6f),
                    size = Size(10f * u, 18.8f * u),
                    cornerRadius = CornerRadius(2.8f * u, 2.8f * u),
                    style = Stroke(width = 2.1f * u)
                )
                drawLine(
                    sky, o(10.6f, 5.4f), o(13.4f, 5.4f),
                    strokeWidth = 2.1f * u, cap = StrokeCap.Round
                )
                drawCircle(sky, radius = 1f * u, center = o(12f, 18.2f))
            }
        }
    }
}

/** Open an external link (Telegram/GitHub/website); never crash if no app handles it. */
private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color? = null,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftIconCircle(icon, iconBg, size = 44, tint = iconTint ?: p.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.SemiBold, color = p.textPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle, color = p.textSecondary, fontSize = 12.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = p.primary,
                uncheckedTrackColor = p.lavenderDeep,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun RecurringRuleRow(snap: Snapshot, rule: RecurringRule, onClick: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val category = snap.category(rule.categoryId)
    val wallet = snap.wallet(rule.walletId)
    val title = rule.description.ifBlank {
        category?.let { s.categoryName(it.name) } ?: s.recurringTransactions
    }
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
                title, fontWeight = FontWeight.SemiBold, color = p.textPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Repeat, contentDescription = null,
                    tint = p.textSecondary, modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    s.recurringRowSubtitle(rule.dayOfMonth, wallet?.name ?: "-"),
                    color = p.textSecondary, fontSize = 12.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                (if (rule.type == TxType.INCOME) "+" else "-") +
                    formatMoney(rule.amount, wallet?.currency ?: "IDR"),
                fontWeight = FontWeight.Bold,
                color = if (rule.type == TxType.INCOME) p.success else p.textPrimary,
                fontSize = 14.sp, maxLines = 1
            )
            Text(s.perMonth, color = p.textSecondary, fontSize = 11.sp)
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = AppIcons.ChevronRight, contentDescription = null,
            tint = p.textMuted, modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecurringRuleDialog(
    controller: Controller,
    rule: RecurringRule?,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit
) {
    // rule == null is add mode: same sheet, defaults expense / first
    // category / first wallet / today's day, and no stop button.
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var type by remember(rule?.id) { mutableStateOf(rule?.type ?: TxType.EXPENSE) }
    var digits by remember(rule?.id) {
        mutableStateOf(rule?.amount?.toString() ?: "")
    }
    var description by remember(rule?.id) { mutableStateOf(rule?.description ?: "") }
    var categoryId by remember(rule?.id) {
        mutableStateOf(
            rule?.categoryId ?: snap.categories
                .firstOrNull { it.type == TxType.EXPENSE && !it.hidden }?.id
        )
    }
    var walletId by remember(rule?.id) {
        mutableStateOf(rule?.walletId ?: snap.wallets.firstOrNull()?.id ?: -1L)
    }
    var day by remember(rule?.id) {
        mutableIntStateOf(
            (rule?.dayOfMonth ?: LocalDate.now().dayOfMonth).coerceIn(1, 31)
        )
    }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val selectedWallet = snap.wallet(walletId)
    val selectedCategory = snap.category(categoryId)

    fun save() {
        val amount = parseAmount(digits) ?: 0L
        when {
            amount <= 0L -> error = s.fillAmountFirst
            categoryId == null -> error = s.chooseCategoryFirst
            snap.wallet(walletId) == null -> error = s.chooseWalletFirst
            else -> {
                if (rule == null) {
                    controller.store.addRecurringRule(
                        type = type, amount = amount,
                        categoryId = categoryId, walletId = walletId,
                        description = description.trim(), dayOfMonth = day
                    )
                    controller.reload()
                    onDone(s.recurringAdded)
                } else {
                    controller.store.updateRecurringRule(
                        id = rule.id, type = type, amount = amount,
                        categoryId = categoryId, walletId = walletId,
                        description = description.trim(), dayOfMonth = day
                    )
                    controller.reload()
                    onDone(s.recurringUpdated)
                }
            }
        }
    }

    // Bottom sheet in the same style as the wallet / language sheets.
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
                    val previewVector = selectedCategory?.let {
                        categoryVectorIcon(it.name) ?: emojiVectorIcon(it.icon)
                    } ?: AppIcons.Repeat
                    Icon(
                        imageVector = previewVector,
                        contentDescription = null,
                        tint = p.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (rule == null) s.addRecurring else s.editRecurring,
                        fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                        color = p.textPrimary, maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        (selectedCategory?.let { s.categoryName(it.name) }
                            ?: if (type == TxType.INCOME) s.income else s.expense) +
                            " \u00B7 " + (selectedWallet?.name ?: "-"),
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(p.lavender)
                        .padding(5.dp)
                ) {
                    RuleTypeToggle(s.expense, type == TxType.EXPENSE, p.danger, Modifier.weight(1f)) {
                        type = TxType.EXPENSE
                        categoryId = null
                    }
                    RuleTypeToggle(s.income, type == TxType.INCOME, p.success, Modifier.weight(1f)) {
                        type = TxType.INCOME
                        categoryId = null
                    }
                }
                AmountField(
                    digits = digits, onDigitsChange = { digits = it },
                    label = s.amountPerMonth,
                    symbol = currencySymbol(selectedWallet?.currency ?: "IDR")
                )
                AppTextField(description, { description = it }, s.descriptionOptional)
                Text(
                    s.category, fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary, fontSize = 15.sp
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (category in snap.categories.filter { it.type == type && !it.hidden }) {
                        ChoiceChip(
                            s.categoryName(category.name),
                            categoryId == category.id,
                            icon = categoryVectorIcon(category.name)
                                ?: emojiVectorIcon(category.icon)
                        ) { categoryId = category.id }
                    }
                }
                Text(
                    s.wallet, fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary, fontSize = 15.sp
                )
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
                DayOfMonthField(s.dayOfMonthLabel, day) { day = it }
                Text(
                    if (rule == null) s.recurringAddNote else s.recurringEditNote,
                    color = p.textSecondary, fontSize = 12.sp, lineHeight = 17.sp
                )
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
            }
            if (rule != null) {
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
                                imageVector = AppIcons.Stop,
                                contentDescription = null,
                                tint = p.danger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                s.stopRecurring, color = p.danger,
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
                                imageVector = AppIcons.Stop,
                                contentDescription = null,
                                tint = p.danger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                s.stopRecurring, color = p.danger,
                                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            s.stopRecurringConfirm,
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
                                    controller.store.deleteRecurringRule(rule!!.id)
                                    controller.reload()
                                    onDone(s.recurringStopped)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.danger
                                ),
                                modifier = Modifier.weight(1f)
                            ) { Text(s.yesStop) }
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

@Composable
private fun RuleTypeToggle(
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
private fun CategoryManageRow(controller: Controller, category: Category) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(category.icon, category.id, size = 38, categoryName = category.name)
        Spacer(Modifier.width(10.dp))
        Text(
            s.categoryName(category.name), modifier = Modifier.weight(1f),
            color = if (category.hidden) p.textSecondary else p.textPrimary,
            fontWeight = FontWeight.SemiBold, maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (category.hidden) p.lavender else p.surfaceVariant)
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
                    tint = if (category.hidden) p.primary else p.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    if (category.hidden) s.show else s.hide,
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    color = if (category.hidden) p.primary else p.textSecondary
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
    val p = LocalPalette.current
    val s = LocalStrings.current
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val needsCurrent = mode == "change" || mode == "remove"
    val needsNew = mode == "set" || mode == "change"

    // Bottom sheet in the same style as the language / wallet sheets.
    AppBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            icon = AppIcons.Lock,
            title = when (mode) {
                "remove" -> s.disablePinLock
                "change" -> s.changePin
                else -> s.createPin
            },
            subtitle = s.pinLockHint,
            iconTint = if (mode == "remove") p.danger else p.primary,
            previewBackground = if (mode == "remove") p.dangerSoft else p.lavender
        )
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (needsCurrent) {
                PinField(currentPin, { currentPin = it }, s.currentPin)
            }
            if (needsNew) {
                PinField(newPin, { newPin = it }, s.newPin)
                PinField(confirmPin, { confirmPin = it }, s.repeatNewPin)
            }
            if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        SheetActionButtons(
            cancelLabel = s.cancel,
            confirmLabel = s.save,
            onCancel = onDismiss,
            onConfirm = {
                when {
                    needsCurrent && hashPin(currentPin) != currentHash ->
                        error = s.currentPinWrong
                    needsNew && newPin.length != 4 ->
                        error = s.pinMustBe4
                    needsNew && newPin != confirmPin ->
                        error = s.pinMismatch
                    mode == "remove" -> onDone(null)
                    else -> onDone(hashPin(newPin))
                }
            },
            confirmDanger = mode == "remove"
        )
    }
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, label: String) {
    val p = LocalPalette.current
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
