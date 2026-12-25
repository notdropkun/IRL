package com.irl.app.platform

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.nio.ByteBuffer

internal sealed interface QrScanResult {
    data class ValidAnchor(val anchorId: String) : QrScanResult
    data object NonIrlQr : QrScanResult
}

internal class OfflineQrAnalyzer(
    private val onResult: (QrScanResult) -> Unit,
) : ImageAnalysis.Analyzer {
    private val reader = QRCodeReader()
    private var yBuffer = ByteArray(0)
    private var rowBuffer = ByteArray(0)

    override fun analyze(imageProxy: ImageProxy) {
        try {
            val plane = imageProxy.planes.firstOrNull() ?: return
            val width = imageProxy.width
            val height = imageProxy.height
            if (width <= 0 || height <= 0) return

            val luminance = extractLuminance(plane.buffer, plane.rowStride, plane.pixelStride, width, height)
            val result = decodeLuminance(reader, luminance, width, height) ?: return
            onResult(result)
        } finally {
            imageProxy.close()
        }
    }

    private fun extractLuminance(
        buffer: ByteBuffer,
        rowStride: Int,
        pixelStride: Int,
        width: Int,
        height: Int,
    ): ByteArray {
        val total = width * height
        if (yBuffer.size != total) yBuffer = ByteArray(total)
        val duplicate = buffer.duplicate().apply { rewind() }
        if (pixelStride == 1 && rowStride == width && duplicate.remaining() >= total) {
            duplicate.get(yBuffer, 0, total)
            return yBuffer
        }
        val expectedRow = (width - 1) * pixelStride + 1
        if (rowBuffer.size < rowStride) rowBuffer = ByteArray(rowStride)
        for (row in 0 until height) {
            val rowOffset = row * rowStride
            if (rowOffset >= duplicate.limit()) break
            duplicate.position(rowOffset)
            val available = minOf(rowStride, duplicate.remaining())
            duplicate.get(rowBuffer, 0, available)
            val dstOffset = row * width
            if (pixelStride == 1) {
                val copyLen = minOf(width, available)
                System.arraycopy(rowBuffer, 0, yBuffer, dstOffset, copyLen)
            } else if (available >= expectedRow) {
                for (col in 0 until width) {
                    yBuffer[dstOffset + col] = rowBuffer[col * pixelStride]
                }
            }
        }
        return yBuffer
    }

    companion object {
        private val qrHints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true,
        )

        internal fun decodeLuminance(
            reader: QRCodeReader,
            luminance: ByteArray,
            width: Int,
            height: Int,
        ): QrScanResult? {
            if (luminance.size < width * height) return null
            val source = PlanarYUVLuminanceSource(
                luminance,
                width,
                height,
                0,
                0,
                width,
                height,
                false,
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            return try {
                val decoded = reader.decode(bitmap, qrHints)
                val anchorId = AnchorUriParser.parseUri(decoded.text)
                if (anchorId != null) QrScanResult.ValidAnchor(anchorId) else QrScanResult.NonIrlQr
            } catch (_: NotFoundException) {
                null
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
        }
    }
}
