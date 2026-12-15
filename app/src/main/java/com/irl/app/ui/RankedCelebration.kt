package com.irl.app.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.irl.app.data.RankRules
import java.util.Locale
import kotlinx.coroutines.delay

internal const val RANKED_CELEBRATION_PREFS = "ranked_celebrations"

internal data class RankedCelebration(val rank: UiRankProgress?, val achievements: List<String>) {
    val dialogueId: String
        get() = when (rank?.tierName) {
            null -> if ("Steady Pace" in achievements) "rank_steady" else "rank_achievement"
            "IRL Legend" -> "rank_legend"
            else -> "rank_${rank.tierName.lowercase(Locale.ROOT)}"
        }
}

@Composable
internal fun rememberRankedCelebration(state: IrlUiState, rankedVisible: Boolean): MutableState<RankedCelebration?> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(RANKED_CELEBRATION_PREFS, Context.MODE_PRIVATE) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value
    val sounds = LocalIrlSounds.current
    val celebration = remember { mutableStateOf<RankedCelebration?>(null) }
    val rank = state.rewards.rank
    val achievements = state.rewards.achievements
    val enabled = state.settings.weeklyCelebrationEnabled

    LaunchedEffect(rank.tierName, achievements, rankedVisible, lifecycle, enabled) {
        if (!rankedVisible || lifecycle != Lifecycle.State.RESUMED || !enabled) celebration.value = null
        val seenTier = prefs.getString("tier", null)
        val tiers = RankRules.tiers
        val previousTier = tiers.indexOfFirst { it.name == seenTier }
        val nextTier = tiers.indexOfFirst { it.name == rank.tierName }
        val rankUp = nextTier > previousTier && previousTier >= 0
        val newAchievements = achievements.distinct() - prefs.getStringSet("achievements", emptySet()).orEmpty()
        val pending = seenTier != null && (rankUp || newAchievements.isNotEmpty())
        val canShow = enabled && rankedVisible && lifecycle == Lifecycle.State.RESUMED
        if (pending && enabled && !canShow) return@LaunchedEffect
        prefs.edit().putString("tier", rank.tierName).putStringSet("achievements", achievements.toSet()).apply()
        if (pending && canShow) {
            celebration.value = RankedCelebration(rank.takeIf { rankUp }, newAchievements)
            sounds?.play(if (rankUp) IrlSoundCue.RANK_UP else IrlSoundCue.ACHIEVEMENT)
        }
    }
    LaunchedEffect(celebration.value) {
        if (celebration.value != null) {
            delay(5_500L)
            celebration.value = null
        }
    }
    return celebration
}

@Composable
internal fun RankedCelebrationBanner(celebration: RankedCelebration?) {
    val motion = LocalIrlMotion.current
    AnimatedContent(
        targetState = celebration,
        transitionSpec = {
            if (motion) {
                (fadeIn(tween(240)) + scaleIn(tween(260), initialScale = .94f) togetherWith fadeOut(tween(130))) using
                    SizeTransform { _, _ -> tween(230) }
            } else (EnterTransition.None togetherWith ExitTransition.None) using null
        },
        label = "Earned rank and achievements",
    ) { earned ->
        if (earned != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp)
                    .starBorderShimmer(irlColors.accentText)
                    .glassSurface(irlColors, elevation = 5.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val rank = earned.rank
                if (rank != null) {
                    RankEmblem(rank.tierName, rank.emblem, rank.tierColor, diameter = 44.dp)
                } else {
                    Box(Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp), contentAlignment = Alignment.Center) {
                        IrlGlyph(IrlIcon.Reward, irlColors.accentText, Modifier.size(22.dp))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (rank != null) {
                        Text("Rank advanced", style = MaterialTheme.typography.labelLarge, color = irlColors.accentText)
                        Text(rank.tierName, style = MaterialTheme.typography.titleMedium)
                    }
                    if (earned.achievements.isNotEmpty()) {
                        val heading = if (earned.achievements.size == 1) "Achievement unlocked" else "Achievements unlocked"
                        Text(heading, style = MaterialTheme.typography.labelLarge, color = irlColors.accentText)
                        val first = earned.achievements.first()
                        val remaining = earned.achievements.size - 1
                        Text(if (remaining == 0) first else "$first · +$remaining kept in Settings",
                            style = MaterialTheme.typography.bodyMedium, color = irlColors.secondaryText)
                    }
                }
            }
        }
    }
}
