package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.NexoraAiService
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
import com.example.data.model.StudyGuideResult
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskItemType
import com.example.data.model.TaskPriority
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceDocument
import com.example.data.repository.NexoraRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "NexoraViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface StudyUiState {
    data object Idle : StudyUiState
    data object Loading : StudyUiState
    data class Success(val guide: StudyGuideResult) : StudyUiState
    data class Error(val message: String) : StudyUiState
}

sealed interface CreativeImageUiState {
    data object Idle : CreativeImageUiState
    data object Loading : CreativeImageUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : CreativeImageUiState
    data class Error(val message: String) : CreativeImageUiState
}

class NexoraViewModel(
    private val repository: NexoraRepository,
    private val aiService: NexoraAiService,
    val currentUserId: String,
    val googleDisplayName: String,
    val googleEmail: String
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, googleDisplayName)
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow("profile")

    val tasksState: StateFlow<UiState<List<TaskItem>>> =
        repository.observeTasks(currentUserId).toUiStateFlow("tasks")

    val transactionsState: StateFlow<UiState<List<FinanceTransaction>>> =
        repository.observeTransactions(currentUserId).toUiStateFlow("transactions")

    val budgetsState: StateFlow<UiState<List<FinanceBudget>>> =
        repository.observeBudgets(currentUserId).toUiStateFlow("budgets")

    val investmentsState: StateFlow<UiState<List<InvestmentHolding>>> =
        repository.observeInvestments(currentUserId).toUiStateFlow("investments")

    val documentsState: StateFlow<UiState<List<WorkspaceDocument>>> =
        repository.observeDocuments(currentUserId).toUiStateFlow("documents")

    val conversationsState: StateFlow<UiState<List<AiConversation>>> =
        repository.observeConversations(currentUserId).toUiStateFlow("conversations")

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val aiMessagesState: StateFlow<UiState<List<AiMessage>>> =
        _activeConversationId
            .flatMapLatest { convId ->
                if (convId.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    repository.observeConversationMessages(currentUserId, convId)
                }
            }
            .toUiStateFlow("AI history")

    val activitiesState: StateFlow<UiState<List<ActivityEntry>>> =
        repository.observeActivities(currentUserId).toUiStateFlow("activities")

    val notificationsState: StateFlow<UiState<List<NexoraNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow("notifications")

    private val _chatStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val chatStreamState: StateFlow<AiStreamState> = _chatStreamState.asStateFlow()

    private val _selectedAiMode = MutableStateFlow(AiMode.General)
    val selectedAiMode: StateFlow<AiMode> = _selectedAiMode.asStateFlow()

    private var lastSubmittedPrompt: String? = null

    private val _studyState = MutableStateFlow<StudyUiState>(StudyUiState.Idle)
    val studyState: StateFlow<StudyUiState> = _studyState.asStateFlow()

    private val _studyToolOutput = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val studyToolOutput: StateFlow<AiStreamState> = _studyToolOutput.asStateFlow()

    private val _creativeState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val creativeState: StateFlow<AiStreamState> = _creativeState.asStateFlow()

    private val _creativeImageState = MutableStateFlow<CreativeImageUiState>(CreativeImageUiState.Idle)
    val creativeImageState: StateFlow<CreativeImageUiState> = _creativeImageState.asStateFlow()

    private val _codingState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val codingState: StateFlow<AiStreamState> = _codingState.asStateFlow()

    private val _helperInsightState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val helperInsightState: StateFlow<AiStreamState> = _helperInsightState.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    private var chatJob: Job? = null
    private var studyJob: Job? = null
    private var studyToolJob: Job? = null
    private var creativeJob: Job? = null
    private var creativeImageJob: Job? = null
    private var codingJob: Job? = null
    private var helperJob: Job? = null

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    fun clearHelperInsight() {
        helperJob?.cancel()
        helperJob = null
        _helperInsightState.value = AiStreamState.Idle
    }

    fun setAiMode(mode: AiMode) {
        _selectedAiMode.value = mode
    }

    private fun currentProfile(): UserProfile? = (profileState.value as? UiState.Success)?.data

    private fun currentAiTone(): AiTone = AiTone.fromRaw(currentProfile()?.defaultAiTone)

    private fun checkQuotaOrMessage(): String? {
        val profile = currentProfile() ?: return null
        val tier = PlanTier.fromRaw(profile.planTier)
        return if (profile.aiQueriesCount >= tier.dailyAiQuota) {
            "AI allowance reached (${profile.aiQueriesCount}/${tier.dailyAiQuota} runs on ${tier.label}). Switch to Nexora Pro Preview in Profile & Settings for expanded capacity."
        } else {
            null
        }
    }

    fun startNewChat() {
        chatJob?.cancel()
        chatJob = null
        _chatStreamState.value = AiStreamState.Idle
        _activeConversationId.value = null
    }

    fun selectConversation(conversationId: String) {
        if (_activeConversationId.value == conversationId) return
        chatJob?.cancel()
        chatJob = null
        _chatStreamState.value = AiStreamState.Idle
        _activeConversationId.value = conversationId
        val matched = (conversationsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == conversationId }
        if (matched != null) {
            _selectedAiMode.value = AiMode.fromRaw(matched.mode)
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        viewModelScope.launch {
            val res = repository.renameConversation(currentUserId, conversationId, newTitle)
            _actionFeedback.value = if (res.isSuccess) "Conversation renamed" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteConversation(conversationId: String) {
        if (_activeConversationId.value == conversationId) {
            startNewChat()
        }
        viewModelScope.launch {
            val res = repository.deleteConversation(currentUserId, conversationId)
            _actionFeedback.value = if (res.isSuccess) "Conversation deleted" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun sendAiMessage(
        prompt: String,
        overrideMode: AiMode? = null,
        startFresh: Boolean = false
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val quotaError = checkQuotaOrMessage()
        if (quotaError != null) {
            _chatStreamState.value = AiStreamState.Error(quotaError)
            return
        }

        val mode = overrideMode ?: _selectedAiMode.value
        if (overrideMode != null) _selectedAiMode.value = overrideMode

        if (startFresh) {
            _activeConversationId.value = null
        }

        lastSubmittedPrompt = cleanPrompt
        val currentConvId = _activeConversationId.value
        val existingHistory = if (currentConvId == null) {
            emptyList()
        } else {
            (aiMessagesState.value as? UiState.Success)?.data.orEmpty()
        }

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _chatStreamState.value = AiStreamState.Loading

            val convId = if (currentConvId != null) {
                currentConvId
            } else {
                val created = repository.createConversation(
                    userId = currentUserId,
                    title = cleanPrompt.replace('\n', ' ').take(48),
                    mode = mode,
                    initialPreview = cleanPrompt
                )
                if (created.isFailure) {
                    _chatStreamState.value = AiStreamState.Error(
                        created.exceptionOrNull()?.let { NexoraAiService.describeError(it) }
                            ?: "Failed to create conversation."
                    )
                    return@launch
                }
                val newId = created.getOrThrow()
                _activeConversationId.value = newId
                newId
            }

            val alreadySavedAsLast = existingHistory.lastOrNull()?.let {
                it.role == "user" && it.text == cleanPrompt
            } == true

            if (!alreadySavedAsLast) {
                val saveUserResult = repository.addConversationMessage(currentUserId, convId, "user", cleanPrompt, mode)
                if (saveUserResult.isFailure) {
                    _chatStreamState.value = AiStreamState.Error(
                        saveUserResult.exceptionOrNull()?.let { NexoraAiService.describeError(it) }
                            ?: "Failed to save message."
                    )
                    return@launch
                }
            }

            try {
                val reply = aiService.streamChat(
                    history = existingHistory,
                    userPrompt = cleanPrompt,
                    mode = mode,
                    tone = currentAiTone(),
                    onChunk = { partial ->
                        _chatStreamState.value = AiStreamState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    repository.addConversationMessage(currentUserId, convId, "model", reply, mode)
                    repository.incrementAiQueries(currentUserId)
                    repository.logActivity(currentUserId, "Assistant", "${mode.label}: ${cleanPrompt.take(70)}")
                    _chatStreamState.value = AiStreamState.Idle
                } else {
                    _chatStreamState.value = AiStreamState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Assistant timed out", e)
                _chatStreamState.value = AiStreamState.Error(NexoraAiService.describeError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Assistant failed", e)
                _chatStreamState.value = AiStreamState.Error(NexoraAiService.describeError(e))
            }
        }
    }

    fun regenerateLastResponse() {
        val convId = _activeConversationId.value ?: return
        val messages = (aiMessagesState.value as? UiState.Success)?.data.orEmpty()
        val lastModelMsg = messages.lastOrNull { it.role == "model" }
        val lastUserMsg = messages.lastOrNull { it.role == "user" } ?: return

        viewModelScope.launch {
            if (lastModelMsg != null && lastModelMsg.id.isNotBlank()) {
                repository.deleteConversationMessage(currentUserId, convId, lastModelMsg.id)
            }
            sendAiMessage(prompt = lastUserMsg.text)
        }
    }

    fun retryLastAiMessage() {
        val prompt = lastSubmittedPrompt ?: return
        sendAiMessage(prompt = prompt)
    }

    fun dismissAiError() {
        if (_chatStreamState.value is AiStreamState.Error) {
            _chatStreamState.value = AiStreamState.Idle
        }
    }

    fun generateStudyGuide(topicOrNotes: String) {
        val clean = topicOrNotes.trim()
        if (clean.isEmpty()) return
        val quotaError = checkQuotaOrMessage()
        if (quotaError != null) {
            _studyState.value = StudyUiState.Error(quotaError)
            return
        }
        studyJob?.cancel()
        studyJob = viewModelScope.launch {
            _studyState.value = StudyUiState.Loading
            try {
                val guide = aiService.generateStudyGuide(clean)
                repository.incrementAiQueries(currentUserId)
                repository.logActivity(currentUserId, "Study", "Generated study & quiz set: ${guide.topicTitle.take(60)}")
                _studyState.value = StudyUiState.Success(guide)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Study guide timed out", e)
                _studyState.value = StudyUiState.Error("Study guide generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study guide failed", e)
                _studyState.value = StudyUiState.Error(NexoraAiService.describeError(e))
            }
        }
    }

    fun generateRevisionPlan(subject: String, hoursPerWeek: String, goalDate: String) {
        val clean = subject.trim()
        if (clean.isEmpty()) return
        val sys = "You are NEXORA Study Strategist. Build a realistic day-by-day revision timetable with active recall blocks and review checkpoints."
        val prompt = "Subject: $clean\nWeekly study budget: ${hoursPerWeek.ifBlank { "6 hours" }}\nExam / target date: ${goalDate.ifBlank { "2 weeks" }}"
        studyToolJob?.cancel()
        studyToolJob = runWorkspaceStream(_studyToolOutput, "Study", "Created revision timetable for $clean", sys, prompt)
    }

    fun askStudyMaterial(materialTitle: String, textContent: String?, pdfBytes: ByteArray?, question: String) {
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) return
        val quotaError = checkQuotaOrMessage()
        if (quotaError != null) {
            _studyToolOutput.value = AiStreamState.Error(quotaError)
            return
        }
        val sys = "You are NEXORA Study Tutor. Answer the student's question accurately grounded in the provided study material, with a concise recap."
        studyToolJob?.cancel()
        studyToolJob = if (pdfBytes != null && pdfBytes.isNotEmpty()) {
            viewModelScope.launch {
                _studyToolOutput.value = AiStreamState.Loading
                try {
                    val reply = aiService.streamMultimodalDocumentPrompt(
                        systemPrompt = sys,
                        fileBytes = pdfBytes,
                        mimeType = "application/pdf",
                        userPrompt = "Material: $materialTitle\nQuestion: $cleanQ",
                        onChunk = { _studyToolOutput.value = AiStreamState.Streaming(it) }
                    )
                    if (reply.isNotBlank()) {
                        repository.incrementAiQueries(currentUserId)
                        repository.logActivity(currentUserId, "Study", "Study PDF Q&A: ${materialTitle.take(50)}")
                        _studyToolOutput.value = AiStreamState.Success(reply)
                    } else {
                        _studyToolOutput.value = AiStreamState.Error("Gemini returned an empty answer.")
                    }
                } catch (e: TimeoutCancellationException) {
                    _studyToolOutput.value = AiStreamState.Error(NexoraAiService.describeError(e))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _studyToolOutput.value = AiStreamState.Error(NexoraAiService.describeError(e))
                }
            }
        } else {
            val body = textContent.orEmpty().take(9000)
            val prompt = "Material: $materialTitle\n\nContent:\n$body\n\nQuestion: $cleanQ"
            runWorkspaceStream(_studyToolOutput, "Study", "Asked study Q&A on $materialTitle", sys, prompt)
        }
    }

    fun clearStudyToolOutput() {
        studyToolJob?.cancel()
        studyToolJob = null
        _studyToolOutput.value = AiStreamState.Idle
    }

    fun resetStudyGuide() {
        studyJob?.cancel()
        studyJob = null
        _studyState.value = StudyUiState.Idle
    }

    fun generateCreativeOutput(format: String, tone: String, brief: String) {
        val clean = brief.trim()
        if (clean.isEmpty()) return
        val sys = "You are NEXORA Creative Studio. Produce polished, original $format in a $tone style. Avoid fluff."
        creativeJob?.cancel()
        creativeJob = runWorkspaceStream(_creativeState, "Creative", "Created $format draft", sys, clean)
    }

    fun generateCreativeImage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val quotaError = checkQuotaOrMessage()
        if (quotaError != null) {
            _creativeImageState.value = CreativeImageUiState.Error(quotaError)
            return
        }
        creativeImageJob?.cancel()
        creativeImageJob = viewModelScope.launch {
            _creativeImageState.value = CreativeImageUiState.Loading
            try {
                val bitmap = aiService.generateCreativeImage(clean)
                repository.incrementAiQueries(currentUserId)
                repository.logActivity(currentUserId, "Creative", "Generated visual asset: ${clean.take(55)}")
                _creativeImageState.value = CreativeImageUiState.Success(bitmap, clean)
            } catch (e: TimeoutCancellationException) {
                _creativeImageState.value = CreativeImageUiState.Error("Image synthesis timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Creative image generation failed", e)
                _creativeImageState.value = CreativeImageUiState.Error(NexoraAiService.describeError(e))
            }
        }
    }

    fun clearCreativeImage() {
        creativeImageJob?.cancel()
        creativeImageJob = null
        _creativeImageState.value = CreativeImageUiState.Idle
    }

    fun generateCodeOutput(language: String, taskType: String, prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val sys = "You are NEXORA Coding Lab. Assist with $language ($taskType). Provide clean, production-grade code and concise technical notes."
        codingJob?.cancel()
        codingJob = runWorkspaceStream(_codingState, "Coding", "$language $taskType run", sys, clean)
    }

    fun resetCodingOutput() {
        codingJob?.cancel()
        codingJob = null
        _codingState.value = AiStreamState.Idle
    }

    fun summarizeDocument(doc: WorkspaceDocument) {
        val sys = "You are NEXORA Document Distillation Engine. Provide a crisp executive summary, key takeaways, and action items."
        val prompt = "Title: ${doc.title}\nWorkspace: ${doc.workspace}\nFolder: ${doc.folder}\n\nContent:\n${doc.content}"
        helperJob?.cancel()
        helperJob = runWorkspaceStream(_helperInsightState, "Documents", "Summarized: ${doc.title.take(55)}", sys, prompt)
    }

    fun askDocumentQuestion(doc: WorkspaceDocument, question: String) {
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) return
        val sys = "You are NEXORA Document Analyst. Answer the user's question accurately from the provided document content."
        val prompt = "Document: ${doc.title}\n\nContent:\n${doc.content}\n\nQuestion: $cleanQ"
        helperJob?.cancel()
        helperJob = runWorkspaceStream(_helperInsightState, "Documents", "Q&A on: ${doc.title.take(55)}", sys, prompt)
    }

    fun extractDocumentKeyInfo(doc: WorkspaceDocument) {
        val sys = "Extract structured Key Information from this document: 1) Key Entities & People, 2) Dates & Deadlines, 3) Metrics & Numbers, 4) Action Items."
        val prompt = "Document: ${doc.title}\n\nContent:\n${doc.content}"
        helperJob?.cancel()
        helperJob = runWorkspaceStream(_helperInsightState, "Documents", "Extracted key info: ${doc.title.take(50)}", sys, prompt)
    }

    fun importAndAnalyzePdf(
        fileName: String,
        pdfBytes: ByteArray,
        workspace: DocumentWorkspace,
        folder: String
    ) {
        val quotaError = checkQuotaOrMessage()
        if (quotaError != null) {
            _helperInsightState.value = AiStreamState.Error(quotaError)
            return
        }
        val sys = "Extract the clean structured summary, key facts, and full essential notes from this PDF document so it can be stored and searched in a workspace knowledge base."
        helperJob?.cancel()
        helperJob = viewModelScope.launch {
            _helperInsightState.value = AiStreamState.Loading
            try {
                val extracted = aiService.streamMultimodalDocumentPrompt(
                    systemPrompt = sys,
                    fileBytes = pdfBytes,
                    mimeType = "application/pdf",
                    userPrompt = "Analyze PDF '$fileName' and produce a thorough, well-organized markdown summary with key sections.",
                    onChunk = { _helperInsightState.value = AiStreamState.Streaming(it) }
                )
                if (extracted.isNotBlank()) {
                    repository.incrementAiQueries(currentUserId)
                    val cleanTitle = fileName.removeSuffix(".pdf").ifBlank { "Imported PDF" }.take(140)
                    repository.addDocument(
                        userId = currentUserId,
                        title = cleanTitle,
                        content = extracted,
                        workspace = workspace,
                        tag = "PDF",
                        activityModule = "Documents",
                        folder = folder,
                        sourceType = DocumentSourceType.PDF
                    )
                    _helperInsightState.value = AiStreamState.Success(extracted)
                    _actionFeedback.value = "PDF analyzed and saved to Document Hub"
                } else {
                    _helperInsightState.value = AiStreamState.Error("Gemini could not extract text from this PDF.")
                }
            } catch (e: TimeoutCancellationException) {
                _helperInsightState.value = AiStreamState.Error(NexoraAiService.describeError(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF import analysis failed", e)
                _helperInsightState.value = AiStreamState.Error(NexoraAiService.describeError(e))
            }
        }
    }

    fun breakDownTask(task: TaskItem) {
        val sys = "You are NEXORA Productivity Strategist. Break this item into 3-5 concrete, time-boxed execution steps."
        val prompt = "Type: ${task.itemType}\nTitle: ${task.title}\nCategory: ${task.category}\nPriority: ${task.priority}\nDue: ${task.dueDateLabel}\nNotes: ${task.notes}"
        helperJob?.cancel()
        helperJob = runWorkspaceStream(_helperInsightState, "Tasks", "Planned breakdown: ${task.title.take(55)}", sys, prompt)
    }

    fun analyzeBudget(transactions: List<FinanceTransaction>) {
        if (transactions.isEmpty()) {
            helperJob?.cancel()
            _helperInsightState.value = AiStreamState.Error("Add at least one income or expense entry first.")
            return
        }
        val summaryLines = transactions.take(30).joinToString("\n") { tx ->
            val dollars = tx.amountCents / 100.0
            "- ${tx.txType} | ${tx.category} | ${tx.title}: $${"%.2f".format(dollars)}"
        }
        val sys = "You are NEXORA Finance Analyst. Provide 3 concise, practical cashflow & spending optimization insights based on these personal ledger entries."
        helperJob?.cancel()
        helperJob = runWorkspaceStream(_helperInsightState, "Finance", "Generated budget insight", sys, summaryLines)
    }

    private fun runWorkspaceStream(
        targetState: MutableStateFlow<AiStreamState>,
        module: String,
        activitySummary: String,
        systemPrompt: String,
        userPrompt: String
    ): Job = viewModelScope.launch {
        val quotaError = checkQuotaOrMessage()
        if (quotaError != null) {
            targetState.value = AiStreamState.Error(quotaError)
            return@launch
        }
        targetState.value = AiStreamState.Loading
        try {
            val result = aiService.streamWorkspacePrompt(
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                onChunk = { partial ->
                    targetState.value = AiStreamState.Streaming(partial)
                }
            )
            if (result.isNotBlank()) {
                repository.incrementAiQueries(currentUserId)
                repository.logActivity(currentUserId, module, activitySummary)
                targetState.value = AiStreamState.Success(result)
            } else {
                targetState.value = AiStreamState.Error("Gemini returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$module AI timed out", e)
            targetState.value = AiStreamState.Error(NexoraAiService.describeError(e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$module AI failed", e)
            targetState.value = AiStreamState.Error(NexoraAiService.describeError(e))
        }
    }

    // Firestore CRUD Actions
    fun addTask(
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        itemType: TaskItemType = TaskItemType.TASK,
        dueDateLabel: String = "",
        reminderText: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.addTask(currentUserId, title, notes, category, priority, itemType, dueDateLabel, reminderText)
            _actionFeedback.value = if (res.isSuccess) "${itemType.label} saved" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch {
            val res = repository.toggleTask(currentUserId, task)
            if (res.isFailure) {
                _actionFeedback.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update task"
            }
        }
    }

    fun updateTask(
        taskId: String,
        title: String,
        notes: String,
        category: TaskCategory,
        priority: TaskPriority,
        itemType: TaskItemType = TaskItemType.TASK,
        dueDateLabel: String = "",
        reminderText: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.updateTask(currentUserId, taskId, title, notes, category, priority, itemType, dueDateLabel, reminderText)
            _actionFeedback.value = if (res.isSuccess) "${itemType.label} updated" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(currentUserId, taskId)
            _actionFeedback.value = if (res.isSuccess) "Item deleted" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun addTransaction(title: String, category: TransactionCategory, txType: TransactionType, amountCents: Long) {
        viewModelScope.launch {
            val res = repository.addTransaction(currentUserId, title, category, txType, amountCents)
            _actionFeedback.value = if (res.isSuccess) "Ledger entry saved" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun updateTransaction(
        txId: String,
        title: String,
        category: TransactionCategory,
        txType: TransactionType,
        amountCents: Long
    ) {
        viewModelScope.launch {
            val res = repository.updateTransaction(currentUserId, txId, title, category, txType, amountCents)
            _actionFeedback.value = if (res.isSuccess) "Ledger entry updated" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(currentUserId, txId)
            _actionFeedback.value = if (res.isSuccess) "Entry deleted" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun updateSavingsGoal(goalCents: Long) {
        viewModelScope.launch {
            val res = repository.updateSavingsGoal(currentUserId, goalCents)
            _actionFeedback.value = if (res.isSuccess) "Savings goal updated" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun upsertBudget(category: TransactionCategory, limitCents: Long) {
        viewModelScope.launch {
            val res = repository.upsertBudget(currentUserId, category, limitCents)
            _actionFeedback.value = if (res.isSuccess) "${category.label} budget updated" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteBudget(budgetId: String) {
        viewModelScope.launch {
            val res = repository.deleteBudget(currentUserId, budgetId)
            _actionFeedback.value = if (res.isSuccess) "Budget removed" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun addInvestment(
        symbol: String,
        name: String,
        assetType: AssetType,
        quantityText: String,
        costBasisCents: Long,
        currentValueCents: Long
    ) {
        viewModelScope.launch {
            val res = repository.addInvestment(currentUserId, symbol, name, assetType, quantityText, costBasisCents, currentValueCents)
            _actionFeedback.value = if (res.isSuccess) "Holding added" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun updateInvestment(
        holdingId: String,
        symbol: String,
        name: String,
        assetType: AssetType,
        quantityText: String,
        costBasisCents: Long,
        currentValueCents: Long
    ) {
        viewModelScope.launch {
            val res = repository.updateInvestment(currentUserId, holdingId, symbol, name, assetType, quantityText, costBasisCents, currentValueCents)
            _actionFeedback.value = if (res.isSuccess) "Holding updated" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteInvestment(holdingId: String) {
        viewModelScope.launch {
            val res = repository.deleteInvestment(currentUserId, holdingId)
            _actionFeedback.value = if (res.isSuccess) "Holding deleted" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveDocument(
        title: String,
        content: String,
        workspace: DocumentWorkspace,
        tag: String,
        activityModule: String = "Documents",
        folder: String = "General",
        sourceType: DocumentSourceType = DocumentSourceType.NOTE
    ) {
        viewModelScope.launch {
            val res = repository.addDocument(currentUserId, title, content, workspace, tag, activityModule, folder, sourceType)
            _actionFeedback.value = if (res.isSuccess) "Saved to Document Hub" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun updateDocument(
        docId: String,
        title: String,
        content: String,
        workspace: DocumentWorkspace,
        tag: String,
        folder: String = "General",
        sourceType: DocumentSourceType = DocumentSourceType.NOTE
    ) {
        viewModelScope.launch {
            val res = repository.updateDocument(currentUserId, docId, title, content, workspace, tag, folder, sourceType)
            _actionFeedback.value = if (res.isSuccess) "Document updated" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            val res = repository.deleteDocument(currentUserId, docId)
            _actionFeedback.value = if (res.isSuccess) "Document deleted" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun updateProfile(
        displayName: String,
        roleTitle: String,
        tone: AiTone,
        compactMode: Boolean,
        darkModeEnabled: Boolean = currentProfile()?.darkModeEnabled ?: true,
        speechRate: Double = currentProfile()?.speechRate ?: 1.0,
        autoSpeakAi: Boolean = currentProfile()?.autoSpeakAi ?: false
    ) {
        viewModelScope.launch {
            val res = repository.updateUserProfile(
                currentUserId,
                displayName,
                roleTitle,
                tone,
                compactMode,
                darkModeEnabled,
                speechRate,
                autoSpeakAi
            )
            _actionFeedback.value = if (res.isSuccess) "Workspace preferences saved" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun toggleThemeMode() {
        val currentDark = currentProfile()?.darkModeEnabled ?: true
        viewModelScope.launch {
            repository.updateThemeMode(currentUserId, !currentDark)
        }
    }

    fun updatePlanTier(tier: PlanTier) {
        viewModelScope.launch {
            val res = repository.updatePlanTier(currentUserId, tier)
            _actionFeedback.value = if (res.isSuccess) "Tier switched to ${tier.label}" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notifId)
        }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch {
            repository.deleteNotification(currentUserId, notifId)
        }
    }
}
