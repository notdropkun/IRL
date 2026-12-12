package com.irl.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.irl.app.data.RankRules
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun RewardsScreen(state: IrlUiState, onAction: (IrlAction) -> Unit, celebration: RankedCelebration? = null) {
    val rewards = state.rewards
    val chronological = rewards.recaps.sortedByDescending { it.weekStart }
    val recap = chronological.firstOrNull()
    val pack = rewards.cosmetics.firstOrNull { it.id == "meme_pack" }
    val previousUnlocks = rewards.cosmetics.filter { it.unlocked }
    var pendingPackConfirmation by rememberSaveable { mutableStateOf(false) }
    var showSharePreview by rememberSaveable { mutableStateOf(false) }

    Screen(header = { RankedCelebrationBanner(celebration) }, headerTopPadding = 0.dp) {
        item { PageTitle("Ranked") }
        item { RankCard(rewards.rank) }
        item {
            GlassCard {
                SectionLabel("Share your rank")
                Text(
                    "Preview a 1080 × 1920 image. It includes your rank only unless you choose verified progress details.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = irlColors.secondaryText,
                )
                IrlButton("Preview share card", { showSharePreview = true }, filled = true, icon = IrlIcon.Spark)
            }
        }
        item {
            GlassCard {
                SectionLabel("Legacy XP")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Available balance", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                    Text("${NumberFormat.getIntegerInstance().format(rewards.balance)} XP", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Your earlier XP and unlock history stay intact. Appearance options are now free; XP can still unlock the extended meme pack.",
                    style = MaterialTheme.typography.bodySmall,
                    color = irlColors.secondaryText,
                )
            }
        }
        item {
            GlassCard {
                SectionLabel("Weekly recap")
                when {
                    recap == null -> Text(
                        mascotCaption("rank_baseline", "Your first complete week will set your baseline."),
                        style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText,
                    )
                    else -> WeekSummary(recap, state.settings.comparisonsEnabled)
                }
            }
        }
        item {
            GlassCard {
                SectionLabel("Past achievements")
                if (rewards.achievements.isEmpty()) {
                    Text("Earlier achievements will stay recorded here.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                } else {
                    rewards.achievements.forEach { achievement -> Achievement(achievement) }
                }
            }
        }
        if (pack != null && !pack.unlocked) {
            item {
                GlassCard {
                    SectionLabel("Extended image pack")
                    Text(pack.description, style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                    val affordable = rewards.balance >= pack.cost
                    IrlButton(
                        if (affordable) "Unlock for ${pack.cost} legacy XP" else "${pack.cost} legacy XP",
                        { pendingPackConfirmation = true },
                        filled = true,
                        enabled = affordable,
                        icon = IrlIcon.Spark,
                    )
                }
            }
        }
        if (previousUnlocks.isNotEmpty()) {
            item {
                GlassCard {
                    SectionLabel("Earlier unlocks")
                    if (previousUnlocks.any { it.id != "meme_pack" }) {
                        Text(mascotCaption("rank_migration", "Your earlier unlocks are still here."),
                            style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
                    }
                    previousUnlocks.forEach { reward ->
                        Achievement(reward.name)
                        Text(reward.description, style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
                    }
                }
            }
        }
        if (chronological.size > 1) {
            item { SectionLabel("Past weeks") }
            items(chronological.drop(1), key = { it.weekStart }) { week ->
                GlassCard { WeekSummary(week, state.settings.comparisonsEnabled) }
            }
        }
    }

    if (pendingPackConfirmation && pack != null && !pack.unlocked) {
        ConfirmationDialog(
            "Unlock the extended image pack?",
            "This uses ${pack.cost} available legacy XP. Your rank points will not change.",
            "Unlock",
            { pendingPackConfirmation = false },
        ) {
            onAction(IrlAction.UnlockReward(pack.id))
            pendingPackConfirmation = false
        }
    }

    if (showSharePreview) {
        RankSharePreviewDialog(rewards.rank, onDismiss = { showSharePreview = false })
    }
}

@Composable
private fun RankCard(rank: UiRankProgress) {
    val colors = irlColors
    val progress = if (rank.nextTierName == null) 1f else {
        val currentThreshold = RankRules.tiers.firstOrNull { it.name == rank.tierName }?.threshold ?: 0
        val tierLength = (rank.points - currentThreshold + rank.pointsToNext).coerceAtLeast(1)
        ((rank.points - currentThreshold).toFloat() / tierLength).coerceIn(0f, 1f)
    }
    val motion = LocalIrlMotion.current
    val animatedProgress by animateFloatAsState(progress, if (motion) spring() else snap(), label = "Rank progress")
    Column(
        Modifier.fillMaxWidth().glassSurface(
            colors,
            elevation = 5.dp,
            fill = Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)),
        ).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = rank,
                contentKey = { it.tierName },
                transitionSpec = {
                    if (motion) (scaleIn(initialScale = .82f) + fadeIn()) togetherWith fadeOut()
                    else EnterTransition.None togetherWith ExitTransition.None
                },
                label = "Rank advancement",
            ) { tier -> RankEmblem(tier.emblem, tier.tierColor) }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Your rank", style = MaterialTheme.typography.labelLarge, color = colors.heroSecondary)
                Text(rank.tierName, style = MaterialTheme.typography.headlineMedium, color = colors.heroInk)
                Text("${rank.points} qualification points", style = MaterialTheme.typography.bodyMedium, color = colors.heroSecondary)
            }
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { animatedProgress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = colors.heroProgress,
            trackColor = colors.heroProgress.copy(alpha = .18f),
        )
        val progressText = rank.nextTierName?.let { "${rank.pointsToNext} points to $it" } ?: "IRL Legend · rank held without point loss"
        Text(progressText, style = MaterialTheme.typography.bodySmall, color = colors.heroSecondary)
        Text(
            "Complete a comparable week and meet one stable personal goal for a point. A sustainable improvement of 5% or more earns another. No point loss.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.heroSecondary,
        )
    }
}

@Composable
internal fun RankEmblem(label: String, color: Long, diameter: Dp = 66.dp) {
    val outlineColor = irlColors.accentText
    Box(
        Modifier.size(diameter).clip(CircleShape).background(irlColors.mutedFill),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(diameter * (50f / 66))) {
            val emblemColor = androidx.compose.ui.graphics.Color(color)
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * .5f, 0f)
                lineTo(size.width * .95f, size.height * .23f)
                lineTo(size.width * .87f, size.height * .76f)
                lineTo(size.width * .5f, size.height)
                lineTo(size.width * .13f, size.height * .76f)
                lineTo(size.width * .05f, size.height * .23f)
                close()
            }
            drawPath(path, emblemColor.copy(alpha = .86f))
            drawPath(path, outlineColor.copy(alpha = .72f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = androidx.compose.ui.graphics.Color(0xFF152522))
    }
}

@Composable
private fun WeekSummary(week: UiWeeklyRecap, showComparisons: Boolean) {
    val start = week.weekStart
    Text(weekLabel(start), style = MaterialTheme.typography.titleMedium)
    val percent = week.improvementPercent
    when {
        !week.valid -> Text("Still gathering enough data to compare this week.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
        showComparisons && percent != null && percent > 0 -> {
            val percentage = NumberFormat.getPercentInstance().apply { maximumFractionDigits = 1 }.format(percent / 100)
            Text(
                "${formatUsage(week.reclaimedMillis)} reclaimed · $percentage less screen time",
                style = MaterialTheme.typography.bodyMedium, color = irlColors.accentText,
            )
        }
        showComparisons && percent != null -> Text("Some weeks are busier than others.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
        showComparisons -> Text("This week established your baseline.", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
    }
    val achievement = week.achievement
    if (achievement != null) Achievement(achievement)
    if (week.xpAwarded > 0) {
        Text("+${week.xpAwarded} legacy XP", style = MaterialTheme.typography.labelLarge, color = irlColors.accentText)
    }
}

private fun weekLabel(start: LocalDate): String {
    val date = DateTimeFormatter.ofPattern("MMM d")
    return "${start.format(date)} – ${start.plusDays(6).format(date)}"
}

@Composable
internal fun Achievement(name: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(irlColors.mutedFill),
            contentAlignment = Alignment.Center,
        ) {
            IrlGlyph(IrlIcon.Reward, irlColors.accentText, Modifier.size(15.dp))
        }
        Text(name, style = MaterialTheme.typography.labelLarge, color = irlColors.accentText)
    }
}
