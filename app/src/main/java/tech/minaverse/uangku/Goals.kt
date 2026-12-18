package tech.minaverse.uangku

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.ceil

// ---------------- local icons (not in AppIcons) ----------------

private fun goalStrokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathData(block),
        pathFillType = PathFillType.NonZero,
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

object GoalIcons {
    val Trophy = goalStrokeIcon("trophy") {
        moveTo(8f, 21f); horizontalLineTo(16f)
        moveTo(12f, 17f); verticalLineTo(21f)
        moveTo(7f, 4f); horizontalLineTo(17f); verticalLineTo(6f)
        curveTo(17f, 9.5f, 14.8f, 12f, 12f, 12f)
        curveTo(9.2f, 12f, 7f, 9.5f, 7f, 6f)
        close()
        moveTo(7f, 6f); horizontalLineTo(4.5f)
        curveTo(3.7f, 6f, 3f, 6.7f, 3f, 7.5f)
        curveTo(3f, 9.8f, 4.8f, 11.5f, 7.2f, 11.8f)
        moveTo(17f, 6f); horizontalLineTo(19.5f)
        curveTo(20.3f, 6f, 21f, 6.7f, 21f, 7.5f)
        curveTo(21f, 9.8f, 19.2f, 11.5f, 16.8f, 11.8f)
        moveTo(12f, 12f); verticalLineTo(17f)
    }
}

private val GoalIconChoices = listOf("🎯", "🏠", "✈️", "🚗", "📚", "💻", "🎁", "🐷")

private fun goalColor(colorIndex: Int): Color =
    CategoryPalette[((colorIndex % CategoryPalette.size) + CategoryPalette.size) % CategoryPalette.size]

private fun parseGoalDate(value: String?): LocalDate? =
    value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/**
 * Estimated months to reach the goal from the net deposit pace of the last
 * 90 days (average per month). Null when the pace is zero/negative.
 */
private fun goalEtaMonths(snap: Snapshot, goal: Goal, saved: Long): Int? {
    val remaining = goal.target - saved
    if (remaining <= 0L) return 0
    val since = LocalDate.now().minusDays(90)
    val netLast90 = snap.goalDeposits
        .filter { it.goalId == goal.id }
        .filter { deposit ->
            val date = parseGoalDate(deposit.date)
            date != null && !date.isBefore(since)
        }
        .sumOf { it.amount }
    val avgMonthly = netLast90 / 3.0
    if (avgMonthly <= 0.0) return null
    return ceil(remaining / avgMonthly).toInt().coerceAtLeast(1)
}

// ---------------- goals list ----------------

@Composable
fun GoalsScreen(controller: Controller, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var showCreate by remember { mutableStateOf(false) }
    var selectedGoalId by remember { mutableStateOf<Long?>(null) }

    val selectedGoal = snap.goals.firstOrNull { it.id == selectedGoalId }
    if (selectedGoal != null) {
        GoalDetailScreen(
            controller = controller,
            goal = selectedGoal,
            onClose = { selectedGoalId = null }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        s.goalsTitle, fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold, color = p.textPrimary
                    )
                    Text(s.goalsSubtitle, color = p.textSecondary, fontSize = 12.sp)
                }
            }
        }
        if (snap.goals.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        icon = AppIcons.Target,
                        title = s.noGoals,
                        subtitle = s.noGoalsHint,
                        ctaText = s.createFirstGoal,
                        onCta = { showCreate = true }
                    )
                }
            }
        } else {
            items(snap.goals, key = { it.id }) { goal ->
                GoalCard(
                    snap = snap,
                    goal = goal,
                    onClick = { selectedGoalId = goal.id }
                )
            }
            item {
                GradientButton(
                    text = s.addGoal,
                    icon = AppIcons.Plus,
                    onClick = { showCreate = true }
                )
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    if (showCreate) {
        GoalFormDialog(
            controller = controller,
            goal = null,
            onDismiss = { showCreate = false }
        )
    }
}

@Composable
private fun GoalProgressRing(fraction: Float, color: Color, reached: Boolean) {
    val p = LocalPalette.current
    Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val stroke = size.minDimension * 0.13f
            val inset = stroke / 2f + 2f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = p.track, startAngle = 0f, sweepAngle = 360f,
                useCenter = false, topLeft = topLeft, size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            if (fraction > 0f) {
                drawArc(
                    color = color, startAngle = -90f,
                    sweepAngle = 360f * fraction.coerceIn(0.01f, 1f),
                    useCenter = false, topLeft = topLeft, size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        if (reached) {
            Icon(
                imageVector = GoalIcons.Trophy, contentDescription = null,
                tint = p.success, modifier = Modifier.size(26.dp)
            )
        } else {
            AutoShrinkText(
                text = "${(fraction * 100).toInt()}%",
                maxWidthDp = 46,
                baseFontSize = 15.sp,
                minFontSize = 9.sp,
                color = p.textPrimary
            )
        }
    }
}

@Composable
private fun GoalCard(snap: Snapshot, goal: Goal, onClick: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val saved = goalSaved(snap, goal.id)
    val fraction = if (goal.target > 0L) saved.toFloat() / goal.target.toFloat() else 0f
    val reached = goal.target > 0L && saved >= goal.target
    val remaining = (goal.target - saved).coerceAtLeast(0L)
    val color = if (reached) p.success else goalColor(goal.colorIndex)
    val deadline = parseGoalDate(goal.deadline)
    val eta = if (reached) null else goalEtaMonths(snap, goal, saved)

    AppCard(modifier = Modifier.clickable { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalProgressRing(fraction = fraction, color = color, reached = reached)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryIcon(
                        icon = goal.icon,
                        categoryId = goal.colorIndex.toLong(),
                        size = 34
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        goal.name, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    s.savedOf(formatRupiah(saved), formatRupiah(goal.target)),
                    color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                when {
                    reached -> Text(
                        s.goalReached, color = p.success,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                    eta != null -> Text(
                        s.remainingToGoal(formatRupiah(remaining)) + " · " + s.etaMonths(eta),
                        color = p.textSecondary, fontSize = 12.sp
                    )
                    else -> Text(
                        s.remainingToGoal(formatRupiah(remaining)),
                        color = p.textSecondary, fontSize = 12.sp
                    )
                }
                if (deadline != null && !reached) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Calendar, contentDescription = null,
                            tint = if (deadline.isBefore(LocalDate.now())) p.danger else p.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            formatDate(deadline, s.locale),
                            color = if (deadline.isBefore(LocalDate.now())) p.danger else p.textMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Icon(
                imageVector = AppIcons.ChevronRight, contentDescription = null,
                tint = p.textMuted, modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ---------------- goal detail ----------------

@Composable
private fun GoalDetailScreen(controller: Controller, goal: Goal, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var showEdit by remember { mutableStateOf(false) }
    var depositMode by remember { mutableStateOf<Boolean?>(null) } // true=deposit, false=withdraw
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingDeleteDeposit by remember { mutableStateOf<GoalDeposit?>(null) }

    // Goal may have been deleted from the edit dialog.
    val current = snap.goals.firstOrNull { it.id == goal.id }
    if (current == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val saved = goalSaved(snap, current.id)
    val fraction = if (current.target > 0L) saved.toFloat() / current.target.toFloat() else 0f
    val reached = current.target > 0L && saved >= current.target
    val remaining = (current.target - saved).coerceAtLeast(0L)
    val color = if (reached) p.success else goalColor(current.colorIndex)
    val deadline = parseGoalDate(current.deadline)
    val eta = if (reached) null else goalEtaMonths(snap, current, saved)
    val history = snap.goalDeposits
        .filter { it.goalId == current.id }
        .sortedWith(compareByDescending<GoalDeposit> { it.date }.thenByDescending { it.id })

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                Text(
                    current.name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showEdit = true }) {
                    Icon(
                        imageVector = AppIcons.Pencil, contentDescription = s.editGoal,
                        tint = p.primary, modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(
                        imageVector = AppIcons.Trash, contentDescription = s.deleteGoal,
                        tint = p.danger, modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        item {
            AppCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GoalProgressRing(fraction = fraction, color = color, reached = reached)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        formatRupiah(saved),
                        fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary
                    )
                    Text(
                        s.savedOf(formatRupiah(saved), formatRupiah(current.target)),
                        color = p.textSecondary, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    AppProgressBar(fraction = fraction, color = color)
                    Spacer(Modifier.height(10.dp))
                    when {
                        reached -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Check, contentDescription = null,
                                tint = p.success, modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                s.goalReached + " · " + s.etaReached,
                                color = p.success, fontWeight = FontWeight.Bold, fontSize = 13.sp
                            )
                        }
                        eta != null -> Text(
                            s.remainingToGoal(formatRupiah(remaining)) + " · " + s.etaMonths(eta),
                            color = p.textSecondary, fontSize = 13.sp
                        )
                        else -> Text(
                            s.remainingToGoal(formatRupiah(remaining)),
                            color = p.textSecondary, fontSize = 13.sp
                        )
                    }
                    if (deadline != null && !reached) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Calendar, contentDescription = null,
                                tint = p.textMuted, modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                formatDate(deadline, s.locale),
                                color = p.textMuted, fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    GradientButton(
                        text = s.deposit,
                        icon = AppIcons.ArrowDownCircle,
                        onClick = { depositMode = true }
                    )
                }
                SoftButton(
                    text = s.withdraw,
                    icon = AppIcons.ArrowUpCircle,
                    textColor = p.danger,
                    modifier = Modifier.weight(1f).height(56.dp),
                    onClick = { depositMode = false }
                )
            }
        }
        if (history.isNotEmpty()) {
            item {
                AppCard {
                    Text(s.goalHistory, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    for ((index, deposit) in history.withIndex()) {
                        if (index > 0) HorizontalDivider(color = p.divider)
                        GoalDepositRow(
                            snap = snap,
                            deposit = deposit,
                            onDelete = { pendingDeleteDeposit = deposit }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    if (showEdit) {
        GoalFormDialog(
            controller = controller,
            goal = current,
            onDismiss = { showEdit = false }
        )
    }
    depositMode?.let { isDeposit ->
        GoalDepositDialog(
            controller = controller,
            goal = current,
            isDeposit = isDeposit,
            saved = saved,
            onDismiss = { depositMode = null }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = { Text(s.deleteGoal, fontWeight = FontWeight.Bold, color = p.textPrimary) },
            text = { Text(s.deleteGoalConfirm, color = p.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        controller.store.deleteGoal(current.id)
                        controller.reload()
                        confirmDelete = false
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                ) { Text(s.yesDelete) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(s.cancel) }
            }
        )
    }
    pendingDeleteDeposit?.let { deposit ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDeposit = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = { Text(s.delete, fontWeight = FontWeight.Bold, color = p.textPrimary) },
            text = {
                Text(
                    formatRupiah(kotlin.math.abs(deposit.amount)) + " · " +
                        (parseGoalDate(deposit.date)?.let { formatDate(it, s.locale) } ?: deposit.date),
                    color = p.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.store.deleteGoalDeposit(deposit.id)
                        controller.reload()
                        pendingDeleteDeposit = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                ) { Text(s.yesDelete) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDeposit = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun GoalDepositRow(snap: Snapshot, deposit: GoalDeposit, onDelete: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val isDeposit = deposit.amount >= 0L
    val walletName = snap.wallet(deposit.walletId)?.name ?: "-"
    val dateLabel = parseGoalDate(deposit.date)?.let { formatDate(it, s.locale) } ?: deposit.date
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftIconCircle(
            icon = if (isDeposit) AppIcons.ArrowDownCircle else AppIcons.ArrowUpCircle,
            background = if (isDeposit) p.successSoft else p.dangerSoft,
            size = 40,
            tint = if (isDeposit) p.success else p.danger
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (isDeposit) s.deposit else s.withdraw,
                fontWeight = FontWeight.SemiBold, color = p.textPrimary, fontSize = 14.sp
            )
            Text(
                buildString {
                    append(walletName).append(" · ").append(dateLabel)
                    if (deposit.note.isNotBlank()) append(" · ").append(deposit.note)
                },
                color = p.textSecondary, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            (if (isDeposit) "+" else "-") + formatRupiah(kotlin.math.abs(deposit.amount)),
            color = if (isDeposit) p.success else p.danger,
            fontWeight = FontWeight.ExtraBold, fontSize = 14.sp
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = AppIcons.Trash, contentDescription = s.delete,
                tint = p.textMuted, modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ---------------- create / edit goal ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalFormDialog(controller: Controller, goal: Goal?, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    var name by remember { mutableStateOf(goal?.name ?: "") }
    var targetDigits by remember {
        mutableStateOf(goal?.target?.takeIf { it != 0L }?.toString() ?: "")
    }
    var icon by remember { mutableStateOf(goal?.icon ?: "🎯") }
    var colorIndex by remember { mutableStateOf(goal?.colorIndex ?: 0) }
    var deadline by remember { mutableStateOf(parseGoalDate(goal?.deadline)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = p.surface,
        title = {
            Text(
                if (goal == null) s.addGoal else s.editGoal,
                fontWeight = FontWeight.Bold, color = p.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextField(name, { name = it }, s.goalName)
                AmountField(
                    digits = targetDigits,
                    onDigitsChange = { targetDigits = it },
                    label = s.targetAmount
                )
                IconPicker(selected = icon, choices = GoalIconChoices) { icon = it }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((index, color) in CategoryPalette.withIndex()) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (index == colorIndex) {
                                        Modifier.border(2.dp, p.textPrimary, CircleShape)
                                    } else Modifier
                                )
                                .clickable { colorIndex = index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (index == colorIndex) {
                                Icon(
                                    imageVector = AppIcons.Check, contentDescription = null,
                                    tint = Color.White, modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.inputBg)
                        .border(1.dp, p.border, RoundedCornerShape(16.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Calendar, contentDescription = null,
                            tint = p.primary, modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            deadline?.let { formatDate(it, s.locale) } ?: s.deadlineOptional,
                            color = if (deadline != null) p.textPrimary else p.textSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (deadline != null) {
                            Icon(
                                imageVector = AppIcons.Close, contentDescription = s.delete,
                                tint = p.textMuted,
                                modifier = Modifier.size(19.dp).clickable { deadline = null }
                            )
                        } else {
                            Icon(
                                imageVector = AppIcons.ChevronRight, contentDescription = null,
                                tint = p.textMuted, modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
                if (goal != null) {
                    if (!confirmDelete) {
                        TextButton(onClick = { confirmDelete = true }) {
                            Text(s.deleteGoal, color = p.danger)
                        }
                    } else {
                        Text(s.deleteGoalConfirm, fontSize = 13.sp, color = p.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { confirmDelete = false }) {
                                Text(s.cancel)
                            }
                            Button(
                                onClick = {
                                    controller.store.deleteGoal(goal.id)
                                    controller.reload()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                            ) { Text(s.yesDelete) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = parseAmount(targetDigits) ?: 0L
                    when {
                        name.isBlank() -> error = s.goalNameEmpty
                        target <= 0L -> error = s.fillAmountFirst
                        else -> {
                            if (goal == null) {
                                controller.store.addGoal(
                                    name.trim(), target, icon, colorIndex,
                                    deadline?.toString()
                                )
                            } else {
                                controller.store.updateGoal(
                                    goal.copy(
                                        name = name.trim(),
                                        target = target,
                                        icon = icon,
                                        colorIndex = colorIndex,
                                        deadline = deadline?.toString()
                                    )
                                )
                            }
                            controller.reload()
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo)
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (deadline ?: LocalDate.now().plusMonths(6))
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        deadline = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text(s.select) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(s.cancel) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

// ---------------- deposit / withdraw ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalDepositDialog(
    controller: Controller,
    goal: Goal,
    isDeposit: Boolean,
    saved: Long,
    onDismiss: () -> Unit
) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var amountDigits by remember { mutableStateOf("") }
    var walletId by remember { mutableStateOf(snap.wallets.firstOrNull()?.id) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = p.surface,
        title = {
            Text(
                if (isDeposit) s.deposit else s.withdraw,
                fontWeight = FontWeight.Bold, color = p.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AmountField(
                    digits = amountDigits,
                    onDigitsChange = { amountDigits = it },
                    label = s.depositAmount
                )
                if (!isDeposit) {
                    Text(
                        s.savedOf(formatRupiah(saved), formatRupiah(goal.target)),
                        color = p.textSecondary, fontSize = 12.sp
                    )
                }
                Text(
                    s.chooseWallet, fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary, fontSize = 13.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (wallet in snap.wallets) {
                        ChoiceChip(
                            label = wallet.name,
                            selected = wallet.id == walletId,
                            icon = emojiVectorIcon(wallet.icon) ?: AppIcons.Wallet
                        ) { walletId = wallet.id }
                    }
                }
                AppTextField(note, { note = it }, s.descriptionOptional)
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parseAmount(amountDigits) ?: 0L
                    val chosenWallet = walletId
                    when {
                        amount <= 0L -> error = s.fillAmountFirst
                        chosenWallet == null -> error = s.chooseWalletFirst
                        !isDeposit && amount > saved -> error = s.withdrawExceedsSaved
                        else -> {
                            controller.store.addGoalDeposit(
                                goal.id,
                                chosenWallet,
                                if (isDeposit) amount else -amount,
                                LocalDate.now().toString(),
                                note.trim()
                            )
                            controller.reload()
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDeposit) PrimaryIndigo else p.danger
                )
            ) { Text(if (isDeposit) s.deposit else s.withdraw) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
