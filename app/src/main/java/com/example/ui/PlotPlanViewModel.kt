package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.friendlyFirestoreMessage
import com.example.data.AdminNotification
import com.example.data.AiChatMessage
import com.example.data.AppConstants
import com.example.data.BlockCategory
import com.example.data.CheckoutItem
import com.example.data.EnergyLevel
import com.example.data.FriendLink
import com.example.data.GeminiAiRepository
import com.example.data.OrderStatus
import com.example.data.PaymentConfig
import com.example.data.PaymentOrder
import com.example.data.PlanTier
import com.example.data.PlotPlanRepository
import com.example.data.PublicProfile
import com.example.data.ScheduleBlock
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "PlotPlanVM"
private const val STOP_TIMEOUT_MS = 5000L

class PlotPlanViewModel(
    private val repository: PlotPlanRepository,
    private val aiRepository: GeminiAiRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val isCreatorAdmin: Boolean
) : ViewModel() {

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emitUnwrappedError("profile", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val scheduleBlocks: StateFlow<UiState<List<ScheduleBlock>>> = repository.observeScheduleBlocks(currentUserId)
        .map<List<ScheduleBlock>, UiState<List<ScheduleBlock>>> { UiState.Success(it) }
        .catch { emitUnwrappedError("schedule", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val paymentConfig: StateFlow<PaymentConfig> = repository.observePaymentConfig()
        .catch { error ->
            unwrapFirestoreOrRethrow("paymentConfig", error)
            emit(PaymentConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PaymentConfig())

    val myOrders: StateFlow<UiState<List<PaymentOrder>>> = repository.observeMyOrders(currentUserId)
        .map<List<PaymentOrder>, UiState<List<PaymentOrder>>> { UiState.Success(it) }
        .catch { emitUnwrappedError("myOrders", it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val friends: StateFlow<List<PublicProfile>> = combine(
        repository.observeFriendLinks(currentUserId).catch {
            unwrapFirestoreOrRethrow("friends", it)
            emit(emptyList<FriendLink>())
        },
        repository.observePublicProfiles().catch {
            unwrapFirestoreOrRethrow("publicProfiles", it)
            emit(emptyList<PublicProfile>())
        }
    ) { links, allPublic ->
        val ids = links.map { it.friendUid }.toSet()
        allPublic.filter { it.userId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val communityProfiles: StateFlow<List<PublicProfile>> = repository.observePublicProfiles()
        .catch {
            unwrapFirestoreOrRethrow("community", it)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminOrders: StateFlow<List<PaymentOrder>> = repository.observeAllOrdersForAdmin()
        .catch {
            unwrapFirestoreOrRethrow("adminOrders", it)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminNotifications: StateFlow<List<AdminNotification>> = repository.observeAdminNotifications()
        .catch {
            unwrapFirestoreOrRethrow("adminNotifications", it)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _isAiPlotting = MutableStateFlow(false)
    val isAiPlotting: StateFlow<Boolean> = _isAiPlotting.asStateFlow()

    private val _aiStrategySummary = MutableStateFlow<String?>(null)
    val aiStrategySummary: StateFlow<String?> = _aiStrategySummary.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = "Hey! I'm your PlotPlan AI Coach. Tell me what threw off your day or paste your classes & goals — I'll plot realistic blocks with zero guilt."
            )
        )
    )
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    private var seenNotifIds = mutableSetOf<String>()
    private var notifInitialized = false

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserName, currentUserEmail)
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun consumeMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun showError(msg: String) {
        _errorMessage.value = msg
    }

    fun showStatus(msg: String) {
        _statusMessage.value = msg
    }

    /**
     * Returns newly arrived unread notifications since the last check so the UI
     * can trigger a local Android notification for the Creator Admin.
     */
    fun popNewUnreadNotifications(current: List<AdminNotification>): List<AdminNotification> {
        if (!isCreatorAdmin) return emptyList()
        if (!notifInitialized) {
            notifInitialized = true
            seenNotifIds.addAll(current.map { it.id })
            return emptyList()
        }
        val fresh = current.filter { !it.read && it.id !in seenNotifIds }
        seenNotifIds.addAll(fresh.map { it.id })
        return fresh
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<UiState<T>>.emitUnwrappedError(
        label: String,
        error: Throwable
    ) {
        val fsError = unwrapFirestoreOrRethrow(label, error)
        emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error)))
    }

    private fun unwrapFirestoreOrRethrow(label: String, error: Throwable): FirebaseFirestoreException? {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error on $label", fsError ?: error)
        return fsError
    }

    private fun currentTimeString(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    // --- SCHEDULE ACTIONS ---
    fun setEnergyLevel(energy: EnergyLevel) {
        viewModelScope.launch {
            repository.updateEnergyLevel(energy)
                .onSuccess { _statusMessage.value = "Adapted workload for ${energy.label} energy." }
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun saveContextSetup(fixedHours: String, dailyGoals: String, energy: EnergyLevel, autoPlotNow: Boolean) {
        viewModelScope.launch {
            repository.updateContextSetup(fixedHours, dailyGoals, energy)
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
            if (autoPlotNow) {
                runLiveAiPlot(fixedHours, dailyGoals, energy)
            } else {
                _statusMessage.value = "Routine saved! Tap Live AI Plot anytime."
            }
        }
    }

    fun runLiveAiPlot(
        overrideFixed: String? = null,
        overrideGoals: String? = null,
        overrideEnergy: EnergyLevel? = null
    ) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val fixed = overrideFixed ?: profile?.fixedHoursText.orEmpty()
        val goals = overrideGoals ?: profile?.dailyGoalsText.orEmpty()
        val energy = overrideEnergy ?: EnergyLevel.fromRaw(profile?.energyLevel)
        val existing = (scheduleBlocks.value as? UiState.Success)?.data.orEmpty()
        val completedToKeep = existing.filter { it.completed }

        viewModelScope.launch {
            _isAiPlotting.value = true
            try {
                val (summary, drafts) = aiRepository.generateDailyPlot(
                    fixedHours = fixed,
                    dailyGoals = goals,
                    energy = energy,
                    currentTimeHhMm = currentTimeString()
                )
                repository.replaceAiGeneratedBlocks(drafts, completedToKeep)
                    .onSuccess {
                        _aiStrategySummary.value = summary
                        _statusMessage.value = "Live AI Plot ready (${drafts.size} blocks)."
                        syncCountsAfterChange()
                    }
                    .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI plot timed out", e)
                _errorMessage.value = "AI plotting timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI plot failed", e)
                _errorMessage.value = e.localizedMessage ?: "AI plot failed. Check network and retry."
            } finally {
                _isAiPlotting.value = false
            }
        }
    }

    fun autoRescheduleLateBlocks(delayMinutes: Int = 25) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val energy = EnergyLevel.fromRaw(profile?.energyLevel)
        val existing = (scheduleBlocks.value as? UiState.Success)?.data.orEmpty()
        val incomplete = existing.filter { !it.completed }
        if (incomplete.isEmpty()) {
            _statusMessage.value = "Nothing left to reschedule — you're all caught up!"
            return
        }
        val keep = existing.filter { it.completed }

        viewModelScope.launch {
            _isAiPlotting.value = true
            try {
                val (summary, drafts) = aiRepository.rescheduleRemaining(
                    currentTimeHhMm = currentTimeString(),
                    delayMinutes = delayMinutes,
                    energy = energy,
                    incompleteBlocks = incomplete
                )
                repository.replaceAiGeneratedBlocks(drafts, keep)
                    .onSuccess {
                        _aiStrategySummary.value = summary
                        _statusMessage.value = "Rescheduled smoothly — zero guilt."
                        syncCountsAfterChange()
                    }
                    .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Auto-reschedule timed out", e)
                _errorMessage.value = "Auto-reschedule timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Auto-reschedule failed", e)
                _errorMessage.value = e.localizedMessage ?: "Rescheduling failed."
            } finally {
                _isAiPlotting.value = false
            }
        }
    }

    fun addManualBlock(
        title: String,
        startTime: String,
        endTime: String,
        category: BlockCategory,
        energy: EnergyLevel,
        notes: String
    ) {
        val currentSize = ((scheduleBlocks.value as? UiState.Success)?.data?.size ?: 0).toLong()
        viewModelScope.launch {
            repository.addBlock(
                title = title,
                startTime = startTime,
                endTime = endTime,
                category = category,
                energyTag = energy,
                notes = notes,
                aiGenerated = false,
                orderIndex = currentSize
            ).onSuccess {
                _statusMessage.value = "Block added."
                syncCountsAfterChange()
            }.onFailure {
                _errorMessage.value = friendlyFirestoreMessage(it)
            }
        }
    }

    fun toggleBlock(block: ScheduleBlock) {
        viewModelScope.launch {
            repository.toggleBlockCompleted(block.id, !block.completed)
                .onSuccess { syncCountsAfterChange() }
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun deleteBlock(blockId: String) {
        viewModelScope.launch {
            repository.deleteBlock(blockId)
                .onSuccess { syncCountsAfterChange() }
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    private fun syncCountsAfterChange() {
        viewModelScope.launch {
            val list = (scheduleBlocks.value as? UiState.Success)?.data ?: return@launch
            repository.syncProgressCounts(
                completedToday = list.count { it.completed }.toLong(),
                totalToday = list.size.toLong()
            )
        }
    }

    // --- AI CHAT ---
    fun sendChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _isChatSending.value) return

        val profile = (userProfile.value as? UiState.Success)?.data
        val activeTier = PlanTier.fromRaw(profile?.activeTier)
        val blocks = (scheduleBlocks.value as? UiState.Success)?.data.orEmpty()
        val contextSummary = "${blocks.count { it.completed }}/${blocks.size} done, energy=${profile?.energyLevel ?: "MEDIUM"}"
        val priorHistory = _chatMessages.value

        val userMsg = AiChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = clean)
        val placeholderId = UUID.randomUUID().toString()
        val placeholder = AiChatMessage(id = placeholderId, isUser = false, text = "", isStreaming = true)

        _chatMessages.value = priorHistory + userMsg + placeholder
        _isChatSending.value = true

        viewModelScope.launch {
            try {
                val finalReply = aiRepository.streamChatReply(
                    history = priorHistory,
                    userMessage = clean,
                    activeTier = activeTier,
                    contextSummary = contextSummary,
                    onDelta = { partial ->
                        _chatMessages.value = _chatMessages.value.map { msg ->
                            if (msg.id == placeholderId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                )
                if (finalReply.isBlank()) {
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == placeholderId) {
                            msg.copy(text = "I didn't receive a response. Please try again.", isStreaming = false)
                        } else msg
                    }
                } else {
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == placeholderId) msg.copy(text = finalReply, isStreaming = false) else msg
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == placeholderId) {
                        msg.copy(text = "Response timed out. Please try again.", isStreaming = false)
                    } else msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == placeholderId) {
                        msg.copy(
                            text = "Could not reach PlotPlan AI: ${e.localizedMessage ?: "Unknown error"}",
                            isStreaming = false
                        )
                    } else msg
                }
            } finally {
                _isChatSending.value = false
            }
        }
    }

    // --- ORDERS & UPI CHECKOUT ---
    fun submitOrder(
        item: CheckoutItem,
        utrReference: String,
        screenshotBase64: String,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        shippingPincode: String,
        onSuccess: () -> Unit
    ) {
        val cfg = paymentConfig.value
        val profile = (userProfile.value as? UiState.Success)?.data
        val buyerName = profile?.displayName ?: currentUserName
        viewModelScope.launch {
            _isSubmittingOrder.value = true
            try {
                repository.submitPaymentOrder(
                    item = item,
                    buyerName = buyerName,
                    buyerEmail = currentUserEmail,
                    upiPhoneUsed = cfg.upiPhone.ifBlank { AppConstants.DEFAULT_UPI_PHONE },
                    utrReference = utrReference,
                    screenshotBase64 = screenshotBase64,
                    shippingName = shippingName,
                    shippingPhone = shippingPhone,
                    shippingAddress = shippingAddress,
                    shippingPincode = shippingPincode,
                    deliveryEtaText = cfg.irlDeliveryText
                ).onSuccess {
                    _statusMessage.value = if (item.itemType == "IRL_PLANNER") {
                        "Order placed! Verification pending. Delivery in 7–10 days after confirmation."
                    } else {
                        "Payment screenshot uploaded! Creator will verify and activate ${item.itemName}."
                    }
                    onSuccess()
                }.onFailure {
                    _errorMessage.value = it.message ?: friendlyFirestoreMessage(it)
                }
            } finally {
                _isSubmittingOrder.value = false
            }
        }
    }

    // --- IRL CODE & PROFILE ---
    fun linkIrlNotebookCode(code: String) {
        if (code.trim().length < 3) {
            _errorMessage.value = "Enter a valid notebook sync code (min 3 characters)."
            return
        }
        viewModelScope.launch {
            repository.updateIrlNotebookCode(code)
                .onSuccess { _statusMessage.value = "IRL Notebook synced: ${code.trim().uppercase()}" }
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, selectedTheme: String) {
        viewModelScope.launch {
            repository.updateProfileDetails(displayName, handle, bio, selectedTheme)
                .onSuccess { _statusMessage.value = "Profile saved." }
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    // --- FRIENDS ---
    fun addFriend(handle: String) {
        viewModelScope.launch {
            repository.addFriendByHandle(handle)
                .onSuccess { _statusMessage.value = "Added @${it.handle} to your streak circle!" }
                .onFailure { _errorMessage.value = it.message ?: friendlyFirestoreMessage(it) }
        }
    }

    fun removeFriend(friendUid: String) {
        viewModelScope.launch {
            repository.removeFriend(friendUid)
                .onSuccess { _statusMessage.value = "Friend removed." }
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    // --- CREATOR ADMIN ACTIONS ---
    fun savePaymentConfig(
        upiPhone: String,
        upiId: String,
        merchantName: String,
        qrImageBase64: String,
        irlDeliveryText: String
    ) {
        viewModelScope.launch {
            repository.updatePaymentConfig(upiPhone, upiId, merchantName, qrImageBase64, irlDeliveryText)
                .onSuccess { _statusMessage.value = "Payment QR & UPI phone updated live for all buyers." }
                .onFailure { _errorMessage.value = it.message ?: friendlyFirestoreMessage(it) }
        }
    }

    fun updateOrderStatus(order: PaymentOrder, status: OrderStatus, note: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(order, status, note)
                .onSuccess { _statusMessage.value = "Order updated to ${status.label}." }
                .onFailure { _errorMessage.value = friendlyFirestoreMessage(it) }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }
}
