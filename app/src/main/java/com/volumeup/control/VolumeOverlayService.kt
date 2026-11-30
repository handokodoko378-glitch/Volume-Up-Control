package com.volumeup.control

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView

class VolumeOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var audioManager: AudioManager
    private lateinit var volumeButton: TextView

    private val handler = Handler(Looper.getMainLooper())

    private var isPressed = false

    private val volumeRunnable = object : Runnable {
        override fun run() {
            if (isPressed) {
                audioManager.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_RAISE,
                    0
                )

                handler.postDelayed(this, 120)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        audioManager =
            getSystemService(AUDIO_SERVICE) as AudioManager

        createVolumeButton()
    }

    private fun createVolumeButton() {

        volumeButton = TextView(this).apply {
            text = "+"
            textSize = 32f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(25, 150, 80))
            }

            setOnTouchListener { _, event ->

                when (event.action) {

                    MotionEvent.ACTION_DOWN -> {
                        isPressed = true

                        audioManager.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_RAISE,
                            0
                        )

                        handler.removeCallbacks(volumeRunnable)
                        handler.postDelayed(volumeRunnable, 120)

                        true
                    }

                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> {

                        isPressed = false
                        handler.removeCallbacks(volumeRunnable)

                        true
                    }

                    else -> true
                }
            }
        }

        val params = WindowManager.LayoutParams(
            150,
            150,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            x = 30
            y = 0
        }

        windowManager.addView(volumeButton, params)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        isPressed = false
        handler.removeCallbacks(volumeRunnable)

        if (::volumeButton.isInitialized) {
            windowManager.removeView(volumeButton)
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
