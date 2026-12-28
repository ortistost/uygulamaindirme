package com.example.apkpaylas

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlin.concurrent.thread

class PanelActivity : Activity() {
    private val dialogTheme = android.R.style.Theme_DeviceDefault_Dialog_Alert

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra("package")
        when {
            pkg != null -> {
                val info = packageManager.getApplicationInfo(pkg, 0)
                actions(packageManager.getApplicationLabel(info).toString(), info)
            }
            intent.getBooleanExtra("list", false) -> appList()
            else -> menu()
        }
    }

    private fun menu() {
        val items = arrayOf("Seç (ana ekranda basılı tut)", "Listeden seç", "Butonu gizle")
        AlertDialog.Builder(this, dialogTheme)
            .setTitle("APK Paylaş")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> startSelecting()
                    1 -> appList()
                    else -> {
                        SelectService.selecting = false
                        stopService(Intent(this, OverlayService::class.java))
                        finish()
                    }
                }
            }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun startSelecting() {
        if (!SelectService.connected) {
            toast("Önce APK Paylaş erişilebilirlik iznini aç")
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } else {
            SelectService.selecting = true
            toast("İstediğin uygulamaya basılı tut")
            startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        finish()
    }

    private fun appList() {
        val apps = Apps.list(this)
        val dialog = AlertDialog.Builder(this, dialogTheme)
            .setTitle("Uygulamaya basılı tut")
            .setItems(apps.map { it.first }.toTypedArray(), null)
            .setOnCancelListener { finish() }
            .create()
        dialog.show()
        dialog.listView.setOnItemLongClickListener { _, _, position, _ ->
            dialog.dismiss()
            actions(apps[position].first, apps[position].second)
            true
        }
    }

    private fun actions(name: String, info: ApplicationInfo) {
        AlertDialog.Builder(this, dialogTheme)
            .setTitle(Apps.fileName(name))
            .setItems(arrayOf("İndir", "Paylaş")) { _, which ->
                if (which == 0) download(name, info) else share(name, info)
            }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun download(name: String, info: ApplicationInfo) {
        toast("Hazırlanıyor, bekle...")
        thread {
            val result = runCatching { Apps.download(this, name, info) }
            runOnUiThread {
                val error = result.exceptionOrNull()
                toast(if (error == null) "İndirilenler klasörüne kaydedildi" else "Hata: $error")
                finish()
            }
        }
    }

    private fun share(name: String, info: ApplicationInfo) {
        toast("Hazırlanıyor, bekle...")
        thread {
            val result = runCatching { Apps.prepare(this, name, info) }
            runOnUiThread {
                val file = result.getOrNull()
                if (file == null) {
                    toast("Hata: ${result.exceptionOrNull()}")
                } else {
                    val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/vnd.android.package-archive"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newRawUri(file.name, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(send, "Paylaş"))
                }
                finish()
            }
        }
    }

    private fun toast(text: String) =
        Toast.makeText(applicationContext, text, Toast.LENGTH_LONG).show()
}
