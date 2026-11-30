package com.blazify.music.playback

import android.content.Context
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Reports the real Media3 playback state to the Strix Railway live server.
 *  This deliberately lives with MusicService so the Activity/Compose lifecycle cannot stop it.
 */
class RailwayLiveReporter(
    private val context: Context,
    private val scope: CoroutineScope,
    private val playerProvider: () -> Player,
) {
    companion object {
        private const val TAG = "StrixLive"
        private const val SERVER = "https://strix-live-server-production.up.railway.app"
        private const val HEARTBEAT_MS = 15_000L
        private const val PREFS = "strix_live_identity"
        private const val USER_ID = "user_id"
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val CLIENT = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val userId: String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(USER_ID, null)
        ?: UUID.randomUUID().toString().also {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(USER_ID, it).apply()
        }

    private var heartbeatJob: Job? = null
    private var lastPlaying: Boolean? = null
    private var lastMediaId: String? = null

    fun start() {
        if (heartbeatJob?.isActive == true) return
        heartbeatJob = scope.launch(Dispatchers.IO) {
            reportNow("start")
            while (isActive) {
                delay(HEARTBEAT_MS)
                reportNow("interval")
            }
        }
    }

    fun reportNow(reason: String) {
        scope.launch(Dispatchers.IO) { reportNowBlocking(reason) }
    }

    private fun reportNowBlocking(reason: String) {
        runCatching {
            val p = playerProvider()
            val item = p.currentMediaItem
            val metadata = item?.mediaMetadata
            val playing = p.isPlaying
            val title = metadata?.title?.toString().orEmpty()
            val artist = metadata?.artist?.toString().orEmpty()
            val album = metadata?.albumTitle?.toString().orEmpty()
            val mediaId = item?.mediaId.orEmpty()

            val body = JSONObject().apply {
                put("userId", userId)
                put("username", "Strix User")
                put("playing", playing)
                put("title", title)
                put("artist", artist)
                put("album", album)
                put("mediaId", mediaId)
                put("position", if (p.currentPosition >= 0) p.currentPosition else 0)
                put("duration", if (p.duration >= 0) p.duration else 0)
                put("timestamp", System.currentTimeMillis())
            }

            val request = Request.Builder()
                .url("$SERVER/api/player/heartbeat")
                .post(body.toString().toRequestBody(JSON))
                .header("User-Agent", "Strix-Music/${context.packageName}")
                .build()

            CLIENT.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Timber.tag(TAG).w("heartbeat HTTP ${response.code} reason=$reason")
                    return
                }
                lastPlaying = playing
                lastMediaId = mediaId
                Timber.tag(TAG).d("heartbeat ok playing=$playing title=$title reason=$reason")
            }
        }.onFailure {
            // Live monitoring must never be allowed to crash or block MusicService.
            Timber.tag(TAG).w(it, "heartbeat failed reason=$reason")
        }
    }

    fun stop() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        scope.launch(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().apply {
                    put("userId", userId)
                    put("timestamp", System.currentTimeMillis())
                }
                val request = Request.Builder()
                    .url("$SERVER/api/player/offline")
                    .post(body.toString().toRequestBody(JSON))
                    .build()
                CLIENT.newCall(request).execute().use { response ->
                    Timber.tag(TAG).d("offline HTTP ${response.code}")
                }
            }.onFailure { Timber.tag(TAG).w(it, "offline report failed") }
        }
    }
}
