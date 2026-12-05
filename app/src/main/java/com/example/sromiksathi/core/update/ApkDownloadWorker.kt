package com.example.sromiksathi.core.update

import android.content.Context
import android.os.SystemClock
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApkDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL)
            ?: return failure("ডাউনলোড লিংক পাওয়া যায়নি।")
        val version = inputData.getString(KEY_VERSION)
            ?: return failure("আপডেট ভার্সন পাওয়া যায়নি।")

        if (!url.startsWith("https://", ignoreCase = true)) {
            return failure("নিরাপদ HTTPS ডাউনলোড লিংক প্রয়োজন।")
        }

        val directory = applicationContext.getExternalFilesDir("updates")
            ?: return failure("ডাউনলোডের জন্য স্টোরেজ পাওয়া যায়নি।")
        if (!directory.exists() && !directory.mkdirs()) {
            return failure("ডাউনলোড ফোল্ডার তৈরি করা যায়নি।")
        }

        val safeVersion = version.replace(Regex("[^0-9.]"), "_")
        val target = File(directory, "overtimebd-$safeVersion.apk")
        val temporary = File(directory, "overtimebd-$safeVersion.apk.part")
        temporary.delete()

        return try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val message = "সার্ভার ডাউনলোড গ্রহণ করেনি (HTTP ${response.code})।"
                    return if (response.code >= 500 && runAttemptCount < MAX_RETRIES) {
                        Result.retry()
                    } else {
                        failure(message)
                    }
                }

                val body = response.body ?: return failure("সার্ভার থেকে APK ফাইল পাওয়া যায়নি।")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastProgressUpdate = 0L

                body.byteStream().use { input ->
                    temporary.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            if (isStopped) throw IOException("ডাউনলোড বাতিল করা হয়েছে।")
                            val count = input.read(buffer)
                            if (count == -1) break
                            output.write(buffer, 0, count)
                            downloadedBytes += count

                            val now = SystemClock.elapsedRealtime()
                            if (now - lastProgressUpdate >= PROGRESS_INTERVAL_MS) {
                                val percent = if (totalBytes > 0L) {
                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                } else {
                                    -1
                                }
                                setProgress(
                                    workDataOf(
                                        KEY_PROGRESS to percent,
                                        KEY_DOWNLOADED_BYTES to downloadedBytes,
                                        KEY_TOTAL_BYTES to totalBytes
                                    )
                                )
                                lastProgressUpdate = now
                            }
                        }
                    }
                }

                if (downloadedBytes <= 0L || (totalBytes > 0L && downloadedBytes != totalBytes)) {
                    throw IOException("APK ফাইলটি সম্পূর্ণ ডাউনলোড হয়নি।")
                }
                if (target.exists() && !target.delete()) {
                    throw IOException("পুরোনো APK ফাইল সরানো যায়নি।")
                }
                if (!temporary.renameTo(target)) {
                    throw IOException("ডাউনলোড করা APK সংরক্ষণ করা যায়নি।")
                }

                setProgress(
                    workDataOf(
                        KEY_PROGRESS to 100,
                        KEY_DOWNLOADED_BYTES to downloadedBytes,
                        KEY_TOTAL_BYTES to downloadedBytes
                    )
                )
                Result.success(workDataOf(KEY_OUTPUT_PATH to target.absolutePath))
            }
        } catch (error: IOException) {
            temporary.delete()
            if (runAttemptCount < MAX_RETRIES && !isStopped) {
                Result.retry()
            } else {
                failure(error.message ?: "নেটওয়ার্ক সমস্যার কারণে ডাউনলোড ব্যর্থ হয়েছে।")
            }
        } catch (error: Exception) {
            temporary.delete()
            failure(error.message ?: "APK ডাউনলোড করা যায়নি।")
        }
    }

    private fun failure(message: String): Result =
        Result.failure(workDataOf(KEY_ERROR to message))

    companion object {
        const val KEY_URL = "apk_url"
        const val KEY_VERSION = "version"
        const val KEY_PROGRESS = "progress"
        const val KEY_DOWNLOADED_BYTES = "downloaded_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_OUTPUT_PATH = "output_path"
        const val KEY_ERROR = "error"

        private const val MAX_RETRIES = 3
        private const val PROGRESS_INTERVAL_MS = 500L

        private val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.MINUTES)
            .retryOnConnectionFailure(true)
            .build()
    }
}
