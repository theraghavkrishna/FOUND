package com.found.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.found.app.domain.model.FindTarget
import com.found.app.platform.notifications.AndroidNotifier
import com.found.app.ui.FoundViewModel
import com.found.app.ui.navigation.FoundNavHost
import com.found.app.ui.theme.FoundTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FoundViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = state.preferDarkTheme ?: isSystemInDarkTheme()

            LaunchedEffect(intent) {
                handleDeepLink(intent, viewModel)
            }

            FoundTheme(darkTheme = darkTheme) {
                FoundNavHost(viewModel = viewModel, state = state)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun handleDeepLink(intent: Intent?, viewModel: FoundViewModel) {
        val tab = intent?.getStringExtra(AndroidNotifier.EXTRA_NAV_TAB) ?: return
        if (tab == "find") {
            val targetName = intent.getStringExtra(AndroidNotifier.EXTRA_FIND_TARGET)
            val target = runCatching {
                FindTarget.valueOf(targetName ?: FindTarget.EVERYTHING.name)
            }.getOrDefault(FindTarget.EVERYTHING)
            viewModel.openFindFor(target)
        }
    }
}
