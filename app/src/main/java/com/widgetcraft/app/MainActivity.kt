package com.widgetcraft.app

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.widgetcraft.app.ui.WidgetCraftStudioScreen
import com.widgetcraft.app.ui.WidgetCraftViewModel
import com.widgetcraft.app.ui.theme.WidgetCraftTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WidgetCraftViewModel by viewModels()

    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.onCalendarPermissionChanged()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WidgetCraftTheme {
                WidgetCraftStudioScreen(
                    viewModel = viewModel,
                    onRequestCalendarPermission = {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTelemetry()
    }
}
