package com.example.sromiksathi.core.firebase

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface FirebaseInitResult {
    data class Ready(
        val databaseId: String,
        val hasWebClientId: Boolean
    ) : FirebaseInitResult

    data class ConfigurationError(
        val titleBn: String,
        val titleEn: String,
        val messageBn: String,
        val messageEn: String,
        val diagnosticCode: String
    ) : FirebaseInitResult
}

object FirebaseBootstrap {
    private const val TAG = "SromikSathiFirebase"
    private const val CRASH_TAG = "SromikSathiCrash"
    private const val PREFS_NAME = "sromik_sathi_diagnostics"
    private const val KEY_LAST_CRASH = "last_uncaught_crash"

    @Volatile
    private var crashLoggerInstalled = false

    fun installCrashLogger(context: Context) {
        if (crashLoggerInstalled) return
        synchronized(this) {
            if (crashLoggerInstalled) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    Log.e(CRASH_TAG, "Uncaught exception on thread=${thread.name}", throwable)
                    val summary = "${throwable::class.java.simpleName}: ${throwable.message?.take(200) ?: "no message"}"
                    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_LAST_CRASH, summary)
                        .apply()
                } catch (_: Throwable) {
                    // Ignore diagnostics failure during crash handling
                } finally {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
            crashLoggerInstalled = true
        }
    }

    fun getLastCrashSummary(context: Context): String? {
        return try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_CRASH, null)
        } catch (_: Exception) {
            null
        }
    }

    fun clearLastCrashSummary(context: Context) {
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_CRASH)
                .apply()
        } catch (_: Exception) {
            // Ignore
        }
    }

    @SuppressLint("DiscouragedApi")
    fun ensureInitialized(context: Context): FirebaseInitResult {
        val appContext = context.applicationContext

        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
        } catch (e: Exception) {
            Log.e(TAG, "FirebaseApp.initializeApp failed", e)
            return FirebaseInitResult.ConfigurationError(
                titleBn = "ফায়ারবেস চালু করা যায়নি",
                titleEn = "Firebase Initialization Failed",
                messageBn = "অ্যাপের Firebase কনফিগারেশন (google-services.json) লোড করতে সমস্যা হয়েছে। অনুগ্রহ করে সঠিক কনফিগারেশনসহ নতুন বিল্ড ইনস্টল করুন।",
                messageEn = "Unable to initialize Firebase configuration (google-services.json). Please install a properly configured build.",
                diagnosticCode = "FIREBASE_INIT_EXCEPTION: ${e::class.java.simpleName}"
            )
        }

        val options = try {
            FirebaseOptions.fromResource(appContext)
        } catch (e: Exception) {
            Log.e(TAG, "FirebaseOptions.fromResource failed", e)
            null
        }

        if (FirebaseApp.getApps(appContext).isEmpty() ||
            options == null ||
            options.applicationId.isBlank() ||
            options.apiKey.isBlank()
        ) {
            Log.e(TAG, "Firebase configuration missing in APK resources (google_app_id / google_api_key).")
            return FirebaseInitResult.ConfigurationError(
                titleBn = "Firebase কনফিগারেশন পাওয়া যায়নি",
                titleEn = "Missing Firebase Configuration",
                messageBn = "এই APK ফাইলে google-services.json যুক্ত না থাকায় Firebase Auth এবং Firestore চালু করা যায়নি। নিরাপদভাবে কাজ চালিয়ে যেতে GitHub Actions বা বিল্ডে google-services.json যুক্ত করে নতুন APK তৈরি করুন।",
                messageEn = "Firebase Auth and Firestore cannot start because google-services.json was not bundled into this APK. Include google-services.json in your build or CI secret and rebuild.",
                diagnosticCode = "MISSING_GOOGLE_SERVICES_RESOURCES"
            )
        }

        val dbIdRes = appContext.resources.getIdentifier(
            "firestore_database_id",
            "string",
            appContext.packageName
        )
        val databaseId = if (dbIdRes != 0) {
            try {
                appContext.getString(dbIdRes).trim()
            } catch (_: Exception) {
                ""
            }
        } else {
            ""
        }

        if (databaseId.isBlank()) {
            Log.e(TAG, "Missing firestore_database_id string resource.")
            return FirebaseInitResult.ConfigurationError(
                titleBn = "Firestore ডাটাবেস কনফিগারেশন পাওয়া যায়নি",
                titleEn = "Missing Firestore Database ID",
                messageBn = "অ্যাপ রিসোর্সে firestore_database_id পাওয়া যায়নি। অনুগ্রহ করে firebase_applet_config.xml যাচাই করুন।",
                messageEn = "Missing firestore_database_id resource. Please check firebase_applet_config.xml.",
                diagnosticCode = "MISSING_FIRESTORE_DATABASE_ID"
            )
        }

        val webClientRes = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName
        )
        val hasWebClientId = webClientRes != 0 && runCatching {
            appContext.getString(webClientRes).isNotBlank()
        }.getOrDefault(false)

        if (!hasWebClientId) {
            Log.w(TAG, "default_web_client_id resource is missing; Google Sign-In may fail until OAuth client is configured.")
        }

        return try {
            FirebaseAuth.getInstance()
            FirebaseFirestore.getInstance(databaseId)
            Log.i(TAG, "Firebase initialized cleanly (project=${options.projectId}, webClient=$hasWebClientId)")
            FirebaseInitResult.Ready(
                databaseId = databaseId,
                hasWebClientId = hasWebClientId
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to obtain FirebaseAuth or FirebaseFirestore instance", e)
            FirebaseInitResult.ConfigurationError(
                titleBn = "Firebase সার্ভিস চালু করতে সমস্যা",
                titleEn = "Firebase Service Error",
                messageBn = "Firebase Auth বা Firestore সার্ভিস চালু করা সম্ভব হয়নি। নেটওয়ার্ক ও বিল্ড কনফিগারেশন পরীক্ষা করে আবার চেষ্টা করুন।",
                messageEn = "Could not start Firebase Auth or Firestore services. Please check build configuration and try again.",
                diagnosticCode = "FIREBASE_SERVICE_ERROR: ${e::class.java.simpleName}"
            )
        }
    }
}
