package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RewardClaimEntity
import com.example.data.RewardEntity
import com.example.data.RewardReservationEntity
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.model.EconomySnapshot
import com.example.model.IndependentRewardProgress
import com.example.model.LocalDay
import com.example.model.RewardClaimHistoryItem
import com.example.model.RewardDisplayStatus
import com.example.ui.components.ActiveRewardDayBanner
import com.example.ui.components.RewardClaimHistoryDetailsDialog
import com.example.ui.components.RewardReservationDetailsDialog
import com.example.ui.components.SelectRewardDayDialog
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@Composable
fun RewardStoreScreen(
    snapshot: EconomySnapshot,
    onClaimRewardForDate: (String, LocalDay) -> Unit,
    onActivateExemption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    var schedulingRewardId by remember { mutableStateOf<String?>(null) }
    var detailsTarget by remember { mutableStateOf<Triple<String, RewardDisplayStatus, RewardReservationEntity>?>(null) }
    var selectedHistoryItem by remember { mutableStateOf<RewardClaimHistoryItem?>(null) }

    val glowTransition = rememberInfiniteTransition(label = "reward_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reward_glow_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("reward_store_screen")
    ) {
        val isTwoCol = maxWidth >= 780.dp
        val isMedium = maxWidth >= 560.dp
        val hPad = if (isMedium) 28.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = hPad, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1140.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header + Active Cycle Pill
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Reward Store",
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Earn independent rewards through real study hours and schedule your Reward Day on a future date.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText
                            )
                        }
                    }

                    val cp = snapshot.cycleProgress
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_reward_cycle_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.primaryAccent
                                ) {
                                    Text(
                                        text = "CYCLE #${cp.cycleNumber}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "Cycle Study: ${TimeCalculationEngine.formatDuration(cp.cycleStudyMinutes)} • Cycle Eligible: ${DisciplineEconomyEngine.formatMoney(cp.cycleEligibleEarnedMoney)} M",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = colors.primaryText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Lifetime: ${String.format(Locale.US, "%.1fh", cp.lifetimeStudyMinutes / 60.0)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = colors.secondaryText
                            )
                        }
                    }
                }

                ActiveRewardDayBanner(
                    activeReward = snapshot.activeRewardToday,
                    onOpenRewards = {
                        snapshot.activeRewardToday?.let { active ->
                            val status = if (active.isCheatDayLite) {
                                snapshot.reward1DisplayStatus
                            } else {
                                snapshot.reward2DisplayStatus
                            }
                            detailsTarget = Triple(active.rewardName, status, active.reservation)
                        }
                    }
                )

                if (snapshot.walletBreakdown.isNegative) {
                    val debt = snapshot.walletBreakdown.amountToReturnToZero
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.errorContainer,
                        border = BorderStroke(1.5.dp, colors.errorText.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reward_store_negative_balance_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Reward Claiming Disabled — Negative Balance (${DisciplineEconomyEngine.formatMoney(snapshot.wallet.balance)} MONEY)",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.errorText
                            )
                            Text(
                                text = "You need to earn ${DisciplineEconomyEngine.formatMoney(debt)} Money to return to 0.00, plus the reward cost before claiming rewards.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.errorText
                            )
                        }
                    }
                }

                if (isTwoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RewardCard01CheatDayLite(
                            snapshot = snapshot,
                            glowAlpha = glowAlpha,
                            onRequestSchedule = { schedulingRewardId = RewardEntity.ID_CHEAT_DAY_LITE },
                            onViewDetails = { res ->
                                detailsTarget = Triple("Cheat Day Lite", snapshot.reward1DisplayStatus, res)
                            },
                            onActivateExemption = onActivateExemption,
                            modifier = Modifier.weight(1f)
                        )
                        RewardCard02PremiumCelebration(
                            snapshot = snapshot,
                            glowAlpha = glowAlpha,
                            onRequestSchedule = { schedulingRewardId = RewardEntity.ID_PREMIUM_CELEBRATION },
                            onViewDetails = { res ->
                                detailsTarget = Triple("Premium Celebration", snapshot.reward2DisplayStatus, res)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    RewardCard01CheatDayLite(
                        snapshot = snapshot,
                        glowAlpha = glowAlpha,
                        onRequestSchedule = { schedulingRewardId = RewardEntity.ID_CHEAT_DAY_LITE },
                        onViewDetails = { res ->
                            detailsTarget = Triple("Cheat Day Lite", snapshot.reward1DisplayStatus, res)
                        },
                        onActivateExemption = onActivateExemption
                    )
                    RewardCard02PremiumCelebration(
                        snapshot = snapshot,
                        glowAlpha = glowAlpha,
                        onRequestSchedule = { schedulingRewardId = RewardEntity.ID_PREMIUM_CELEBRATION },
                        onViewDetails = { res ->
                            detailsTarget = Triple("Premium Celebration", snapshot.reward2DisplayStatus, res)
                        }
                    )
                }

                // Independent Reward Choice Guidance Banner (Reward Economy 4.0 Section 4)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reward_choice_guidance_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.primaryAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Reward Choice Tip",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Choose your reward: achieve 100 study hours for the first reward, or push yourself to 150 hours for the premium reward.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Permanent REWARD CLAIM HISTORY Section (Reward Economy 4.0 Section 7)
                RewardClaimHistorySection(
                    items = snapshot.rewardClaimHistory,
                    onSelectItem = { selectedHistoryItem = it }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // SELECT YOUR REWARD DAY modal with wallet balance summary & cycle reset notice
    schedulingRewardId?.let { targetId ->
        val isR1 = targetId == RewardEntity.ID_CHEAT_DAY_LITE
        SelectRewardDayDialog(
            rewardId = targetId,
            rewardName = if (isR1) "Cheat Day Lite" else "Premium Celebration",
            rewardCost = if (isR1) DisciplineEconomyEngine.REWARD_1_COST else DisciplineEconomyEngine.REWARD_2_COST,
            currentWalletBalance = snapshot.wallet.balance,
            activeCycleNumber = snapshot.cycleProgress.cycleNumber,
            occupiedDates = snapshot.occupiedRewardDates,
            onConfirm = { pickedDay ->
                schedulingRewardId = null
                onClaimRewardForDate(targetId, pickedDay)
            },
            onDismiss = { schedulingRewardId = null }
        )
    }

    // View Reward Details modal for scheduled reservations
    detailsTarget?.let { (name, displayStatus, res) ->
        RewardReservationDetailsDialog(
            rewardName = name,
            displayStatus = displayStatus,
            reservation = res,
            benefits = snapshot.rewardBenefits.filter { it.reservationId == res.id },
            onDismiss = { detailsTarget = null }
        )
    }

    // Permanent Reward Claim History Audit Details modal
    selectedHistoryItem?.let { item ->
        RewardClaimHistoryDetailsDialog(
            item = item,
            onDismiss = { selectedHistoryItem = null }
        )
    }
}

@Composable
private fun RewardCard01CheatDayLite(
    snapshot: EconomySnapshot,
    glowAlpha: Float,
    onRequestSchedule: () -> Unit,
    onViewDetails: (RewardReservationEntity) -> Unit,
    onActivateExemption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val r1 = snapshot.reward1Progress
    val displayStatus = r1.displayStatus
    val reservation = r1.activeOrUpcomingReservation
    val isClaimable = r1.canClaim
    val isActiveToday = displayStatus == RewardDisplayStatus.ACTIVE_TODAY
    val isDimmed = displayStatus == RewardDisplayStatus.LOCKED && reservation == null

    val cardBorder = when {
        isActiveToday -> colors.primaryAccent
        isClaimable -> colors.studyColor.copy(alpha = glowAlpha)
        reservation != null -> colors.deepAccent
        else -> colors.border
    }

    val legacyActiveOrReadyClaim = snapshot.rewardClaims.firstOrNull {
        it.rewardId == RewardEntity.ID_CHEAT_DAY_LITE &&
            it.selectedRewardDate == null &&
            (it.status == RewardClaimEntity.STATUS_READY || it.status == RewardClaimEntity.STATUS_ACTIVE)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isDimmed) 0.88f else 1f)
            .testTag("reward_card_cheat_day_lite"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(if (isClaimable || isActiveToday) 2.dp else 1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Realistic Dark-Studio Foil Lays Packets Artwork Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .background(Color(0xFF141712))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_reward_lays_real_1795766584523),
                    contentDescription = "Two Realistic Foil Packets of Lays Potato Chips",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Top badges: REWARD 01 + Price Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.studyColor
                    ) {
                        Text(
                            text = "REWARD 01",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.primaryAccent
                    ) {
                        Text(
                            text = "20.00 MONEY",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cheat Day Lite",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Snacks + Social Freedom + Light Study Day",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    RewardStatusChip(status = displayStatus)
                }

                // All 3 Reward 01 Benefits
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RewardIncludeRow(
                        icon = Icons.Outlined.Fastfood,
                        text = "2 packets of Lays",
                        tint = colors.studyColor
                    )
                    RewardIncludeRow(
                        icon = Icons.Outlined.PhotoCamera,
                        text = "2 hours of combined social media & video content without additional penalty",
                        tint = colors.studyColor
                    )
                    RewardIncludeRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        text = "Only 3 hours of study required on the selected reward date",
                        tint = colors.studyColor
                    )
                }

                HorizontalDivider(color = colors.border)

                // Independent Cycle Progress (100h Study + 20.00 Money)
                IndependentMilestoneProgressBox(
                    title = "CYCLE #${snapshot.cycleProgress.cycleNumber} MILESTONE (100h + 20.00 M)",
                    progress = r1,
                    barColor = colors.studyColor
                )

                // Active / Upcoming Scheduled Reward Reservation from an earlier cycle (if any)
                if (reservation != null) {
                    val resStatus = when (reservation.status) {
                        RewardReservationEntity.STATUS_ACTIVE -> RewardDisplayStatus.ACTIVE_TODAY
                        RewardReservationEntity.STATUS_UPCOMING -> RewardDisplayStatus.UPCOMING
                        else -> RewardDisplayStatus.RESERVED
                    }
                    ScheduledRewardSummaryBox(
                        reservation = reservation,
                        displayStatus = resStatus,
                        activeDetailLine = if (resStatus == RewardDisplayStatus.ACTIVE_TODAY) {
                            "2h combined social exemption ACTIVE • ${TimeCalculationEngine.formatDuration(snapshot.todaySocialMedia.exemptionRemainingMinutes)} free remaining"
                        } else null,
                        onViewDetails = { onViewDetails(reservation) }
                    )
                }

                // Legacy immediate-exemption support (if user had a v2 unscheduled claim)
                if (legacyActiveOrReadyClaim != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.cardBackgroundAlt,
                        border = BorderStroke(1.dp, colors.deepAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (legacyActiveOrReadyClaim.status == RewardClaimEntity.STATUS_READY) {
                                Button(
                                    onClick = { onActivateExemption(legacyActiveOrReadyClaim.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryAccent,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("activate_exemption_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Activate 2-Hour Penalty-Free Window")
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = colors.studyColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "2h Social Media Exemption ACTIVE (${TimeCalculationEngine.formatDuration(snapshot.todaySocialMedia.exemptionRemainingMinutes)} left)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.studyColor
                                    )
                                }
                            }
                        }
                    }
                }

                r1.blockReason?.let { reason ->
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }

                Button(
                    onClick = onRequestSchedule,
                    enabled = isClaimable,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.studyColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("claim_reward_1_button")
                ) {
                    Icon(
                        imageVector = if (isClaimable) Icons.Outlined.CalendarMonth else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isClaimable) "CLAIM REWARD (20.00 MONEY)" else "${displayStatus.label} — 20.00 MONEY",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardCard02PremiumCelebration(
    snapshot: EconomySnapshot,
    glowAlpha: Float,
    onRequestSchedule: () -> Unit,
    onViewDetails: (RewardReservationEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val r2 = snapshot.reward2Progress
    val displayStatus = r2.displayStatus
    val reservation = r2.activeOrUpcomingReservation
    val isClaimable = r2.canClaim
    val isActiveToday = displayStatus == RewardDisplayStatus.ACTIVE_TODAY
    val isDimmed = displayStatus == RewardDisplayStatus.LOCKED && reservation == null

    val cardBorder = when {
        isActiveToday -> colors.primaryAccent
        isClaimable -> colors.studyColor.copy(alpha = glowAlpha)
        reservation != null -> colors.deepAccent
        else -> colors.border
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isDimmed) 0.88f else 1f)
            .testTag("reward_card_premium_celebration"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(if (isClaimable || isActiveToday) 2.dp else 1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Two Lays Packets + Movie Ticket Artwork Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .background(Color(0xFFF6F8E6))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_reward_lays_movie_1795762484627),
                    contentDescription = "2 Packets of Lays and Movie Illustration",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.primaryAccent
                    ) {
                        Text(
                            text = "REWARD 02",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.primaryAccent
                    ) {
                        Text(
                            text = "30.00 MONEY",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Premium Celebration",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Snacks + Movie Night + Light Study Day",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    RewardStatusChip(status = displayStatus)
                }

                // All 3 Reward 02 Benefits
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RewardIncludeRow(
                        icon = Icons.Outlined.Fastfood,
                        text = "2 packets of Lays",
                        tint = colors.deepAccent
                    )
                    RewardIncludeRow(
                        icon = Icons.Outlined.Movie,
                        text = "1 movie (3 hours)",
                        tint = colors.deepAccent
                    )
                    RewardIncludeRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        text = "Only 3 hours of study required on the selected reward date",
                        tint = colors.deepAccent
                    )
                }

                HorizontalDivider(color = colors.border)

                // Independent Premium Milestone Progress (150h Study + 30.00 Money — NO dependency on Reward 01, NO expiry)
                IndependentMilestoneProgressBox(
                    title = "INDEPENDENT PREMIUM MILESTONE (150h + 30.00 M)",
                    progress = r2,
                    barColor = colors.primaryAccent
                )

                // Active / Upcoming Scheduled Reward Reservation from an earlier cycle (if any)
                if (reservation != null) {
                    val resStatus = when (reservation.status) {
                        RewardReservationEntity.STATUS_ACTIVE -> RewardDisplayStatus.ACTIVE_TODAY
                        RewardReservationEntity.STATUS_UPCOMING -> RewardDisplayStatus.UPCOMING
                        else -> RewardDisplayStatus.RESERVED
                    }
                    ScheduledRewardSummaryBox(
                        reservation = reservation,
                        displayStatus = resStatus,
                        activeDetailLine = if (resStatus == RewardDisplayStatus.ACTIVE_TODAY) {
                            "3-hour movie entitlement + 3h study minimum ACTIVE today!"
                        } else null,
                        onViewDetails = { onViewDetails(reservation) }
                    )
                }

                r2.blockReason?.let { reason ->
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }

                Button(
                    onClick = onRequestSchedule,
                    enabled = isClaimable,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("claim_reward_2_button")
                ) {
                    Icon(
                        imageVector = if (isClaimable) Icons.Outlined.CalendarMonth else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isClaimable) "CLAIM REWARD (30.00 MONEY)" else "${displayStatus.label} — 30.00 MONEY",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun IndependentMilestoneProgressBox(
    title: String,
    progress: IndependentRewardProgress,
    barColor: Color
) {
    val colors = AppTheme.colors
    val animStudy by animateFloatAsState(
        targetValue = progress.studyProgressFraction,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "study_prog_${progress.rewardId}"
    )
    val animMoney by animateFloatAsState(
        targetValue = progress.moneyProgressFraction,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "money_prog_${progress.rewardId}"
    )

    val completedHours = progress.completedStudyMinutes / 60.0
    val targetHours = progress.targetStudyMinutes / 60.0

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackgroundAlt,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText
            )

            // Study progress
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Study",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", completedHours)}h / ${String.format(Locale.US, "%.0f", targetHours)}h",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.primaryText
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.unallocatedColor)
                ) {
                    if (animStudy > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animStudy.coerceAtLeast(0.02f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(barColor)
                        )
                    }
                }
            }

            // Money progress
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Eligible Money",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    Text(
                        text = "${DisciplineEconomyEngine.formatMoney(progress.earnedMoney)} / ${DisciplineEconomyEngine.formatMoney(progress.targetMoney)} M",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = colors.primaryText
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.unallocatedColor)
                ) {
                    if (animMoney > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animMoney.coerceAtLeast(0.02f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.deepAccent)
                        )
                    }
                }
            }

            // Remaining summary line
            val remainingText = if (progress.remainingStudyMinutes == 0 && progress.remainingMoney <= 0.0005) {
                "Requirements met — ready to claim!"
            } else {
                "Remaining: ${TimeCalculationEngine.formatDuration(progress.remainingStudyMinutes)} study • ${DisciplineEconomyEngine.formatMoney(progress.remainingMoney)} M"
            }
            Text(
                text = remainingText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (progress.canClaim) colors.studyColor else colors.secondaryText
            )
        }
    }
}

@Composable
private fun RewardClaimHistorySection(
    items: List<RewardClaimHistoryItem>,
    onSelectItem: (RewardClaimHistoryItem) -> Unit
) {
    val colors = AppTheme.colors

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reward_claim_history_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryAccent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Reward Claim History",
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "REWARD CLAIM HISTORY",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryText
                        )
                        Text(
                            text = "Permanent audit log across all reward cycles • Tap any claim for full details",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.cardBackgroundAlt
                ) {
                    Text(
                        text = "${items.size} claim${if (items.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.primaryText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (items.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardBackgroundAlt,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "No rewards claimed yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Every reward you claim will be permanently recorded here with its cycle metrics and scheduled Reward Day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEach { item ->
                        val claimedDay = LocalDay.fromEpochMillis(item.claimedAt)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                width = if (item.effectiveStatus == RewardDisplayStatus.ACTIVE_TODAY) 1.5.dp else 1.dp,
                                color = if (item.effectiveStatus == RewardDisplayStatus.ACTIVE_TODAY) colors.primaryAccent else colors.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectItem(item) }
                                .testTag("claim_history_item_${item.claimNumber}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.studyColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Claim #${item.claimNumber} • ${item.rewardName}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.primaryText
                                            )
                                            Text(
                                                text = item.rewardTypeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    RewardStatusChip(status = item.effectiveStatus)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Claimed: ${claimedDay.formatShort()} • Reward Date: ${item.selectedRewardDate?.formatShort() ?: "Immediate"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                        Text(
                                            text = "Achievement cycle: #${item.cycleNumber} (${TimeCalculationEngine.formatDuration(item.cycleStudyMinutes)} study)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = colors.secondaryText
                                        )
                                    }
                                    Text(
                                        text = "-${DisciplineEconomyEngine.formatMoney(item.amountSpent)} M",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduledRewardSummaryBox(
    reservation: RewardReservationEntity,
    displayStatus: RewardDisplayStatus,
    activeDetailLine: String?,
    onViewDetails: () -> Unit
) {
    val colors = AppTheme.colors
    val scheduledDay = LocalDay.parseIso(reservation.selectedDate)
    val isActive = displayStatus == RewardDisplayStatus.ACTIVE_TODAY

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) colors.primaryAccent.copy(alpha = 0.22f) else colors.cardBackgroundAlt,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, colors.deepAccent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scheduled_reward_summary_${reservation.rewardId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                            text = "Scheduled Reward: ${displayStatus.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Date: ${scheduledDay?.formatLong() ?: reservation.selectedDate}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = colors.secondaryText
                        )
                    }
                }
                Text(
                    text = "${DisciplineEconomyEngine.formatMoney(reservation.amountPaid)} M",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = colors.primaryText
                )
            }

            if (activeDetailLine != null) {
                Text(
                    text = activeDetailLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.studyColor
                )
            }

            OutlinedButton(
                onClick = onViewDetails,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.deepAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("view_reward_details_${reservation.rewardId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = colors.primaryText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "View Reward Details",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primaryText
                )
            }
        }
    }
}

@Composable
private fun RewardIncludeRow(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    val colors = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.primaryText
        )
    }
}

@Composable
private fun RewardStatusChip(status: RewardDisplayStatus) {
    val colors = AppTheme.colors
    val (bg, fg) = when (status) {
        RewardDisplayStatus.ACTIVE_TODAY -> colors.primaryAccent to MaterialTheme.colorScheme.onPrimaryContainer
        RewardDisplayStatus.CLAIMABLE -> colors.studyColor to Color.White
        RewardDisplayStatus.UPCOMING -> colors.primaryAccent.copy(alpha = 0.78f) to MaterialTheme.colorScheme.onPrimaryContainer
        RewardDisplayStatus.RESERVED -> colors.deepAccent.copy(alpha = 0.24f) to colors.primaryText
        RewardDisplayStatus.COMPLETED -> colors.studyColor.copy(alpha = 0.22f) to colors.studyColor
        RewardDisplayStatus.IN_PROGRESS -> colors.warningContainer to colors.warningText
        RewardDisplayStatus.EXPIRED -> colors.errorContainer to colors.errorText
        RewardDisplayStatus.LOCKED -> colors.cardBackgroundAlt to colors.secondaryText
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
