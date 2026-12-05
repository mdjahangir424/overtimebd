package com.example.sromiksathi.core.update

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdate(
    val version: String,
    val title: String,
    val notes: String,
    val releaseUrl: String,
    val apkUrl: String,
    val mandatory: Boolean
)

sealed interface UpdateCheckResult {
    data class Available(val update: AppUpdate) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

object UpdateChecker {
    private const val UPDATE_URL =
        "https://mdjahangir424.github.io/overtimebd/update.json"

    suspend fun check(context: Context): AppUpdate? =
        when (val result = checkDetailed(context)) {
            is UpdateCheckResult.Available -> result.update
            UpdateCheckResult.UpToDate,
            UpdateCheckResult.Failed -> null
        }

    suspend fun checkDetailed(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(UPDATE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (connection.responseCode !in 200..299) return@withContext UpdateCheckResult.Failed

            val payload = connection.inputStream.bufferedReader().use { it.readText() }
            val update = parseUpdate(payload, currentVersionName(context), context.packageName)
            if (update == null) UpdateCheckResult.UpToDate
            else UpdateCheckResult.Available(update)
        } catch (_: Exception) {
            UpdateCheckResult.Failed
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseUpdate(
        payload: String,
        currentVersion: String,
        expectedPackageName: String
    ): AppUpdate? {
        return try {
            val json = JSONObject(payload)
            val packageName = json.optString("package_name")
            if (packageName != expectedPackageName) return null

            val latestVersion = json.optString("version").removePrefix("v")
            if (!isValidVersion(latestVersion) ||
                compareVersions(latestVersion, currentVersion) <= 0
            ) return null

            val apkUrl = json.optString("apk_url")
            if (!apkUrl.startsWith("https://", ignoreCase = true)) return null

            AppUpdate(
                version = latestVersion,
                title = json.optString("title").ifBlank { "Overtime BD $latestVersion" },
                notes = json.optString("notes").ifBlank { "নতুন সংস্করণ উপলভ্য।" },
                releaseUrl = json.optString("release_url"),
                apkUrl = apkUrl,
                mandatory = json.optBoolean("mandatory", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidVersion(version: String): Boolean =
        version.matches(Regex("^\\d+(?:\\.\\d+)*$"))

    private fun currentVersionName(context: Context): String {
        val info = if (android.os.Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        return info.versionName ?: "0.0.0"
    }

    internal fun compareVersions(left: String, right: String): Int {
        val a = left.split(".").map { it.toIntOrNull() ?: 0 }
        val b = right.split(".").map { it.toIntOrNull() ?: 0 }
        for (index in 0 until maxOf(a.size, b.size)) {
            val result = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
            if (result != 0) return result
        }
        return 0
    }
}
