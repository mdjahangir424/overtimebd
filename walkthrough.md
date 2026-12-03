# Security Summary & Production-Readiness Audit Verification

## Security Summary

This audit reviewed Sromik Sathi (native Android Kotlin/Compose + Firebase Auth + Cloud Firestore) across authentication, multi-tenant data isolation, Firestore security rules, financial/ledger math, JSON backup & restore, PDF reporting, logging/PII hygiene, and Android production readiness.

### Critical & High Fixes Implemented
1. **Atomic Account Deletion Rollback & Re-Authentication Guard** (`/app/src/main/java/com/example/sromiksathi/data/repository/BackupRepository.kt`, `/app/src/main/java/com/example/sromiksathi/data/repository/AuthHelper.kt`, `/app/src/main/java/com/example/sromiksathi/AppNavigation.kt`)
   - Added a session-age pre-check (`lastSignInTimestamp` > 4 minutes fails fast before modifying Firestore) plus an in-memory pre-delete snapshot with automatic Firestore rollback if `user.delete()` raises `FirebaseAuthRecentLoginRequiredException` or another Auth error, preventing silent account data loss.
   - Added `AuthHelper.clearCredentialStateOnly(credentialManager)` on deletion completion so stale Credential Manager tokens cannot auto-restore a deleted session.
2. **Idempotent, UID-Scoped JSON Backup & Restore** (`/app/src/main/java/com/example/sromiksathi/data/repository/BackupRepository.kt`, `/app/src/main/java/com/example/sromiksathi/ui/reports/ReportsScreen.kt`, `/app/src/main/java/com/example/sromiksathi/ui/viewmodel/MainViewModel.kt`)
   - Replaced Android-only `org.json` calls with a pure Kotlin RFC-8259 parser/writer (`BackupJsonCodec`), fixing Timestamp JSON serialization (`__type = "timestamp"`), enforcing target authenticated `userId`, stripping privileged/unknown profile keys and server timestamps, bounding numeric values to `<= 100,000,000.0`, ordering parent collections (`shops`, `personal_loans`) before child transactions (`shop_transactions`, `loan_transactions`), deduplicating document IDs, and performing `update`/`set` per deterministic `docId` to avoid duplicates on re-import.
3. **Shop Credit & Personal Loan Overpayment / Double-Counting Fixes** (`/app/src/main/java/com/example/sromiksathi/core/util/FinancialCalculators.kt`, `/app/src/main/java/com/example/sromiksathi/data/repository/LedgerRepository.kt`, `/app/src/main/java/com/example/sromiksathi/ui/viewmodel/MainViewModel.kt`)
   - Clamped shop purchase `paidAmount <= totalAmount` (`calculateShopPurchaseDelta`) so overpaying at purchase never produces negative credit.
   - Capped shop payments (`calculateCappedShopPayment`) and loan repayments (`calculateCappedLoanRepayment`) atomically inside Firestore transactions so transaction records always match actual balance reductions and balances never go negative.
   - Fixed `calculateEstimatedAvailableBalance` so recording a `BONUS`/`OTHER` income entry no longer discards `estimatedSalary` and recorded `SALARY` rows do not double-count estimated salary.
   - Added atomic batch deletion of child `loan_transactions` when deleting a loan (`LedgerRepository.deleteLoan`), `BigDecimal` `RoundingMode.HALF_UP` rounding (`round2`) with `NaN`/`Infinity`/`1e8` overflow bounds, and explicit UI date/decimal validation (`Formatters.formatEditableDecimal`, `Formatters.isValidDdMmYyyy`).
4. **Hardened Firestore Security Rules & Zero-PII Diagnostic Logs** (`/firestore.rules`, `/app/src/main/java/com/example/sromiksathi/core/util/FirestoreErrorHandler.kt`)
   - Updated `/firestore.rules` to enforce `DD-MM-YYYY` / `YYYY-MM` formats, `(hours * 60 + minutes) == totalMinutes` on overtime records, non-negative `shops.currentBalance`, purchase/payment `remainingDelta` sign constraints, loan `repaidAmount + remainingAmount <= principalAmount + interestAmount + 0.02`, strict UID ownership, and admin-only `app_config` writes.
   - Removed raw user email and provider email PII from structured diagnostics in `FirestoreErrorHandler.kt`.

## PoC Verification

- **Firestore Security Rules Emulator Suite** (`FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`): **6/6 tests passed, 0 failed**.
  - Verified unauthenticated requests fail across user docs, subcollections, and `app_config`.
  - Verified cross-user reads/writes (`BOB_UID` -> `ALICE_UID`) fail across profiles, `overtime_records`, `shops`, and `salary_records`.
  - Verified rejection of ghost fields (`isAdmin`), tampered future timestamps, invalid dates (`2026-11-27`), negative shop balance (`-50`), overpaid shop purchase with negative delta, mismatched OT duration (`2h 30m` claiming `300` min), loan sum violations (`600 + 600 > 1000`), and non-admin writes to `app_config`.
  - Verified hardened rules deployed via `rpc_action(service_name="fax", method_name="DeployRules")`.
- **Financial & Backup JVM Unit Tests** (`gradle :app:testDebugUnitTest --tests com.example.FinancialCalculatorsTest --tests com.example.BackupJsonCodecTest --tests com.example.ExampleUnitTest`): **16/16 tests passed, 0 failed** (`FinancialCalculatorsTest`: 12, `BackupJsonCodecTest`: 3, `ExampleUnitTest`: 1).
  - Verified 208-hour OT divisor, dearness allowance inclusion, HRA/medical/food/conveyance exclusion, `HALF_UP` decimal rounding (`1.005 -> 1.01`, `2.675 -> 2.68`), `NaN`/`Infinity`/negative/`1e15` capping, shop & loan overpayment capping, available-balance non-double-counting, historical `2023` vs `2026-12` wage inference, and `BackupJsonCodec` cross-UID isolation/deduplication/parent-child ordering.
- **PII / Banned Auth Pattern Scan** (`grep -rnE 'signInAnonymously|signInWithEmailAndPassword|currentUser\?\.email|provider\.email' app/src --exclude-dir=build`): **0 matches**.
- **Blocked / Offline Environment Checks**:
  - `ExampleRobolectricTest`: Failed (`MavenArtifactFetcher` `IOException` downloading API 36 runtime jar in offline container).
  - `gradle :app:assembleRelease`: Compiled Kotlin & passed `lintVitalRelease`, stopped at `:app:packageRelease` due to missing `/app/applet/my-upload-key.jks` upload keystore credentials in the container.
