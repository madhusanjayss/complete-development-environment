package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RewardEntity
import com.example.data.TransactionEntity
import com.example.domain.DisciplineEconomyEngine
import com.example.domain.TimeCalculationEngine
import com.example.model.AppSettings
import com.example.model.ConcentrationAnalytics
import com.example.model.ConcentrationLevel
import com.example.model.DailyDisciplineScore
import com.example.model.EconomySnapshot
import com.example.model.LocalDay
import com.example.model.TimeOfDay
import com.example.model.TransactionCategory
import com.example.ui.components.ActiveRewardDayBanner
import com.example.ui.components.DailyStudyCompensationCard
import com.example.ui.components.GamingLimitBanner
import com.example.ui.components.GateMilestoneCard
import com.example.ui.components.SocialMediaLimitBanner
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisciplineEconomyScreen(
    snapshot: EconomySnapshot,
    transactions: List<TransactionEntity>,
    selectedCategory: TransactionCategory?,
    settings: AppSettings,
    onSelectCategory: (TransactionCategory?) -> Unit,
    onOpenRewardStore: () -> Unit,
    onLogStudy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("discipline_economy_screen")
    ) {
        val isWide = maxWidth >= 860.dp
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
                    .widthIn(max = 1180.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("economy_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.primaryText
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Discipline Economy",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.primaryText
                            )
                            Text(
                                text = "Study with focus • Control distractions • Crack GATE 2028",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }

                    Button(
                        onClick = onOpenRewardStore,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("economy_open_store_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reward Store", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Wallet Breakdown + Daily Discipline Score
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        WalletOverviewCard(
                            snapshot = snapshot,
                            modifier = Modifier.weight(1.35f)
                        )
                        DailyDisciplineScoreCard(
                            score = snapshot.todayDisciplineScore,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    WalletOverviewCard(snapshot = snapshot)
                    DailyDisciplineScoreCard(score = snapshot.todayDisciplineScore)
                }

                // Active Scheduled Reward Day Banner
                ActiveRewardDayBanner(
                    activeReward = snapshot.activeRewardToday,
                    onOpenRewards = onOpenRewardStore
                )

                // Active Social Media & Gaming Warning Banners
                SocialMediaLimitBanner(
                    social = snapshot.todaySocialMedia,
                    onOpenEconomy = {}
                )
                GamingLimitBanner(
                    gaming = snapshot.todayGaming,
                    onOpenEconomy = {}
                )

                // Activity Penalties Row (Social Media + Video Games side-by-side on wide screens)
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        SocialMediaEconomyCard(
                            snapshot = snapshot,
                            modifier = Modifier.weight(1f)
                        )
                        GamingEconomyCard(
                            snapshot = snapshot,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    SocialMediaEconomyCard(snapshot = snapshot)
                    GamingEconomyCard(snapshot = snapshot)
                }

                // Study Concentration Analytics + Donut Chart (Section 8)
                StudyConcentrationAnalyticsCard(analytics = snapshot.concentrationAnalytics)

                // Challenges + Rewards Overview
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            GateMilestoneCard(
                                milestone = snapshot.milestone1,
                                onOpenEconomy = {}
                            )
                            DailyStudyCompensationCard(
                                status = snapshot.todayStudyTarget,
                                onLogStudy = onLogStudy
                            )
                        }
                        RewardsQuickOverviewCard(
                            snapshot = snapshot,
                            onOpenRewardStore = onOpenRewardStore,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    GateMilestoneCard(
                        milestone = snapshot.milestone1,
                        onOpenEconomy = {}
                    )
                    DailyStudyCompensationCard(
                        status = snapshot.todayStudyTarget,
                        onLogStudy = onLogStudy
                    )
                    RewardsQuickOverviewCard(
                        snapshot = snapshot,
                        onOpenRewardStore = onOpenRewardStore
                    )
                }

                // Auditable Transaction Ledger Section
                TransactionLedgerCard(
                    transactions = transactions,
                    selectedCategory = selectedCategory,
                    settings = settings,
                    onSelectCategory = onSelectCategory
                )

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun WalletOverviewCard(
    snapshot: EconomySnapshot,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val wb = snapshot.walletBreakdown
    val isNegative = wb.isNegative
    val isZero = DisciplineEconomyEngine.toMilli(wb.currentBalance) == 0L
    val cp = snapshot.cycleProgress
    val pendingMoney = snapshot.reward1Progress.remainingMoney

    val heroBg = when {
        isNegative -> colors.errorContainer
        isZero -> colors.cardBackgroundAlt
        else -> colors.primaryAccent
    }
    val heroFg = when {
        isNegative -> colors.errorText
        isZero -> colors.primaryText
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("economy_wallet_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(if (isNegative) 1.5.dp else 1.dp, if (isNegative) colors.errorText else colors.border)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isNegative) colors.errorContainer else colors.primaryAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isNegative) Icons.Outlined.WarningAmber else Icons.Outlined.AccountBalanceWallet,
                        contentDescription = "Wallet",
                        tint = if (isNegative) colors.errorText else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Virtual Discipline Wallet",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = "1h study = 0.20 M (up to 0.22 M at High focus)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }

            // Hero balance strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = heroBg,
                border = if (isNegative) BorderStroke(1.dp, colors.errorText.copy(alpha = 0.55f)) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isNegative) "NEGATIVE BALANCE" else "CURRENT BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = heroFg.copy(alpha = 0.80f)
                        )
                        Text(
                            text = "${DisciplineEconomyEngine.formatMoney(wb.currentBalance)} MONEY",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = heroFg
                        )
                        if (isNegative) {
                            Text(
                                text = "Earn ${DisciplineEconomyEngine.formatMoney(wb.amountToReturnToZero)} M to return to 0.00",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.errorText
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "PENDING REWARD",
                            style = MaterialTheme.typography.labelSmall,
                            color = heroFg.copy(alpha = 0.80f)
                        )
                        Text(
                            text = "${DisciplineEconomyEngine.formatMoney(pendingMoney)} M",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = heroFg
                        )
                    }
                }
            }

            // Row 1: Study Earnings + Concentration Bonuses + Rewards Spent
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletMetricTile(
                    label = "Study Earnings",
                    value = "+${DisciplineEconomyEngine.formatMoney(wb.totalStudyEarnings)}",
                    valueColor = colors.studyColor,
                    modifier = Modifier.weight(1f)
                )
                WalletMetricTile(
                    label = "Focus Bonuses",
                    value = "+${DisciplineEconomyEngine.formatMoney(wb.totalConcentrationBonuses)}",
                    valueColor = colors.deepAccent,
                    modifier = Modifier.weight(1f)
                )
                WalletMetricTile(
                    label = "Rewards Spent",
                    value = "-${DisciplineEconomyEngine.formatMoney(wb.totalRewardsSpent)}",
                    valueColor = colors.primaryText,
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 2: Social Media Deductions + Gaming Deductions + Other Deductions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletMetricTile(
                    label = "Social Penalties",
                    value = "-${DisciplineEconomyEngine.formatMoney(wb.totalSocialDeductions)}",
                    valueColor = if (wb.totalSocialDeductions > 0.0) colors.errorText else colors.secondaryText,
                    modifier = Modifier.weight(1f)
                )
                WalletMetricTile(
                    label = "Gaming Penalties",
                    value = "-${DisciplineEconomyEngine.formatMoney(wb.totalGamingDeductions)}",
                    valueColor = if (wb.totalGamingDeductions > 0.0) colors.errorText else colors.secondaryText,
                    modifier = Modifier.weight(1f)
                )
                WalletMetricTile(
                    label = "Other Deductions",
                    value = "-${DisciplineEconomyEngine.formatMoney(wb.totalOtherDeductions)}",
                    valueColor = if (wb.totalOtherDeductions > 0.0) colors.errorText else colors.secondaryText,
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 3: Separated Lifetime vs Active Reward Cycle Counters (Reward Economy 4.0)
            HorizontalDivider(color = colors.border)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletMetricTile(
                    label = "Lifetime Study",
                    value = String.format(Locale.US, "%.1fh", cp.lifetimeStudyMinutes / 60.0),
                    valueColor = colors.primaryText,
                    modifier = Modifier.weight(1f)
                )
                WalletMetricTile(
                    label = "Lifetime Earned",
                    value = "+${DisciplineEconomyEngine.formatMoney(cp.lifetimeEarnedMoney)}",
                    valueColor = colors.studyColor,
                    modifier = Modifier.weight(1f)
                )
                WalletMetricTile(
                    label = "Cycle #${cp.cycleNumber} Study",
                    value = String.format(Locale.US, "%.1fh", cp.cycleStudyMinutes / 60.0),
                    valueColor = colors.deepAccent,
                    modifier = Modifier.weight(1f)
                )
                WalletMetricTile(
                    label = "Cycle #${cp.cycleNumber} Money",
                    value = "${DisciplineEconomyEngine.formatMoney(cp.cycleEligibleEarnedMoney)} M",
                    valueColor = colors.primaryAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WalletMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = valueColor
            )
        }
    }
}

@Composable
private fun StudyConcentrationAnalyticsCard(
    analytics: ConcentrationAnalytics,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val normalColor = Color(0xFF7A838A)
    val mediumColor = colors.studyColor
    val highColor = colors.primaryAccent

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("study_concentration_analytics_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.primaryAccent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = "Study Concentration Analytics",
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Study Concentration Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Bonus money rewards focus without inflating actual study hours",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 560.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConcentrationDonutChart(
                            analytics = analytics,
                            normalColor = normalColor,
                            mediumColor = mediumColor,
                            highColor = highColor,
                            modifier = Modifier.size(168.dp)
                        )
                        ConcentrationStatsColumn(
                            analytics = analytics,
                            normalColor = normalColor,
                            mediumColor = mediumColor,
                            highColor = highColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ConcentrationDonutChart(
                            analytics = analytics,
                            normalColor = normalColor,
                            mediumColor = mediumColor,
                            highColor = highColor,
                            modifier = Modifier.size(164.dp)
                        )
                        ConcentrationStatsColumn(
                            analytics = analytics,
                            normalColor = normalColor,
                            mediumColor = mediumColor,
                            highColor = highColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConcentrationDonutChart(
    analytics: ConcentrationAnalytics,
    normalColor: Color,
    mediumColor: Color,
    highColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val total = analytics.totalStudyMinutes.toFloat()

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 22.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Base track
            drawArc(
                color = colors.unallocatedColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )

            if (total > 0f) {
                val slices = listOf(
                    analytics.normalMinutes.toFloat() to normalColor,
                    analytics.mediumMinutes.toFloat() to mediumColor,
                    analytics.highMinutes.toFloat() to highColor
                )
                var startAngle = -90f
                slices.forEach { (mins, color) ->
                    if (mins > 0f) {
                        val sweep = (mins / total) * 360f
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%.1fh", analytics.totalStudyMinutes / 60.0),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.primaryText
            )
            Text(
                text = "Total Study",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
        }
    }
}

@Composable
private fun ConcentrationStatsColumn(
    analytics: ConcentrationAnalytics,
    normalColor: Color,
    mediumColor: Color,
    highColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ConcentrationLegendRow(
            dotColor = normalColor,
            label = "Normal Focus (1.00x)",
            value = "${TimeCalculationEngine.formatDuration(analytics.normalMinutes)} (${analytics.normalSessionCount})"
        )
        ConcentrationLegendRow(
            dotColor = mediumColor,
            label = "Medium Focus (1.05x)",
            value = "${TimeCalculationEngine.formatDuration(analytics.mediumMinutes)} (${analytics.mediumSessionCount})"
        )
        ConcentrationLegendRow(
            dotColor = highColor,
            label = "High Focus (1.10x)",
            value = "${TimeCalculationEngine.formatDuration(analytics.highMinutes)} (${analytics.highSessionCount})"
        )

        HorizontalDivider(color = colors.border)

        DetailKeyValueRow(
            label = "Extra Money from Focus Bonuses",
            value = "+${DisciplineEconomyEngine.formatMoney(analytics.totalConcentrationBonusMoney)} M",
            valueColor = colors.studyColor
        )
        DetailKeyValueRow(
            label = "Most Frequent Focus Level",
            value = analytics.mostFrequentLevel?.label ?: "None yet",
            valueColor = when (analytics.mostFrequentLevel) {
                ConcentrationLevel.HIGH -> colors.primaryAccent
                ConcentrationLevel.MEDIUM -> colors.studyColor
                else -> colors.primaryText
            }
        )
    }
}

@Composable
private fun ConcentrationLegendRow(
    dotColor: Color,
    label: String,
    value: String
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = colors.primaryText
        )
    }
}

@Composable
private fun DailyDisciplineScoreCard(
    score: DailyDisciplineScore,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val animatedTotal by animateIntAsState(
        targetValue = score.totalScore,
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "discipline_score"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_discipline_score_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Daily Discipline Score",
                        tint = colors.studyColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Daily Discipline Score",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Independent behavioral index (0–100)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
                Text(
                    text = "$animatedTotal/100",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.studyColor
                )
            }

            ScoreBreakdownBar("Study Target", score.studyPoints, 50, colors.studyColor)
            ScoreBreakdownBar("Social Media Control", score.socialMediaPoints, 30, colors.deepAccent)
            ScoreBreakdownBar("Sleep Consistency", score.sleepPoints, 20, colors.sleepColor)
        }
    }
}

@Composable
private fun ScoreBreakdownBar(label: String, points: Int, maxPoints: Int, barColor: Color) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            Text(
                text = "$points / $maxPoints",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = colors.primaryText
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.unallocatedColor)
        ) {
            val frac = (points.toFloat() / maxPoints.toFloat()).coerceIn(0f, 1f)
            if (frac > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac.coerceAtLeast(0.02f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
private fun SocialMediaEconomyCard(
    snapshot: EconomySnapshot,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val social = snapshot.todaySocialMedia

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, if (social.isLimitExceeded) colors.errorText.copy(alpha = 0.55f) else colors.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_media_penalty_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = null,
                    tint = colors.instagramColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Social Media & Video Content (Today)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Instagram + YouTube combined • 0.05/10m up to 2h • 0.25/10m excess",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            DetailKeyValueRow("Instagram Usage", TimeCalculationEngine.formatDuration(social.instagramMinutes))
            DetailKeyValueRow("YouTube Usage", TimeCalculationEngine.formatDuration(social.youtubeMinutes))
            DetailKeyValueRow(
                "Combined Total",
                TimeCalculationEngine.formatDuration(social.totalUsageMinutes),
                valueColor = if (social.isLimitExceeded) colors.errorText else colors.primaryText
            )
            if (social.isReward01ExemptDay) {
                DetailKeyValueRow(
                    "Reward Day 2h Exemption",
                    "${TimeCalculationEngine.formatDuration(social.exemptUsageMinutes)} used • ${TimeCalculationEngine.formatDuration(social.exemptionRemainingMinutes)} free left",
                    colors.studyColor
                )
            } else if (social.exemptUsageMinutes > 0) {
                DetailKeyValueRow("Reward Exempt Time", TimeCalculationEngine.formatDuration(social.exemptUsageMinutes), colors.studyColor)
            } else {
                DetailKeyValueRow(
                    "2h Normal Allowance Left",
                    TimeCalculationEngine.formatDuration(social.normalRemainingMinutes),
                    valueColor = if (social.normalRemainingMinutes == 0) colors.errorText else colors.secondaryText
                )
            }
            if (social.excessMinutes > 0) {
                DetailKeyValueRow(
                    "Excess Usage (> 2h)",
                    TimeCalculationEngine.formatDuration(social.excessMinutes),
                    colors.errorText
                )
            }
            DetailKeyValueRow(
                "Normal Penalty (${social.normalCompletedIntervals}× 10m)",
                "-${DisciplineEconomyEngine.formatMoney(social.normalPenaltyAmount)} M",
                valueColor = if (social.normalPenaltyAmount > 0.0) colors.errorText else colors.secondaryText
            )
            DetailKeyValueRow(
                "Excess Penalty (${social.completedExcessIntervals}× 10m > 2h)",
                "-${DisciplineEconomyEngine.formatMoney(social.excessPenaltyAmount)} M",
                valueColor = if (social.excessPenaltyAmount > 0.0) colors.errorText else colors.secondaryText
            )
            HorizontalDivider(color = colors.border)
            DetailKeyValueRow(
                "Total Social & Video Deduction",
                "-${DisciplineEconomyEngine.formatMoney(social.penaltyAmount)} M",
                valueColor = if (social.penaltyAmount > 0.0) colors.errorText else colors.primaryText
            )
        }
    }
}

@Composable
private fun GamingEconomyCard(
    snapshot: EconomySnapshot,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val gaming = snapshot.todayGaming

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, if (gaming.isLimitExceeded) colors.errorText.copy(alpha = 0.55f) else colors.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gaming_penalty_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.SportsEsports,
                    contentDescription = null,
                    tint = colors.videoGamesColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Video Games Penalty (Today)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = "0.025/10m up to 1h • 0.25/10m after 1h (Independent)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            DetailKeyValueRow("Today's Total Usage", TimeCalculationEngine.formatDuration(gaming.totalUsageMinutes))
            DetailKeyValueRow(
                "Normal Penalty (${gaming.normalCompletedIntervals}× 10m)",
                "-${DisciplineEconomyEngine.formatMoney(gaming.normalPenaltyAmount)} M",
                valueColor = if (gaming.normalPenaltyAmount > 0.0) colors.errorText else colors.secondaryText
            )
            DetailKeyValueRow(
                "Excess Penalty (${gaming.completedExcessIntervals}× 10m > 1h)",
                "-${DisciplineEconomyEngine.formatMoney(gaming.excessPenaltyAmount)} M",
                valueColor = if (gaming.excessPenaltyAmount > 0.0) colors.errorText else colors.secondaryText
            )
            HorizontalDivider(color = colors.border)
            DetailKeyValueRow(
                "Total Gaming Deduction",
                "-${DisciplineEconomyEngine.formatMoney(gaming.penaltyAmount)} M",
                valueColor = if (gaming.penaltyAmount > 0.0) colors.errorText else colors.primaryText
            )
        }
    }
}

@Composable
private fun RewardsQuickOverviewCard(
    snapshot: EconomySnapshot,
    onOpenRewardStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenRewardStore)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Independent Rewards • Cycle #${snapshot.cycleProgress.cycleNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Text(
                    text = "Open Store →",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.deepAccent
                )
            }

            val r1 = snapshot.reward1Progress
            val r2 = snapshot.reward2Progress
            DetailKeyValueRow(
                "Reward 01: Cheat Day Lite (100h + 20 M)",
                "${r1.displayStatus.label} (${String.format(Locale.US, "%.1fh", r1.completedStudyMinutes / 60.0)})"
            )
            DetailKeyValueRow(
                "Reward 02: Premium Celebration (150h + 30 M)",
                "${r2.displayStatus.label} (${String.format(Locale.US, "%.1fh", r2.completedStudyMinutes / 60.0)})"
            )
            DetailKeyValueRow(
                "Permanent Reward Claim History",
                "${snapshot.rewardClaimHistory.size} claim${if (snapshot.rewardClaimHistory.size == 1) "" else "s"}"
            )

            if (snapshot.rewardClaimHistory.isNotEmpty()) {
                HorizontalDivider(color = colors.border)
                Text(
                    text = "Recent Claims (Newest First)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText
                )
                snapshot.rewardClaimHistory.take(4).forEach { item ->
                    val dateLabel = item.selectedRewardDate?.formatShort()
                        ?: LocalDay.fromEpochMillis(item.claimedAt).formatShort()
                    DetailKeyValueRow(
                        "Claim #${item.claimNumber}: ${item.rewardName} • $dateLabel (Cycle #${item.cycleNumber})",
                        "-${DisciplineEconomyEngine.formatMoney(item.amountSpent)} M"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionLedgerCard(
    transactions: List<TransactionEntity>,
    selectedCategory: TransactionCategory?,
    settings: AppSettings,
    onSelectCategory: (TransactionCategory?) -> Unit
) {
    val colors = AppTheme.colors

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_ledger_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ReceiptLong,
                    contentDescription = "Transaction Ledger",
                    tint = colors.deepAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Text(
                        text = "Immutable audit log of all earnings, social & gaming penalties, claims, and corrections",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LedgerCategoryPill(
                    label = "All",
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) }
                )
                TransactionCategory.entries.forEach { cat ->
                    LedgerCategoryPill(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.cardBackgroundAlt)
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No transactions recorded yet. Log a Study session to earn virtual money.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    transactions.forEach { tx ->
                        val day = LocalDay.fromEpochMillis(tx.createdAt)
                        val time = TimeOfDay.fromEpochMillis(tx.createdAt).format(settings.timeFormat)
                        val amountColor = when {
                            tx.amount > 0.0 -> colors.studyColor
                            tx.amount < 0.0 -> colors.errorText
                            else -> colors.secondaryText
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = "${day.formatShort()} • $time • ${TransactionCategory.fromKey(tx.type).label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText
                                    )
                                    Text(
                                        text = "Balance: ${DisciplineEconomyEngine.formatMoney(tx.previousBalance)} → ${DisciplineEconomyEngine.formatMoney(tx.newBalance)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (tx.newBalance < 0.0) colors.errorText else colors.secondaryText
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = if (tx.amount == 0.0) "INFO" else DisciplineEconomyEngine.formatSignedMoney(tx.amount),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = amountColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerCategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primaryAccent else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (selected) colors.deepAccent else colors.border),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else colors.secondaryText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = AppTheme.colors.primaryText
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = valueColor
        )
    }
}
