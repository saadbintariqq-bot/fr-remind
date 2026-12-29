package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Copies the currently installed base APK into cacheDir/shared_apk/FR-Remind.apk
 * and opens the Android share sheet (e.g. WhatsApp) with zero storage permissions.
 */
suspend fun shareInstalledApk(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
    try {
        val sourcePath = context.applicationInfo.sourceDir
        val sourceFile = File(sourcePath)
        if (!sourceFile.exists()) {
            return@withContext Result.failure(IllegalStateException("APK source not accessible."))
        }
        val outDir = File(context.cacheDir, "shared_apk").apply { mkdirs() }
        val outFile = File(outDir, "FR-Remind.apk")
        sourceFile.inputStream().use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "FR Remind APK")
            putExtra(
                Intent.EXTRA_TEXT,
                "FR Remind — Smart freelancer reminder & lead tracker (by esouqcreatives.io)"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Share FR-Remind.apk").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(chooser)
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Log.e("ShareApk", "Failed to share installed APK", e)
        Result.failure(e)
    }
}
