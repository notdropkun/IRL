package com.irl.app.platform

import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.irl.app.data.AnchorTriggerKind
import com.irl.app.data.IrlSettings
import com.irl.app.data.IrlSpace
import com.irl.app.data.Task
import com.irl.app.data.TaskStatus
import com.irl.app.data.WorldAnchor
import java.lang.reflect.Proxy
import java.nio.ByteBuffer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnchorPolicyTest {
    private val validUuid = "123e4567-e89b-42d3-a456-426614174000"
    private val secondUuid = "987e6543-e21b-42d3-a456-426614174999"

    @Test
    fun anchorUriParserAcceptsOnlyExactIrlUuidFormat() {
        assertEquals(validUuid, AnchorUriParser.parseUri("irl://anchor/$validUuid"))
        assertEquals(
            validUuid,
            AnchorUriParser.parseUri("irl://anchor/123E4567-E89B-42D3-A456-426614174000"),
        )
        assertNull(AnchorUriParser.parseUri(null))
        assertNull(AnchorUriParser.parseUri(""))
        assertNull(AnchorUriParser.parseUri(" irl://anchor/$validUuid "))
        assertNull(AnchorUriParser.parseUri("https://anchor/$validUuid"))
        assertNull(AnchorUriParser.parseUri("irl://other/$validUuid"))
        assertNull(AnchorUriParser.parseUri("irl://user@anchor/$validUuid"))
        assertNull(AnchorUriParser.parseUri("irl://anchor/$validUuid?foo=bar"))
        assertNull(AnchorUriParser.parseUri("irl://anchor/$validUuid#frag"))
        assertNull(AnchorUriParser.parseUri("irl://anchor/$validUuid/extra"))
        assertNull(AnchorUriParser.parseUri("irl://anchor/not-a-uuid"))
        assertEquals("irl://anchor/$validUuid", AnchorUriParser.formatUri(validUuid.uppercase()))
        assertNull(AnchorUriParser.formatUri("invalid"))
    }

    @Test
    fun qrMatrixRoundTripsStrictlyThroughZxingQrCodeReader() {
        val matrix = requireNotNull(AnchorQrGenerator.encodeQrMatrix(validUuid, 240))
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            if (matrix.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val source = RGBLuminanceSource(width, height, pixels)
        val decoded = QRCodeReader().decode(
            BinaryBitmap(HybridBinarizer(source)),
            mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)),
        )
        assertEquals(BarcodeFormat.QR_CODE, decoded.barcodeFormat)
        assertEquals(validUuid, AnchorUriParser.parseUri(decoded.text))
    }

    @Test
    fun unknownAnchorAbortsSafelyWithoutMutation() = runBlocking {
        val store = FakeAnchorStore(nowMillis = 10_000L)
        val engine = AnchorToggleEngine(store)
        val outcome = engine.trigger(validUuid)
        assertEquals(AnchorTriggerOutcome.UnknownAnchor, outcome)
        assertEquals(IrlSpace.DEFAULT.id, store.settings.activeSpaceId)
        assertTrue(store.tasks.isEmpty())
    }

    @Test
    fun anchorActivatesDebouncesTogglesOffAndSupportsUndoWithinEightSeconds() = runBlocking {
        val store = FakeAnchorStore(nowMillis = 10_000L)
        store.anchors[validUuid] = WorldAnchor(
            id = validUuid,
            label = "Study Desk",
            triggerKind = AnchorTriggerKind.QR_IRL,
            spaceId = IrlSpace.STUDY.id,
            taskTitle = "Read paper",
            durationMinutes = 25,
            createdAt = 1_000L,
        )
        val engine = AnchorToggleEngine(store)

        val activated = engine.trigger(validUuid) as AnchorTriggerOutcome.Activated
        assertEquals(IrlSpace.STUDY, activated.space)
        val startedTask = requireNotNull(activated.startedTask)
        assertEquals(TaskStatus.ACTIVE, startedTask.status)
        assertEquals(10_000L + 25 * 60_000L, startedTask.dueAt)
        assertEquals(IrlSpace.STUDY.id, store.settings.activeSpaceId)
        assertEquals(validUuid, store.settings.activeSpaceAnchorId)
        assertEquals(startedTask.id, store.settings.activeAnchorTaskId)
        assertEquals(1, store.anchors.getValue(validUuid).triggerCount)

        store.nowMillis = 14_999L
        val debounced = engine.trigger(validUuid)
        assertTrue(debounced is AnchorTriggerOutcome.Debounced)
        assertEquals(1, store.anchors.getValue(validUuid).triggerCount)
        assertEquals(IrlSpace.STUDY.id, store.settings.activeSpaceId)

        store.nowMillis = 15_000L
        val toggledOff = engine.trigger(validUuid) as AnchorTriggerOutcome.ToggledOff
        assertEquals(TaskStatus.COMPLETED, toggledOff.completedTask?.status)
        assertEquals(IrlSpace.DEFAULT.id, store.settings.activeSpaceId)
        assertNull(store.settings.activeSpaceAnchorId)
        assertNull(store.settings.activeAnchorTaskId)
        assertEquals(2, store.anchors.getValue(validUuid).triggerCount)

        store.nowMillis = 22_000L
        assertTrue(engine.undoToggleOff(toggledOff.undoToken))
        assertEquals(IrlSpace.STUDY.id, store.settings.activeSpaceId)
        assertEquals(validUuid, store.settings.activeSpaceAnchorId)
        val restored = store.tasks.getValue(startedTask.id)
        assertEquals(TaskStatus.ACTIVE, restored.status)
        assertEquals(startedTask.dueAt, restored.dueAt)
        assertNull(restored.completedAt)

        store.nowMillis = 28_000L
        val toggledOffAgain = engine.trigger(validUuid) as AnchorTriggerOutcome.ToggledOff
        store.nowMillis = 36_001L
        assertFalse(engine.undoToggleOff(toggledOffAgain.undoToken))
        assertEquals(IrlSpace.DEFAULT.id, store.settings.activeSpaceId)
    }

    @Test
    fun distinctAnchorSwitchesActiveSpaceWithoutCompletingPriorAnchor() = runBlocking {
        val store = FakeAnchorStore(nowMillis = 20_000L)
        store.anchors[validUuid] = WorldAnchor(
            id = validUuid,
            label = "Desk",
            triggerKind = AnchorTriggerKind.QR_IRL,
            spaceId = IrlSpace.STUDY.id,
            taskTitle = "Chapter 1",
            durationMinutes = 25,
            createdAt = 1_000L,
        )
        store.anchors[secondUuid] = WorldAnchor(
            id = secondUuid,
            label = "Studio",
            triggerKind = AnchorTriggerKind.NFC_NDEF,
            spaceId = IrlSpace.DEEP_FOCUS.id,
            taskTitle = "",
            durationMinutes = 30,
            createdAt = 2_000L,
        )
        val engine = AnchorToggleEngine(store)
        val first = engine.trigger(validUuid) as AnchorTriggerOutcome.Activated
        assertNotNull(first.startedTask)

        store.nowMillis = 26_000L
        val switched = engine.trigger(secondUuid) as AnchorTriggerOutcome.Activated
        assertEquals(IrlSpace.DEEP_FOCUS, switched.space)
        assertEquals(IrlSpace.DEEP_FOCUS.id, store.settings.activeSpaceId)
        assertEquals(secondUuid, store.settings.activeSpaceAnchorId)
        assertNull(store.settings.activeAnchorTaskId)
        assertEquals(TaskStatus.ACTIVE, store.tasks.getValue(first.startedTask!!.id).status)
    }

    @Test
    fun offlineQrAnalyzerClosesImageProxyAcrossAllBranches() {
        val results = mutableListOf<QrScanResult>()
        val analyzer = OfflineQrAnalyzer { results += it }

        // 1. Empty planes
        var closedCount = 0
        analyzer.analyze(fakeImageProxy(0, 0, emptyArray()) { closedCount++ })
        assertEquals(1, closedCount)

        // 2. Non-positive dimensions
        val dummyPlane = fakePlane(ByteArray(4), rowStride = 2, pixelStride = 1)
        analyzer.analyze(fakeImageProxy(0, 10, arrayOf(dummyPlane)) { closedCount++ })
        assertEquals(2, closedCount)

        // 3. Strided frame containing valid IRL QR code (stride > width)
        val matrix = requireNotNull(AnchorQrGenerator.encodeQrMatrix(validUuid, 200))
        val w = matrix.width
        val h = matrix.height
        val stride = w + 16
        val stridedBytes = ByteArray(stride * h) { 0xE8.toByte() }
        for (y in 0 until h) {
            for (x in 0 until w) {
                stridedBytes[y * stride + x] = if (matrix.get(x, y)) 16.toByte() else 0xE8.toByte()
            }
        }
        analyzer.analyze(fakeImageProxy(w, h, arrayOf(fakePlane(stridedBytes, stride, 1))) { closedCount++ })
        assertEquals(3, closedCount)
        assertEquals(listOf(QrScanResult.ValidAnchor(validUuid)), results)
    }

    private fun fakePlane(bytes: ByteArray, rowStride: Int, pixelStride: Int): ImageProxy.PlaneProxy {
        val buffer = ByteBuffer.wrap(bytes)
        return Proxy.newProxyInstance(
            ImageProxy.PlaneProxy::class.java.classLoader,
            arrayOf(ImageProxy.PlaneProxy::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "getRowStride" -> rowStride
                "getPixelStride" -> pixelStride
                "getBuffer" -> buffer
                else -> error("Unexpected plane call: ${method.name}")
            }
        } as ImageProxy.PlaneProxy
    }

    private fun fakeImageProxy(
        width: Int,
        height: Int,
        planes: Array<ImageProxy.PlaneProxy>,
        onClose: () -> Unit,
    ): ImageProxy = Proxy.newProxyInstance(
        ImageProxy::class.java.classLoader,
        arrayOf(ImageProxy::class.java),
    ) { _, method, _ ->
        when (method.name) {
            "getWidth" -> width
            "getHeight" -> height
            "getPlanes" -> planes
            "close" -> {
                onClose()
                Unit
            }
            else -> null
        }
    } as ImageProxy

    private class FakeAnchorStore(var nowMillis: Long) : AnchorStore {
        var settings = IrlSettings()
        val anchors = mutableMapOf<String, WorldAnchor>()
        val tasks = mutableMapOf<String, Task>()

        override suspend fun <T> inTransaction(block: suspend AnchorTransitionScope.() -> T): T {
            val scope = object : AnchorTransitionScope {
                override val now: Long get() = nowMillis
                override var settings: IrlSettings
                    get() = this@FakeAnchorStore.settings
                    set(value) { this@FakeAnchorStore.settings = value }

                override suspend fun anchor(id: String): WorldAnchor? = anchors[id]
                override suspend fun upsertAnchor(anchor: WorldAnchor) { anchors[anchor.id] = anchor }
                override suspend fun task(id: String): Task? = tasks[id]
                override suspend fun insertTask(task: Task) { tasks[task.id] = task }
                override suspend fun updateTask(task: Task) { tasks[task.id] = task }
                override suspend fun updateSettings(transform: (IrlSettings) -> IrlSettings): IrlSettings {
                    this@FakeAnchorStore.settings = transform(this@FakeAnchorStore.settings)
                    return this@FakeAnchorStore.settings
                }
            }
            return scope.block()
        }
    }
}
