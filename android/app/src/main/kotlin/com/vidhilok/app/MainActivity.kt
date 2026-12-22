package com.vidhilok.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.vidhilok.app.navigation.VidhilokRoot
import com.vidhilok.core.designsystem.VidhilokTheme

/**
 * The single screen container. AppCompatActivity is used so the per-app language
 * (Maithili / Hindi / English) works on every Android version from 8.0.
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            VidhilokTheme {
                VidhilokRoot(container = appContainer)
            }
        }
    }
}
