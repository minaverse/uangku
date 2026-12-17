package tech.minaverse.uangku

import android.content.Intent
import android.net.Uri

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    controller: Controller,
    onOpenCategories: () -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val context = LocalContext.current
    var name by remember(snap.userName) { mutableStateOf(snap.userName) }
    var message by remember { mutableStateOf<String?>(null) }
    var pinDialog by remember { mutableStateOf<String?>(null) } // "set" | "change" | "remove"
    var confirmWipe by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    var editRule by remember { mutableStateOf<RecurringRule?>(null) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showEditName by remember { mutableStateOf(false) }
    var showReminderTime by remember { mutableStateOf(false) }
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
                message = s.backupRestored
            } catch (e: Exception) {
                message = "${s.backupRestoreFailed(e.message ?: s.emptyFile)}. " +
                    s.dataUnchanged
            }
        }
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
                                    tint = Color.White, modifier = Modifier.size(13.dp)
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
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.lavender)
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
            }
        }
        item {
            AppCard {
                SectionTitle(s.recurringTransactions)
                Spacer(Modifier.height(6.dp))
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
        }
        item {
            AppCard {
                SettingMenuRow(
                    icon = AppIcons.Globe,
                    title = s.languageSetting,
                    subtitle = if (snap.language == AppLanguage.EN) "English" else "Indonesia"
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
                }
            }
        }
        item {
            AppCard {
                SectionTitle(s.backupData)
                Spacer(Modifier.height(6.dp))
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
        item {
            AppCard(
                modifier = Modifier.clickable { openUrl(context, "https://t.me/bluuurina") }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                    Text(
                        "@bluuurina", color = Color(0xFF229ED9),
                        fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                }
            }
        }
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                }
                Spacer(Modifier.height(14.dp))
                AboutLinkRow(
                    icon = AppIcons.Github, iconTint = p.textPrimary,
                    title = s.githubLabel,
                    subtitle = "github.com/minaverse/uangku"
                ) { openUrl(context, "https://github.com/minaverse/uangku") }
                Spacer(Modifier.height(10.dp))
                AboutLinkRow(
                    icon = AppIcons.Globe, iconTint = p.primary,
                    title = s.websiteLabel,
                    subtitle = "minaverse.tech"
                ) { openUrl(context, "https://minaverse.tech") }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.dangerSoft)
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

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = {
                Text(
                    s.editName, fontWeight = FontWeight.Bold,
                    color = p.textPrimary
                )
            },
            text = {
                AppTextField(name, { name = it }, s.nameLabel)
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            controller.store.setMeta("user_name", name.trim())
                            controller.reload()
                            message = s.nameSaved
                            showEditName = false
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.primary)
                ) { Text(s.save, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text(s.cancel, color = p.primary)
                }
            }
        )
    }

    if (showReminderTime) {
        val timeState = androidx.compose.material3.rememberTimePickerState(
            initialHour = snap.reminderHour,
            initialMinute = snap.reminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showReminderTime = false },
            title = { Text(s.reminderTime) },
            text = { androidx.compose.material3.TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    controller.store.setMeta("reminder_hour", timeState.hour.toString())
                    controller.store.setMeta("reminder_minute", timeState.minute.toString())
                    controller.reload()
                    ReminderScheduler.schedule(context, true, timeState.hour, timeState.minute)
                    showReminderTime = false
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTime = false }) { Text(s.cancel) }
            }
        )
    }
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = {
                Text(
                    s.languageSetting, fontWeight = FontWeight.Bold,
                    color = p.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingOptionRow("Indonesia", snap.language == AppLanguage.ID) {
                        controller.store.setMeta("language", "id")
                        controller.reload()
                        showLanguageDialog = false
                    }
                    SettingOptionRow("English", snap.language == AppLanguage.EN) {
                        controller.store.setMeta("language", "en")
                        controller.reload()
                        showLanguageDialog = false
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(s.cancel, color = p.primary)
                }
            }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = {
                Text(
                    s.appearanceSetting, fontWeight = FontWeight.Bold,
                    color = p.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingOptionRow(s.themeLight, snap.themeMode == ThemeMode.LIGHT) {
                        controller.store.setMeta("theme", "light")
                        controller.reload()
                        showThemeDialog = false
                    }
                    SettingOptionRow(s.themeDark, snap.themeMode == ThemeMode.DARK) {
                        controller.store.setMeta("theme", "dark")
                        controller.reload()
                        showThemeDialog = false
                    }
                    SettingOptionRow(s.themeSystem, snap.themeMode == ThemeMode.SYSTEM) {
                        controller.store.setMeta("theme", "system")
                        controller.reload()
                        showThemeDialog = false
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(s.cancel, color = p.primary)
                }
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
                    Text(s.expenseCategoryPlus, color = p.primary, fontWeight = FontWeight.Bold)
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
                    Text(s.incomeCategoryPlus, color = p.primary, fontWeight = FontWeight.Bold)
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
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.16f))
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

@Composable
private fun SettingOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) p.lavender else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label, modifier = Modifier.weight(1f),
            color = p.textPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
        if (selected) {
            Icon(
                imageVector = AppIcons.Check, contentDescription = null,
                tint = p.primary, modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
/** Open an external link (Telegram/GitHub/website); never crash if no app handles it. */
private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceVariant)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon, contentDescription = null,
            tint = iconTint, modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Text(subtitle, color = p.textSecondary, fontSize = 12.sp)
        }
        Icon(
            imageVector = AppIcons.ChevronRight, contentDescription = null,
            tint = p.textMuted, modifier = Modifier.size(18.dp)
        )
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
                (if (rule.type == TxType.INCOME) "+" else "-") + formatRupiah(rule.amount),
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

@Composable
private fun RecurringRuleDialog(
    controller: Controller,
    rule: RecurringRule,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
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
        containerColor = p.surface,
        title = {
            Text(
                s.editRecurring, fontWeight = FontWeight.Bold,
                color = p.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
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
                AmountField(digits, { digits = it }, s.amountPerMonth)
                AppTextField(description, { description = it }, s.descriptionOptional)
                Text(s.category, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 14.sp)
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
                Text(s.wallet, fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 14.sp)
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
                    label = { Text(s.dayOfMonthLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = appFieldColors()
                )
                Text(
                    s.recurringEditNote,
                    color = p.textSecondary, fontSize = 12.sp
                )
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
                HorizontalDivider(color = p.border.copy(alpha = 0.7f))
                if (!confirmDelete) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Stop, contentDescription = null,
                                tint = p.danger, modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                s.stopRecurring,
                                color = p.danger, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Text(
                        s.stopRecurringConfirm,
                        fontSize = 13.sp, color = p.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmDelete = false }) {
                            Text(s.cancel, color = p.primary)
                        }
                        Button(
                            onClick = {
                                controller.store.deleteRecurringRule(rule.id)
                                controller.reload()
                                onDone(s.recurringStopped)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                        ) { Text(s.yesStop) }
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
                        amount <= 0L -> error = s.fillAmountFirst
                        categoryId == null -> error = s.chooseCategoryFirst
                        snap.wallet(walletId) == null -> error = s.chooseWalletFirst
                        day == null || day < 1 || day > 31 ->
                            error = s.dayRangeError
                        else -> {
                            controller.store.updateRecurringRule(
                                id = rule.id, type = type, amount = amount,
                                categoryId = categoryId, walletId = walletId,
                                description = description.trim(), dayOfMonth = day
                            )
                            controller.reload()
                            onDone(s.recurringUpdated)
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary)
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel, color = p.primary) }
        }
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = p.surface,
        title = {
            Text(
                when (mode) {
                    "remove" -> s.disablePinLock
                    "change" -> s.changePin
                    else -> s.createPin
                },
                fontWeight = FontWeight.Bold,
                color = p.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (needsCurrent) {
                    PinField(currentPin, { currentPin = it }, s.currentPin)
                }
                if (needsNew) {
                    PinField(newPin, { newPin = it }, s.newPin)
                    PinField(confirmPin, { confirmPin = it }, s.repeatNewPin)
                }
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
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
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary)
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel, color = p.primary) }
        }
    )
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
