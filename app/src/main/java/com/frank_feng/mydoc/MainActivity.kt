package com.frank_feng.mydoc

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.frank_feng.mydoc.ui.navigation.AppNavigation
import com.frank_feng.mydoc.ui.theme.MediaThemeManagerTheme

class MainActivity : ComponentActivity() {
    // 可观察的 intent 状态，onNewIntent 时更新以触发 Compose 重组
    private val currentIntent = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 初始化：首次启动的 intent
        currentIntent.value = intent

        setContent {
            MediaThemeManagerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(receivedIntent = currentIntent.value)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // 更新可观察状态，触发 Compose 重组
        currentIntent.value = intent
    }
}
