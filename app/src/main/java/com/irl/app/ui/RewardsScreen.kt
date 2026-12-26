package com.irl.app.ui

import android.content.Context

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.irl.app.data.RankRules
import com.irl.app.data.RioCosmetic
import com.irl.app.data.RioMilestones
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal const val FORGE_SEEN_KEY = "forge_seen_tier"
internal const val FORGE_PENDING_KEY = "forge_pending_tier"
internal const val RIO_MILESTONE_SEEN_KEY = "rio_milestones_seen"

@Composable
internal fun RewardsScreen(
    state: IrlUiState,
    onAction: (IrlAction) -> Unit,
    celebration: RankedCelebration? = null,
    onSettings: () -> Unit = {},
) {
    val rewards = state.rewards
    val chronological = rewards.recaps.sortedByDescending { it.weekStart }
    val recap = chronological.firstOrNull()
    val pack = rewards.cosmetics.firstOrNull { it.id == "meme_pack" }
    var pendingPackConfirmation by rememberSaveable { mutableStateOf(false) }
    var showSharePreview by rememberSaveable { mutableStateOf(false) }
    var showWrappedPreview by rememberSaveable { mutableStateOf(false) }
    var showPastWeeks by rememberSaveable { mutableStateOf(false) }
    var showPastUnlocksHint by rememberSaveable { mutableStateOf(false) }
    val tiers = RankRules.tiers.map { it.name }
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(RANKED_CELEBRATION_PREFS, Context.MODE_PRIVATE)
    }
    var reveal by remember { mutableStateOf<RankReveal?>(null) }
    var revealIsInspection by remember { mutableStateOf(false) }
    var pendingReveal by remember { mutableStateOf<RankReveal?>(null) }
    var promptDismissed by rememberSaveable { mutableStateOf(false) }
    var seenRioMilestones by remember {
        mutableStateOf(prefs.getStringSet(RIO_MILESTONE_SEEN_KEY, emptySet()).orEmpty())
    }
    val bannerRioCosmetic = remember(state.settings.unlockedRioMilestones, seenRioMilestones) {
        RioMilestones.newlyUnlocked(seenRioMilestones, state.settings.unlockedRioMilestones).lastOrNull()
    }
    val setFullScreenMoment = LocalFullScreenMoment.current
    LaunchedEffect(reveal != null) { setFullScreenMoment(reveal != null) }
    DisposableEffect(Unit) { onDispose { setFullScreenMoment(false) } }

    // Pending rank reveals survive leaving the screen; only a completed or skipped reveal clears them.
    LaunchedEffect(rewards.rank.tierName) {
        val current = rewards.rank.tierName
        val currentIndex = tiers.indexOf(current)
        val pendingTier = prefs.getString(FORGE_PENDING_KEY, null)
        val seen = prefs.getString(FORGE_SEEN_KEY, null)
        when {
            seen == null -> prefs.edit().putString(FORGE_SEEN_KEY, current).apply()
            pendingTier != null && pendingTier != current ->
                prefs.edit().remove(FORGE_PENDING_KEY).apply()
            currentIndex > tiers.indexOf(seen) && currentIndex > 0 -> {
                prefs.edit().putString(FORGE_PENDING_KEY, current).apply()
                pendingReveal = RankReveal(tiers[currentIndex - 1], current)
            }
            pendingTier == current && currentIndex > 0 ->
                pendingReveal = RankReveal(tiers[currentIndex - 1], current)
        }
    }

    Box(Modifier.fillMaxSize()) {
    Screen(header = {
        HeaderBar {
            HeaderTitle("Ranked")
            Spacer(Modifier.weight(1f))
            HeaderAction(IrlIcon.Settings, "Settings", onSettings)
        }
    }) {
        if (celebration != null) item(key = "rank_celebration") {
            RankedCelebrationBanner(celebration)
        }
        if (bannerRioCosmetic != null) item(key = "rio_milestone_banner") {
            GlassCard {
                SectionLabel("New Rio finish")
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RetroRobot(
                        pose = MascotPose(eyes = "smile", gesture = "nod"),
                        modifier = Modifier.size(54.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(bannerRioCosmetic.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            bannerRioCosmetic.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = irlColors.secondaryText,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IrlButton(
                        "Apply finish",
                        {
                            val nextSeen = seenRioMilestones + bannerRioCosmetic.id
                            seenRioMilestones = nextSeen
                            prefs.edit().putStringSet(RIO_MILESTONE_SEEN_KEY, nextSeen).apply()
                            onAction(IrlAction.SelectRioCosmetic(bannerRioCosmetic.id))
                        },
                        filled = true,
                    )
                    IrlButton("Dismiss", {
                        val nextSeen = seenRioMilestones + bannerRioCosmetic.id
                        seenRioMilestones = nextSeen
                        prefs.edit().putStringSet(RIO_MILESTONE_SEEN_KEY, nextSeen).apply()
                    })
                }
            }
        }
        val pending = pendingReveal
        if (pending != null && !promptDismissed) item(key = "forge_prompt") {
            GlassCard {
                SectionLabel("New rank")
                Text(
                    "${pending.to} is yours. The reveal is optional and changes nothing.",
                    style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IrlButton("See the reveal", {
                        revealIsInspection = false
                        reveal = pending
                    }, filled = true)
                    IrlButton("Later", { promptDismissed = true })
                }
            }
        }
        item {
            RankCard(rewards.rank, rewards.penaltyXp, onShare = { showSharePreview = true }, onInspect = {
                val index = tiers.indexOf(rewards.rank.tierName)
                revealIsInspection = true
                reveal = RankReveal(tiers[(index - 1).coerceAtLeast(0)], rewards.rank.tierName)
            })
        }
        item {
            GlassCard {
                Text("Weekly recap", style = MaterialTheme.typography.labelLarge, color = irlColors.accentText)
                when {
                    recap == null -> Text(
                        mascotCaption("rank_baseline", "Your first complete week will set your baseline."),
                        style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText,
                    )
                    else -> WeekSummary(recap, state.settings.comparisonsEnabled)
                }
                HorizontalDivider(color = irlColors.rim)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Daily XP (last 7 days)", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                        Text(
                            if (state.dailyXp.hasData) {
                                "+${state.dailyXp.last7GainedXp} gained · -${state.dailyXp.last7LostXp} lost"
                            } else {
                                "Needs two consecutive complete days."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = irlColors.secondaryText,
                        )
                    }
                    val net = state.dailyXp.last7NetXp
                    Text(
                        when {
                            !state.dailyXp.hasData -> "—"
                            net > 0 -> "+$net XP"
                            else -> "$net XP"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (net > 0) irlColors.accentText else irlColors.primaryText,
                    )
                }
                HorizontalDivider(color = irlColors.rim)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Legacy XP", style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                        Text(
                            "Kept from earlier weeks. Rank points never spend it.",
                            style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText,
                        )
                    }
                    CountUpText(
                        target = rewards.balance,
                        style = MaterialTheme.typography.titleMedium,
                        format = { NumberFormat.getIntegerInstance().format(it) },
                    )
                }
                if (rewards.cosmetics.any { it.unlocked }) {
                    val unlocks = rewards.cosmetics.count { it.unlocked }
                    Text(
                        if (showPastUnlocksHint) "Earlier unlocks are in Settings." else
                            "$unlocks earlier unlocks are in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = irlColors.secondaryText,
                        modifier = Modifier.clickable(role = Role.Button) { showPastUnlocksHint = true },
                    )
                }
                IrlButton("IRL Wrapped", { showWrappedPreview = true }, icon = IrlIcon.Share)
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
        if (chronological.size > 1) {
            item {
                GlassCard {
                    val motion = LocalIrlMotion.current
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { showPastWeeks = !showPastWeeks },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Past weeks", style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IrlGlyph(if (showPastWeeks) IrlIcon.Collapse else IrlIcon.Expand, irlColors.accentText, Modifier.size(18.dp))
                    }
                    AnimatedVisibility(
                        visible = showPastWeeks,
                        enter = if (motion) fadeIn() + expandVertically() else EnterTransition.None,
                        exit = if (motion) fadeOut() + shrinkVertically() else ExitTransition.None,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            chronological.drop(1).forEach { week ->
                                WeekSummary(week, state.settings.comparisonsEnabled)
                            }
                        }
                    }
                }
            }
        }
    }
        val forge = reveal
        if (forge != null) {
            CompositionLocalProvider(
                LocalForgeSettings provides ForgeSettings(
                    state.settings.reducedMotion, state.settings.hapticsEnabled,
                ),
            ) {
                RankForge(
                    reveal = forge,
                    inspectionOnly = revealIsInspection,
                    onSeen = {
                        prefs.edit().putString(FORGE_SEEN_KEY, forge.to).remove(FORGE_PENDING_KEY).apply()
                        pendingReveal = null
                        promptDismissed = true
                        reveal = null
                    },
                    onLater = { reveal = null },
                )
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
    if (showWrappedPreview) {
        IrlWrappedPreviewDialog(state, onDismiss = { showWrappedPreview = false })
    }
}

@Composable
private fun RankCard(rank: UiRankProgress, penaltyXp: Int = 0, onShare: () -> Unit, onInspect: () -> Unit = {}) {
    val colors = irlColors
    val progress = if (rank.nextTierName == null) 1f else {
        val currentThreshold = RankRules.tiers.firstOrNull { it.name == rank.tierName }?.threshold ?: 0
        val tierLength = (rank.points - currentThreshold + rank.pointsToNext).coerceAtLeast(1)
        ((rank.points - currentThreshold).toFloat() / tierLength).coerceIn(0f, 1f)
    }
    val motion = LocalIrlMotion.current
    val animatedProgress by animateFloatAsState(progress, if (motion) spring() else snap(), label = "Rank progress")
    Box(
        Modifier.fillMaxWidth()
            .glassSurface(
                colors,
                elevation = 5.dp,
                fill = Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)),
            )
            .holoBentoSurface(Color(rank.tierColor), GlassShape),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedContent(
                targetState = rank,
                contentKey = { it.tierName },
                transitionSpec = {
                    if (motion) (scaleIn(initialScale = .82f) + fadeIn()) togetherWith fadeOut()
                    else EnterTransition.None togetherWith ExitTransition.None
                },
                label = "Rank advancement",
            ) { tier ->
                Box(
                    Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .touchGlareAndElastic(colors.highlight, CircleShape)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onInspect,
                        )
                        .semantics { contentDescription = "Inspect ${tier.tierName} emblem" },
                    contentAlignment = Alignment.Center,
                ) {
                    RankEmblem(tier.tierName, tier.emblem, tier.tierColor, diameter = 104.dp)
                }
            }
            Text("Your rank", style = MaterialTheme.typography.labelLarge, color = colors.heroSecondary)
            Text(rank.tierName, style = MaterialTheme.typography.headlineLarge, color = colors.heroInk)
            CountUpText(
                target = rank.points,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.heroSecondary,
                format = { if (it == 1) "1 qualification point" else "$it qualification points" },
            )
            androidx.compose.material3.LinearProgressIndicator(
                progress = { animatedProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = colors.heroProgress,
                trackColor = colors.heroProgress.copy(alpha = .18f),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            val progressText = rank.nextTierName?.let { "${rank.pointsToNext} points to $it" } ?: "IRL Legend · rank held without point loss"
            Text(progressText, style = MaterialTheme.typography.bodySmall, color = colors.heroSecondary)
            if (penaltyXp > 0) {
                Text(
                    "Discipline penalty applied: -$penaltyXp XP (-${penaltyXp / 50} rank pt)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF87171),
                )
            }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            ShareChip(onShare)
        }
    }
}

/** Small subtly tinted share control in the corner of the rank hero. */
@Composable
private fun ShareChip(onClick: () -> Unit) {
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    Box(
        Modifier.size(40.dp)
            .clip(CircleShape)
            .touchGlareAndElastic(irlColors.highlight, CircleShape)
            .background(irlColors.accentText.copy(alpha = .14f))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = {
                    view.performLightClick(haptics)
                    sounds?.play(IrlSoundCue.CONFIRM)
                    onClick()
                },
            )
            .semantics { contentDescription = "Share rank" },
        contentAlignment = Alignment.Center,
    ) {
        IrlGlyph(IrlIcon.Share, irlColors.accentText, Modifier.size(17.dp))
    }
}

@Composable
internal fun RankEmblem(name: String, label: String, color: Long, diameter: Dp = 66.dp) {
    val tint = Color(color)
    Box(
        Modifier.size(diameter).clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(tint.copy(alpha = 0.22f), tint.copy(alpha = 0.06f), Color.Transparent),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        RankEmblemArt(name, color, Modifier.size(diameter * 0.86f), shimmer = diameter >= 60.dp)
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
