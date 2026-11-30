package com.volumeup.control

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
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

    companion object {
        private const val CHANNEL_ID = "volume_up_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP =
            "com.volumeup.control.STOP"
    }

    private lateinit var windowManager: WindowManager
    private lateinit var audioManager: AudioManager
    private lateinit var volumeButton: TextView

    private var buttonAdded = false
    private var isPressed = false

    private val handler = Handler(Looper.getMainLooper())

    private val volumeRunnable = object : Runnable {
        override fun run() {
            if (isPressed) {
                increaseVolume()
                handler.postDelayed(this, 120)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()
        startServiceForeground()

        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        audioManager =
            getSystemService(AUDIO_SERVICE) as AudioManager

        createVolumeButton()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Volume UP Control",
                NotificationManager.IMPORTANCE_LOW
            )

            channel.description =
                "Menjalankan tombol volume mengambang"

            val manager =
                getSystemService(NOTIFICATION_SERVICE)
                    as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    private fun startServiceForeground() {

        val openIntent = Intent(this, MainActivity::class.java)

        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, VolumeOverlayService::class.java)
            .setAction(ACTION_STOP)

        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(
            this,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_media_ff)
            .setContentTitle("Volume UP aktif")
            .setContentText("Tombol volume mengambang sedang berjalan")
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Matikan",
                stopPendingIntent
            )
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createVolumeButton() {

        volumeButton = TextView(this).apply {

            text = "+"
            textSize = 34f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(25, 150, 80))
            }

            setOnTouchListener { _, event ->

                when (event.actionMasked) {

                    MotionEvent.ACTION_DOWN -> {
                        isPressed = true
                        increaseVolume()

                        handler.removeCallbacks(volumeRunnable)
                        handler.postDelayed(volumeRunnable, 120)

                        true
                    }

                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> {

                        stopIncreasing()
                        true
                    }

                    else -> true
                }
            }
        }

        val params = WindowManager.LayoutParams(
            150,
            150,

            if (Build.VERSION.SDK_INT >= 26) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },

            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,

            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            x = 30
            y = 0
        }

        windowManager.addView(volumeButton, params)
        buttonAdded = true
    }

    private fun increaseVolume() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            0
        )
    }

    private fun stopIncreasing() {
        isPressed = false
        handler.removeCallbacks(volumeRunnable)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (intent?.action == ACTION_STOP) {
            stopIncreasing()
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onDestroy() {
        stopIncreasing()

        if (buttonAdded) {
            try {
                windowManager.removeView(volumeButton)
            } catch (_: Exception) {
                // View sudah tidak terpasang.
            }

            buttonAdded = false
        }

        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
