package com.aarush.monofocus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aarush.monofocus.screens.AboutScreen
import com.aarush.monofocus.ui.MonoFocusTheme

class AboutActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MonoFocusTheme {
                AboutScreen(
                    onBackPressed = { finish() }
                )
            }
        }
    }
}
