package io.github.notshubham17.umbra

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import io.github.notshubham17.umbra.core.DisplayGeometry
import io.github.notshubham17.umbra.ui.settings.SettingsRootScreen
import io.github.notshubham17.umbra.ui.theme.UmbraTheme

class MainActivity : ComponentActivity() {

    private val controller by lazy { (application as UmbraApplication).controller }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Capture real DisplayCutout bounding rect, WindowMetrics, density & safe insets at runtime
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets ->
            val geometry = DisplayGeometry.fromActivity(this, insets)
            controller.onGeometryMeasured(geometry)
            insets
        }

        setContent {
            UmbraTheme {
                SettingsRootScreen(controller = controller)
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        controller.onConfigurationChanged(newConfig)
        window.decorView.post {
            val geometry = DisplayGeometry.fromActivity(this)
            controller.onGeometryMeasured(geometry)
        }
    }
}
