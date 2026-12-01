package com.blazify.music.playback

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.setPadding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object RailwayLiveAlertController {

    private var alertView: LinearLayout? = null
    private var hideJob: Job? = null

    fun show(
        context: Context,
        title: String,
        message: String,
    ) {
        if (!Settings.canDrawOverlays(context)) return

        val appContext = context.applicationContext
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE)
            as WindowManager

        hide(appContext)

        val root = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 15, 22, 16)
            background = GradientDrawable().apply {
                setColor(Color.argb(235, 24, 24, 28))
                cornerRadius = 32f
                setStroke(
                    1,
                    Color.argb(45, 255, 255, 255),
                )
            }
            elevation = 18f
        }

        val titleView = TextView(appContext).apply {
            text = "●  $title"
            textSize = 13f
            setTextColor(Color.WHITE)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        val messageView = TextView(appContext).apply {
            text = message
            textSize = 14f
            setTextColor(Color.argb(210, 255, 255, 255))
            maxLines = 2
        }

        root.addView(
            titleView,
            LinearLayout.LayoutParams(
                -1,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val messageParams = LinearLayout.LayoutParams(
            -1,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = 5
        }

        root.addView(messageView, messageParams)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            android.graphics.PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 18
        }

        try {
            wm.addView(root, params)
            alertView = root

            root.alpha = 0f
            root.translationY = -60f

            root.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(280L)
                .start()

            hideJob = CoroutineScope(Dispatchers.Main).launch {
                delay(4_500L)

                root.animate()
                    .alpha(0f)
                    .translationY(-50f)
                    .setDuration(220L)
                    .withEndAction {
                        try {
                            if (root.parent != null) {
                                wm.removeView(root)
                            }
                        } catch (_: Exception) {
                        }

                        if (alertView === root) {
                            alertView = null
                        }
                    }
                    .start()
            }

        } catch (_: Exception) {
            alertView = null
        }
    }

    fun hide(context: Context) {
        hideJob?.cancel()
        hideJob = null

        val view = alertView ?: return
        alertView = null

        val wm = context.applicationContext
            .getSystemService(Context.WINDOW_SERVICE)
                as WindowManager

        try {
            if (view.parent != null) {
                wm.removeView(view)
            }
        } catch (_: Exception) {
        }
    }
}
