package com.vraj.edubook

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.vraj.edubook.data.repository.AuthRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class EduBookApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var authRepository: AuthRepository

    // Survives for the lifetime of the process; SupervisorJob so one failure doesn't cancel others.
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val DOWNLOAD_CHANNEL_ID   = "edubook_downloads"
        const val DOWNLOAD_CHANNEL_NAME = "EduBook Downloads"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        initCoil()

        // Rebuild the DataStore session from Firebase if it was ever lost (e.g. storage
        // migration, backup restore) while the Firebase auth token was still valid.
        // This runs asynchronously and completes well before the splash finishes.
        appScope.launch {
            authRepository.restoreSessionIfNeeded()
        }
    }

    /** Provide Hilt-aware WorkManager configuration (replaces auto-init). */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                DOWNLOAD_CHANNEL_ID,
                DOWNLOAD_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows PDF download progress"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun initCoil() {
        val imageLoader = ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()

        Coil.setImageLoader(imageLoader)
    }
}
