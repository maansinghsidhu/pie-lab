package com.northfield.pielab

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.northfield.pielab.ui.PieLabApp
import com.northfield.pielab.ui.PieLabViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PieLabViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }
        setContent {
            PieLabApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcutIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.entitlementRepo.refreshPurchases()
    }

    private fun handleShortcutIntent(intent: Intent?) {
        val preset = intent?.getStringExtra("extra_preset")
        if (!preset.isNullOrBlank()) {
            viewModel.applyShortcutPreset(preset)
        }
    }
}
