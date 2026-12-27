package com.example.apkpaylas

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object Apps {
    fun list(context: Context): List<Pair<String, ApplicationInfo>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .map { pm.getApplicationLabel(it).toString() to it }
            .sortedBy { it.first.lowercase() }
    }

    private fun isSplit(info: ApplicationInfo) = !info.splitSourceDirs.isNullOrEmpty()

    // Tek parçaysa .apk, parçalıysa .apks
    fun fileName(name: String, info: ApplicationInfo): String {
        val safe = name.replace(Regex("[^\\p{L}\\p{N} _-]"), "_")
        return safe + if (isSplit(info)) ".apks" else ".apk"
    }

    private fun write(info: ApplicationInfo, out: OutputStream) {
        if (!isSplit(info)) {
            File(info.sourceDir).inputStream().use { it.copyTo(out) }
            return
        }
        ZipOutputStream(out).use { zip ->
            val parts = listOf(info.sourceDir) + info.splitSourceDirs!!.toList()
            for (path in parts) {
                val file = File(path)
                zip.putNextEntry(ZipEntry(file.name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    fun download(context: Context, name: String, info: ApplicationInfo) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName(name, info))
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
        resolver.openOutputStream(uri)!!.use { write(info, it) }
    }

    fun copyToCache(context: Context, name: String, info: ApplicationInfo): File {
        val dir = File(context.cacheDir, "apk")
        dir.deleteRecursively()
        dir.mkdirs()
        val file = File(dir, fileName(name, info))
        file.outputStream().use { write(info, it) }
        return file
    }
}
