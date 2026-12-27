package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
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

  fun observeFirmName(userId: String): Flow<String> = flow {
    val uid = verifyMatchingUser(userId)
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snap -> snap.getString("firmName")?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_FIRM_NAME }
        .catch { emit(DEFAULT_FIRM_NAME) }
    )
  }

  suspend fun updateFirmName(userId: String, firmName: String): Result<Unit> {
    val docPath = "users/$userId"
    return try {
      val uid = verifyMatchingUser(userId)
      val clean = firmName.trim().take(80).ifEmpty { DEFAULT_FIRM_NAME }
      db.collection("users").document(uid).set(
        mapOf(
          "firmName" to clean,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
        SetOptions.merge(),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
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
              ekunAmount = (doc.get("ekunAmount") as? Number)?.toLong() ?: 0L,
              tollPercent = (doc.get("tollPercent") as? Number)?.toDouble() ?: 0.0,
              estimatedCost = doc.get("estimatedCost")?.toString().orEmpty(),
              isDeleted = doc.getBoolean("isDeleted") == true || doc.getBoolean("deleted") == true,
              deletedAt = (doc.get("deletedAt") as? Number)?.toLong(),
              deletedBy = doc.getString("deletedBy"),
            )
          }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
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
              ekunAmount = (doc.get("ekunAmount") as? Number)?.toLong() ?: 0L,
              tollPercent = (doc.get("tollPercent") as? Number)?.toDouble() ?: 0.0,
              estimatedCost = doc.get("estimatedCost")?.toString().orEmpty(),
              isDeleted = doc.getBoolean("isDeleted") == true || doc.getBoolean("deleted") == true,
              deletedAt = (doc.get("deletedAt") as? Number)?.toLong(),
              deletedBy = doc.getString("deletedBy"),
            )
          }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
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
              quantity = (doc.get("quantity") as? Number)?.toDouble(),
              isDeleted = doc.getBoolean("isDeleted") == true || doc.getBoolean("deleted") == true,
              deletedAt = (doc.get("deletedAt") as? Number)?.toLong(),
              deletedBy = doc.getString("deletedBy"),
            )
          }.sortedByDescending { it.entryTimeMillis }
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

  // Clean workspace initialization (no dummy sites or sample entries)
  suspend fun ensureProfileExists(userId: String): Result<Unit> {
    val profilePath = "users/$userId"
    return try {
      val uid = verifyMatchingUser(userId)
      val profileRef = db.collection("users").document(uid)
      val profileSnapshot = profileRef.get().await()
      if (!profileSnapshot.exists()) {
        profileRef.set(
          mapOf(
            "userId" to uid,
            "firmName" to DEFAULT_FIRM_NAME,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          SetOptions.merge(),
        ).await()
      }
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
        if (iconType in setOf("apartment", "home_work", "construction", "foundation")) iconType
        else "apartment"
      require(cleanName.isNotEmpty()) { "Site name cannot be empty." }

      val docRef = db.collection("users").document(uid).collection("sites").document()
      docPath = docRef.path
      docRef.set(
        mapOf(
          "name" to cleanName,
          "shortCode" to cleanCode,
          "iconType" to cleanIcon,
          "isDeleted" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateSiteProjectMeta(
    userId: String,
    siteId: String,
    gaavSite: String,
    estimatedCost: String,
    ekunAmount: Long,
    yojanaLevel: String,
    yojanaName: String,
    workName: String,
    workDetail: String,
    tollPercent: Double,
    mistriName: String,
    workMode: String,
  ): Result<Unit> {
    val docPath = "users/$userId/sites/$siteId"
    return try {
      val uid = verifyMatchingUser(userId)
      require(siteId.isNotBlank()) { "Site ID missing." }
      val payload = mutableMapOf<String, Any>(
        "gaavSite" to gaavSite.trim().take(120),
        "estimatedCost" to estimatedCost.trim().take(60),
        "yojanaLevel" to yojanaLevel.trim().take(60),
        "yojanaName" to yojanaName.trim().take(120),
        "workName" to workName.trim().take(120),
        "workDetail" to workDetail.trim().take(120),
        "tollPercent" to tollPercent.coerceIn(0.0, 100.0),
        "mistriName" to mistriName.trim().take(80),
        "workMode" to workMode.trim().take(80),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (ekunAmount > 0L) {
        payload["ekunAmount"] = ekunAmount.coerceIn(0L, 1_000_000_000L)
      }
      db.collection("users").document(uid).collection("sites").document(siteId)
        .set(payload, SetOptions.merge()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveSubSite(
    userId: String,
    parentSiteId: String,
    existingId: String?,
    name: String,
    ekunAmount: Long,
    estimatedCost: String,
    gaavSite: String,
    yojanaLevel: String,
    yojanaName: String,
    workName: String,
    workDetail: String,
    tollPercent: Double,
    mistriName: String,
    workMode: String,
  ): Result<String> {
    var docPath = "users/$userId/sub_sites"
    return try {
      val uid = verifyMatchingUser(userId)
      val cleanName = name.trim().take(80)
      require(parentSiteId.isNotBlank()) { "Please select a valid main site." }
      require(cleanName.isNotEmpty()) { "Sub-site name cannot be empty." }
      val userRef = db.collection("users").document(uid)
      val parentSnapshot = userRef.collection("sites").document(parentSiteId).get().await()
      require(parentSnapshot.exists() && parentSnapshot.getBoolean("isDeleted") != true) {
        "Main site no longer exists."
      }
      val subSiteRef =
        if (!existingId.isNullOrBlank()) userRef.collection("sub_sites").document(existingId)
        else userRef.collection("sub_sites").document()
      docPath = subSiteRef.path

      val payload = mutableMapOf<String, Any>(
        "parentSiteId" to parentSiteId,
        "name" to cleanName,
        "ekunAmount" to ekunAmount.coerceIn(0L, 1_000_000_000L),
        "estimatedCost" to estimatedCost.trim().take(60),
        "gaavSite" to gaavSite.trim().take(120),
        "yojanaLevel" to yojanaLevel.trim().take(60),
        "yojanaName" to yojanaName.trim().take(120),
        "workName" to workName.trim().take(120),
        "workDetail" to workDetail.trim().take(120),
        "tollPercent" to tollPercent.coerceIn(0.0, 100.0),
        "mistriName" to mistriName.trim().take(80),
        "workMode" to workMode.trim().take(80),
        "isDeleted" to false,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (existingId.isNullOrBlank()) {
        payload["createdAt"] = FieldValue.serverTimestamp()
      }
      subSiteRef.set(payload, SetOptions.merge()).await()
      Result.success(subSiteRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addHisabEntry(
    userId: String,
    siteId: String,
    siteName: String,
    category: String,
    party: String,
    detail: String,
    quantity: Double?,
    unit: String,
    note: String,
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
      val cleanUnit = unit.trim().take(40)
      val cleanNote = note.trim().take(160)
      val cleanMode = normalizePaymentMode(paymentMode)
      val boundedPaid = paidAmount.coerceIn(0L, 1_000_000_000L)
      val hasReceipt = receiptImageBase64.isNotBlank()
      val safeMillis = entryTimeMillis.coerceAtMost(System.currentTimeMillis())
      val cleanSubSiteId = subSiteId?.trim()?.takeIf { it.isNotEmpty() }
      val cleanSubSiteName = subSiteName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }

      require(cleanSiteId.isNotEmpty()) { "Please select a valid site." }
      require(cleanCategory.isNotEmpty()) { "Pehle Category / Kaam chunein." }
      require(boundedPaid > 0L) { "Kitna Diya \u20B90 se zyada hona chahiye." }

      val userRef = db.collection("users").document(uid)
      val entryRef = userRef.collection("entries").document()
      docPath = entryRef.path

      val payload = mutableMapOf<String, Any?>(
        "siteId" to cleanSiteId,
        "siteName" to cleanSiteName,
        "category" to cleanCategory,
        "party" to cleanParty,
        "detail" to cleanDetail,
        "quantity" to quantity?.takeIf { it > 0.0 },
        "unit" to if (quantity != null && quantity > 0.0) cleanUnit else "",
        "note" to cleanNote,
        "entryType" to "PAYMENT",
        "billAmount" to 0L,
        "paidAmount" to boundedPaid,
        "paymentMode" to cleanMode,
        "hasReceipt" to hasReceipt,
        "entryTimeMillis" to safeMillis,
        "subSiteId" to cleanSubSiteId,
        "subSiteName" to cleanSubSiteName,
        "isDeleted" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      val batch = db.batch()
      batch.set(entryRef, payload, SetOptions.merge())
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
          SetOptions.merge(),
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
    quantity: Double?,
    unit: String,
    note: String,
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
      val cleanUnit = unit.trim().take(40)
      val cleanNote = note.trim().take(160)
      val cleanMode = normalizePaymentMode(paymentMode)
      val boundedPaid = paidAmount.coerceIn(0L, 1_000_000_000L)
      require(cleanCategory.isNotEmpty()) { "Category is required." }
      require(boundedPaid > 0L) { "Kitna Diya \u20B90 se zyada hona chahiye." }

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

      val updateFields = mutableMapOf<String, Any?>(
        "category" to cleanCategory,
        "party" to cleanParty,
        "detail" to cleanDetail,
        "quantity" to quantity?.takeIf { it > 0.0 },
        "unit" to if (quantity != null && quantity > 0.0) cleanUnit else "",
        "note" to cleanNote,
        "entryType" to "PAYMENT",
        "billAmount" to 0L,
        "paidAmount" to boundedPaid,
        "paymentMode" to cleanMode,
        "hasReceipt" to finalHasReceipt,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (removeReceipt && existing.receiptImageBase64.isNotBlank()) {
        updateFields["receiptImageBase64"] = ""
      }

      val batch = db.batch()
      batch.set(entryRef, updateFields, SetOptions.merge())
      when {
        removeReceipt -> batch.delete(receiptRef)
        !newReceiptBase64.isNullOrBlank() -> {
          batch.set(
            receiptRef,
            mapOf(
              "entryId" to existing.id,
              "imageBase64" to newReceiptBase64,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
          )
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
          mapOf("isDeleted" to true, "deletedAt" to System.currentTimeMillis(), "deletedBy" to uid)
        } else {
          mapOf("isDeleted" to false, "deletedAt" to null, "deletedBy" to null)
        }
      ref.set(fields, SetOptions.merge()).await()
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
}