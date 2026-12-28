package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.CapturePrefsStore
import com.example.data.model.CapturedChat
import com.example.data.model.ChatAnalysisResult
import com.example.data.model.ConnectedApp
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.ReminderStatus
import com.example.data.model.SUPPORTED_MESSAGING_APPS
import com.google.firebase.Firebase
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

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    suspend fun ensureUserProfileAndApps(context: Context): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val profilePath = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val displayName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Freelancer").take(100)
                val email = auth.currentUser?.email?.take(160)
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "defaultCurrency" to "USD",
                    "dailyDigestHour" to 9L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDoc(uid).set(payload).await()
            }

            val appsSnap = userDoc(uid).collection("connectedApps").get().await()
            if (appsSnap.isEmpty) {
                val batch = db.batch()
                SUPPORTED_MESSAGING_APPS.forEach { spec ->
                    val docRef = userDoc(uid).collection("connectedApps").document(spec.packageName)
                    val appMap = mapOf(
                        "userId" to uid,
                        "packageName" to spec.packageName,
                        "displayName" to spec.displayName,
                        "enabled" to spec.defaultEnabled,
                        "category" to spec.category,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, appMap)
                }
                batch.commit().await()
                CapturePrefsStore.setEnabledPackages(
                    context,
                    SUPPORTED_MESSAGING_APPS.filter { it.defaultEnabled }.map { it.packageName }.toSet()
                )
            } else {
                val enabled = appsSnap.documents.mapNotNull { doc ->
                    val isOn = doc.getBoolean("enabled") ?: false
                    val pkg = doc.getString("packageName")
                    if (isOn && !pkg.isNullOrBlank()) pkg else null
                }.toSet()
                CapturePrefsStore.setEnabledPackages(context, enabled)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    /**
     * Syncs any notifications captured in the background by FRNotificationListenerService into Firestore.
     */
    suspend fun syncQueuedCaptures(context: Context): Result<Int> {
        val queued = CapturePrefsStore.getQueuedCaptures(context)
        if (queued.isEmpty()) return Result.success(0)
        val uid = auth.currentUser?.uid ?: return Result.success(0)
        val path = "users/$uid/capturedChats"
        return try {
            val batch = db.batch()
            queued.forEach { item ->
                val ref = userDoc(uid).collection("capturedChats").document()
                val payload = mapOf(
                    "userId" to uid,
                    "senderName" to item.senderName.ifBlank { "Unknown" }.take(100),
                    "sourceApp" to item.appDisplayName.ifBlank { "WhatsApp" }.take(60),
                    "messageText" to item.messageText.take(4000),
                    "capturedAtMillis" to item.capturedAtMillis,
                    "analyzed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload)
            }
            batch.commit().await()
            CapturePrefsStore.clearQueuedCaptures(context)
            Result.success(queued.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeReminders(): Flow<List<Reminder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/reminders"
        emitAll(
            userDoc(uid).collection("reminders")
                .orderBy("dueAtMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Reminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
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

    fun observeLeads(): Flow<List<Lead>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/leads"
        emitAll(
            userDoc(uid).collection("leads")
                .orderBy("potentialScore", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Lead::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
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

    fun observeCapturedChats(): Flow<List<CapturedChat>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/capturedChats"
        emitAll(
            userDoc(uid).collection("capturedChats")
                .orderBy("capturedAtMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CapturedChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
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

    fun observeConnectedApps(): Flow<List<ConnectedApp>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/connectedApps"
        emitAll(
            userDoc(uid).collection("connectedApps")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ConnectedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.enabled }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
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

    suspend fun addReminder(reminder: Reminder): Result<Reminder> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders"
        return try {
            val uid = requireUserId()
            require(reminder.clientName.isNotBlank()) { "Client name is required" }
            require(reminder.title.isNotBlank()) { "Reminder title is required" }
            val ref = userDoc(uid).collection("reminders").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "clientName" to reminder.clientName.trim().take(100),
                "title" to reminder.title.trim().take(160),
                "notes" to reminder.notes.trim().take(1200).ifBlank { null },
                "category" to reminder.categoryEnum.name,
                "priority" to reminder.priorityEnum.name,
                "status" to reminder.statusEnum.name,
                "sourceApp" to reminder.sourceApp.trim().ifBlank { "Manual" }.take(60),
                "dueAtMillis" to reminder.dueAtMillis.coerceAtLeast(0L),
                "amountLabel" to reminder.amountLabel.trim().take(40).ifBlank { null },
                "leadId" to reminder.leadId.trim().take(128).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(reminder.copy(id = ref.id, userId = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderDone(reminderId: String, done: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document(reminderId)
            docPath = ref.path
            val newStatus = if (done) ReminderStatus.DONE.name else ReminderStatus.PENDING.name
            ref.update(
                mapOf(
                    "status" to newStatus,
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

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document(reminderId)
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

    suspend fun addLead(lead: Lead): Result<Lead> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leads"
        return try {
            val uid = requireUserId()
            require(lead.name.isNotBlank()) { "Lead name is required" }
            val ref = userDoc(uid).collection("leads").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "name" to lead.name.trim().take(100),
                "phone" to lead.phone.trim().take(40).ifBlank { null },
                "sourceApp" to lead.sourceApp.trim().ifBlank { "WhatsApp" }.take(60),
                "projectSummary" to lead.projectSummary.trim().take(600).ifBlank { null },
                "priority" to lead.priorityEnum.name,
                "potentialScore" to lead.potentialScore.coerceIn(0L, 100L),
                "stage" to lead.stageEnum.name,
                "pendingAction" to lead.pendingAction.trim().take(240).ifBlank { null },
                "suggestedReply" to lead.suggestedReply.trim().take(800).ifBlank { null },
                "lastMessageSnippet" to lead.lastMessageSnippet.trim().take(600).ifBlank { null },
                "dealValueLabel" to lead.dealValueLabel.trim().take(40).ifBlank { null },
                "nextFollowUpMillis" to lead.nextFollowUpMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(lead.copy(id = ref.id, userId = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLeadStageAndPriority(
        leadId: String,
        stage: LeadStage,
        priority: PriorityLevel
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leads/$leadId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("leads").document(leadId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "stage" to stage.name,
                    "priority" to priority.name,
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

    suspend fun deleteLead(leadId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/leads/$leadId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("leads").document(leadId)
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

    suspend fun addCapturedChat(senderName: String, sourceApp: String, messageText: String): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/capturedChats"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("capturedChats").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "senderName" to senderName.ifBlank { "Client" }.take(100),
                "sourceApp" to sourceApp.ifBlank { "WhatsApp" }.take(60),
                "messageText" to messageText.take(4000),
                "capturedAtMillis" to System.currentTimeMillis(),
                "analyzed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCapturedChat(chatId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/capturedChats/$chatId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("capturedChats").document(chatId)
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

    suspend fun saveAnalysisBundle(
        analysis: ChatAnalysisResult,
        sourceChatId: String?,
        rawMessageSnippet: String
    ): Result<List<Reminder>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val now = System.currentTimeMillis()
            val firstDueHours = analysis.detectedReminders.minOfOrNull { it.dueInHours } ?: 4
            val leadRef = userDoc(uid).collection("leads").document()

            val batch = db.batch()
            val leadPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "name" to analysis.clientName.ifBlank { "New Lead" }.take(100),
                "sourceApp" to analysis.sourceApp.ifBlank { "WhatsApp" }.take(60),
                "projectSummary" to analysis.projectSummary.take(600).ifBlank { null },
                "priority" to analysis.priority.name,
                "potentialScore" to analysis.potentialScore.coerceIn(0, 100).toLong(),
                "stage" to analysis.stage.name,
                "pendingAction" to analysis.pendingActionSummary.take(240).ifBlank { null },
                "suggestedReply" to analysis.suggestedReply.take(800).ifBlank { null },
                "lastMessageSnippet" to rawMessageSnippet.take(600).ifBlank { null },
                "dealValueLabel" to analysis.dealValueLabel.take(40).ifBlank { null },
                "nextFollowUpMillis" to (now + firstDueHours.coerceAtLeast(1) * 3_600_000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(leadRef, leadPayload)

            val createdReminders = mutableListOf<Reminder>()
            analysis.detectedReminders.forEach { det ->
                val remRef = userDoc(uid).collection("reminders").document()
                val dueAt = now + det.dueInHours.coerceAtLeast(1) * 3_600_000L
                val remPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "clientName" to analysis.clientName.ifBlank { "Client" }.take(100),
                    "title" to det.title.ifBlank { "Follow up" }.take(160),
                    "notes" to det.reason.take(1200).ifBlank { null },
                    "category" to det.category.name,
                    "priority" to det.priority.name,
                    "status" to ReminderStatus.PENDING.name,
                    "sourceApp" to analysis.sourceApp.ifBlank { "WhatsApp" }.take(60),
                    "dueAtMillis" to dueAt,
                    "amountLabel" to det.amountLabel.take(40).ifBlank { null },
                    "leadId" to leadRef.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(remRef, remPayload)
                createdReminders.add(
                    Reminder(
                        id = remRef.id,
                        userId = uid,
                        clientName = analysis.clientName,
                        title = det.title,
                        notes = det.reason,
                        category = det.category.name,
                        priority = det.priority.name,
                        status = ReminderStatus.PENDING.name,
                        sourceApp = analysis.sourceApp,
                        dueAtMillis = dueAt,
                        amountLabel = det.amountLabel,
                        leadId = leadRef.id
                    )
                )
            }

            if (!sourceChatId.isNullOrBlank()) {
                val chatRef = userDoc(uid).collection("capturedChats").document(sourceChatId)
                batch.update(
                    chatRef,
                    mapOf(
                        "analyzed" to true,
                        "aiSummary" to analysis.pendingActionSummary.take(600),
                        "aiScore" to analysis.potentialScore.coerceIn(0, 100).toLong(),
                        "aiPriority" to analysis.priority.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(createdReminders)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleConnectedApp(
        context: Context,
        app: ConnectedApp,
        enabled: Boolean,
        allCurrentApps: List<ConnectedApp>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/connectedApps/${app.packageName}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("connectedApps").document(app.packageName)
            docPath = ref.path
            ref.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updatedSet = allCurrentApps
                .map { if (it.packageName == app.packageName) it.copy(enabled = enabled) else it }
                .filter { it.enabled }
                .map { it.packageName }
                .toSet()
            CapturePrefsStore.setEnabledPackages(context, updatedSet)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
