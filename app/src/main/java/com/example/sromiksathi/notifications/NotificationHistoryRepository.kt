package com.example.sromiksathi.notifications

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.notificationStore by preferencesDataStore(name = "sromik_sathi_notification_history")

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val kind: String,
    val timestamp: Long,
    val isRead: Boolean
)

class NotificationHistoryRepository(
    private val context: Context,
    private val userId: String? = Firebase.auth.currentUser?.uid,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    ),
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val historyKey = stringPreferencesKey("items_${userId ?: "guest"}")
    private val localStore = context.applicationContext.notificationStore
    private val cloudCollection
        get() = userId?.let { db.collection("users").document(it).collection(CLOUD_COLLECTION) }

    val notifications: Flow<List<AppNotification>> = localStore.data.map { prefs ->
        decode(prefs[historyKey].orEmpty())
    }

    val cloudSyncEnabled: Boolean
        get() = userId != null &&
            auth.currentUser?.uid == userId &&
            auth.currentUser?.isAnonymous == false &&
            auth.currentUser?.providerData?.any { it.providerId == "google.com" } == true

    suspend fun add(title: String, body: String, kind: String) {
        var created: AppNotification? = null
        localStore.edit { prefs ->
            val existing = decode(prefs[historyKey].orEmpty())
            val now = System.currentTimeMillis()
            val duplicate = existing.any {
                it.kind == kind && it.title == title && it.body == body && now - it.timestamp < DEDUPE_WINDOW_MS
            }
            if (!duplicate) {
                created = AppNotification(UUID.randomUUID().toString(), title, body, kind, now, false)
                prefs[historyKey] = encode((listOfNotNull(created) + existing).take(MAX_ITEMS))
            }
        }
        created?.let(::queueCloudCreate)
    }

    /** Upload local history before listening; existing cloud copies are never overwritten. */
    suspend fun uploadLocalHistory() {
        if (!cloudSyncEnabled) return
        val collection = cloudCollection ?: return
        val localItems = notifications.first()
        if (localItems.isEmpty()) return
        val remote = collection.get().await()
        val remoteIds = remote.documents.map { it.id }.toSet()
        localItems.filterNot { it.id in remoteIds }.forEach { item ->
            collection.document(item.id).set(item.toCloudMap(userId!!)).await()
        }
    }

    fun observeCloudHistory(): Flow<List<AppNotification>> {
        val collection = cloudCollection ?: return kotlinx.coroutines.flow.emptyFlow()
        return collection.snapshots().map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                AppNotification(
                    id = doc.id,
                    title = data["title"] as? String ?: return@mapNotNull null,
                    body = data["body"] as? String ?: "",
                    kind = data["kind"] as? String ?: "CUSTOM",
                    timestamp = (data["timestamp"] as? Number)?.toLong() ?: 0L,
                    isRead = data["isRead"] as? Boolean ?: false
                )
            }.sortedByDescending { it.timestamp }.take(MAX_ITEMS)
        }
    }

    suspend fun replaceWithCloudSnapshot(items: List<AppNotification>) {
        localStore.edit { prefs -> prefs[historyKey] = encode(items.take(MAX_ITEMS)) }
    }

    suspend fun markRead(id: String) {
        update { items -> items.map { if (it.id == id) it.copy(isRead = true) else it } }
        queueCloudUpdate(id, mapOf("isRead" to true, "updatedAt" to FieldValue.serverTimestamp()))
    }

    suspend fun markAllRead() {
        val unread = notifications.first().filterNot { it.isRead }
        update { items -> items.map { it.copy(isRead = true) } }
        unread.forEach { item ->
            queueCloudUpdate(item.id, mapOf("isRead" to true, "updatedAt" to FieldValue.serverTimestamp()))
        }
    }

    suspend fun delete(id: String) {
        update { items -> items.filterNot { it.id == id } }
        queueCloudDelete(id)
    }

    suspend fun clearRead() {
        val readItems = notifications.first().filter { it.isRead }
        update { items -> items.filterNot { it.isRead } }
        readItems.forEach { queueCloudDelete(it.id) }
    }

    private suspend fun update(transform: (List<AppNotification>) -> List<AppNotification>) {
        localStore.edit { prefs ->
            prefs[historyKey] = encode(transform(decode(prefs[historyKey].orEmpty())))
        }
    }

    private fun queueCloudCreate(item: AppNotification) {
        if (!cloudSyncEnabled) return
        cloudCollection?.document(item.id)?.set(item.toCloudMap(userId!!))
    }

    private fun queueCloudUpdate(id: String, values: Map<String, Any>) {
        if (!cloudSyncEnabled) return
        cloudCollection?.document(id)?.update(values)
    }

    private fun queueCloudDelete(id: String) {
        if (!cloudSyncEnabled) return
        cloudCollection?.document(id)?.delete()
    }

    private fun AppNotification.toCloudMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.take(150),
        "body" to body.take(1000),
        "kind" to kind.take(60),
        "timestamp" to timestamp,
        "isRead" to isRead,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun encode(items: List<AppNotification>): String = JSONArray().apply {
        items.forEach { item ->
            put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("body", item.body)
                put("kind", item.kind)
                put("timestamp", item.timestamp)
                put("isRead", item.isRead)
            })
        }
    }.toString()

    private fun decode(raw: String): List<AppNotification> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            AppNotification(
                id = item.optString("id"),
                title = item.optString("title"),
                body = item.optString("body"),
                kind = item.optString("kind"),
                timestamp = item.optLong("timestamp"),
                isRead = item.optBoolean("isRead")
            )
        }.filter { it.id.isNotBlank() }.sortedByDescending { it.timestamp }
    }.getOrDefault(emptyList())

    companion object {
        private const val MAX_ITEMS = 100
        private const val DEDUPE_WINDOW_MS = 60_000L
        private const val CLOUD_COLLECTION = "notification_history"
    }
}
