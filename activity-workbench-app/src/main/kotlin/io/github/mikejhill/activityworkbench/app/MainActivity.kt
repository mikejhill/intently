package io.github.mikejhill.activityworkbench.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.mikejhill.activityworkbench.app.ui.WorkbenchApp
import io.github.mikejhill.activityworkbench.app.ui.WorkbenchTheme

/** The single UI activity. It is also the launch host, so launches start from it. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container.activityHost.attach(this)
        setContent {
            WorkbenchTheme {
                WorkbenchApp(container)
            }
        }
    }

    override fun onDestroy() {
        container.activityHost.detach(this)
        super.onDestroy()
    }
}
