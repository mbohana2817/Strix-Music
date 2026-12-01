package com.blazify.music.network

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.blazify.music.R
import com.blazify.music.playback.RailwayLiveAlertController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object RailwayNotificationManager {

    private const val URL =
        "https://strix-live-server-production.up.railway.app/api/notification"

    private const val CHANNEL_ID = "strix_railway"
    private const val NOTIFICATION_ID = 2001

    // 5 detik = cukup responsif tanpa terlalu membebani Railway/HP.
    private const val POLL_INTERVAL = 5_000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private var job: Job? = null
    private var lastUpdatedAt: Long = 0L

    fun start(
        context: Context,
        scope: CoroutineScope,
    ) {
        if (job?.isActive == true) return

        val appContext = context.applicationContext

        createNotificationChannel(appContext)

        job = scope.launch(Dispatchers.IO) {
            // Cek langsung saat start, jangan nunggu 5 detik pertama.
            checkNotificationSafely(appContext)

            while (isActive) {
                delay(POLL_INTERVAL)
                checkNotificationSafely(appContext)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private suspend fun checkNotificationSafely(context: Context) {
        try {
            checkNotification(context)
        } catch (_: Exception) {
            // Railway down / timeout / JSON error tidak boleh
            // mengganggu playback atau MusicService.
        }
    }

    private fun checkNotification(context: Context) {
        val request = Request.Builder()
            .url(URL)
            .get()
            .header("Cache-Control", "no-cache")
            .build()

        client.newCall(request).execute().use { response ->

            if (!response.isSuccessful) return

            val body = response.body?.string() ?: return
            val root = JSONObject(body)

            if (!root.optBoolean("ok", false)) return

            val notification =
                root.optJSONObject("notification") ?: return

            val enabled =
                notification.optBoolean("enabled", false)

            val title =
                notification.optString("title", "").trim()

            val message =
                notification.optString("message", "").trim()

            val expiresAt =
                notification.optLong("expiresAt", 0L)

            val updatedAt =
                notification.optLong("updatedAt", 0L)

            val now = System.currentTimeMillis()

            // Notif dimatikan dari server.
            if (!enabled) return

            // Tidak ada isi.
            if (title.isEmpty() && message.isEmpty()) return

            // Sudah expired.
            if (expiresAt > 0L && now >= expiresAt) return

            // Jangan tampilkan notif yang sama berulang kali.
            if (updatedAt > 0L && updatedAt == lastUpdatedAt) {
                return
            }

            val finalTitle = title.ifEmpty { "Strix Music" }
            val finalMessage = message.ifEmpty {
                "Ada informasi baru dari Strix Music."
            }

            // Custom iOS-style floating Railway alert.
            RailwayLiveAlertController.show(
                context = context,
                title = finalTitle,
                message = finalMessage,
            )

            // Android system notification tetap sebagai fallback.
            showNotification(
                context = context,
                title = finalTitle,
                message = finalMessage,
            )

            lastUpdatedAt = updatedAt
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val manager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Strix Music",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notifikasi resmi dari Strix Music"
            enableVibration(true)
            setShowBadge(true)
        }

        manager.createNotificationChannel(channel)
    }

    private fun showNotification(
        context: Context,
        title: String,
        message: String,
    ) {
        val manager =
            context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

        val notification =
            NotificationCompat.Builder(
                context,
                CHANNEL_ID,
            )
                .setSmallIcon(R.drawable.update)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(title)
                        .bigText(message)
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setVibrate(longArrayOf(0, 120, 80, 120))
                .build()

        manager.notify(
            NOTIFICATION_ID,
            notification,
        )
    }
}
