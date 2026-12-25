package com.huggingpal.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.huggingpal.android.ui.HuggingPalRoot
import com.huggingpal.android.ui.theme.HuggingPalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as HuggingPalApplication).container
        setContent {
            val dark by container.preferences.darkTheme.collectAsState(initial = false)
            HuggingPalTheme(dark = dark) { HuggingPalRoot(container) }
        }
    }
}
