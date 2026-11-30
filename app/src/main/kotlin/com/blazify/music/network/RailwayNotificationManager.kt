package com.blazify.music.network

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.blazify.music.R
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

    private const val TAG = "RailwayNotification"
    private const val URL =
        "https://strix-live-server-production.up.railway.app/api/notification"

    private const val CHANNEL_ID = "updates"
    private const val NOTIFICATION_ID = 2001

    private const val POLL_INTERVAL = 30_000L

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private var job: Job? = null
    private var lastUpdatedAt: Long = 0L

    fun start(context: Context, scope: CoroutineScope) {
        if (job?.isActive == true) return

        val appContext = context.applicationContext

        job = scope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    checkNotification(appContext)
                } catch (_: Exception) {
                    // Railway gagal tidak boleh mengganggu playback.
                }

                delay(POLL_INTERVAL)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private fun checkNotification(context: Context) {
        val request = Request.Builder()
            .url(URL)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return

            val body = response.body?.string() ?: return
            val root = JSONObject(body)

            if (!root.optBoolean("ok", false)) return

            val notification = root.optJSONObject("notification") ?: return

            val enabled = notification.optBoolean("enabled", false)
            val title = notification.optString("title", "").trim()
            val message = notification.optString("message", "").trim()
            val expiresAt = notification.optLong("expiresAt", 0L)
            val updatedAt = notification.optLong("updatedAt", 0L)

            val now = System.currentTimeMillis()

            if (!enabled) return
            if (title.isEmpty() && message.isEmpty()) return
            if (expiresAt > 0L && now >= expiresAt) return

            // Jangan tampilkan notification yang sama berkali-kali.
            if (updatedAt > 0L && updatedAt == lastUpdatedAt) return

            showNotification(
                context = context,
                title = title.ifEmpty { "Strix Music" },
                message = message.ifEmpty { "Ada informasi baru." },
            )

            lastUpdatedAt = updatedAt
        }
    }

    private fun showNotification(
        context: Context,
        title: String,
        message: String,
    ) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.small_icon)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(message)
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
