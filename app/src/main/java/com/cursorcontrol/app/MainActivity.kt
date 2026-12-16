package com.cursorcontrol.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cursorcontrol.app.ui.CursorControlRoot
import com.cursorcontrol.app.ui.theme.CursorControlTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application.cursorApp
        setContent {
            CursorControlTheme {
                CursorControlRoot(app)
            }
        }
    }
}
