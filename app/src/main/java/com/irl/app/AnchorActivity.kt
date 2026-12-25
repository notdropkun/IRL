package com.irl.app

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.irl.app.platform.AnchorTriggerOutcome
import com.irl.app.platform.AnchorUriParser
import com.irl.app.platform.NfcAnchorBridge
import kotlinx.coroutines.launch

class AnchorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncoming(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncoming(intent)
    }

    private fun handleIncoming(incoming: Intent?) {
        if (incoming == null) {
            finish()
            return
        }
        incoming.flags = incoming.flags and GRANT_FLAGS_MASK.inv()
        val action = incoming.action
        if (action != Intent.ACTION_VIEW && action != NfcAdapter.ACTION_NDEF_DISCOVERED) {
            finish()
            return
        }
        val anchorId = AnchorUriParser.parseUri(incoming.dataString)
            ?: NfcAnchorBridge.extractAnchorId(incoming)
        if (anchorId == null) {
            finish()
            return
        }
        val app = application as? IrlApplication
        if (app == null) {
            finish()
            return
        }
        lifecycleScope.launch {
            val outcome = app.platform.triggerAnchor(anchorId)
            if (outcome !is AnchorTriggerOutcome.UnknownAnchor) {
                startActivity(
                    Intent(this@AnchorActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("irl_destination", "spaces")
                    },
                )
            }
            finish()
        }
    }

    private companion object {
        const val GRANT_FLAGS_MASK =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
    }
}
