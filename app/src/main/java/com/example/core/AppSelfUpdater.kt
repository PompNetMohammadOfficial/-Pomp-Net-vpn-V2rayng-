package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.File

/**
 * Coordinates genuine in-app self-update tracking and Android APK installer launching.
 * Pending update indicator appears automatically when GitHub Releases exposes a newer tag
 * and clears automatically once the user completes the update or runs that release build.
 */
object AppSelfUpdater {

    private const val PREFS_NAME = "pompnet_updater_prefs"
    private const val KEY_COMPLETED_TAG = "completed_update_tag"
    private const val KEY_LAST_CHECKED_TAG = "last_checked_tag"
    private const val KEY_LAST_CHECKED_MS = "last_checked_ms"

    fun currentInstalledTag(): String =
        BuildConfig.BUILT_RELEASE_TAG.ifBlank { "v${BuildConfig.VERSION_NAME}" }

    fun getCompletedUpdateTag(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_COMPLETED_TAG, "") ?: ""
    }

    fun getLastCheckedTag(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_CHECKED_TAG, "") ?: ""
    }

    fun markLastCheckedTag(context: Context, tag: String) {
        if (tag.isBlank()) return
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_CHECKED_TAG, tag.trim())
            .putLong(KEY_LAST_CHECKED_MS, System.currentTimeMillis())
            .apply()
    }

    fun markUpdateCompleted(context: Context, tag: String) {
        if (tag.isBlank()) return
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COMPLETED_TAG, tag.trim())
            .putString(KEY_LAST_CHECKED_TAG, tag.trim())
            .putLong(KEY_LAST_CHECKED_MS, System.currentTimeMillis())
            .apply()
    }

    fun clearCompletedUpdateTag(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_COMPLETED_TAG)
            .apply()
    }

    /**
     * Pure version comparison determining whether the cool update badge should be shown.
     * - Returns true ONLY if [latestTag] is strictly newer than [installedTag] AND
     *   [completedUpdateTag] has not already acknowledged/updated to [latestTag].
     */
    fun shouldShowUpdateBadge(
        installedTag: String,
        latestTag: String?,
        completedUpdateTag: String?
    ): Boolean {
        val latest = latestTag?.trim().orEmpty()
        if (latest.isBlank()) return false
        if (!V2rayNgReleaseFetcher.isNewerVersion(installedTag, latest)) return false
        val completed = completedUpdateTag?.trim().orEmpty()
        if (completed.isNotBlank() && !V2rayNgReleaseFetcher.isNewerVersion(completed, latest)) {
            return false
        }
        return true
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Boolean> = runCatching {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            throw IllegalStateException("فایل نصبی APK یافت نشد")
        }
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
        }
        context.startActivity(installIntent)
        true
    }
}
