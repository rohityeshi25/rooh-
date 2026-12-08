package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SiteKhataRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun verifyMatchingUser(expectedUserId: String): String {
    val uid = requireUserId()
    check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
    return uid
  }

  fun observeSites(userId: String): Flow<List<Site>> = flow {
    val uid = verifyMatchingUser(userId)
    val path = "users/$uid/sites"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("sites")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Site::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeEntries(userId: String): Flow<List<HisabEntry>> = flow {
    val uid = verifyMatchingUser(userId)
    val path = "users/$uid/entries"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("entries")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(HisabEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.entryTimeMillis }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureStarterWorkspaceIfNeeded(userId: String): Result<Unit> {
    val profilePath = "users/$userId"
    return try {
      val uid = verifyMatchingUser(userId)
      val profileRef = db.collection("users").document(uid)
      val profileSnapshot = profileRef.get().await()
      if (profileSnapshot.exists()) {
        return Result.success(Unit)
      }

      val todayRetiMillis =
        Calendar.getInstance().apply {
          set(Calendar.HOUR_OF_DAY, 9)
          set(Calendar.MINUTE, 15)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }.timeInMillis.coerceAtMost(System.currentTimeMillis() - 60_000L)

      val yesterdayKhadiMillis =
        Calendar.getInstance().apply {
          add(Calendar.DAY_OF_YEAR, -1)
          set(Calendar.HOUR_OF_DAY, 14)
          set(Calendar.MINUTE, 10)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }.timeInMillis

      val bjbSiteRef = profileRef.collection("sites").document("site_bjb")
      val shantiSiteRef = profileRef.collection("sites").document("site_shanti_nagar")
      val retiEntryRef = profileRef.collection("entries").document("entry_reti_init")
      val khadiEntryRef = profileRef.collection("entries").document("entry_khadi_init")

      val batch = db.batch()
      batch.set(
        profileRef,
        mapOf(
          "userId" to uid,
          "seeded" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        bjbSiteRef,
        mapOf(
          "name" to "BJB Site",
          "shortCode" to "BJB",
          "iconType" to "apartment",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        shantiSiteRef,
        mapOf(
          "name" to "Shanti Nagar",
          "shortCode" to "Shanti Nagar",
          "iconType" to "home_work",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        retiEntryRef,
        mapOf(
          "siteId" to "site_bjb",
          "siteName" to "BJB",
          "category" to "à¤°à¥‡à¤¤à¥€ (Reti)",
          "party" to "rn",
          "detail" to "reti 4 trip",
          "entryType" to "BILL",
          "billAmount" to 10000L,
          "paidAmount" to 500L,
          "entryTimeMillis" to todayRetiMillis,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        khadiEntryRef,
        mapOf(
          "siteId" to "site_bjb",
          "siteName" to "BJB",
          "category" to "à¤–à¤¡à¤¼à¥€ (Khadi)",
          "party" to "Local Supplier",
          "detail" to "khadi supply",
          "entryType" to "BILL",
          "billAmount" to 5000L,
          "paidAmount" to 200L,
          "entryTimeMillis" to yesterdayKhadiMillis,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, profilePath)
      Result.failure(e)
    }
  }

  suspend fun createSite(
    userId: String,
    name: String,
    shortCode: String,
    iconType: String,
  ): Result<String> {
    var docPath = "users/$userId/sites"
    return try {
      val uid = verifyMatchingUser(userId)
      val cleanName = name.trim().take(80)
      val cleanCode = (shortCode.trim().ifEmpty { cleanName }).take(24)
      val cleanIcon =
        if (iconType in setOf("apartment", "home_work", "construction", "foundation")) {
          iconType
        } else {
          "apartment"
        }
      require(cleanName.isNotEmpty()) { "Site name cannot be empty." }
      require(cleanCode.isNotEmpty()) { "Site short code cannot be empty." }

      val docRef = db.collection("users").document(uid).collection("sites").document()
      docPath = docRef.path
      val payload = mutableMapOf<String, Any>(
          "name" to cleanName,
          "shortCode" to cleanCode,
          "iconType" to cleanIcon,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addBillEntry(
    userId: String,
    siteId: String,
    siteName: String,
    category: String,
    party: String,
    detail: String,
    billAmount: Long,
    paidAmount: Long,
    receiptImageBase64: String = "",
  ): Result<Unit> {
    var docPath = "users/$userId/entries"
    return try {
      val uid = verifyMatchingUser(userId)
      val cleanSiteId = siteId.trim()
      val cleanSiteName = siteName.trim().take(80)
      val cleanCategory = category.trim().take(80)
      val cleanParty = party.trim().ifEmpty { "Supplier" }.take(80)
      val cleanDetail = detail.trim().take(200)
      val boundedBill = billAmount.coerceIn(0L, 1_000_000_000L)
      val boundedPaid = paidAmount.coerceIn(0L, boundedBill)

      require(cleanSiteId.isNotEmpty()) { "Please select a valid site." }
      require(cleanSiteName.isNotEmpty()) { "Site name is required." }
      require(cleanCategory.isNotEmpty()) { "Material or work category is required." }
      require(boundedBill > 0L) { "Total Bill must be greater than â‚¹0." }

      val docRef = db.collection("users").document(uid).collection("entries").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "siteId" to cleanSiteId,
          "siteName" to cleanSiteName,
          "category" to cleanCategory,
          "party" to cleanParty,
          "detail" to cleanDetail,
          "entryType" to "BILL",
          "billAmount" to boundedBill,
          "paidAmount" to boundedPaid,
          "entryTimeMillis" to System.currentTimeMillis(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )`n      if (receiptImageBase64.isNotBlank()) { payload["receiptImageBase64"] = receiptImageBase64 }`n      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun recordPayment(
    userId: String,
    siteId: String,
    siteName: String,
    category: String,
    party: String,
    detail: String,
    paidAmount: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/entries"
    return try {
      val uid = verifyMatchingUser(userId)
      val cleanSiteId = siteId.trim()
      val cleanSiteName = siteName.trim().take(80)
      val cleanCategory = category.trim().take(80)
      val cleanParty = party.trim().ifEmpty { "Payment Settled" }.take(80)
      val cleanDetail = detail.trim().ifEmpty { "Baaki payment" }.take(200)
      val boundedPaid = paidAmount.coerceIn(0L, 1_000_000_000L)

      require(cleanSiteId.isNotEmpty()) { "Please select a valid site." }
      require(boundedPaid > 0L) { "Payment amount must be greater than â‚¹0." }

      val docRef = db.collection("users").document(uid).collection("entries").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "siteId" to cleanSiteId,
          "siteName" to cleanSiteName,
          "category" to cleanCategory,
          "party" to cleanParty,
          "detail" to cleanDetail,
          "entryType" to "PAYMENT",
          "billAmount" to 0L,
          "paidAmount" to boundedPaid,
          "entryTimeMillis" to System.currentTimeMillis(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteEntry(userId: String, entryId: String): Result<Unit> {
    var docPath = "users/$userId/entries/$entryId"
    return try {
      val uid = verifyMatchingUser(userId)
      require(entryId.isNotBlank()) { "Entry ID must not be blank." }
      val docRef = db.collection("users").document(uid).collection("entries").document(entryId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}

