package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.RewardBenefitEntity
import com.example.data.RewardEntity
import com.example.data.RewardReservationEntity
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.model.LocalDay
import com.example.model.RewardClaimHistoryItem
import com.example.model.RewardDisplayStatus
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Interactive "SELECT YOUR REWARD DAY" modal opened when clicking CLAIM REWARD.
 * Enforces:
 * - Future dates only (strictly after today)
 * - Prevents selecting a date already occupied by another reward
 * - Displays live REWARD DAY PREVIEW before confirming
 */
@Composable
fun SelectRewardDayDialog(
    rewardId: String,
    rewardName: String,
    rewardCost: Double,
    currentWalletBalance: Double,
    activeCycleNumber: Int = 1,
    occupiedDates: Set<LocalDay>,
    onConfirm: (LocalDay) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val remainingWalletBalance = DisciplineEconomyEngine.round3(currentWalletBalance - rewardCost)
    val today = remember { LocalDay.today() }

    // Default to the earliest valid unoccupied future date starting tomorrow
    val initialSelection = remember(today, occupiedDates) {
        var candidate = today.plusDays(1)
        var tries = 0
        while (candidate in occupiedDates && tries < 60) {
            candidate = candidate.plusDays(1)
            tries++
        }
        candidate
    }

    var selectedDate by remember(rewardId) { mutableStateOf(initialSelection) }
    var visibleMonth by remember(rewardId) {
        mutableStateOf(LocalDay(initialSelection.year, initialSelection.month, 1))
    }

    val isCheatDayLite = rewardId == RewardEntity.ID_CHEAT_DAY_LITE
    val isValidSelection = selectedDate > today && selectedDate !in occupiedDates

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("select_reward_day_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, colors.deepAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primaryAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Select Your Reward Day",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SELECT YOUR REWARD DAY",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryText
                        )
                        Text(
                            text = "Congratulations! Choose the date on which you want to use your reward.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                // Month Calendar Grid
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val canGoPrevMonth =
                            visibleMonth.year > today.year ||
                                (visibleMonth.year == today.year && visibleMonth.month > today.month)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (canGoPrevMonth) {
                                        visibleMonth = visibleMonth.plusMonths(-1)
                                    }
                                },
                                enabled = canGoPrevMonth,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("reward_calendar_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = if (canGoPrevMonth) colors.primaryText else colors.secondaryText.copy(alpha = 0.35f)
                                )
                            }

                            Text(
                                text = visibleMonth.formatMonthYear(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText
                            )

                            IconButton(
                                onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("reward_calendar_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = colors.primaryText
                                )
                            }
                        }

                        // Weekday headers (Mon..Sun)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach { dayLetter ->
                                Text(
                                    text = dayLetter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Build weeks for visibleMonth
                        val daysInMonth = visibleMonth.daysInMonth()
                        val firstDayOffset = visibleMonth.isoDayOfWeek() - 1 // 0 = Mon .. 6 = Sun
                        val totalCells = firstDayOffset + daysInMonth
                        val rows = (totalCells + 6) / 7

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (row in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val cellIndex = row * 7 + col
                                        val dayNum = cellIndex - firstDayOffset + 1
                                        if (dayNum in 1..daysInMonth) {
                                            val cellDay = LocalDay(visibleMonth.year, visibleMonth.month, dayNum)
                                            val isPastOrToday = cellDay <= today
                                            val isOccupied = cellDay in occupiedDates
                                            val isSelectable = !isPastOrToday && !isOccupied
                                            val isSelected = cellDay == selectedDate
                                            val isToday = cellDay == today

                                            val cellBg = when {
                                                isSelected -> colors.primaryAccent
                                                isOccupied -> colors.errorContainer.copy(alpha = 0.65f)
                                                isToday -> colors.cardBackgroundAlt
                                                else -> Color.Transparent
                                            }
                                            val cellTextColor = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                isOccupied -> colors.errorText
                                                isPastOrToday -> colors.secondaryText.copy(alpha = 0.35f)
                                                else -> colors.primaryText
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(cellBg)
                                                    .then(
                                                        if (isToday && !isSelected) {
                                                            Modifier.border(
                                                                1.dp,
                                                                colors.border,
                                                                RoundedCornerShape(10.dp)
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .clickable(enabled = isSelectable) {
                                                        selectedDate = cellDay
                                                    }
                                                    .testTag("reward_calendar_day_${cellDay.isoString}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = cellTextColor
                                                    )
                                                    if (isOccupied) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.errorText)
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Future dates only (starting tomorrow)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                            if (occupiedDates.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(colors.errorText)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Booked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.errorText
                                    )
                                }
                            }
                        }
                    }
                }

                // Live REWARD DAY PREVIEW Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.primaryAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, colors.deepAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reward_day_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "REWARD DAY PREVIEW",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.deepAccent
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.primaryAccent
                            ) {
                                Text(
                                    text = "${DisciplineEconomyEngine.formatMoney(rewardCost)} MONEY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = null,
                                tint = colors.studyColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "$rewardName • ${selectedDate.dayOfWeekName()}, ${selectedDate.formatLong()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primaryText
                                )
                                val daysAway = today.daysUntil(selectedDate)
                                Text(
                                    text = "Activates automatically in $daysAway day${if (daysAway == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        HorizontalDivider(color = colors.border)

                        PreviewBenefitRow(
                            icon = Icons.Outlined.Fastfood,
                            text = "2 packets of Lays",
                            tint = colors.studyColor
                        )
                        if (isCheatDayLite) {
                            PreviewBenefitRow(
                                icon = Icons.Outlined.PhotoCamera,
                                text = "2 hours of combined social media & video content without extra penalty",
                                tint = colors.studyColor
                            )
                        } else {
                            PreviewBenefitRow(
                                icon = Icons.Outlined.Movie,
                                text = "1 movie (3 hours)",
                                tint = colors.studyColor
                            )
                        }
                        PreviewBenefitRow(
                            icon = Icons.Outlined.MenuBook,
                            text = "Only 3 hours of study required on ${selectedDate.formatShort()}",
                            tint = colors.studyColor
                        )

                        HorizontalDivider(color = colors.border)

                        // Wallet Financial Summary
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reward_confirm_wallet_summary")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DetailInfoRow(
                                    label = "Current Wallet Balance",
                                    value = "${DisciplineEconomyEngine.formatMoney(currentWalletBalance)} MONEY"
                                )
                                DetailInfoRow(
                                    label = "Reward Cost",
                                    value = "-${DisciplineEconomyEngine.formatMoney(rewardCost)} MONEY"
                                )
                                HorizontalDivider(color = colors.border)
                                DetailInfoRow(
                                    label = "Remaining Balance After Purchase",
                                    value = "${DisciplineEconomyEngine.formatMoney(remainingWalletBalance)} MONEY"
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Benefits stay dormant until ${selectedDate.formatShort()}, expire at the end of that day, and do not erase previous study deficits. Confirming closes Reward Cycle #$activeCycleNumber and resets reward-cycle progress to 0 so both rewards require fresh achievements. Your wallet balance and lifetime stats are preserved.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }

                // Actions: [Cancel] & [Confirm & Claim]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cancel_reward_day_button")
                    ) {
                        Text("Cancel", color = colors.primaryText)
                    }

                    Button(
                        onClick = { if (isValidSelection) onConfirm(selectedDate) },
                        enabled = isValidSelection,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_reward_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Confirm & Claim", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * Details modal shown when tapping [View Reward Details] on a Reserved / Upcoming / Active / Completed reward.
 */
@Composable
fun RewardReservationDetailsDialog(
    rewardName: String,
    displayStatus: RewardDisplayStatus,
    reservation: RewardReservationEntity,
    benefits: List<RewardBenefitEntity>,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val scheduledDay = LocalDay.parseIso(reservation.selectedDate)
    val claimedDay = LocalDay.fromEpochMillis(reservation.claimedAt)
    val isCheatDayLite = reservation.rewardId == RewardEntity.ID_CHEAT_DAY_LITE

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .testTag("reward_details_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, colors.deepAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rewardName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Scheduled Reward Reservation",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (displayStatus == RewardDisplayStatus.ACTIVE_TODAY) colors.primaryAccent else colors.cardBackgroundAlt
                    ) {
                        Text(
                            text = displayStatus.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (displayStatus == RewardDisplayStatus.ACTIVE_TODAY) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                colors.primaryText
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailInfoRow(
                            label = "Scheduled Date",
                            value = scheduledDay?.let { "${it.dayOfWeekName()}, ${it.formatLong()}" } ?: reservation.selectedDate
                        )
                        DetailInfoRow(
                            label = "Claimed On",
                            value = claimedDay.formatLong()
                        )
                        DetailInfoRow(
                            label = "Cost Paid",
                            value = "${DisciplineEconomyEngine.formatMoney(reservation.amountPaid)} MONEY"
                        )
                    }
                }

                Text(
                    text = "REWARD DAY BENEFITS",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.secondaryText
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val benefitStatusByType = benefits.associateBy { it.benefitType }
                    val laysStatus = benefitStatusByType[RewardBenefitEntity.TYPE_LAYS_2_PACKETS]?.status
                    val studyStatus = benefitStatusByType[RewardBenefitEntity.TYPE_REDUCED_STUDY_3H]?.status
                    val extraStatus = if (isCheatDayLite) {
                        benefitStatusByType[RewardBenefitEntity.TYPE_SOCIAL_EXEMPTION_2H]?.status
                    } else {
                        benefitStatusByType[RewardBenefitEntity.TYPE_MOVIE_3H]?.status
                    }

                    BenefitStatusRow(
                        icon = Icons.Outlined.Fastfood,
                        title = "2 packets of Lays",
                        status = laysStatus ?: reservation.status
                    )
                    BenefitStatusRow(
                        icon = if (isCheatDayLite) Icons.Outlined.PhotoCamera else Icons.Outlined.Movie,
                        title = if (isCheatDayLite) {
                            "2h combined social media & video content penalty-free"
                        } else {
                            "1 movie (3 hours)"
                        },
                        status = extraStatus ?: reservation.status
                    )
                    BenefitStatusRow(
                        icon = Icons.Outlined.MenuBook,
                        title = "Reduced 3-hour study minimum on ${scheduledDay?.formatShort() ?: reservation.selectedDate}",
                        status = studyStatus ?: reservation.status
                    )
                }

                Text(
                    text = "Benefits automatically activate on ${scheduledDay?.formatLong() ?: reservation.selectedDate} and expire at midnight. Prior study deficits carry forward unchanged unless cleared by extra study.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("close_reward_details_button")
                ) {
                    Text("Close", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Audit Details Modal shown when tapping any permanent entry in REWARD CLAIM HISTORY.
 */
@Composable
fun RewardClaimHistoryDetailsDialog(
    item: RewardClaimHistoryItem,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    val claimedDay = LocalDay.fromEpochMillis(item.claimedAt)
    val activatedDay = item.activatedAt?.let { LocalDay.fromEpochMillis(it) }
    val completedDay = item.completedAt?.let { LocalDay.fromEpochMillis(it) }
    val completionSummary = when (item.effectiveStatus) {
        RewardDisplayStatus.COMPLETED -> completedDay?.let { "Completed (${it.formatShort()})" } ?: "Completed"
        RewardDisplayStatus.ACTIVE_TODAY -> "Active Today"
        RewardDisplayStatus.UPCOMING -> "Upcoming"
        RewardDisplayStatus.RESERVED -> "Reserved"
        else -> item.effectiveStatus.label
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .testTag("claim_history_details_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, colors.deepAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Claim #${item.claimNumber} • ${item.rewardName}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryText
                        )
                        Text(
                            text = item.rewardTypeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (item.effectiveStatus == RewardDisplayStatus.ACTIVE_TODAY) {
                            colors.primaryAccent
                        } else {
                            colors.cardBackgroundAlt
                        }
                    ) {
                        Text(
                            text = item.effectiveStatus.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (item.effectiveStatus == RewardDisplayStatus.ACTIVE_TODAY) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                colors.primaryText
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        DetailInfoRow(
                            label = "Achievement Cycle",
                            value = "#${item.cycleNumber}"
                        )
                        DetailInfoRow(
                            label = "Unlock Requirements",
                            value = item.unlockRequirements
                        )
                        DetailInfoRow(
                            label = "Cycle Study Completed",
                            value = TimeCalculationEngine.formatDuration(item.cycleStudyMinutes)
                        )
                        DetailInfoRow(
                            label = "Cycle Eligible Money",
                            value = "${DisciplineEconomyEngine.formatMoney(item.cycleEarnedMoney)} MONEY"
                        )
                        DetailInfoRow(
                            label = "Reward Cost",
                            value = "-${DisciplineEconomyEngine.formatMoney(item.amountSpent)} MONEY"
                        )
                        HorizontalDivider(color = colors.border)
                        DetailInfoRow(
                            label = "Claim Date",
                            value = claimedDay.formatLong()
                        )
                        DetailInfoRow(
                            label = "Selected Reward Date",
                            value = item.selectedRewardDate?.let { "${it.dayOfWeekName()}, ${it.formatLong()}" } ?: "Immediate"
                        )
                        if (activatedDay != null) {
                            DetailInfoRow(
                                label = "Activation Date",
                                value = activatedDay.formatLong()
                            )
                        }
                        DetailInfoRow(
                            label = "Completion Status",
                            value = completionSummary
                        )
                        DetailInfoRow(
                            label = "Wallet Transaction Ref",
                            value = item.transactionReference.take(16)
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("close_claim_history_details_button")
                ) {
                    Text("Close", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun PreviewBenefitRow(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    val colors = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.primaryText
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = colors.primaryText
        )
    }
}

@Composable
private fun BenefitStatusRow(
    icon: ImageVector,
    title: String,
    status: String
) {
    val colors = AppTheme.colors
    val isActive = status == RewardBenefitEntity.STATUS_ACTIVE
    val isExpired = status == RewardBenefitEntity.STATUS_EXPIRED || status == RewardReservationEntity.STATUS_COMPLETED

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) colors.primaryAccent.copy(alpha = 0.16f) else colors.cardBackground,
        border = BorderStroke(1.dp, if (isActive) colors.deepAccent else colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isExpired) 0.72f else 1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive) colors.studyColor else colors.secondaryText,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = when {
                    isActive -> colors.studyColor
                    isExpired -> colors.secondaryText
                    else -> colors.deepAccent
                }
            )
        }
    }
}
