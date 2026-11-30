package com.volumeup.control

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private var pendingActivation = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
            setBackgroundColor(Color.WHITE)
        }

        val title = TextView(this).apply {
            text = "VOLUME UP"
            textSize = 28f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
        }

        val info = TextView(this).apply {
            text = "Tekan dan tahan tombol mengambang untuk menaikkan volume."
            textSize = 15f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 30)
        }

        val startButton = Button(this).apply {
            text = "AKTIFKAN VOLUME UP"
            setOnClickListener {
                activateVolume()
            }
        }

        val stopButton = Button(this).apply {
            text = "MATIKAN VOLUME UP"
            setOnClickListener {
                pendingActivation = false
                stopService(
                    Intent(
                        this@MainActivity,
                        VolumeOverlayService::class.java
                    )
                )
            }
        }

        layout.addView(title)
        layout.addView(info)

        layout.addView(
            startButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        layout.addView(
            stopButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(layout)
    }

    private fun activateVolume() {
        if (Settings.canDrawOverlays(this)) {
            pendingActivation = false
            startVolumeService()
        } else {
            pendingActivation = true

            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )

            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()

        if (pendingActivation &&
            Settings.canDrawOverlays(this)
        ) {
            pendingActivation = false
            startVolumeService()
        }
    }

    private fun startVolumeService() {
        val intent = Intent(
            this,
            VolumeOverlayService::class.java
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
