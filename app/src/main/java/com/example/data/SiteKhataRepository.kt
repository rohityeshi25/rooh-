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
import com.google.firebase.firestore.DocumentReference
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
      ?: throw IllegalStateException("Session expired. Please sign in again.")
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
          snapshot.documents.mapNotNull { doc ->
            doc.toObject(Site::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(
              isDeleted = doc.getBoolean("isDeleted") == true || doc.getBoolean("deleted") == true,
              deletedAt = (doc.get("deletedAt") as? Number)?.toLong(),
              deletedBy = doc.getString("deletedBy"),
            )
          }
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

  fun observeSubSites(userId: String): Flow<List<SubSite>> = flow {
    val uid = verifyMatchingUser(userId)
    val path = "users/$uid/sub_sites"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("sub_sites")
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull { doc ->
            doc.toObject(SubSite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(
              isDeleted = doc.getBoolean("isDeleted") == true || doc.getBoolean("deleted") == true,
              deletedAt = (doc.get("deletedAt") as? Number)?.toLong(),
              deletedBy = doc.getString("deletedBy"),
            )
          }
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
          snapshot.documents.mapNotNull { doc ->
            doc.toObject(HisabEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.copy(
              isDeleted = doc.getBoolean("isDeleted") == true || doc.getBoolean("deleted") == true,
              deletedAt = (doc.get("deletedAt") as? Number)?.toLong(),
              deletedBy = doc.getString("deletedBy"),
            )
          }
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
          "category" to "रेती (Reti)",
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
          "category" to "खड़ी (Khadi)",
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
      val payload =
        mapOf(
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

  suspend fun createSubSite(
    userId: String,
    parentSiteId: String,
    name: String,
  ): Result<String> {
    var docPath = "users/$userId/sub_sites"
    return try {
      val uid = verifyMatchingUser(userId)
      val cleanName = name.trim().take(80)
      require(parentSiteId.isNotBlank()) { "Please select a valid main site." }
      require(cleanName.isNotEmpty()) { "Sub-site name cannot be empty." }
      val userRef = db.collection("users").document(uid)
      val parentRef = userRef.collection("sites").document(parentSiteId)
      val parentSnapshot = parentRef.get().await()
      require(parentSnapshot.exists() && parentSnapshot.getBoolean("isDeleted") != true) {
        "Main site no longer exists."
      }
      val subSiteRef = userRef.collection("sub_sites").document()
      docPath = subSiteRef.path
      subSiteRef.set(
        mapOf(
          "parentSiteId" to parentSiteId,
          "name" to cleanName,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(subSiteRef.id)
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
    paymentMode: String = "CASH",
    receiptImageBase64: String = "",
    entryTimeMillis: Long = System.currentTimeMillis(),
    subSiteId: String? = null,
    subSiteName: String? = null,
  ): Result<Unit> {
    var docPath = "users/$userId/entries"
    return try {
      val uid = verifyMatchingUser(userId)
      val cleanSiteId = siteId.trim()
      val cleanSiteName = siteName.trim().take(80)
      val cleanCategory = category.trim().take(80)
      val cleanParty = party.trim().ifEmpty { "Supplier" }.take(80)
      val cleanDetail = detail.trim().take(200)
      val cleanMode = normalizePaymentMode(paymentMode)
      val boundedBill = billAmount.coerceIn(0L, 1_000_000_000L)
      val boundedPaid = paidAmount.coerceIn(0L, boundedBill)
      val hasReceipt = receiptImageBase64.isNotBlank()
      require(entryTimeMillis > 0L && entryTimeMillis <= System.currentTimeMillis()) {
        "Entry date must not be in the future."
      }
      val cleanSubSiteId = subSiteId?.trim()?.takeIf { it.isNotEmpty() }
      val cleanSubSiteName = subSiteName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }

      require(cleanSiteId.isNotEmpty()) { "Please select a valid site." }
      require(cleanSiteName.isNotEmpty()) { "Site name is required." }
      require(cleanCategory.isNotEmpty()) { "Material or work category is required." }
      require(boundedBill > 0L) { "Total Bill must be greater than \u20B90." }
      if (cleanSubSiteId != null) {
        val subSite = userRefFor(uid).collection("sub_sites").document(cleanSubSiteId).get().await()
        require(
          subSite.exists() &&
            subSite.getString("parentSiteId") == cleanSiteId &&
            subSite.getBoolean("isDeleted") != true
        ) {
          "Selected sub-site does not belong to this site."
        }
      }

      val userRef = db.collection("users").document(uid)
      val entryRef = userRef.collection("entries").document()
      docPath = entryRef.path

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
          "paymentMode" to cleanMode,
          "hasReceipt" to hasReceipt,
          "entryTimeMillis" to entryTimeMillis,
          "subSiteId" to cleanSubSiteId,
          "subSiteName" to cleanSubSiteName,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      val batch = db.batch()
      batch.set(entryRef, payload)
      if (hasReceipt) {
        val receiptRef = userRef.collection("receipts").document(entryRef.id)
        batch.set(
          receiptRef,
          mapOf(
            "entryId" to entryRef.id,
            "imageBase64" to receiptImageBase64,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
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
    paymentMode: String = "CASH",
    receiptImageBase64: String = "",
    subSiteId: String? = null,
    subSiteName: String? = null,
  ): Result<Unit> {
    var docPath = "users/$userId/entries"
    return try {
      val uid = verifyMatchingUser(userId)
      val cleanSiteId = siteId.trim()
      val cleanSiteName = siteName.trim().take(80)
      val cleanCategory = category.trim().take(80)
      val cleanParty = party.trim().ifEmpty { "Payment Settled" }.take(80)
      val cleanDetail = detail.trim().ifEmpty { "Baaki payment" }.take(200)
      val cleanMode = normalizePaymentMode(paymentMode)
      val boundedPaid = paidAmount.coerceIn(0L, 1_000_000_000L)
      val hasReceipt = receiptImageBase64.isNotBlank()
      val cleanSubSiteId = subSiteId?.trim()?.takeIf { it.isNotEmpty() }
      val cleanSubSiteName = subSiteName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }

      require(cleanSiteId.isNotEmpty()) { "Please select a valid site." }
      require(boundedPaid > 0L) { "Payment amount must be greater than \u20B90." }
      if (cleanSubSiteId != null) {
        val subSite = userRefFor(uid).collection("sub_sites").document(cleanSubSiteId).get().await()
        require(
          subSite.exists() &&
            subSite.getString("parentSiteId") == cleanSiteId &&
            subSite.getBoolean("isDeleted") != true
        ) {
          "Selected sub-site does not belong to this site."
        }
      }

      val userRef = db.collection("users").document(uid)
      val entryRef = userRef.collection("entries").document()
      docPath = entryRef.path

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
          "paymentMode" to cleanMode,
          "hasReceipt" to hasReceipt,
          "entryTimeMillis" to System.currentTimeMillis(),
          "subSiteId" to cleanSubSiteId,
          "subSiteName" to cleanSubSiteName,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      val batch = db.batch()
      batch.set(entryRef, payload)
      if (hasReceipt) {
        val receiptRef = userRef.collection("receipts").document(entryRef.id)
        batch.set(
          receiptRef,
          mapOf(
            "entryId" to entryRef.id,
            "imageBase64" to receiptImageBase64,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateEntry(
    userId: String,
    existing: HisabEntry,
    category: String,
    party: String,
    detail: String,
    billAmount: Long,
    paidAmount: Long,
    paymentMode: String,
    newReceiptBase64: String? = null,
    removeReceipt: Boolean = false,
  ): Result<Unit> {
    var docPath = "users/$userId/entries/${existing.id}"
    return try {
      val uid = verifyMatchingUser(userId)
      require(existing.id.isNotBlank()) { "Entry ID missing." }

      val cleanCategory = category.trim().take(80)
      val cleanParty = party.trim().ifEmpty { "Supplier" }.take(80)
      val cleanDetail = detail.trim().take(200)
      val cleanMode = normalizePaymentMode(paymentMode)
      require(cleanCategory.isNotEmpty()) { "Category is required." }

      val finalBill: Long
      val finalPaid: Long
      if (existing.entryType == "BILL") {
        finalBill = billAmount.coerceIn(0L, 1_000_000_000L)
        require(finalBill > 0L) { "Total Bill must be greater than \u20B90." }
        finalPaid = paidAmount.coerceIn(0L, finalBill)
      } else {
        finalBill = 0L
        finalPaid = paidAmount.coerceIn(0L, 1_000_000_000L)
        require(finalPaid > 0L) { "Payment amount must be greater than \u20B90." }
      }

      val finalHasReceipt =
        when {
          removeReceipt -> false
          !newReceiptBase64.isNullOrBlank() -> true
          else -> existing.hasAnyReceipt
        }

      val userRef = db.collection("users").document(uid)
      val entryRef = userRef.collection("entries").document(existing.id)
      val receiptRef = userRef.collection("receipts").document(existing.id)
      docPath = entryRef.path

      val updateFields =
        mutableMapOf<String, Any>(
          "category" to cleanCategory,
          "party" to cleanParty,
          "detail" to cleanDetail,
          "billAmount" to finalBill,
          "paidAmount" to finalPaid,
          "paymentMode" to cleanMode,
          "hasReceipt" to finalHasReceipt,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (removeReceipt && existing.receiptImageBase64.isNotBlank()) {
        updateFields["receiptImageBase64"] = ""
      }

      val receiptExists =
        if (!removeReceipt && !newReceiptBase64.isNullOrBlank()) {
          receiptRef.get().await().exists()
        } else {
          false
        }

      val batch = db.batch()
      batch.update(entryRef, updateFields)
      when {
        removeReceipt -> batch.delete(receiptRef)
        !newReceiptBase64.isNullOrBlank() -> {
          if (receiptExists) {
            batch.update(
              receiptRef,
              mapOf(
                "imageBase64" to newReceiptBase64,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            batch.set(
              receiptRef,
              mapOf(
                "entryId" to existing.id,
                "imageBase64" to newReceiptBase64,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun getReceiptBase64(userId: String, entryId: String): Result<String?> {
    val docPath = "users/$userId/receipts/$entryId"
    return try {
      val uid = verifyMatchingUser(userId)
      if (entryId.isBlank()) return Result.success(null)
      val snap = db.collection("users").document(uid).collection("receipts").document(entryId).get().await()
      Result.success(snap.getString("imageBase64"))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteEntry(userId: String, entryId: String): Result<Unit> =
    setEntryDeleted(userId, entryId, deleted = true)

    suspend fun setSiteDeleted(userId: String, siteId: String, deleted: Boolean): Result<Unit> =
      updateDeletedFields(userId, "sites", siteId, deleted)

    suspend fun setSubSiteDeleted(userId: String, subSiteId: String, deleted: Boolean): Result<Unit> =
      updateDeletedFields(userId, "sub_sites", subSiteId, deleted)

    suspend fun setEntryDeleted(userId: String, entryId: String, deleted: Boolean): Result<Unit> =
      updateDeletedFields(userId, "entries", entryId, deleted)

    private suspend fun updateDeletedFields(
      userId: String,
      collection: String,
      documentId: String,
      deleted: Boolean,
    ): Result<Unit> {
      val docPath = "users/$userId/$collection/$documentId"
      return try {
        val uid = verifyMatchingUser(userId)
        require(documentId.isNotBlank()) { "Document ID must not be blank." }
        val ref = db.collection("users").document(uid).collection(collection).document(documentId)
        val fields =
          if (deleted) {
            mapOf(
              "isDeleted" to true,
              "deletedAt" to System.currentTimeMillis(),
              "deletedBy" to uid,
            )
          } else {
            mapOf(
              "isDeleted" to false,
              "deletedAt" to null,
              "deletedBy" to null,
            )
          }
        ref.set(fields, com.google.firebase.firestore.SetOptions.merge()).await()
        Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, docPath)
        Result.failure(e)
      }
    }

    suspend fun permanentlyDeleteSite(userId: String, siteId: String): Result<Unit> {
      val docPath = "users/$userId/sites/$siteId"
      return try {
        val uid = verifyMatchingUser(userId)
        require(siteId.isNotBlank()) { "Site ID must not be blank." }
        val userRef = db.collection("users").document(uid)
        val siteRef = userRef.collection("sites").document(siteId)
        require(siteRef.get().await().getBoolean("isDeleted") == true) {
          "Only deleted sites can be permanently removed."
        }
        val subSites = userRef.collection("sub_sites").whereEqualTo("parentSiteId", siteId).get().await()
        val entries = userRef.collection("entries").whereEqualTo("siteId", siteId).get().await()
        val refs = mutableListOf<DocumentReference>()
        subSites.documents.forEach { refs.add(it.reference) }
        entries.documents.forEach { entry ->
          refs.add(entry.reference)
          refs.add(userRef.collection("receipts").document(entry.id))
        }
        refs.add(siteRef)
        commitDeletes(refs)
        Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, docPath)
        Result.failure(e)
      }
    }

    suspend fun permanentlyDeleteSubSite(userId: String, subSiteId: String): Result<Unit> {
      val docPath = "users/$userId/sub_sites/$subSiteId"
      return try {
        val uid = verifyMatchingUser(userId)
        require(subSiteId.isNotBlank()) { "Sub-site ID must not be blank." }
        val userRef = db.collection("users").document(uid)
        val subSiteRef = userRef.collection("sub_sites").document(subSiteId)
        require(subSiteRef.get().await().getBoolean("isDeleted") == true) {
          "Only deleted sub-sites can be permanently removed."
        }
        val entries = userRef.collection("entries").whereEqualTo("subSiteId", subSiteId).get().await()
        val refs = mutableListOf<DocumentReference>()
        entries.documents.forEach { entry ->
          refs.add(entry.reference)
          refs.add(userRef.collection("receipts").document(entry.id))
        }
        refs.add(subSiteRef)
        commitDeletes(refs)
        Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, docPath)
        Result.failure(e)
      }
    }

    suspend fun permanentlyDeleteEntry(userId: String, entryId: String): Result<Unit> {
      val docPath = "users/$userId/entries/$entryId"
      return try {
        val uid = verifyMatchingUser(userId)
        require(entryId.isNotBlank()) { "Entry ID must not be blank." }
        val userRef = db.collection("users").document(uid)
        val entryRef = userRef.collection("entries").document(entryId)
        require(entryRef.get().await().getBoolean("isDeleted") == true) {
          "Only deleted entries can be permanently removed."
        }
        commitDeletes(listOf(entryRef, userRef.collection("receipts").document(entryId)))
        Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, docPath)
        Result.failure(e)
      }
    }

    private suspend fun commitDeletes(refs: List<DocumentReference>) {
      refs.distinctBy { it.path }.chunked(450).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach(batch::delete)
        batch.commit().await()
      }
    }

    private fun userRefFor(uid: String) = db.collection("users").document(uid)
}