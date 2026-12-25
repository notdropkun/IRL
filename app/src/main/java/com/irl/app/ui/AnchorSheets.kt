package com.irl.app.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fitInside
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.WindowInsetsRulers
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.irl.app.R
import com.irl.app.data.AnchorTriggerKind
import com.irl.app.data.IrlSpace
import com.irl.app.data.WorldAnchor
import com.irl.app.platform.AnchorQrGenerator
import com.irl.app.platform.NfcAnchorBridge
import com.irl.app.platform.OfflineQrAnalyzer
import com.irl.app.platform.QrScanResult
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CameraPermissionStage {
    Granted,
    NeedsRationale,
    NeedsPrompt,
    PermanentlyDenied,
}

@Composable
internal fun QrScannerDialog(
    onAnchorDecoded: (String) -> Unit,
    onDismiss: () -> Unit,
    onCreateManual: () -> Unit,
    permissionGrantedProvider: (() -> Boolean)? = null,
    shouldShowRationaleProvider: (() -> Boolean)? = null,
    cameraContent: (@Composable ((QrScanResult) -> Unit) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnDecoded by rememberUpdatedState(onAnchorDecoded)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var promptAttempted by rememberSaveable { mutableStateOf(false) }
    var nonIrlHint by remember { mutableStateOf(false) }
    var decodedOnce by remember { mutableStateOf(false) }
    var resumeNonce by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeNonce++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var refreshAfterResult by remember { mutableIntStateOf(0) }
    val liveGranted = permissionGrantedProvider?.invoke() ?: run {
        resumeNonce
        refreshAfterResult
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val shouldShowRationale = if (liveGranted) false else (
        shouldShowRationaleProvider?.invoke()
            ?: (context.findActivity()?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } == true)
        )
    val stage = when {
        liveGranted -> CameraPermissionStage.Granted
        shouldShowRationale -> CameraPermissionStage.NeedsRationale
        promptAttempted -> CameraPermissionStage.PermanentlyDenied
        else -> CameraPermissionStage.NeedsPrompt
    }

    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        promptAttempted = true
        refreshAfterResult++
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val colors = irlColors
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0F14))
                .safeDrawingPadding()
                .padding(18.dp),
        ) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Scan IRL QR", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFF3F6FA))
                        Text(
                            "Point at a printed IRL Anchor card to toggle its Space.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFAAB6C4),
                        )
                    }
                    CircleButton(IrlIcon.Close, "Close scanner", onDismiss)
                }

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(GlassShape)
                        .background(Color(0xFF141B23)),
                    contentAlignment = Alignment.Center,
                ) {
                    when (stage) {
                        CameraPermissionStage.Granted -> {
                            val handleScan: (QrScanResult) -> Unit = { result ->
                                when (result) {
                                    is QrScanResult.ValidAnchor -> if (!decodedOnce) {
                                        decodedOnce = true
                                        nonIrlHint = false
                                        currentOnDecoded(result.anchorId)
                                        currentOnDismiss()
                                    }
                                    QrScanResult.NonIrlQr -> nonIrlHint = true
                                }
                            }
                            if (cameraContent != null) {
                                cameraContent(handleScan)
                            } else {
                                CameraXQrViewfinder(onResult = handleScan)
                            }
                            ScannerReticleOverlay(Modifier.fillMaxSize())
                            if (nonIrlHint) {
                                Text(
                                    "That QR code is not an IRL Anchor card.",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFF3F6FA),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(18.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xCC0E1318))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                        CameraPermissionStage.NeedsPrompt -> PermissionCard(
                            title = "Camera access stays on device",
                            body = "IRL uses the camera only while this scanner is open to read IRL QR cards offline.",
                            primaryLabel = "Allow camera",
                            onPrimary = { requestPermission.launch(Manifest.permission.CAMERA) },
                            onCreateManual = {
                                onDismiss()
                                onCreateManual()
                            },
                        )
                        CameraPermissionStage.NeedsRationale -> PermissionCard(
                            title = "Camera needed to scan QR cards",
                            body = "Camera frames stay in memory and are never saved or uploaded. You can also create Anchors manually.",
                            primaryLabel = "Continue",
                            onPrimary = { requestPermission.launch(Manifest.permission.CAMERA) },
                            onCreateManual = {
                                onDismiss()
                                onCreateManual()
                            },
                        )
                        CameraPermissionStage.PermanentlyDenied -> PermissionCard(
                            title = "Camera permission is turned off",
                            body = "Enable camera access in Android settings to scan IRL QR cards, or create an Anchor manually.",
                            primaryLabel = "Open settings",
                            onPrimary = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            onCreateManual = {
                                onDismiss()
                                onCreateManual()
                            },
                        )
                    }
                }

                if (stage == CameraPermissionStage.Granted) {
                    Text(
                        "Only IRL Anchor QR codes are accepted. No network or photos are stored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onCreateManual: () -> Unit,
) {
    Column(
        Modifier
            .widthIn(max = 420.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color(0xFFF3F6FA))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFAAB6C4))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IrlButton(primaryLabel, onPrimary, filled = true)
            IrlButton("Create anchor", onCreateManual)
        }
    }
}

@Composable
private fun CameraXQrViewfinder(onResult: (QrScanResult) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnResult by rememberUpdatedState(onResult)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var cameraUnavailable by remember { mutableStateOf(false) }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember {
        OfflineQrAnalyzer { result ->
            currentOnResult(result)
        }
    }

    DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    LaunchedEffect(lifecycleOwner) {
        var boundProvider: ProcessCameraProvider? = null
        try {
            val provider = ProcessCameraProvider.awaitInstance(context)
            boundProvider = provider
            val preview = Preview.Builder().build().apply {
                setSurfaceProvider(ContextCompat.getMainExecutor(context)) { request ->
                    surfaceRequest = request
                }
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .apply {
                    setAnalyzer(analyzerExecutor, analyzer)
                }
            provider.unbindAll()
            provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
            )
            cameraUnavailable = false
        } catch (_: Exception) {
            cameraUnavailable = true
        }
        try {
            kotlinx.coroutines.awaitCancellation()
        } finally {
            boundProvider?.unbindAll()
        }
    }

    when {
        cameraUnavailable -> Text(
            "Camera hardware is unavailable on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFAAB6C4),
            modifier = Modifier.padding(24.dp),
        )
        surfaceRequest != null -> CameraXViewfinder(
            surfaceRequest = surfaceRequest!!,
            modifier = Modifier.fillMaxSize(),
        )
        else -> Text(
            "Starting camera...",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFAAB6C4),
        )
    }
}

@Composable
private fun ScannerReticleOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier.drawWithCache {
            val frameSize = size.minDimension * 0.62f
            val left = (size.width - frameSize) / 2f
            val top = (size.height - frameSize) / 2f
            val corner = frameSize * 0.14f
            val stroke = Stroke(width = 6f, cap = StrokeCap.Round)
            val path = Path().apply {
                moveTo(left, top + corner)
                lineTo(left, top)
                lineTo(left + corner, top)

                moveTo(left + frameSize - corner, top)
                lineTo(left + frameSize, top)
                lineTo(left + frameSize, top + corner)

                moveTo(left + frameSize, top + frameSize - corner)
                lineTo(left + frameSize, top + frameSize)
                lineTo(left + frameSize - corner, top + frameSize)

                moveTo(left + corner, top + frameSize)
                lineTo(left, top + frameSize)
                lineTo(left, top + frameSize - corner)
            }
            onDrawBehind {
                drawRoundRect(
                    color = Color(0x280E1318),
                    topLeft = Offset(left, top),
                    size = Size(frameSize, frameSize),
                    cornerRadius = CornerRadius(24f, 24f),
                )
                drawPath(path, LunarSilver, style = stroke)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreateAnchorDialog(
    onDismiss: () -> Unit,
    onSave: (
        label: String,
        triggerKind: AnchorTriggerKind,
        space: IrlSpace,
        taskTitle: String,
        durationMinutes: Int,
    ) -> Unit,
) {
    val sounds = LocalIrlSounds.current
    LaunchedEffect(Unit) { sounds?.play(IrlSoundCue.SHEET_OPEN) }
    var label by rememberSaveable { mutableStateOf("") }
    var selectedSpace by rememberSaveable { mutableStateOf(IrlSpace.DEEP_FOCUS) }
    var triggerKind by rememberSaveable { mutableStateOf(AnchorTriggerKind.QR_IRL) }
    var taskTitle by rememberSaveable { mutableStateOf("") }
    var durationMinutes by rememberSaveable { mutableIntStateOf(IrlSpace.DEEP_FOCUS.defaultDurationMinutes) }
    var durationEdited by rememberSaveable { mutableStateOf(false) }

    val cleanLabel = label.trim()
    val validLabel = cleanLabel.length in 1..40

    Dialog(onDismissRequest = onDismiss) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val style = if (LocalIrlMotion.current) R.style.IrlDialogMotion else R.style.IrlDialogReducedMotion
        SideEffect {
            if (window != null && window.attributes.windowAnimations != style) window.setWindowAnimations(style)
        }
        val surface = MaterialTheme.colorScheme.surfaceContainerHigh
        Column(
            Modifier
                .fillMaxWidth()
                .fitInside(WindowInsetsRulers.Ime.current)
                .glassSurface(irlColors, fill = Brush.verticalGradient(listOf(surface, surface)))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Text("Create anchor", style = MaterialTheme.typography.headlineMedium, color = irlColors.primaryText)
            Text(
                "Pair a desk QR card or NFC sticker with a Space and optional focus timer.",
                style = MaterialTheme.typography.bodyMedium,
                color = irlColors.secondaryText,
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it.take(40) },
                label = { Text("Anchor name") },
                supportingText = { Text("${cleanLabel.length}/40 characters") },
                isError = label.isNotEmpty() && !validLabel,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Space", style = MaterialTheme.typography.titleMedium, color = irlColors.primaryText)
            Presets(IrlSpace.entries, selectedSpace, label = { it.label }) { space ->
                selectedSpace = space
                if (!durationEdited) durationMinutes = space.defaultDurationMinutes
            }
            Text("Trigger type", style = MaterialTheme.typography.titleMedium, color = irlColors.primaryText)
            Presets(
                listOf(AnchorTriggerKind.QR_IRL, AnchorTriggerKind.NFC_NDEF),
                triggerKind,
                label = { if (it == AnchorTriggerKind.QR_IRL) "QR card" else "NFC sticker" },
            ) { triggerKind = it }
            OutlinedTextField(
                value = taskTitle,
                onValueChange = { taskTitle = it.take(120) },
                label = { Text("Focus task (optional)") },
                supportingText = { Text("Starts when tapped and completes on re-tap") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (taskTitle.isNotBlank()) {
                Text("Timer length", style = MaterialTheme.typography.titleMedium, color = irlColors.primaryText)
                Presets(listOf(15, 25, 30, 45), durationMinutes, label = { "$it min" }) {
                    durationMinutes = it
                    durationEdited = true
                }
            }
            DialogActions("Save anchor", onDismiss, enabled = validLabel) {
                onSave(cleanLabel, triggerKind, selectedSpace, taskTitle.trim(), durationMinutes)
                onDismiss()
            }
        }
    }
}

@Composable
internal fun AnchorCardDialog(
    anchor: UiAnchor,
    onTrigger: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val worldAnchor = remember(anchor) {
        WorldAnchor(
            id = anchor.id,
            label = anchor.label,
            triggerKind = anchor.triggerKind,
            spaceId = anchor.space.id,
            taskTitle = anchor.taskTitle,
            durationMinutes = anchor.durationMinutes,
            createdAt = 0L,
            lastTriggeredAt = anchor.lastTriggeredAt,
            triggerCount = anchor.triggerCount,
        )
    }
    val qrBitmap = remember(anchor.id) {
        AnchorQrGenerator.createQrBitmap(anchor.id, 480)?.asImageBitmap()
    }
    val nfcState = remember(context) { NfcAnchorBridge.hardwareState(context) }
    var nfcStatus by remember(anchor.id, nfcState) {
        mutableStateOf(
            when (nfcState) {
                NfcAnchorBridge.HardwareState.READY -> "Hold an NFC sticker against the back of your phone to write this anchor."
                NfcAnchorBridge.HardwareState.DISABLED -> "Turn on NFC in device settings to write a sticker, or share the QR card."
                NfcAnchorBridge.HardwareState.UNAVAILABLE -> "NFC is not available on this device. Print or share the QR card."
            },
        )
    }
    val scope = rememberCoroutineScope()
    val activity = remember(context) { context.findActivity() }
    if (activity != null && nfcState == NfcAnchorBridge.HardwareState.READY) {
        DisposableEffect(activity, anchor.id) {
            val message = NfcAnchorBridge.createAnchorMessage(context, anchor.id)
            if (message != null) {
                NfcAnchorBridge.enableTagWriterReaderMode(activity) { tag ->
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { NfcAnchorBridge.writeTag(tag, message) }
                        nfcStatus = when (result) {
                            NfcAnchorBridge.WriteResult.Success -> "NFC sticker written. Tap it anytime to toggle ${anchor.label}."
                            NfcAnchorBridge.WriteResult.ReadOnly -> "This NFC tag is read-only."
                            NfcAnchorBridge.WriteResult.TooSmall -> "This NFC tag does not have enough capacity."
                            NfcAnchorBridge.WriteResult.Unsupported -> "This NFC tag format is not supported."
                            NfcAnchorBridge.WriteResult.IoError -> "Could not finish writing. Hold the tag steady and try again."
                        }
                    }
                }
            }
            onDispose { NfcAnchorBridge.disableTagWriterReaderMode(activity) }
        }
    }

    IrlDialog(anchor.label, "${anchor.space.label} anchor", onDismiss) {
        if (qrBitmap != null) {
            Box(
                Modifier
                    .widthIn(max = 220.dp)
                    .fillMaxWidth(0.75f)
                    .aspectRatio(1f)
                    .clip(GlassShape)
                    .background(Color(0xFFF8FAFC))
                    .padding(14.dp)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = qrBitmap,
                    contentDescription = "IRL QR code for ${anchor.label}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        Text(nfcStatus, style = MaterialTheme.typography.bodySmall, color = irlColors.secondaryText)
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IrlButton(
                "Share QR card",
                { AnchorQrGenerator.shareAnchorCard(context, worldAnchor) },
                icon = IrlIcon.Share,
                modifier = Modifier.weight(1f),
            )
            IrlButton(
                "Toggle now",
                {
                    onTrigger(anchor.id)
                    onDismiss()
                },
                filled = true,
                modifier = Modifier.weight(1f),
            )
        }
        IrlButton("Close", onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
