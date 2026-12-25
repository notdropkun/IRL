package com.irl.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

class TilePreferencesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("irl_destination", "spaces")
            },
        )
        finish()
    }
}
