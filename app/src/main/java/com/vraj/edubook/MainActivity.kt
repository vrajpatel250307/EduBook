package com.vraj.edubook

import android.Manifest
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.animation.doOnEnd
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.vraj.edubook.data.local.SessionManager
import com.vraj.edubook.navigation.EduBookNavGraph
import com.vraj.edubook.ui.theme.EduBookTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var sessionManager: SessionManager

    private var showNotificationRationale by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted/denied — download progress notifications just won't appear if denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        // Keep the OS splash until Compose has drawn its first frame.
        var isReady = false
        splashScreen.setKeepOnScreenCondition { !isReady }

        // Replace the default OS splash exit (scale-up icon) with a simple fade-out.
        // The Compose splash starts with the same blue background, so the transition
        // is imperceptible — users see one continuous animated experience.
        splashScreen.setOnExitAnimationListener { splashView ->
            ObjectAnimator.ofFloat(splashView.view, View.ALPHA, 1f, 0f).apply {
                duration = 350L
                doOnEnd { splashView.remove() }
                start()
            }
        }

        setContent {
            EduBookTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    EduBookNavGraph(
                        navController    = navController,
                        sessionManager   = sessionManager,
                        onSplashReady    = { isReady = true }
                    )

                    if (showNotificationRationale) {
                        AlertDialog(
                            onDismissRequest = { showNotificationRationale = false },
                            title = { Text("Enable Notifications") },
                            text = { Text("EduBook uses notifications to show download progress when saving books for offline reading.") },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showNotificationRationale = false
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black)
                                ) { Text("Allow", color = Color.White) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showNotificationRationale = false }) {
                                    Text("Not Now", color = Color.Black)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> return

                ActivityCompat.shouldShowRequestPermissionRationale(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) -> showNotificationRationale = true

                else -> notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
