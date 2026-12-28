package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiScanState
import com.example.data.model.CapturedChat
import com.example.data.model.ChatAnalysisResult
import com.example.data.model.ConnectedApp
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.ReminderCategory
import com.example.data.model.ReminderStatus
import com.example.data.model.UiState
import com.example.data.repository.ChatAiAnalyzer
import com.example.data.repository.FirestoreRepository
import com.example.service.NotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

class MainViewModel(
    private val repository: FirestoreRepository,
    private val aiAnalyzer: ChatAiAnalyzer = ChatAiAnalyzer()
) : ViewModel() {

    val remindersState: StateFlow<UiState<List<Reminder>>> = repository.observeReminders()
        .map<List<Reminder>, UiState<List<Reminder>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load reminders."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leadsState: StateFlow<UiState<List<Lead>>> = repository.observeLeads()
        .map<List<Lead>, UiState<List<Lead>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load leads."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val capturedChatsState: StateFlow<UiState<List<CapturedChat>>> = repository.observeCapturedChats()
        .map<List<CapturedChat>, UiState<List<CapturedChat>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load captured chats."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val connectedAppsState: StateFlow<UiState<List<ConnectedApp>>> = repository.observeConnectedApps()
        .map<List<ConnectedApp>, UiState<List<ConnectedApp>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load connected apps."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _aiScanState = MutableStateFlow<AiScanState>(AiScanState.Idle)
    val aiScanState: StateFlow<AiScanState> = _aiScanState.asStateFlow()

    private val _lastScannedText = MutableStateFlow("")
    val lastScannedText: StateFlow<String> = _lastScannedText.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _sharedChatDraft = MutableStateFlow<String?>(null)
    val sharedChatDraft: StateFlow<String?> = _sharedChatDraft.asStateFlow()

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun bootstrapWorkspace(context: Context) {
        viewModelScope.launch {
            repository.ensureUserProfileAndApps(context)
                .onFailure { _snackbarMessage.value = "Could not initialize profile: ${it.localizedMessage}" }
            val synced = repository.syncQueuedCaptures(context).getOrDefault(0)
            if (synced > 0) {
                _snackbarMessage.value = "Synced $synced new message${if (synced > 1) "s" else ""} from connected apps."
            }
        }
    }

    fun syncIncomingCaptures(context: Context) {
        viewModelScope.launch {
            val result = repository.syncQueuedCaptures(context)
            result.onSuccess { count ->
                if (count > 0) {
                    _snackbarMessage.value = "Synced $count captured message${if (count > 1) "s" else ""}."
                }
            }
        }
    }

    fun setSharedChatDraft(text: String) {
        if (text.isNotBlank()) {
            _sharedChatDraft.value = text
        }
    }

    fun clearSharedChatDraft() {
        _sharedChatDraft.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun notifyMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun resetAiScan() {
        _aiScanState.value = AiScanState.Idle
    }

    fun analyzeChat(
        senderHint: String,
        sourceApp: String,
        chatText: String,
        sourceChatId: String? = null
    ) {
        if (chatText.isBlank()) {
            _aiScanState.value = AiScanState.Error("Please paste or select a chat message first.")
            return
        }
        viewModelScope.launch {
            _lastScannedText.value = chatText
            _aiScanState.value = AiScanState.Analyzing
            try {
                val result = aiAnalyzer.analyzeChat(
                    senderHint = senderHint.trim(),
                    sourceApp = sourceApp.trim().ifBlank { "WhatsApp" },
                    chatText = chatText.trim()
                )
                _aiScanState.value = AiScanState.ResultReady(result, sourceChatId)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _aiScanState.value = AiScanState.Error("AI analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _aiScanState.value = AiScanState.Error(
                    e.localizedMessage ?: "Failed to analyze chat. Check your connection and try again."
                )
            }
        }
    }

    fun saveAiAnalysis(
        context: Context,
        result: ChatAnalysisResult,
        sourceChatId: String?
    ) {
        viewModelScope.launch {
            repository.saveAnalysisBundle(result, sourceChatId, _lastScannedText.value)
                .onSuccess { createdReminders ->
                    createdReminders.forEach { rem ->
                        NotificationHelper.scheduleReminderAlarm(context, rem)
                    }
                    _aiScanState.value = AiScanState.Idle
                    _snackbarMessage.value =
                        "Saved lead '${result.clientName}' and scheduled ${createdReminders.size} reminder${if (createdReminders.size == 1) "" else "s"}!"
                }
                .onFailure {
                    _snackbarMessage.value = "Failed to save analysis: ${it.localizedMessage}"
                }
        }
    }

    fun addManualReminder(
        context: Context,
        clientName: String,
        title: String,
        notes: String,
        category: ReminderCategory,
        priority: PriorityLevel,
        sourceApp: String,
        dueAtMillis: Long,
        amountLabel: String
    ) {
        viewModelScope.launch {
            val reminder = Reminder(
                clientName = clientName,
                title = title,
                notes = notes,
                category = category.name,
                priority = priority.name,
                status = ReminderStatus.PENDING.name,
                sourceApp = sourceApp,
                dueAtMillis = dueAtMillis,
                amountLabel = amountLabel
            )
            repository.addReminder(reminder)
                .onSuccess { saved ->
                    NotificationHelper.scheduleReminderAlarm(context, saved)
                    _snackbarMessage.value = "Reminder set for ${saved.clientName}"
                }
                .onFailure {
                    _snackbarMessage.value = "Could not save reminder: ${it.localizedMessage}"
                }
        }
    }

    fun toggleReminderDone(context: Context, reminder: Reminder) {
        val nextDone = reminder.statusEnum != ReminderStatus.DONE
        viewModelScope.launch {
            repository.toggleReminderDone(reminder.id, nextDone)
                .onSuccess {
                    if (nextDone) {
                        NotificationHelper.cancelReminderAlarm(context, reminder.id)
                        _snackbarMessage.value = "Marked '${reminder.title}' done"
                    } else {
                        NotificationHelper.scheduleReminderAlarm(context, reminder)
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Failed to update reminder: ${it.localizedMessage}"
                }
        }
    }

    fun deleteReminder(context: Context, reminder: Reminder) {
        viewModelScope.launch {
            repository.deleteReminder(reminder.id)
                .onSuccess {
                    NotificationHelper.cancelReminderAlarm(context, reminder.id)
                    _snackbarMessage.value = "Reminder deleted"
                }
                .onFailure {
                    _snackbarMessage.value = "Failed to delete reminder: ${it.localizedMessage}"
                }
        }
    }

    fun addManualLead(
        name: String,
        phone: String,
        sourceApp: String,
        projectSummary: String,
        priority: PriorityLevel,
        score: Int,
        stage: LeadStage,
        pendingAction: String,
        dealValue: String
    ) {
        viewModelScope.launch {
            val lead = Lead(
                name = name,
                phone = phone,
                sourceApp = sourceApp,
                projectSummary = projectSummary,
                priority = priority.name,
                potentialScore = score.toLong(),
                stage = stage.name,
                pendingAction = pendingAction,
                dealValueLabel = dealValue,
                nextFollowUpMillis = System.currentTimeMillis() + 86_400_000L
            )
            repository.addLead(lead)
                .onSuccess { _snackbarMessage.value = "Lead '${lead.name}' added" }
                .onFailure { _snackbarMessage.value = "Could not add lead: ${it.localizedMessage}" }
        }
    }

    fun updateLeadStage(lead: Lead, newStage: LeadStage, newPriority: PriorityLevel = lead.priorityEnum) {
        viewModelScope.launch {
            repository.updateLeadStageAndPriority(lead.id, newStage, newPriority)
                .onSuccess { _snackbarMessage.value = "${lead.name} moved to ${newStage.label}" }
                .onFailure { _snackbarMessage.value = "Could not update lead: ${it.localizedMessage}" }
        }
    }

    fun deleteLead(lead: Lead) {
        viewModelScope.launch {
            repository.deleteLead(lead.id)
                .onSuccess { _snackbarMessage.value = "Lead removed" }
                .onFailure { _snackbarMessage.value = "Could not delete lead: ${it.localizedMessage}" }
        }
    }

    fun deleteCapturedChat(chat: CapturedChat) {
        viewModelScope.launch {
            repository.deleteCapturedChat(chat.id)
                .onFailure { _snackbarMessage.value = "Could not delete message: ${it.localizedMessage}" }
        }
    }

    fun toggleConnectedApp(
        context: Context,
        app: ConnectedApp,
        enabled: Boolean,
        allApps: List<ConnectedApp>
    ) {
        viewModelScope.launch {
            repository.toggleConnectedApp(context, app, enabled, allApps)
                .onSuccess {
                    _snackbarMessage.value = "${app.displayName} ${if (enabled) "connected" else "paused"}"
                }
                .onFailure {
                    _snackbarMessage.value = "Could not update ${app.displayName}: ${it.localizedMessage}"
                }
        }
    }
}
