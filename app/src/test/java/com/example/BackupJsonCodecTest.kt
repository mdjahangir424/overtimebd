package com.example

import com.example.sromiksathi.data.repository.BackupJsonCodec
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonCodecTest {

    @Test
    fun `buildExportJson serializes numeric values and rejects invalid app header on restore`() {
        val json = BackupJsonCodec.buildExportJson(
            uid = "user_alpha",
            exportedAt = "28-11-2026",
            profileData = mapOf(
                "userId" to "user_alpha",
                "fullName" to "সালমা আক্তার",
                "basicSalary" to 9500.5
            ),
            collectionDocs = mapOf(
                "overtime_records" to listOf(
                    "2026-11-27" to mapOf(
                        "userId" to "user_alpha",
                        "date" to "27-11-2026",
                        "monthKey" to "2026-11",
                        "hours" to 2,
                        "minutes" to 30,
                        "totalMinutes" to 150,
                        "hourlyRate" to 91.35,
                        "earnings" to 228.38
                    )
                )
            )
        )
        assertTrue(json.contains("\"app\": \"Overtime BD\""))
        val parsed = BackupJsonCodec.parseBackupForRestore(json, targetUid = "user_beta")
        assertNotNull(parsed.profile)
        // Restoring into another user's account must strictly rewrite userId to targetUid
        assertEquals("user_beta", parsed.profile!!["userId"])
        val otDocs = parsed.collections.first { it.collection == "overtime_records" }.docs
        assertEquals(1, otDocs.size)
        assertEquals("2026-11-27", otDocs[0].first)
        assertEquals("user_beta", otDocs[0].second["userId"])
    }

    @Test
    fun `notification history is exported and restored with ownership rewritten`() {
        val json = BackupJsonCodec.buildExportJson(
            uid = "source_user",
            exportedAt = "02-12-2026",
            profileData = null,
            collectionDocs = mapOf(
                "notification_history" to listOf(
                    "notice_1" to mapOf(
                        "userId" to "source_user",
                        "title" to "Salary reminder",
                        "body" to "Your salary is ready",
                        "kind" to "SALARY",
                        "timestamp" to 1796217600000L,
                        "isRead" to true
                    )
                )
            )
        )

        assertTrue(json.contains("\"notification_history\""))
        val parsed = BackupJsonCodec.parseBackupForRestore(json, targetUid = "target_user")
        val history = parsed.collections.first { it.collection == "notification_history" }.docs

        assertEquals(1, history.size)
        assertEquals("notice_1", history[0].first)
        assertEquals("target_user", history[0].second["userId"])
        assertEquals("Salary reminder", history[0].second["title"])
        assertEquals("Your salary is ready", history[0].second["body"])
        assertEquals("SALARY", history[0].second["kind"])
        assertEquals(1796217600000L, history[0].second["timestamp"])
        assertEquals(true, history[0].second["isRead"])
    }

    @Test
    fun `parseBackupForRestore continues to accept legacy Sromik Sathi backups`() {
        // The previous Sromik Sathi exporter used the same schema, with the legacy app header.
        val currentExport = BackupJsonCodec.buildExportJson(
            uid = "source_user",
            exportedAt = "28-11-2026",
            profileData = mapOf(
                "userId" to "source_user",
                "fullName" to "Legacy Worker",
                "basicSalary" to 9500
            ),
            collectionDocs = mapOf(
                "overtime_records" to listOf(
                    "legacy_ot_1" to mapOf(
                        "userId" to "source_user",
                        "date" to "27-11-2026",
                        "monthKey" to "2026-11",
                        "hours" to 2,
                        "minutes" to 0,
                        "totalMinutes" to 120,
                        "hourlyRate" to 91.35,
                        "earnings" to 182.70
                    )
                )
            )
        )
        val legacyJson = currentExport.replace(
            "\"app\": \"Overtime BD\"",
            "\"app\": \"Sromik Sathi\""
        )

        val parsed = BackupJsonCodec.parseBackupForRestore(legacyJson, targetUid = "legacy_user")

        assertNotNull(parsed.profile)
        assertEquals("legacy_user", parsed.profile!!["userId"])
        assertEquals("Legacy Worker", parsed.profile!!["fullName"])
        val overtimeDocs = parsed.collections.first { it.collection == "overtime_records" }.docs
        assertEquals(1, overtimeDocs.size)
        assertEquals("legacy_ot_1", overtimeDocs[0].first)
        assertEquals("legacy_user", overtimeDocs[0].second["userId"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseBackupForRestore rejects non-Overtime-BD JSON files`() {
        BackupJsonCodec.parseBackupForRestore("""{"app":"OtherApp"}""", targetUid = "u1")
    }

    @Test
    fun `parseBackupForRestore deduplicates docIds, orders parents before children, and drops invalid rows`() {
        val rawJson = """
            {
              "app": "Overtime BD",
              "profile": {
                "userId": "attacker_uid",
                "fullName": "করিম মিয়া",
                "basicSalary": 999999999999,
                "isAdmin": true
              },
              "shops": [
                {"docId": "shop_1", "shopName": "রহিম স্টোর", "openingBalance": -50, "currentBalance": 400},
                {"docId": "shop_1", "shopName": "Duplicate Should Skip", "openingBalance": 0, "currentBalance": 100}
              ],
              "shop_transactions": [
                {
                  "docId": "tx_1",
                  "shopId": "shop_1",
                  "shopName": "রহিম স্টোর",
                  "txType": "PURCHASE",
                  "date": "27-11-2026",
                  "totalAmount": 500,
                  "paidAmount": 700,
                  "remainingDelta": -200
                }
              ],
              "expense_records": [
                {"docId": "exp_ok", "category": "FOOD", "title": "Rice", "amount": 250, "date": "27-11-2026"},
                {"docId": "exp_bad_date", "category": "FOOD", "title": "Bad", "amount": 250, "date": "2026-11-27"},
                {"docId": "exp_neg", "category": "FOOD", "title": "Neg", "amount": -10, "date": "27-11-2026"}
              ]
            }
        """.trimIndent()

        val parsed = BackupJsonCodec.parseBackupForRestore(rawJson, targetUid = "real_uid")
        val profile = parsed.profile!!
        assertEquals("real_uid", profile["userId"])
        assertEquals(100_000_000.0, profile["basicSalary"] as Double, 0.01)
        assertFalse(profile.containsKey("isAdmin"))

        val colOrder = parsed.collections.map { it.collection }
        assertTrue(colOrder.indexOf("shops") < colOrder.indexOf("shop_transactions"))

        val shops = parsed.collections.first { it.collection == "shops" }.docs
        assertEquals(1, shops.size)
        assertEquals(0.0, shops[0].second["openingBalance"] as Double, 0.01)

        val shopTx = parsed.collections.first { it.collection == "shop_transactions" }.docs
        assertEquals(1, shopTx.size)
        // Paid clamped to totalAmount (500) so remainingDelta becomes 0.0, never -200
        assertEquals(500.0, shopTx[0].second["paidAmount"] as Double, 0.01)
        assertEquals(0.0, shopTx[0].second["remainingDelta"] as Double, 0.01)

        val expenses = parsed.collections.first { it.collection == "expense_records" }.docs
        assertEquals(1, expenses.size)
        assertEquals("exp_ok", expenses[0].first)
        // 1 duplicate shop + 2 invalid expense rows skipped
        assertEquals(3, parsed.skippedCount)
    }

    @Test
    fun `export keeps createdAt and whole-number doubles through a restore round trip`() {
        val json = BackupJsonCodec.buildExportJson(
            uid = "user_alpha",
            exportedAt = "03-12-2026",
            profileData = null,
            collectionDocs = mapOf(
                "overtime_records" to listOf(
                    "ot_1" to mapOf(
                        "userId" to "user_alpha",
                        "date" to "27-11-2026",
                        "monthKey" to "2026-11",
                        "hours" to 2,
                        "minutes" to 0,
                        "totalMinutes" to 120,
                        "hourlyRate" to 100.0,
                        "earnings" to 200.0,
                        "createdAt" to Timestamp(1_700_000_000L, 5)
                    )
                )
            )
        )
        assertTrue(json.contains("\"hourlyRate\": 100.0"))
        val parsed = BackupJsonCodec.parseBackupForRestore(json, targetUid = "user_alpha")
        val doc = parsed.collections.first { it.collection == "overtime_records" }.docs.single().second
        assertEquals(Timestamp(1_700_000_000L, 5), doc["createdAt"])
        assertEquals(100.0, doc["hourlyRate"] as Double, 0.001)
    }
}
