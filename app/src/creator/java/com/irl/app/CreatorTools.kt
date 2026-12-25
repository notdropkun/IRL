package com.irl.app

import android.app.NotificationManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irl.app.data.RankRules
import com.irl.app.data.RioCosmetic
import com.irl.app.platform.AndroidAccess
import com.irl.app.platform.IrlNotifications
import com.irl.app.ui.AnchoredSpeechBubble
import com.irl.app.ui.BubbleTailPosition
import com.irl.app.ui.ForgeSettings
import com.irl.app.ui.GlassCard
import com.irl.app.ui.InterestsGrid
import com.irl.app.ui.IrlAction
import com.irl.app.ui.IrlButton
import com.irl.app.ui.IrlDialog
import com.irl.app.ui.IrlIcon
import com.irl.app.ui.IrlSoundCue
import com.irl.app.ui.LocalForgeSettings
import com.irl.app.ui.LocalGlassBackdrop
import com.irl.app.ui.LocalIrlMotion
import com.irl.app.ui.LocalIrlSounds
import com.irl.app.ui.MascotPose
import com.irl.app.ui.RankEmblem
import com.irl.app.ui.RankForge
import com.irl.app.ui.RankReveal
import com.irl.app.ui.RankSharePreviewDialog
import com.irl.app.ui.RetroRobot
import com.irl.app.ui.RioMovement
import com.irl.app.ui.SectionLabel
import com.irl.app.ui.UiRankProgress
import androidx.compose.foundation.border
import com.irl.app.ui.LiquidGlassContainer
import com.irl.app.ui.irlColors
import com.irl.app.ui.rememberIrlSounds
import com.irl.app.ui.rememberRioMotionController
import com.irl.app.ui.touchGlareAndElastic
import com.irl.app.widget.IrlWidgets
import com.irl.app.widget.WidgetKind
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Simplified isolated Testing suite (`Settings -> Testing`).
 * Previews use local sample data only and never mutate user rank, points, history, or onboarding state.
 */
@Composable
internal fun CreatorTools(app: IrlApplication, model: IrlViewModel) {
    val scope = rememberCoroutineScope()
    val uiState by model.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    val sounds = LocalIrlSounds.current ?: rememberIrlSounds(true)
    val motion = LocalIrlMotion.current
    val backdrop = LocalGlassBackdrop.current
    val colors = irlColors
    val dark = colors.background.luminance() < 0.5f

    var previewForgeTransitionIndex by remember { mutableIntStateOf(0) }
    var activeForgeReveal by remember { mutableStateOf<RankReveal?>(null) }
    var previewShareRank by remember { mutableStateOf<UiRankProgress?>(null) }
    var sampleInterests by remember { mutableStateOf(setOf("music", "outdoors")) }
    var showInterestsDialog by remember { mutableStateOf(false) }

    val rioController = rememberRioMotionController()
    var rioExpressionIndex by remember { mutableIntStateOf(0) }
    val rioExpressions = listOf(
        MascotPose(eyes = "neutral", mouth = "none", gesture = "none"),
        MascotPose(eyes = "smile", mouth = "wide", gesture = "nod"),
        MascotPose(eyes = "wide", mouth = "open", gesture = "tilt"),
        MascotPose(eyes = "squint", mouth = "teeth", gesture = "shrug"),
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Isolated previews and test triggers. Sample runs never change real ranks, points, history, or onboarding.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )

        // 1. Liquid Glass & Header Interaction
        GlassCard {
            SectionLabel("Liquid Glass & Touch")
            LiquidGlassContainer(
                shape = RoundedCornerShape(24.dp),
                cornerRadius = 24.dp,
                backdrop = backdrop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .touchGlareAndElastic(colors.highlight, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    "Press and hold to inspect edge refraction and shape-exact glare",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        // 2. Gravity Forge & Rank Collection
        GlassCard {
            SectionLabel("Gravity Forge & Rank Emblems")
            val tiers = RankRules.tiers
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tiers.forEach { tier ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        RankEmblem(tier.name, "", tier.color, diameter = 58.dp)
                        Text(tier.name, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                }
            }
            val fromTier = tiers[previewForgeTransitionIndex % (tiers.size - 1)]
            val toTier = tiers[(previewForgeTransitionIndex % (tiers.size - 1)) + 1]
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrlButton("Launch ${fromTier.name} → ${toTier.name}", {
                    activeForgeReveal = RankReveal(fromTier.name, toTier.name)
                }, filled = true)
                IrlButton("Next pair", {
                    previewForgeTransitionIndex = (previewForgeTransitionIndex + 1) % (tiers.size - 1)
                })
                IrlButton("Share formats", {
                    previewShareRank = UiRankProgress(
                        points = 0,
                        goalWeeks = 0,
                        improvementWeeks = 0,
                        tierName = toTier.name,
                        emblem = "",
                        tierColor = toTier.color,
                        nextTierName = null,
                        pointsToNext = 0,
                    )
                }, icon = IrlIcon.Share)
            }
        }

        // 3. Rio Expressions & Four Interactive Movements
        GlassCard {
            SectionLabel("Rio — Movements & Expressions")
            BoxWithConstraints(
                Modifier.fillMaxWidth().height(136.dp),
                contentAlignment = Alignment.Center,
            ) {
                val robotSize = 112.dp
                val safeX = (maxWidth - robotSize) * 0.45f
                val safeY = 24.dp
                Box(
                    Modifier.offset {
                        IntOffset(
                            (safeX.toPx() * rioController.normX.value).roundToInt(),
                            (safeY.toPx() * rioController.normY.value).roundToInt(),
                        )
                    },
                ) {
                    RetroRobot(
                        pose = rioExpressions[rioExpressionIndex % rioExpressions.size],
                        modifier = Modifier.size(robotSize),
                        extraTilt = rioController.moveTilt.value,
                        extraGazeX = rioController.gazeOverride.value,
                        cosmetic = uiState.settings.selectedRioCosmetic,
                    ) {
                        rioExpressionIndex++
                    }
                }
            }
            rioController.reactionLine?.let { line ->
                AnchoredSpeechBubble(line, BubbleTailPosition.TopCenter, backdrop = null, modifier = Modifier.fillMaxWidth())
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RioMovement.entries.forEach { movement ->
                    IrlButton(movement.label, { rioController.trigger(movement, !motion, sounds) })
                }
                IrlButton("Cycle expression", { rioExpressionIndex++ })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RioCosmetic.entries.forEach { cosmetic ->
                    IrlButton(
                        cosmetic.title,
                        { scope.launch { VariantFeatures.setRioCosmetic(app, cosmetic.id) } },
                        filled = uiState.settings.selectedRioCosmetic == cosmetic.id,
                    )
                }
            }
        }

        // 4. Onboarding Interest Glass Preview
        GlassCard {
            SectionLabel("Onboarding & Interests Glass")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrlButton("Preview tinted interests", { showInterestsDialog = true })
            }
        }

        // 5. Sound Lab Presets & Haptics
        GlassCard {
            SectionLabel("Sounds & Haptics")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrlSoundCue.entries.forEach { cue ->
                    IrlButton(cue.name.lowercase().replace('_', ' '), { sounds?.play(cue) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrlButton("Light click", {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                })
                IrlButton("5-pulse task expiry", {
                    vibrateTestPulses(app, IrlNotifications.TASK_EXPIRY_PATTERN)
                })
            }
        }

        // 6. Notifications & Widgets
        GlassCard {
            SectionLabel("Notifications & Widgets")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrlButton("Sample check-in", {
                    val access = AndroidAccess(app)
                    if (access.canNotify()) {
                        IrlNotifications(app, access).apply {
                            channels()
                            screenMilestone(
                                "Screen-time check-in",
                                "Sample Testing reminder. Real history stays untouched.",
                                art = null,
                            )
                        }
                    } else {
                        model.showMessage("Allow notification access to test system alerts.")
                    }
                })
                IrlButton("Refresh widgets", {
                    scope.launch(Dispatchers.IO) {
                        IrlWidgets.update(app, app.repository, WidgetKind.DAILY, force = true)
                        IrlWidgets.update(app, app.repository, WidgetKind.TASK, force = true)
                    }
                })
            }
        }
    }

    val forgeReveal = activeForgeReveal
    if (forgeReveal != null) {
        Dialog(
            onDismissRequest = { activeForgeReveal = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            CompositionLocalProvider(
                LocalForgeSettings provides ForgeSettings(
                    reducedMotion = uiState.settings.reducedMotion,
                    hapticsEnabled = uiState.settings.hapticsEnabled,
                ),
            ) {
                RankForge(
                    reveal = forgeReveal,
                    inspectionOnly = false,
                    onSeen = { activeForgeReveal = null },
                    onLater = { activeForgeReveal = null },
                )
            }
        }
    }

    previewShareRank?.let { sampleRank ->
        RankSharePreviewDialog(sampleRank) { previewShareRank = null }
    }

    if (showInterestsDialog) {
        IrlDialog("Make time for life.", "Sample isolated interest-glass picker", { showInterestsDialog = false }) {
            InterestsGrid(selectedIds = sampleInterests) { id ->
                sampleInterests = if (id in sampleInterests) sampleInterests - id else sampleInterests + id
            }
            IrlButton("Close", { showInterestsDialog = false })
        }
    }
}

private fun vibrateTestPulses(app: IrlApplication, pattern: LongArray) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        app.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        app.getSystemService(Vibrator::class.java)
    } ?: return
    if (vibrator.hasVibrator()) {
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }
}
