package com.irl.app

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irl.app.data.NotificationPersonality
import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.PhoneIntention
import com.irl.app.data.RewardCatalog
import com.irl.app.platform.MessageEvent
import com.irl.app.platform.NotificationArt
import com.irl.app.platform.NotificationCopy
import com.irl.app.platform.NotificationValues
import com.irl.app.ui.Achievement
import com.irl.app.ui.GlassCard
import com.irl.app.ui.IrlButton
import com.irl.app.ui.IrlSoundCue
import com.irl.app.ui.LocalIrlSounds
import com.irl.app.ui.IrlAction
import com.irl.app.ui.SectionLabel
import com.irl.app.ui.ToggleRow
import com.irl.app.ui.UiToggle
import com.irl.app.ui.rememberIrlSounds
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun CreatorTools(app: IrlApplication, model: IrlViewModel) {
    val scope = rememberCoroutineScope()
    val uiState by model.state.collectAsStateWithLifecycle()
    val settings = remember(app) { VariantFeatures.overrides(app) }
    val current by settings.collectAsStateWithLifecycle(initialValue = CosmeticOverrides())
    var reduction by remember { mutableIntStateOf(10) }
    var packId by remember { mutableStateOf("professional") }
    var artIndex by remember { mutableIntStateOf(0) }
    var badgeIndex by remember { mutableIntStateOf(0) }
    var selectedTone by remember { mutableStateOf(NotificationPersonality.CHAOTIC) }
    var selectedIntensity by remember { mutableStateOf(ChaoticIntensity.UNHINGED) }
    var sampleImages by remember { mutableStateOf(true) }
    val simulation = remember(reduction) { CreatorSimulation.evaluate(reduction) }
    val badges = RewardCatalog.tiers.map { it.id } + RewardCatalog.STEADY_PACE
    val packs = NotificationArt.packs
    val pack = packs.firstOrNull { it.id == packId }
    val art = pack?.images?.getOrNull(artIndex)

    SectionLabel("Creator Tools")
    GlassCard {
        ToggleRow("Creator Mode", "Use a separate test balance and cosmetic settings.", current.enabled) {
            scope.launch { VariantFeatures.activate(app, it) }
        }
        if (current.enabled) {
            CreatorSoundAudition(uiState.settings.soundEffectsEnabled, uiState.settings.mascotVoiceMuted,
                uiState.settings.hapticsEnabled) { toggle, enabled -> model.accept(IrlAction.Toggle(toggle, enabled)) }
            CreatorAwarenessDiagnostics(app)
            CreatorWidgetPreviews()
            CreatorMidnightPreview()
            CreatorRecapPreview()
            CreatorMemeTools(app)
            Text("${current.balance} test XP", style = MaterialTheme.typography.titleLarge)
            CreatorButtons {
                IrlButton("Unlock all rewards", { scope.launch { VariantFeatures.unlockAll(app) } })
                IrlButton("Grant 1,000 test XP", { scope.launch { VariantFeatures.grantXp(app, 1_000) } })
                IrlButton("Reset test XP", { scope.launch { VariantFeatures.resetXp(app) } })
            }
            ToggleRow("Preview locked rewards", "Show catalogue locks and use test XP to unlock them.", current.hideGenuineUnlocks) {
                scope.launch { VariantFeatures.setLockedPreview(app, it) }
            }
            Text("Weekly improvement simulation", style = MaterialTheme.typography.titleMedium)
            CreatorButtons {
                (listOf(0, 2) + RewardCatalog.tiers.map { it.minimum.toInt() }.filter { it > 0 }).forEach { percent ->
                    IrlButton("$percent%", { reduction = percent }, filled = percent == reduction)
                }
            }
            val tier = simulation.achievementId?.let(RewardCatalog::achievementTitle) ?: "No tier"
            Text("$tier · ${simulation.xpAwarded} test XP awarded at $reduction% reduction")
            Text("Achievement preview", style = MaterialTheme.typography.titleMedium)
            Achievement(RewardCatalog.achievementTitle(badges[badgeIndex]))
            CreatorButtons {
                IrlButton("Previous badge", { badgeIndex = (badgeIndex + badges.size - 1) % badges.size })
                IrlButton("Next badge", { badgeIndex = (badgeIndex + 1) % badges.size })
            }
            Text("Notification previews", style = MaterialTheme.typography.titleMedium)
            CreatorButtons {
                NotificationPersonality.entries.forEach { tone ->
                    IrlButton(tone.name.lowercase().replaceFirstChar { it.uppercase() },
                        { selectedTone = tone }, filled = selectedTone == tone)
                }
            }
            if (selectedTone == NotificationPersonality.CHAOTIC) {
                CreatorButtons {
                    ChaoticIntensity.entries.forEach { level ->
                        IrlButton(level.label, { selectedIntensity = level }, filled = level == selectedIntensity)
                    }
                }
            }
            Text(NotificationCopy.message(MessageEvent.SCREEN, selectedTone, 0, NotificationValues(totalMinutes = 50),
                intensity = selectedIntensity))
            ToggleRow("Images in preview", null, sampleImages) { sampleImages = it }
            CreatorButtons {
                listOf(
                    "Screen-time test" to MessageEvent.SCREEN,
                    "App-awareness test" to MessageEvent.APP_USAGE,
                    "Reopening loop test" to MessageEvent.APP_RETURN,
                    "Phone intention test" to MessageEvent.EXTENDED,
                    "Task notification test" to MessageEvent.ELAPSED,
                    "Weekly reward test" to MessageEvent.WEEKLY,
                ).forEach { (title, event) ->
                    IrlButton(title, {
                        scope.launch {
                            val imported = if (sampleImages && selectedTone == NotificationPersonality.CHAOTIC) {
                                withContext(Dispatchers.IO) {
                                    VariantFeatures.importedPicture(app, event, 0, emptySet())
                                }
                            } else null
                            if (!CreatorPreviews.show(app, event, selectedTone, sampleImages, simulation.xpAwarded, imported,
                                selectedIntensity, recentOpenings = 4.takeIf { event == MessageEvent.APP_RETURN },
                                intention = PhoneIntention.STUDY.label.takeIf { event == MessageEvent.EXTENDED })) {
                                model.showMessage("Enable notifications in Android Settings to see the preview.")
                            }
                        }
                    })
                }
            }
            Text("Image pack previews", style = MaterialTheme.typography.titleMedium)
            CreatorButtons {
                packs.forEach { option ->
                    IrlButton(option.title, { packId = option.id; artIndex = 0 }, filled = option.id == packId)
                }
            }
            if (art != null) {
                Image(
                    painterResource(art.drawableId),
                    art.title,
                    Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop,
                )
                Text("${art.title} · ${artIndex + 1} of ${pack.images.size}")
                CreatorButtons {
                    IrlButton("Previous image", { artIndex = (artIndex + pack.images.size - 1) % pack.images.size })
                    IrlButton("Next image", { artIndex = (artIndex + 1) % pack.images.size })
                }
            }
            IrlButton("Reset developer test data", {
                scope.launch {
                    VariantFeatures.reset(app)
                    reduction = 10
                    artIndex = 0
                    badgeIndex = 0
                }
            })
        }
    }
}

@Composable
private fun CreatorSoundAudition(
    soundEffectsEnabled: Boolean,
    voiceMuted: Boolean,
    hapticsEnabled: Boolean,
    onToggle: (UiToggle, Boolean) -> Unit,
) {
    val appSounds = LocalIrlSounds.current
    val previewOnly = rememberIrlSounds(enabled = appSounds == null)
    val sounds = appSounds ?: previewOnly
    val view = LocalView.current

    Text("Sound and haptic preview", style = MaterialTheme.typography.titleMedium)
    Text("Preview locally synthesized UI cues. Voice remains caption-first until approved recordings are available.",
        style = MaterialTheme.typography.bodySmall)
    ToggleRow("UI sound effects", "Play interaction cues in the app.", soundEffectsEnabled) {
        onToggle(UiToggle.SoundEffects, it)
    }
    ToggleRow("Mascot voice", "Keep captions available when voice is muted.", !voiceMuted) {
        onToggle(UiToggle.MascotVoice, it)
    }
    ToggleRow("Haptic feedback", null, hapticsEnabled) { onToggle(UiToggle.Haptics, it) }
    CompositionLocalProvider(LocalIrlSounds provides null) { CreatorButtons {
        IrlButton("Preview selection", { sounds?.play(IrlSoundCue.NAVIGATION) })
        IrlButton("Preview dock", { sounds?.play(IrlSoundCue.DOCK) })
        IrlButton("Preview toggle on", { sounds?.play(IrlSoundCue.TOGGLE_ON) })
        IrlButton("Preview toggle off", { sounds?.play(IrlSoundCue.TOGGLE_OFF) })
        IrlButton("Preview mascot cue", { sounds?.play(IrlSoundCue.MASCOT) })
        IrlButton("Preview sheet open", { sounds?.play(IrlSoundCue.SHEET_OPEN) })
        IrlButton("Preview completion", { sounds?.play(IrlSoundCue.TASK_COMPLETE) })
        IrlButton("Preview rank up", { sounds?.play(IrlSoundCue.RANK_UP) })
        IrlButton("Preview awareness", { sounds?.play(IrlSoundCue.AWARENESS_NOTIFICATION) })
        IrlButton("Preview haptic", {
            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }, filled = hapticsEnabled)
    } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatorButtons(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}
