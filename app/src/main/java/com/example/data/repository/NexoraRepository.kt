package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ActivityEntry
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.AiMode
import com.example.data.model.AiTone
import com.example.data.model.AssetType
import com.example.data.model.DocumentSourceType
import com.example.data.model.DocumentWorkspace
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.InvestmentHolding
import com.example.data.model.NexoraNotification
import com.example.data.model.PlanTier
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskItemType
import com.example.data.model.TaskPriority
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceDocument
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

class NexoraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun <T> observeSubcollection(
        userId: String,
        collectionName: String,
        orderField: String,
        direction: Query.Direction,
        mapper: (List<DocumentSnapshot>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .orderBy(orderField, direction)
                .snapshots()
                .map { snapshot -> mapper(snapshot.documents) }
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

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTasks(userId: String): Flow<List<TaskItem>> =
        observeSubcollection(userId, "tasks", "createdAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeTransactions(userId: String): Flow<List<FinanceTransaction>> =
        observeSubcollection(userId, "transactions", "createdAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeDocuments(userId: String): Flow<List<WorkspaceDocument>> =
        observeSubcollection(userId, "documents", "updatedAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(WorkspaceDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeConversations(userId: String): Flow<List<AiConversation>> =
        observeSubcollection(userId, "conversations", "updatedAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeConversationMessages(userId: String, conversationId: String): Flow<List<AiMessage>> = flow {
        val uid = requireUserId(userId)
        require(conversationId.isNotBlank()) { "Conversation ID is required" }
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull {
                        it.toObject(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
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

    fun observeAiMessages(userId: String): Flow<List<AiMessage>> =
        observeSubcollection(userId, "ai_messages", "createdAt", Query.Direction.ASCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeActivities(userId: String): Flow<List<ActivityEntry>> =
        observeSubcollection(userId, "activities", "createdAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(ActivityEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeBudgets(userId: String): Flow<List<FinanceBudget>> =
        observeSubcollection(userId, "budgets", "updatedAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(FinanceBudget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeInvestments(userId: String): Flow<List<InvestmentHolding>> =
        observeSubcollection(userId, "investments", "updatedAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(InvestmentHolding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observeNotifications(userId: String): Flow<List<NexoraNotification>> =
        observeSubcollection(userId, "notifications", "createdAt", Query.Direction.DESCENDING) { docs ->
            docs.mapNotNull {
                it.toObject(NexoraNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    suspend fun ensureUserProfile(userId: String, fallbackName: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = fallbackName.trim().ifBlank { "Nexora Explorer" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "roleTitle" to "Intelligence Workspace",
                    "defaultAiTone" to AiTone.Balanced.label,
                    "compactMode" to false,
                    "aiQueriesCount" to 0L,
                    "darkModeEnabled" to true,
                    "speechRate" to 1.0,
                    "autoSpeakAi" to false,
                    "planTier" to PlanTier.FREE.rawValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        roleTitle: String,
        defaultAiTone: AiTone,
        compactMode: Boolean,
        darkModeEnabled: Boolean = true,
        speechRate: Double = 1.0,
        autoSpeakAi: Boolean = false
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
            val cleanRole = roleTitle.trim().take(60)
            val clampedRate = speechRate.coerceIn(0.5, 2.0)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "roleTitle" to cleanRole,
                    "defaultAiTone" to defaultAiTone.label,
                    "compactMode" to compactMode,
                    "darkModeEnabled" to darkModeEnabled,
                    "speechRate" to clampedRate,
                    "autoSpeakAi" to autoSpeakAi,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, "Profile", "Updated workspace settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateThemeMode(userId: String, darkModeEnabled: Boolean): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "darkModeEnabled" to darkModeEnabled,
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

    suspend fun updatePlanTier(userId: String, tier: PlanTier): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "planTier" to tier.rawValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, "Profile", "Switched preview tier to ${tier.label}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementAiQueries(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "aiQueriesCount" to FieldValue.increment(1L),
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

    suspend fun updateSavingsGoal(userId: String, goalCents: Long): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            require(goalCents in 0L..100_000_000_000L) { "Savings goal must be non-negative" }
            db.collection("users").document(uid).update(
                mapOf(
                    "savingsGoalCents" to goalCents,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, "Finance", "Updated monthly savings target")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTask(
        userId: String,
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        itemType: TaskItemType = TaskItemType.TASK,
        dueDateLabel: String = "",
        reminderText: String = ""
    ): Result<Unit> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Task title is required" }
            val cleanNotes = notes.trim().take(500)
            val cleanDue = dueDateLabel.trim().take(32)
            val cleanReminder = reminderText.trim().take(64)
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "notes" to cleanNotes,
                    "category" to category.name,
                    "priority" to priority.name,
                    "completed" to false,
                    "itemType" to itemType.name,
                    "dueDateLabel" to cleanDue,
                    "reminderText" to cleanReminder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, "Tasks", "Added ${itemType.label.lowercase()}: ${cleanTitle.take(70)}")
            if (cleanReminder.isNotEmpty()) {
                createNotificationInternal(
                    uid = uid,
                    title = "Reminder scheduled",
                    message = "$cleanTitle ($cleanReminder)",
                    category = "Tasks"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(userId: String, task: TaskItem): Result<Unit> {
        val docPath = "users/$userId/tasks/${task.id}"
        return try {
            val uid = requireUserId(userId)
            require(task.id.isNotBlank()) { "Task ID is required" }
            val nextState = !task.completed
            db.collection("users").document(uid).collection("tasks").document(task.id)
                .update(
                    mapOf(
                        "completed" to nextState,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            val verb = if (nextState) "Completed" else "Reopened"
            logActivityInternal(uid, "Tasks", "$verb: ${task.title.take(80)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        userId: String,
        taskId: String,
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        itemType: TaskItemType = TaskItemType.TASK,
        dueDateLabel: String = "",
        reminderText: String = ""
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID is required" }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Task title is required" }
            val cleanNotes = notes.trim().take(500)
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "notes" to cleanNotes,
                        "category" to category.name,
                        "priority" to priority.name,
                        "itemType" to itemType.name,
                        "dueDateLabel" to dueDateLabel.trim().take(32),
                        "reminderText" to reminderText.trim().take(64),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logActivityInternal(uid, "Tasks", "Updated ${itemType.label.lowercase()}: ${cleanTitle.take(70)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID is required" }
            db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        userId: String,
        title: String,
        category: TransactionCategory,
        txType: TransactionType,
        amountCents: Long
    ): Result<Unit> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Title is required" }
            require(amountCents in 1L..1_000_000_000L) { "Amount must be positive" }
            val docRef = db.collection("users").document(uid).collection("transactions").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "category" to category.name,
                    "txType" to txType.name,
                    "amountCents" to amountCents,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, "Finance", "Logged ${txType.label.lowercase()}: ${cleanTitle.take(60)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        userId: String,
        txId: String,
        title: String,
        category: TransactionCategory,
        txType: TransactionType,
        amountCents: Long
    ): Result<Unit> {
        val docPath = "users/$userId/transactions/$txId"
        return try {
            val uid = requireUserId(userId)
            require(txId.isNotBlank()) { "Transaction ID is required" }
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Title is required" }
            require(amountCents in 1L..1_000_000_000L) { "Amount must be positive" }
            db.collection("users").document(uid).collection("transactions").document(txId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "txType" to txType.name,
                        "amountCents" to amountCents,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logActivityInternal(uid, "Finance", "Updated ${txType.label.lowercase()}: ${cleanTitle.take(60)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(userId: String, txId: String): Result<Unit> {
        val docPath = "users/$userId/transactions/$txId"
        return try {
            val uid = requireUserId(userId)
            require(txId.isNotBlank()) { "Transaction ID is required" }
            db.collection("users").document(uid).collection("transactions").document(txId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addDocument(
        userId: String,
        title: String,
        content: String,
        workspace: DocumentWorkspace,
        tag: String,
        activityModule: String = "Documents",
        folder: String = "General",
        sourceType: DocumentSourceType = DocumentSourceType.NOTE
    ): Result<Unit> {
        var docPath = "users/$userId/documents"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(140)
            val cleanContent = content.trim().take(12000)
            val cleanTag = tag.trim().take(40)
            val cleanFolder = folder.trim().ifBlank { "General" }.take(40)
            require(cleanTitle.isNotEmpty()) { "Document title is required" }
            require(cleanContent.isNotEmpty()) { "Document content is required" }
            val docRef = db.collection("users").document(uid).collection("documents").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "workspace" to workspace.name,
                    "tag" to cleanTag,
                    "folder" to cleanFolder,
                    "sourceType" to sourceType.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, activityModule, "Saved ${workspace.label.lowercase()} doc: ${cleanTitle.take(70)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDocument(
        userId: String,
        docId: String,
        title: String,
        content: String,
        workspace: DocumentWorkspace,
        tag: String,
        folder: String = "General",
        sourceType: DocumentSourceType = DocumentSourceType.NOTE
    ): Result<Unit> {
        val docPath = "users/$userId/documents/$docId"
        return try {
            val uid = requireUserId(userId)
            require(docId.isNotBlank()) { "Document ID is required" }
            val cleanTitle = title.trim().take(140)
            val cleanContent = content.trim().take(12000)
            val cleanTag = tag.trim().take(40)
            val cleanFolder = folder.trim().ifBlank { "General" }.take(40)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) { "Title and content are required" }
            db.collection("users").document(uid).collection("documents").document(docId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "workspace" to workspace.name,
                        "tag" to cleanTag,
                        "folder" to cleanFolder,
                        "sourceType" to sourceType.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logActivityInternal(uid, "Documents", "Updated doc: ${cleanTitle.take(70)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(userId: String, docId: String): Result<Unit> {
        val docPath = "users/$userId/documents/$docId"
        return try {
            val uid = requireUserId(userId)
            require(docId.isNotBlank()) { "Document ID is required" }
            db.collection("users").document(uid).collection("documents").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createConversation(
        userId: String,
        title: String,
        mode: AiMode,
        initialPreview: String = ""
    ): Result<String> {
        var docPath = "users/$userId/conversations"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().ifBlank { "New Conversation" }.take(80)
            val cleanPreview = initialPreview.trim().take(160)
            val docRef = db.collection("users").document(uid).collection("conversations").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "mode" to mode.label,
                    "lastMessagePreview" to cleanPreview,
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun addConversationMessage(
        userId: String,
        conversationId: String,
        role: String,
        text: String,
        mode: AiMode
    ): Result<Unit> {
        var docPath = "users/$userId/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId(userId)
            require(conversationId.isNotBlank()) { "Conversation ID is required" }
            val cleanText = text.trim().take(12000)
            require(cleanText.isNotEmpty()) { "Message text cannot be empty" }
            val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            docPath = msgRef.path
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to if (role == "model") "model" else "user",
                    "text" to cleanText,
                    "mode" to mode.label,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            convRef.update(
                mapOf(
                    "mode" to mode.label,
                    "lastMessagePreview" to cleanText.replace('\n', ' ').take(160),
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId"
        return try {
            val uid = requireUserId(userId)
            require(conversationId.isNotBlank()) { "Conversation ID is required" }
            val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
            val msgSnaps = convRef.collection("messages").get().await()
            if (!msgSnaps.isEmpty) {
                msgSnaps.documents.chunked(450).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addAiMessage(
        userId: String,
        role: String,
        text: String,
        mode: AiMode
    ): Result<Unit> {
        var docPath = "users/$userId/ai_messages"
        return try {
            val uid = requireUserId(userId)
            val cleanText = text.trim().take(12000)
            require(cleanText.isNotEmpty()) { "Message text cannot be empty" }
            val docRef = db.collection("users").document(uid).collection("ai_messages").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to if (role == "model") "model" else "user",
                    "text" to cleanText,
                    "mode" to mode.label,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAiMessages(userId: String): Result<Unit> {
        val path = "users/$userId/ai_messages"
        return try {
            val uid = requireUserId(userId)
            val snaps = db.collection("users").document(uid).collection("ai_messages").get().await()
            if (!snaps.isEmpty) {
                snaps.documents.chunked(450).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun renameConversation(userId: String, conversationId: String, newTitle: String): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = newTitle.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Conversation title cannot be empty" }
            db.collection("users").document(uid).collection("conversations").document(conversationId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversationMessage(userId: String, conversationId: String, messageId: String): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertBudget(userId: String, category: TransactionCategory, limitCents: Long): Result<Unit> {
        require(category in TransactionCategory.expenseBudgetCategories) { "Invalid budget category" }
        val budgetId = "budget_${category.name.lowercase()}"
        val path = "users/$userId/budgets/$budgetId"
        return try {
            val uid = requireUserId(userId)
            require(limitCents in 1L..1_000_000_000L) { "Budget limit must be positive" }
            val ref = db.collection("users").document(uid).collection("budgets").document(budgetId)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "category" to category.name,
                        "limitCents" to limitCents,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "limitCents" to limitCents,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logActivityInternal(uid, "Finance", "Set ${category.label} monthly budget")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBudget(userId: String, budgetId: String): Result<Unit> {
        val path = "users/$userId/budgets/$budgetId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("budgets").document(budgetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addInvestment(
        userId: String,
        symbol: String,
        name: String,
        assetType: AssetType,
        quantityText: String,
        costBasisCents: Long,
        currentValueCents: Long
    ): Result<Unit> {
        var path = "users/$userId/investments"
        return try {
            val uid = requireUserId(userId)
            val cleanSymbol = symbol.trim().uppercase().take(20)
            val cleanName = name.trim().take(80)
            val cleanQty = quantityText.trim().ifBlank { "1" }.take(24)
            require(cleanSymbol.isNotEmpty() && cleanName.isNotEmpty()) { "Symbol and name are required" }
            require(costBasisCents in 0L..10_000_000_000L && currentValueCents in 0L..10_000_000_000L) {
                "Amounts must be valid non-negative USD values"
            }
            val ref = db.collection("users").document(uid).collection("investments").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "symbol" to cleanSymbol,
                    "name" to cleanName,
                    "assetType" to assetType.name,
                    "quantityText" to cleanQty,
                    "costBasisCents" to costBasisCents,
                    "currentValueCents" to currentValueCents,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, "Finance", "Added holding: $cleanSymbol")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInvestment(
        userId: String,
        holdingId: String,
        symbol: String,
        name: String,
        assetType: AssetType,
        quantityText: String,
        costBasisCents: Long,
        currentValueCents: Long
    ): Result<Unit> {
        val path = "users/$userId/investments/$holdingId"
        return try {
            val uid = requireUserId(userId)
            val cleanSymbol = symbol.trim().uppercase().take(20)
            val cleanName = name.trim().take(80)
            val cleanQty = quantityText.trim().ifBlank { "1" }.take(24)
            require(holdingId.isNotBlank() && cleanSymbol.isNotEmpty() && cleanName.isNotEmpty()) {
                "Symbol and name are required"
            }
            db.collection("users").document(uid).collection("investments").document(holdingId)
                .update(
                    mapOf(
                        "symbol" to cleanSymbol,
                        "name" to cleanName,
                        "assetType" to assetType.name,
                        "quantityText" to cleanQty,
                        "costBasisCents" to costBasisCents,
                        "currentValueCents" to currentValueCents,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logActivityInternal(uid, "Finance", "Updated holding: $cleanSymbol")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInvestment(userId: String, holdingId: String): Result<Unit> {
        val path = "users/$userId/investments/$holdingId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("investments").document(holdingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notifId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(userId: String, notifId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notifId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("notifications").document(notifId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createNotification(userId: String, title: String, message: String, category: String): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            createNotificationInternal(uid, title, message, category)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$userId/notifications")
            Result.failure(e)
        }
    }

    private suspend fun createNotificationInternal(uid: String, title: String, message: String, category: String) {
        val valid = setOf("System", "AI", "Tasks", "Finance", "Study")
        val safeCat = if (category in valid) category else "System"
        val cleanTitle = title.trim().take(100)
        val cleanMsg = message.trim().take(240)
        if (cleanTitle.isEmpty() || cleanMsg.isEmpty()) return
        db.collection("users").document(uid).collection("notifications").document()
            .set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "message" to cleanMsg,
                    "category" to safeCat,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun logActivity(userId: String, module: String, summary: String): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            logActivityInternal(uid, module, summary)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$userId/activities")
            Result.failure(e)
        }
    }

    private suspend fun logActivityInternal(uid: String, module: String, summary: String) {
        val validModules = setOf("Assistant", "Tasks", "Finance", "Documents", "Study", "Creative", "Coding", "Profile", "Voice")
        val safeModule = if (module in validModules) module else "Assistant"
        val cleanSummary = summary.trim().take(160)
        if (cleanSummary.isEmpty()) return
        val docRef = db.collection("users").document(uid).collection("activities").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "module" to safeModule,
                "summary" to cleanSummary,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}

fun Timestamp?.safeSortMillis(): Long = this?.toDate()?.time ?: 0L
