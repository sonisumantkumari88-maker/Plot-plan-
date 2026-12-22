package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class PlotPlanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(AppConstants.CREATOR_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun sanitizeHandle(raw: String, fallbackUid: String): String {
        val cleaned = raw.lowercase()
            .replace("@", "")
            .replace(Regex("[^a-z0-9_.]"), "")
            .take(24)
        return if (cleaned.length >= 2) cleaned else "user_${fallbackUid.take(6).lowercase()}"
    }

    // --- BOOTSTRAP USER PROFILE & PUBLIC CARD ---
    suspend fun ensureUserProfile(displayName: String?, email: String?): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snapshot = userRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName?.trim()?.take(50).takeUnless { it.isNullOrBlank() } ?: "Student"
                val baseHandle = sanitizeHandle(email?.substringBefore("@") ?: safeName, uid)
                val profileMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to baseHandle,
                    "bio" to "Plotting smart daily wins.",
                    "activeTier" to PlanTier.FREE.code,
                    "selectedTheme" to "EMERALD_CYBER",
                    "streakDays" to 1L,
                    "level" to 1L,
                    "completedToday" to 0L,
                    "totalToday" to 0L,
                    "energyLevel" to EnergyLevel.MEDIUM.code,
                    "fixedHoursText" to "",
                    "dailyGoalsText" to "",
                    "irlNotebookCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profileMap).await()

                val publicRef = db.collection("publicProfiles").document(uid)
                publicRef.set(
                    mapOf(
                        "userId" to uid,
                        "handle" to baseHandle,
                        "displayName" to safeName,
                        "bio" to "Plotting smart daily wins.",
                        "activeTier" to PlanTier.FREE.code,
                        "selectedTheme" to "EMERALD_CYBER",
                        "streakDays" to 1L,
                        "level" to 1L,
                        "completedToday" to 0L,
                        "totalToday" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                // Ensure public profile exists too
                val publicRef = db.collection("publicProfiles").document(uid)
                val pubSnap = publicRef.get().await()
                if (!pubSnap.exists()) {
                    val existing = snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserProfile(userId = uid)
                    publicRef.set(
                        mapOf(
                            "userId" to uid,
                            "handle" to sanitizeHandle(existing.handle, uid),
                            "displayName" to existing.displayName.ifBlank { "Student" }.take(60),
                            "bio" to existing.bio.take(200),
                            "activeTier" to PlanTier.FREE.code,
                            "selectedTheme" to existing.selectedTheme,
                            "streakDays" to existing.streakDays,
                            "level" to existing.level,
                            "completedToday" to existing.completedToday,
                            "totalToday" to existing.totalToday,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- REALTIME OBSERVERS ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeScheduleBlocks(userId: String): Flow<List<ScheduleBlock>> = flow {
        val path = "users/$userId/blocks"
        emitAll(
            db.collection("users").document(userId).collection("blocks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ScheduleBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<ScheduleBlock> { it.startTime }.thenBy { it.orderIndex })
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePaymentConfig(): Flow<PaymentConfig> = flow {
        val path = "appConfig/payment"
        emitAll(
            db.collection("appConfig").document("payment")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PaymentConfig()
                    } else {
                        PaymentConfig()
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyOrders(userId: String): Flow<List<PaymentOrder>> = flow {
        val path = "paymentOrders"
        emitAll(
            db.collection("paymentOrders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriendLinks(userId: String): Flow<List<FriendLink>> = flow {
        val path = "users/$userId/friends"
        emitAll(
            db.collection("users").document(userId).collection("friends")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FriendLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val path = "publicProfiles"
        emitAll(
            db.collection("publicProfiles")
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.streakDays }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // Admin-only streams
    fun observeAllOrdersForAdmin(): Flow<List<PaymentOrder>> = flow {
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "paymentOrders"
        emitAll(
            db.collection("paymentOrders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdminNotifications(): Flow<List<AdminNotification>> = flow {
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "adminNotifications"
        emitAll(
            db.collection("adminNotifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AdminNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- SCHEDULE BLOCKS ---
    suspend fun addBlock(
        title: String,
        startTime: String,
        endTime: String,
        category: BlockCategory,
        energyTag: EnergyLevel,
        notes: String = "",
        aiGenerated: Boolean = false,
        orderIndex: Long = 0L
    ): Result<Unit> {
        var docPath = "users/unknown/blocks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotBlank()) { "Block title is required." }
            val ref = db.collection("users").document(uid).collection("blocks").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "startTime" to startTime.trim().take(10).ifBlank { "09:00" },
                "endTime" to endTime.trim().take(10).ifBlank { "10:00" },
                "category" to category.code,
                "energyTag" to energyTag.code,
                "completed" to false,
                "aiGenerated" to aiGenerated,
                "notes" to notes.trim().take(300),
                "orderIndex" to orderIndex.coerceIn(0L, 500L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun replaceAiGeneratedBlocks(
        newBlocks: List<GeneratedBlockDraft>,
        keepCompletedOrFixed: List<ScheduleBlock>
    ): Result<Unit> {
        var docPath = "users/unknown/blocks"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("blocks")
            docPath = colRef.path

            val existingSnap = colRef.get().await()
            val keepIds = keepCompletedOrFixed.map { it.id }.toSet()
            val batch = db.batch()
            existingSnap.documents.forEach { doc ->
                if (doc.id !in keepIds) {
                    batch.delete(doc.reference)
                }
            }
            newBlocks.take(18).forEachIndexed { idx, draft ->
                val ref = colRef.document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "title" to draft.title.trim().take(100).ifBlank { "Study Block" },
                        "startTime" to draft.startTime.trim().take(10).ifBlank { "09:00" },
                        "endTime" to draft.endTime.trim().take(10).ifBlank { "10:00" },
                        "category" to BlockCategory.fromRaw(draft.category).code,
                        "energyTag" to EnergyLevel.fromRaw(draft.energyTag).code,
                        "completed" to false,
                        "aiGenerated" to true,
                        "notes" to draft.notes.trim().take(300),
                        "orderIndex" to idx.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBlockCompleted(blockId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/unknown/blocks/$blockId"
        return try {
            val uid = requireUserId()
            require(blockId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("blocks").document(blockId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBlock(blockId: String): Result<Unit> {
        var docPath = "users/unknown/blocks/$blockId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocks").document(blockId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncProgressCounts(completedToday: Long, totalToday: Long): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeCompleted = completedToday.coerceIn(0L, 200L)
            val safeTotal = totalToday.coerceIn(0L, 200L)
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            batch.update(
                userRef,
                mapOf(
                    "completedToday" to safeCompleted,
                    "totalToday" to safeTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val pubRef = db.collection("publicProfiles").document(uid)
            batch.update(
                pubRef,
                mapOf(
                    "completedToday" to safeCompleted,
                    "totalToday" to safeTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- PROFILE & CONTEXT SETUP ---
    suspend fun updateEnergyLevel(energy: EnergyLevel): Result<Unit> =
        updateUserFields(mapOf("energyLevel" to energy.code))

    suspend fun updateContextSetup(fixedHours: String, dailyGoals: String, energy: EnergyLevel): Result<Unit> =
        updateUserFields(
            mapOf(
                "fixedHoursText" to fixedHours.trim().take(500),
                "dailyGoalsText" to dailyGoals.trim().take(600),
                "energyLevel" to energy.code
            )
        )

    suspend fun updateIrlNotebookCode(code: String): Result<Unit> =
        updateUserFields(mapOf("irlNotebookCode" to code.trim().uppercase().take(40)))

    suspend fun updateProfileDetails(
        displayName: String,
        handle: String,
        bio: String,
        selectedTheme: String
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().take(60).ifBlank { "Student" }
            val safeHandle = sanitizeHandle(handle, uid)
            val safeBio = bio.trim().take(200)
            val userRef = db.collection("users").document(uid)
            val pubRef = db.collection("publicProfiles").document(uid)
            docPath = userRef.path

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bio" to safeBio,
                    "selectedTheme" to selectedTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                pubRef,
                mapOf(
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bio" to safeBio,
                    "selectedTheme" to selectedTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun updateUserFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- FRIENDS ---
    suspend fun addFriendByHandle(handleQuery: String): Result<PublicProfile> {
        var docPath = "publicProfiles"
        return try {
            val uid = requireUserId()
            val cleaned = handleQuery.trim().lowercase().removePrefix("@")
            require(cleaned.length >= 2) { "Enter at least 2 characters of an @handle." }
            val querySnap = db.collection("publicProfiles")
                .whereEqualTo("handle", cleaned)
                .limit(1)
                .get()
                .await()
            val doc = querySnap.documents.firstOrNull()
                ?: return Result.failure(IllegalArgumentException("No student found with @$cleaned."))
            val profile = doc.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Unable to read profile."))
            if (profile.userId == uid) {
                return Result.failure(IllegalArgumentException("That's your own @handle!"))
            }
            val friendRef = db.collection("users").document(uid).collection("friends").document(profile.userId)
            docPath = friendRef.path
            friendRef.set(
                mapOf(
                    "userId" to uid,
                    "friendUid" to profile.userId,
                    "friendHandle" to profile.handle.take(30),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> {
        var docPath = "users/unknown/friends/$friendUid"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("friends").document(friendUid)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- PAYMENT ORDERS & CREATOR NOTIFICATIONS ---
    suspend fun submitPaymentOrder(
        item: CheckoutItem,
        buyerName: String,
        buyerEmail: String,
        upiPhoneUsed: String,
        utrReference: String,
        screenshotBase64: String,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        shippingPincode: String,
        deliveryEtaText: String
    ): Result<String> {
        var docPath = "paymentOrders"
        return try {
            val uid = requireUserId()
            require(screenshotBase64.length in 20..550_000) {
                "Please upload a valid payment screenshot before submitting."
            }
            if (item.itemType == "IRL_PLANNER") {
                require(shippingName.trim().length >= 2) { "Please enter recipient name." }
                require(shippingPhone.trim().length >= 8) { "Please enter a valid delivery phone number." }
                require(shippingAddress.trim().length >= 8) { "Please enter your full delivery address." }
                require(shippingPincode.trim().length >= 5) { "Please enter a valid pincode." }
            }

            val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val orderRef = db.collection("paymentOrders").document(orderId)
            val notifRef = db.collection("adminNotifications").document(notifId)
            docPath = orderRef.path

            val safeBuyerName = buyerName.trim().take(80).ifBlank { "Student" }
            val safeBuyerEmail = buyerEmail.trim().take(120).ifBlank { "student@plotplan.app" }
            val eta = if (item.itemType == "IRL_PLANNER") {
                deliveryEtaText.trim().take(120).ifBlank { AppConstants.DEFAULT_IRL_DELIVERY_TEXT }
            } else {
                "Tier activated after creator verifies screenshot."
            }

            val orderPayload = mapOf(
                "userId" to uid,
                "buyerName" to safeBuyerName,
                "buyerEmail" to safeBuyerEmail,
                "itemType" to item.itemType,
                "itemCode" to item.itemCode,
                "itemName" to item.itemName.take(80),
                "amountInr" to item.amountInr.toLong(),
                "upiPhoneUsed" to upiPhoneUsed.trim().take(20).ifBlank { AppConstants.DEFAULT_UPI_PHONE },
                "utrReference" to utrReference.trim().take(60),
                "screenshotBase64" to screenshotBase64,
                "shippingName" to shippingName.trim().take(80),
                "shippingPhone" to shippingPhone.trim().take(20),
                "shippingAddress" to shippingAddress.trim().take(300),
                "shippingPincode" to shippingPincode.trim().take(12),
                "status" to OrderStatus.PENDING_VERIFICATION.code,
                "deliveryEtaText" to eta,
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val notifTitle = if (item.itemType == "IRL_PLANNER") {
                "New IRL Planner Order (₹${item.amountInr})"
            } else {
                "New ${item.itemName} Upgrade (₹${item.amountInr})"
            }
            val notifMessage = if (item.itemType == "IRL_PLANNER") {
                "$safeBuyerName ordered the IRL Planner. Verify screenshot & confirm for 7-10 day delivery."
            } else {
                "$safeBuyerName submitted payment proof for ${item.itemName}."
            }

            val notifPayload = mapOf(
                "orderId" to orderId,
                "buyerUserId" to uid,
                "buyerName" to safeBuyerName,
                "itemType" to item.itemType,
                "title" to notifTitle.take(100),
                "message" to notifMessage.take(300),
                "amountInr" to item.amountInr.toLong(),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(orderRef, orderPayload)
            batch.set(notifRef, notifPayload)
            batch.commit().await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- CREATOR ADMIN ACTIONS ---
    suspend fun updatePaymentConfig(
        upiPhone: String,
        upiId: String,
        merchantName: String,
        qrImageBase64: String,
        irlDeliveryText: String
    ): Result<Unit> {
        var docPath = "appConfig/payment"
        return try {
            val uid = requireUserId()
            val cleanPhone = upiPhone.trim().take(20)
            require(cleanPhone.length >= 6) { "Enter a valid UPI phone number." }
            require(qrImageBase64.length <= 450_000) { "QR image is too large." }
            val ref = db.collection("appConfig").document("payment")
            docPath = ref.path
            ref.set(
                mapOf(
                    "upiPhone" to cleanPhone,
                    "upiId" to upiId.trim().take(100),
                    "merchantName" to merchantName.trim().take(60).ifBlank { AppConstants.DEFAULT_MERCHANT_NAME },
                    "qrImageBase64" to qrImageBase64,
                    "irlDeliveryText" to irlDeliveryText.trim().take(160).ifBlank { AppConstants.DEFAULT_IRL_DELIVERY_TEXT },
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        order: PaymentOrder,
        newStatus: OrderStatus,
        adminNote: String
    ): Result<Unit> {
        var docPath = "paymentOrders/${order.id}"
        return try {
            requireUserId()
            val orderRef = db.collection("paymentOrders").document(order.id)
            docPath = orderRef.path
            val etaText = when {
                order.itemType == "IRL_PLANNER" && newStatus == OrderStatus.CONFIRMED ->
                    "Order confirmed! Delivery in 7-10 days."
                order.itemType == "IRL_PLANNER" && newStatus == OrderStatus.DISPATCHED ->
                    "Dispatched! Arriving shortly."
                order.itemType == "IRL_PLANNER" && newStatus == OrderStatus.DELIVERED ->
                    "Delivered."
                newStatus == OrderStatus.CONFIRMED ->
                    "Payment verified! ${order.itemName} is now active."
                newStatus == OrderStatus.REJECTED ->
                    "Screenshot could not be verified. Please contact creator."
                else -> order.deliveryEtaText
            }

            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to newStatus.code,
                    "deliveryEtaText" to etaText.take(120),
                    "adminNote" to adminNote.trim().take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // When creator confirms a paid tier upgrade, grant that tier immediately!
            if (order.itemType == "TIER" && newStatus == OrderStatus.CONFIRMED) {
                val tier = PlanTier.fromRaw(order.itemCode).code
                val userRef = db.collection("users").document(order.userId)
                val pubRef = db.collection("publicProfiles").document(order.userId)
                batch.update(userRef, mapOf("activeTier" to tier, "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(pubRef, mapOf("activeTier" to tier, "updatedAt" to FieldValue.serverTimestamp()))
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

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        var docPath = "adminNotifications/$notifId"
        return try {
            requireUserId()
            val ref = db.collection("adminNotifications").document(notifId)
            docPath = ref.path
            ref.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
