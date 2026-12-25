package com.irl.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.qrcode.QRCodeReader
import com.irl.app.data.AnchorTriggerKind
import com.irl.app.data.IrlSpace
import com.irl.app.platform.AnchorQrGenerator
import com.irl.app.platform.OfflineQrAnalyzer
import com.irl.app.platform.QrScanResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnchorScannerUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun qrScannerReflectsPermissionStatesAndDecodesIrlQrResult() {
        var granted by mutableStateOf(false)
        var showRationale by mutableStateOf(true)
        var decodedId: String? = null
        var dismissed = 0

        compose.setContent {
            IrlTheme(UiSettings(appearance = "Dark")) {
                QrScannerDialog(
                    onAnchorDecoded = { decodedId = it },
                    onDismiss = { dismissed++ },
                    onCreateManual = {},
                    permissionGrantedProvider = { granted },
                    shouldShowRationaleProvider = { showRationale },
                    cameraContent = { emitResult ->
                        IrlButton("Emit valid QR", {
                            emitResult(QrScanResult.ValidAnchor("123e4567-e89b-42d3-a456-426614174000"))
                        })
                    },
                )
            }
        }

        compose.onNodeWithText("Camera needed to scan QR cards").assertIsDisplayed()
        compose.onNodeWithText("Continue").assertIsDisplayed()

        compose.runOnIdle { showRationale = false }
        compose.onNodeWithText("Allow camera").assertIsDisplayed()
        compose.onNodeWithText("Create anchor").assertIsDisplayed()

        compose.runOnIdle { granted = true }
        compose.onNodeWithText("Emit valid QR").performClick()
        compose.runOnIdle {
            assertEquals("123e4567-e89b-42d3-a456-426614174000", decodedId)
            assertEquals(1, dismissed)
        }
    }

    @Test
    fun createAnchorDialogHandlesCompactWidthLargeFontAndLightTheme() {
        var savedLabel: String? = null
        var savedSpace: IrlSpace? = null
        var savedKind: AnchorTriggerKind? = null

        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(400.dp, 620.dp)) then
                    DeviceConfigurationOverride.FontScale(1.5f),
            ) {
                IrlTheme(UiSettings(appearance = "Light")) {
                    CompositionLocalProvider(LocalIrlMotion provides false) {
                        CreateAnchorDialog(
                            onDismiss = {},
                            onSave = { label, kind, space, _, _ ->
                                savedLabel = label
                                savedKind = kind
                                savedSpace = space
                            },
                        )
                    }
                }
            }
        }

        compose.onNodeWithText("Save anchor").assertIsNotEnabled()
        compose.onNodeWithText("Anchor name").performTextInput("Reading chair")
        compose.onNodeWithText("Learning").performClick()
        compose.onNodeWithText("Save anchor").assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals("Reading chair", savedLabel)
            assertEquals(IrlSpace.STUDY, savedSpace)
            assertEquals(AnchorTriggerKind.QR_IRL, savedKind)
        }
    }

    @Test
    fun offlineQrAnalyzerRejectsNonIrlQrAndAcceptsValidIrlUuid() {
        val uuid = "123e4567-e89b-42d3-a456-426614174000"
        val matrix = requireNotNull(AnchorQrGenerator.encodeQrMatrix(uuid, 240))
        val luminance = ByteArray(matrix.width * matrix.height) { idx ->
            val x = idx % matrix.width
            val y = idx / matrix.width
            if (matrix.get(x, y)) 16.toByte() else 0xE8.toByte()
        }
        val reader = QRCodeReader()
        val result = OfflineQrAnalyzer.decodeLuminance(reader, luminance, matrix.width, matrix.height)
        assertTrue(result is QrScanResult.ValidAnchor)
        assertEquals(uuid, (result as QrScanResult.ValidAnchor).anchorId)

        val nonIrlMatrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            "https://example.com/not-irl",
            com.google.zxing.BarcodeFormat.QR_CODE,
            240,
            240,
        )
        val nonIrlLuminance = ByteArray(nonIrlMatrix.width * nonIrlMatrix.height) { idx ->
            val x = idx % nonIrlMatrix.width
            val y = idx / nonIrlMatrix.width
            if (nonIrlMatrix.get(x, y)) 16.toByte() else 0xE8.toByte()
        }
        val rejected = OfflineQrAnalyzer.decodeLuminance(
            reader,
            nonIrlLuminance,
            nonIrlMatrix.width,
            nonIrlMatrix.height,
        )
        assertEquals(QrScanResult.NonIrlQr, rejected)
    }
}
