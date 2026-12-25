package com.irl.app.platform

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import java.io.IOException

internal object NfcAnchorBridge {
    enum class HardwareState { UNAVAILABLE, DISABLED, READY }

    sealed interface WriteResult {
        data object Success : WriteResult
        data object ReadOnly : WriteResult
        data object TooSmall : WriteResult
        data object Unsupported : WriteResult
        data object IoError : WriteResult
    }

    fun hardwareState(context: Context): HardwareState {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return HardwareState.UNAVAILABLE
        return if (adapter.isEnabled) HardwareState.READY else HardwareState.DISABLED
    }

    fun createAnchorMessage(context: Context, anchorId: String): NdefMessage? {
        val uri = AnchorUriParser.formatUri(anchorId) ?: return null
        return NdefMessage(
            arrayOf(
                NdefRecord.createUri(uri),
                NdefRecord.createApplicationRecord(context.packageName),
            ),
        )
    }

    fun extractAnchorId(intent: Intent?): String? {
        if (intent == null) return null
        AnchorUriParser.parseUri(intent.dataString)?.let { return it }
        val messages = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                ?.mapNotNull { it as? NdefMessage }
                ?.toTypedArray()
        } ?: return null
        for (message in messages) {
            for (record in message.records) {
                val parsed = record.toUri()?.toString()?.let(AnchorUriParser::parseUri)
                if (parsed != null) return parsed
            }
        }
        return null
    }

    fun extractTag(intent: Intent?): Tag? {
        if (intent == null) return null
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
        }
    }

    fun writeTag(tag: Tag?, message: NdefMessage): WriteResult {
        if (tag == null) return WriteResult.Unsupported
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            return try {
                ndef.connect()
                if (!ndef.isWritable) return WriteResult.ReadOnly
                val required = message.toByteArray().size
                if (ndef.maxSize < required) return WriteResult.TooSmall
                ndef.writeNdefMessage(message)
                WriteResult.Success
            } catch (_: IOException) {
                WriteResult.IoError
            } catch (_: SecurityException) {
                WriteResult.IoError
            } catch (_: Exception) {
                WriteResult.Unsupported
            } finally {
                runCatching { ndef.close() }
            }
        }
        val formatable = NdefFormatable.get(tag) ?: return WriteResult.Unsupported
        return try {
            formatable.connect()
            formatable.format(message)
            WriteResult.Success
        } catch (_: IOException) {
            WriteResult.IoError
        } catch (_: SecurityException) {
            WriteResult.IoError
        } catch (_: Exception) {
            WriteResult.Unsupported
        } finally {
            runCatching { formatable.close() }
        }
    }

    fun enableTagWriterReaderMode(activity: Activity, onTagDiscovered: (Tag) -> Unit) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        if (!adapter.isEnabled) return
        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V
        runCatching {
            adapter.enableReaderMode(
                activity,
                NfcAdapter.ReaderCallback { tag -> onTagDiscovered(tag) },
                flags,
                null,
            )
        }
    }

    fun disableTagWriterReaderMode(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        runCatching { adapter.disableReaderMode(activity) }
    }
}
