package com.example.apkpaylas

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch

class MainActivity : Activity() {
    private lateinit var toggle: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        toggle = Switch(this).apply {
            text = "Yüzen buton görünsün  "
            setOnClickListener { if (isChecked) show() else hide() }
        }
        val permission = Button(this).apply {
            text = "Basılı tutarak seçme iznini aç"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val list = Button(this).apply {
            text = "Listeden seç"
            setOnClickListener {
                startActivity(
                    Intent(this@MainActivity, PanelActivity::class.java)
                        .putExtra("list", true)
                )
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            addView(toggle)
            addView(permission)
            addView(list)
        })

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        toggle.isChecked = OverlayService.running
    }

    private fun show() {
        if (!Settings.canDrawOverlays(this)) {
            toggle.isChecked = false
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
    }

    private fun hide() {
        SelectService.selecting = false
        stopService(Intent(this, OverlayService::class.java))
    }
}
