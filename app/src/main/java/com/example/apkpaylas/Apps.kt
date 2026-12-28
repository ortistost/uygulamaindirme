package com.example.apkpaylas

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Environment
import android.provider.MediaStore
import java.io.File

object Apps {
    private const val APK_TYPE = "application/vnd.android.package-archive"

    fun list(context: Context): List<Pair<String, ApplicationInfo>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .map { pm.getApplicationLabel(it).toString() to it }
            .sortedBy { it.first.lowercase() }
    }

    fun fileName(name: String): String =
        name.replace(Regex("[^\\p{L}\\p{N} _-]"), "_") + ".apk"

    // Her zaman tek .apk üretir
    fun prepare(context: Context, name: String, info: ApplicationInfo): File {
        val dir = File(context.cacheDir, "apk")
        dir.deleteRecursively()
        dir.mkdirs()
        val output = File(dir, fileName(name))
        val splits = info.splitSourceDirs
        if (splits.isNullOrEmpty()) {
            File(info.sourceDir).copyTo(output)
        } else {
            Merger.merge(listOf(info.sourceDir) + splits, dir, output)
        }
        return output
    }

    fun download(context: Context, name: String, info: ApplicationInfo) {
        val file = prepare(context, name, info)
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, file.name)
            put(MediaStore.Downloads.MIME_TYPE, APK_TYPE)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
        resolver.openOutputStream(uri)!!.use { out ->
            file.inputStream().use { it.copyTo(out) }
        }
    }
}
