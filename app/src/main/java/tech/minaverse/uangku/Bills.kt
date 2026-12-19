package tech.minaverse.uangku

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Calendar

// ---------- due-date logic ----------

/** True when this month's occurrence is already paid. */
fun Bill.isPaidThisMonth(today: LocalDate = LocalDate.now()): Boolean =
    lastPaidYm == YearMonth.from(today).toString()

/**
 * Next unpaid due date. Unpaid bills keep this month's date even when it
 * has passed (overdue, sorts first); paid bills roll to next month.
 * dueDay is clamped to the month length (31 -> Feb 28/29).
 */
fun Bill.nextDueDate(today: LocalDate = LocalDate.now()): LocalDate {
    val ym = if (isPaidThisMonth(today)) YearMonth.from(today).plusMonths(1)
    else YearMonth.from(today)
    return ym.atDay(minOf(dueDay, ym.lengthOfMonth()))
}

/** Days until due; negative when overdue. */
fun Bill.daysUntilDue(today: LocalDate = LocalDate.now()): Long =
    ChronoUnit.DAYS.between(today, nextDueDate(today))

fun Bill.isSnoozed(today: LocalDate = LocalDate.now()): Boolean {
    val until = snoozedUntil?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return false
    return today.isBefore(until)
}

/** Bills sorted by next due date (overdue first), then name. */
fun sortedBills(bills: List<Bill>, today: LocalDate = LocalDate.now()): List<Bill> =
    bills.sortedWith(compareBy<Bill> { it.nextDueDate(today) }.thenBy { it.name.lowercase() })

/** Nearest unpaid bill due within 7 days (overdue included), for Home. */
fun nearestBill(bills: List<Bill>, today: LocalDate = LocalDate.now()): Bill? =
    sortedBills(bills, today).firstOrNull {
        !it.isPaidThisMonth(today) && it.daysUntilDue(today) <= 7
    }

// ---------- notifications ----------

/**
 * Bill reminders: one local inexact daily alarm at 08:00 (same pattern
 * as the daily reminder, no exact-alarm permission). Each firing posts
 * a notification for every unpaid bill due today or tomorrow that is
 * not snoozed. Fully offline; tap opens the app.
 */
object BillReminderScheduler {

    const val CHANNEL_ID = "uangku_bills"
    private const val REQUEST_CODE = 2002
    private const val HOUR = 8

    /** Schedule when at least one bill exists, cancel otherwise. */
    fun schedule(context: Context) {
        val store = Store(context.applicationContext)
        val hasBills = try {
            store.snapshot().bills.isNotEmpty()
        } catch (_: Exception) {
            false
        } finally {
            store.close()
        }
        if (!hasBills) {
            cancel(context)
            return
        }
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_DAY,
            pendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, BillReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

/** Fired by the daily bill alarm; posts due-today / due-tomorrow bills. */
class BillReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val store = Store(context.applicationContext)
        val snap = try {
            store.snapshot()
        } catch (_: Exception) {
            return
        } finally {
            store.close()
        }
        val strings = stringsFor(snap.language)
        val today = LocalDate.now()
        val due = snap.bills.filter { bill ->
            !bill.isPaidThisMonth(today) && !bill.isSnoozed(today) &&
                bill.daysUntilDue(today) in 0..1
        }
        if (due.isEmpty()) return

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        val channel = NotificationChannel(
            BillReminderScheduler.CHANNEL_ID,
            strings.billChannelName,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = strings.billChannelDesc
        }
        notificationManager.createNotificationChannel(channel)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (bill in due) {
            val dueDate = bill.nextDueDate(today)
            val whenText = if (bill.daysUntilDue(today) == 0L) {
                strings.billDueTodayNotif
            } else {
                strings.billDueTomorrowNotif
            }
            val title = strings.billNotifTitle(bill.name, whenText)
            val body = "${formatRupiah(bill.amount)} · ${formatDate(dueDate, strings.locale)}"
            val notification = Notification.Builder(context, BillReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_uangku)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build()
            // One notification per bill; re-firing replaces, never stacks.
            notificationManager.notify(3000 + (bill.id % 100000).toInt(), notification)
        }
    }
}

// ---------- UI ----------

@Composable
private fun BillStatusPill(bill: Bill, today: LocalDate) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val days = bill.daysUntilDue(today)
    val (text, bg, fg) = when {
        bill.isPaidThisMonth(today) ->
            Triple(s.billPaidThisMonth, p.successSoft, p.success)
        days < 0 -> Triple(s.billOverdueDays((-days).toInt()), p.dangerSoft, p.danger)
        days == 0L -> Triple(s.billDueToday, p.dangerSoft, p.danger)
        days == 1L -> Triple(s.billDueTomorrow, p.dangerSoft, p.danger)
        days <= 7 -> Triple(s.billDueInDays(days.toInt()), p.warningSoft, p.warning)
        else -> Triple(s.billDueInDays(days.toInt()), p.lavender, p.primary)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

private val BillInitialColors = listOf(
    Color(0xFFF59E0B), Color(0xFF0EA5E9), Color(0xFFEC4899),
    Color(0xFF12A150), Color(0xFF5B5BD6), Color(0xFFE5484D)
)

private fun billInitials(name: String): String =
    name.trim().split(Regex("\\s+"))
        .take(2).joinToString("") { it.firstOrNull()?.uppercase() ?: "" }
        .ifBlank { "?" }

private fun billInitialColor(seed: Long): Color =
    BillInitialColors[(seed % BillInitialColors.size).toInt()
        .let { if (it < 0) -it else it }]

/** Colored initials circle, same look in the list and sheet headers. */
@Composable
private fun BillInitialIcon(name: String, seed: Long, size: Int = 54) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(billInitialColor(seed)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            billInitials(name), color = Color.White,
            fontSize = (size * 0.33f).sp, fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun BillsScreen(controller: Controller, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var editBill by remember { mutableStateOf<Bill?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var payBill by remember { mutableStateOf<Bill?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Bill is saved either way; notifications just stay silent. */ }

    fun afterChange(text: String) {
        controller.reload()
        BillReminderScheduler.schedule(context)
        message = text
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    s.billsTitle, fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    s.billsProfileSubtitle(snap.bills.size),
                    color = p.textSecondary, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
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
        Text(s.billsHint, color = p.textSecondary, fontSize = 12.sp, lineHeight = 17.sp)
        if (snap.bills.isEmpty()) {
            AppCard {
                EmptyState(AppIcons.Bill, s.noBills, s.noBillsHint)
            }
        } else {
            for (bill in sortedBills(snap.bills, today)) {
                val wallet = snap.wallet(bill.walletId)
                val paid = bill.isPaidThisMonth(today)
                // Compact one-row card like Kelola Dompet; tap opens edit.
                AppCard(modifier = Modifier.clickable { editBill = bill }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BillInitialIcon(bill.name, bill.id)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                bill.name, fontWeight = FontWeight.ExtraBold,
                                color = p.textPrimary, fontSize = 16.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                s.recurringRowSubtitle(
                                    bill.dueDay, wallet?.name ?: "-"
                                ),
                                color = p.textSecondary, fontSize = 13.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                if (snap.hideBalanceDefault) "\u2022\u2022\u2022\u2022\u2022\u2022"
                                else formatMoney(bill.amount, wallet?.currency ?: "IDR"),
                                fontWeight = FontWeight.ExtraBold,
                                color = p.textPrimary, fontSize = 16.sp, maxLines = 1
                            )
                            Spacer(Modifier.height(5.dp))
                            BillStatusPill(bill, today)
                        }
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = s.edit,
                            tint = p.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (!paid && bill.daysUntilDue(today) <= 7) {
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1.4f)) {
                                GradientButton(
                                    s.billPayAndRecord,
                                    icon = AppIcons.Check,
                                    onClick = { payBill = bill }
                                )
                            }
                            SoftButton(
                                s.billRemindLater,
                                textColor = p.primary,
                                icon = AppIcons.Bell,
                                onClick = {
                                    controller.store.snoozeBill(
                                        bill.id, today.plusDays(1)
                                    )
                                    afterChange(s.billSnoozed)
                                },
                                modifier = Modifier.weight(1f).height(56.dp)
                            )
                        }
                    }
                }
            }
        }
        // Dashed add button, same as Tambah Dompet.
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
                .clickable {
                    if (ReminderScheduler.needsPermission(context)) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    showAdd = true
                }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            PlusLabel(s.addBill)
        }
    }

    if (showAdd) {
        BillFormSheet(
            controller = controller,
            bill = null,
            onDismiss = { showAdd = false },
            onDone = { text ->
                showAdd = false
                afterChange(text)
            }
        )
    }
    editBill?.let { bill ->
        BillFormSheet(
            controller = controller,
            bill = bill,
            onDismiss = { editBill = null },
            onDone = { text ->
                editBill = null
                afterChange(text)
            }
        )
    }
    payBill?.let { bill ->
        BillPaySheet(
            controller = controller,
            bill = bill,
            onDismiss = { payBill = null },
            onDone = { text ->
                payBill = null
                afterChange(text)
            }
        )
    }
}

/** Sheet shell shared by the bill form and pay sheets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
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
            content()
        }
    }
}

/** Header with live icon preview, like the wallet / recurring sheets. */
@Composable
private fun BillSheetHeader(
    preview: @Composable () -> Unit,
    title: String,
    subtitle: String
) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        preview()
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle, color = p.textSecondary, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Batal / primary action side by side (1 : 1.4), like the other sheets. */
@Composable
private fun BillSheetButtons(
    primaryText: String,
    onDismiss: () -> Unit,
    onPrimary: () -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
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
                .clickable { onPrimary() }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                primaryText, color = Color.White,
                fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Add (bill == null) or edit a bill; delete lives inside the edit sheet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillFormSheet(
    controller: Controller,
    bill: Bill?,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var name by remember(bill?.id) { mutableStateOf(bill?.name ?: "") }
    var digits by remember(bill?.id) {
        mutableStateOf(bill?.amount?.toString() ?: "")
    }
    var dueDay by remember(bill?.id) {
        mutableIntStateOf((bill?.dueDay ?: 20).coerceIn(1, 31))
    }
    var walletId by remember(bill?.id) {
        mutableStateOf(bill?.walletId ?: snap.wallets.firstOrNull()?.id ?: -1L)
    }
    var categoryId by remember(bill?.id) {
        mutableStateOf(
            bill?.categoryId ?: snap.categories.firstOrNull {
                it.type == TxType.EXPENSE && it.name == "Tagihan" && !it.hidden
            }?.id
        )
    }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val selectedWallet = snap.wallet(walletId)
    val selectedCategory = snap.category(categoryId)

    fun save() {
        val amount = parseAmount(digits) ?: 0L
        when {
            name.isBlank() -> error = s.billNameEmpty
            amount <= 0L -> error = s.fillAmountFirst
            categoryId == null -> error = s.chooseCategoryFirst
            snap.wallet(walletId) == null -> error = s.chooseWalletFirst
            else -> {
                if (bill == null) {
                    controller.store.addBill(
                        name, amount, dueDay, walletId, categoryId
                    )
                } else {
                    controller.store.updateBill(
                        bill.id, name, amount, dueDay, walletId, categoryId
                    )
                }
                onDone(s.billSaved)
            }
        }
    }

    BillSheet(onDismiss = onDismiss) {
        BillSheetHeader(
            preview = {
                if (name.isBlank()) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(p.lavender),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Bill,
                            contentDescription = null,
                            tint = p.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else {
                    BillInitialIcon(name, bill?.id ?: name.hashCode().toLong(), size = 52)
                }
            },
            title = if (bill == null) s.addBill else s.editBill,
            subtitle = (selectedCategory?.let { s.categoryName(it.name) }
                ?: s.billsTitle) + " \u00B7 " +
                s.recurringRowSubtitle(dueDay, selectedWallet?.name ?: "-")
        )
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppTextField(name, { name = it }, s.billName)
            AmountField(
                digits = digits, onDigitsChange = { digits = it },
                label = s.billAmount,
                symbol = currencySymbol(selectedWallet?.currency ?: "IDR")
            )
            DayOfMonthField(s.billDueDay, dueDay) { dueDay = it }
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
                    ) { walletId = wallet.id }
                }
            }
            Text(
                s.category, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary, fontSize = 15.sp
            )
            Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                for (category in snap.categories.filter {
                    it.type == TxType.EXPENSE && !it.hidden
                }) {
                    ChoiceChip(
                        s.categoryName(category.name),
                        categoryId == category.id,
                        icon = categoryVectorIcon(category.name)
                            ?: emojiVectorIcon(category.icon)
                    ) { categoryId = category.id }
                }
            }
            if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
        }
        if (bill != null) {
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = p.border.copy(alpha = 0.7f))
            Spacer(Modifier.height(14.dp))
            if (!confirmDelete) {
                // Emphasized delete, same soft-red card as wallet/recurring.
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
                            imageVector = AppIcons.Trash,
                            contentDescription = null,
                            tint = p.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            s.deleteBill, color = p.danger,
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
                            imageVector = AppIcons.Trash,
                            contentDescription = null,
                            tint = p.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            s.deleteBill, color = p.danger,
                            fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        s.deleteBillConfirm,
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
                                controller.store.deleteBill(bill.id)
                                onDone(s.billDeleted)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.danger
                            ),
                            modifier = Modifier.weight(1f)
                        ) { Text(s.delete) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        BillSheetButtons(s.save, onDismiss) { save() }
    }
}

/** Confirm payment; amount is editable (bills vary month to month). */
@Composable
private fun BillPaySheet(
    controller: Controller,
    bill: Bill,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var digits by remember(bill.id) { mutableStateOf(bill.amount.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    val wallet = snap.wallet(bill.walletId)
    val category = snap.category(bill.categoryId)

    fun pay() {
        val amount = parseAmount(digits) ?: 0L
        if (amount <= 0L) {
            error = s.fillAmountFirst
        } else {
            controller.store.payBill(bill, amount)
            onDone(s.billPaidMessage(bill.name))
        }
    }

    BillSheet(onDismiss = onDismiss) {
        BillSheetHeader(
            preview = { BillInitialIcon(bill.name, bill.id, size = 52) },
            title = s.billPayAndRecord,
            subtitle = "${bill.name} \u00B7 ${wallet?.name ?: "-"} \u00B7 " +
                s.categoryName(category?.name ?: s.others)
        )
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountField(
                digits = digits, onDigitsChange = { digits = it },
                label = s.billAmount,
                symbol = currencySymbol(wallet?.currency ?: "IDR")
            )
            if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
        }
        Spacer(Modifier.height(16.dp))
        BillSheetButtons(s.billPayAndRecord, onDismiss) { pay() }
    }
}

/** Compact nearest-bill card for Home; tap opens the bills screen. */
@Composable
fun NearestBillCard(bill: Bill, walletName: String?, onClick: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val today = remember { LocalDate.now() }
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onClick() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftIconCircle(AppIcons.Bill, p.warningSoft, size = 48, tint = p.warning)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    s.billNearest, color = p.textSecondary, fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    bill.name, fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary, fontSize = 16.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    s.recurringRowSubtitle(bill.dueDay, walletName ?: "-"),
                    color = p.textSecondary, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatRupiah(bill.amount), fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary, fontSize = 15.sp, maxLines = 1
                )
                Spacer(Modifier.height(5.dp))
                BillStatusPill(bill, today)
            }
        }
    }
}
