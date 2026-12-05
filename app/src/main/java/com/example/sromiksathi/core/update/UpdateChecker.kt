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

object UpdateChecker {
    private const val UPDATE_URL =
        "https://mdjahangir424.github.io/overtimebd/update.json"

    suspend fun check(context: Context): AppUpdate? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(UPDATE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (connection.responseCode !in 200..299) return@withContext null

            val payload = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(payload)
            val latestVersion = json.optString("version").removePrefix("v")
            if (latestVersion.isBlank()) return@withContext null

            val currentVersion = currentVersionName(context)
            if (compareVersions(latestVersion, currentVersion) <= 0) return@withContext null

            AppUpdate(
                version = latestVersion,
                title = json.optString("title", "Overtime BD $latestVersion"),
                notes = json.optString("notes", "নতুন সংস্করণ উপলভ্য।"),
                releaseUrl = json.optString("release_url"),
                apkUrl = json.optString("apk_url"),
                mandatory = json.optBoolean("mandatory", false)
            ).takeIf { it.apkUrl.startsWith("https://") }
        } catch (_: Exception) {
            null // Update checks must never block app startup or normal app use.
        } finally {
            connection?.disconnect()
        }
    }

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

    private fun compareVersions(left: String, right: String): Int {
        val a = left.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
        val b = right.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
        for (index in 0 until maxOf(a.size, b.size)) {
            val result = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
            if (result != 0) return result
        }
        return 0
    }
}
