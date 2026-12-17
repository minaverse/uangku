package tech.minaverse.uangku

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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// ---------------- local icons (not in AppIcons) ----------------

private fun challengeStrokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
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

object ChallengeIcons {
    val Flame = challengeStrokeIcon("flame") {
        moveTo(12f, 3f)
        curveTo(13.5f, 6f, 17f, 8.5f, 17f, 13f)
        curveTo(17f, 17.5f, 14.8f, 21f, 12f, 21f)
        curveTo(9.2f, 21f, 7f, 17.5f, 7f, 13.5f)
        curveTo(7f, 10.5f, 8.5f, 8.5f, 10f, 7f)
        curveTo(10.2f, 9f, 11f, 10.3f, 12.3f, 10.8f)
        curveTo(12f, 8f, 11.8f, 5.5f, 12f, 3f)
        close()
    }
}

// ---------------- challenges list ----------------

@Composable
fun ChallengesScreen(controller: Controller, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    var showCreate by remember { mutableStateOf(false) }
    var pendingStop by remember { mutableStateOf<Challenge?>(null) }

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
                    s.challengesTitle, fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold, color = p.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (snap.challenges.isEmpty()) {
            item {
                AppCard {
                    EmptyState(
                        icon = ChallengeIcons.Flame,
                        title = s.noChallenges,
                        subtitle = s.noChallengesHint,
                        ctaText = s.addChallenge,
                        onCta = { showCreate = true }
                    )
                }
            }
        } else {
            items(snap.challenges, key = { it.id }) { challenge ->
                ChallengeCard(
                    snap = snap,
                    challenge = challenge,
                    onStop = { pendingStop = challenge }
                )
            }
            item {
                GradientButton(
                    text = s.addChallenge,
                    icon = AppIcons.Plus,
                    onClick = { showCreate = true }
                )
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    if (showCreate) {
        CreateChallengeDialog(
            controller = controller,
            onDismiss = { showCreate = false }
        )
    }
    pendingStop?.let { challenge ->
        AlertDialog(
            onDismissRequest = { pendingStop = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.surface,
            title = { Text(s.stopChallenge, fontWeight = FontWeight.Bold, color = p.textPrimary) },
            text = {
                Text(
                    challengeDisplayName(snap, challenge, s),
                    color = p.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        controller.store.deleteChallenge(challenge.id)
                        controller.reload()
                        pendingStop = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.danger)
                ) { Text(s.yesStop) }
            },
            dismissButton = {
                TextButton(onClick = { pendingStop = null }) { Text(s.cancel) }
            }
        )
    }
}

private fun challengeDisplayName(snap: Snapshot, challenge: Challenge, s: AppStrings): String {
    if (challenge.name.isNotBlank()) return challenge.name
    val names = challenge.categoryIds.mapNotNull { id ->
        snap.category(id)?.let { s.categoryName(it.name) }
    }
    return names.joinToString(", ").ifBlank { s.challengesTitle }
}

@Composable
private fun ChallengeCard(snap: Snapshot, challenge: Challenge, onStop: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val today = LocalDate.now()
    val window = challengeWindow(challenge, today)
    val spent = challengeSpent(snap, challenge, today)
    val fraction = if (challenge.limit > 0L) spent.toFloat() / challenge.limit.toFloat() else 0f
    val over = challenge.limit > 0L && spent > challenge.limit
    val barColor = when {
        over -> p.danger
        fraction >= 0.8f -> p.warning
        else -> p.success
    }
    val daysRemaining = ChronoUnit.DAYS.between(today, window.second).toInt().coerceAtLeast(0)
    val categoryNames = challenge.categoryIds.mapNotNull { id ->
        snap.category(id)?.let { s.categoryName(it.name) }
    }.joinToString(", ")

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconCircle(
                icon = ChallengeIcons.Flame,
                background = if (over) p.dangerSoft else p.warningSoft,
                size = 46,
                tint = if (over) p.danger else p.warning
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    challengeDisplayName(snap, challenge, s),
                    fontWeight = FontWeight.Bold, fontSize = 16.sp, color = p.textPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (challenge.name.isNotBlank() && categoryNames.isNotBlank()) {
                    Text(
                        categoryNames, color = p.textSecondary, fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(p.lavender)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    if (challenge.period == "weekly") s.weekly else s.monthly,
                    color = p.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold
                )
            }
            if (challenge.repeat) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.successSoft)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Repeat, contentDescription = s.repeatChallenge,
                            tint = p.success, modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            s.repeatChallenge, color = p.success,
                            fontSize = 11.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        AppProgressBar(fraction = fraction, color = barColor)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                s.spentOfLimit(formatRupiah(spent), formatRupiah(challenge.limit)),
                color = if (over) p.danger else p.textSecondary,
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${(fraction * 100).toInt()}%",
                color = if (over) p.danger else p.textPrimary,
                fontSize = 13.sp, fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AppIcons.Calendar, contentDescription = null,
                tint = p.textMuted, modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                formatDate(window.first, s.locale) + " – " + formatDate(window.second, s.locale) +
                    " · " + s.daysLeft(daysRemaining),
                color = p.textMuted, fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onStop) {
                Text(s.stopChallenge, color = p.danger, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        if (over) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Warning, contentDescription = null,
                    tint = p.danger, modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    s.challengeOver + " " + formatRupiah(spent - challenge.limit),
                    color = p.danger, fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
            }
        }
    }
}

// ---------------- create challenge ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateChallengeDialog(controller: Controller, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val snap = controller.snap
    val expenseCategories = snap.categories.filter { it.type == TxType.EXPENSE && !it.hidden }
    var name by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var limitDigits by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("weekly") }
    var repeat by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = p.surface,
        title = { Text(s.addChallenge, fontWeight = FontWeight.Bold, color = p.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextField(name, { name = it }, s.challengeName)
                Text(
                    s.selectCategories, fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary, fontSize = 13.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (category in expenseCategories) {
                        val selected = category.id in selectedIds
                        ChoiceChip(
                            label = s.categoryName(category.name),
                            selected = selected,
                            icon = categoryVectorIcon(category.name)
                                ?: emojiVectorIcon(category.icon)
                        ) {
                            selectedIds = if (selected) {
                                selectedIds - category.id
                            } else {
                                selectedIds + category.id
                            }
                        }
                    }
                }
                AmountField(
                    digits = limitDigits,
                    onDigitsChange = { limitDigits = it },
                    label = s.challengeLimit
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(p.lavender)
                        .padding(5.dp)
                ) {
                    ChallengePeriodToggle(
                        label = s.weekly,
                        selected = period == "weekly",
                        modifier = Modifier.weight(1f)
                    ) { period = "weekly" }
                    ChallengePeriodToggle(
                        label = s.monthly,
                        selected = period == "monthly",
                        modifier = Modifier.weight(1f)
                    ) { period = "monthly" }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Repeat, contentDescription = null,
                        tint = p.primary, modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        s.repeatChallenge, fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary, modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = repeat,
                        onCheckedChange = { repeat = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = p.primary,
                            uncheckedTrackColor = p.lavenderDeep,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
                if (error != null) Text(error!!, color = p.danger, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = parseAmount(limitDigits) ?: 0L
                    when {
                        selectedIds.isEmpty() -> error = s.chooseCategoryFirst
                        limit <= 0L -> error = s.fillAmountFirst
                        else -> {
                            controller.store.addChallenge(
                                name.trim(),
                                selectedIds.toList(),
                                limit,
                                period,
                                LocalDate.now().toString(),
                                repeat
                            )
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
}

@Composable
private fun ChallengePeriodToggle(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.primary else Color.Transparent)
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
