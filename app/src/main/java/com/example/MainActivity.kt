package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.NexoraAiService
import com.example.data.firebase.configureAppCheck
import com.example.data.model.DocumentWorkspace
import com.example.data.model.UiState
import com.example.data.repository.NexoraRepository
import com.example.ui.NexoraViewModel
import com.example.ui.auth.LandingAuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.NexoraShell
import com.example.ui.navigation.NexoraDestination
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CodingLabScreen
import com.example.ui.screens.CreativeStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DocumentHubScreen
import com.example.ui.screens.FinanceTrackerScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StudyCentreScreen
import com.example.ui.screens.TaskManagerScreen
import com.example.ui.theme.NexoraOneTheme
import com.example.ui.theme.NexoraTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            NexoraOneTheme {
                NexoraAppRoot()
            }
        }
    }
}

@Composable
private fun NexoraAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        LandingAuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName.orEmpty().ifBlank { "Nexora Explorer" }
        val email = user.email.orEmpty()

        key(uid) {
            NexoraAuthenticatedApp(
                currentUserId = uid,
                googleDisplayName = displayName,
                googleEmail = email
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NexoraAuthenticatedApp(
    currentUserId: String,
    googleDisplayName: String,
    googleEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NexoraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NexoraViewModel(
                    repository = NexoraRepository(db),
                    aiService = NexoraAiService(),
                    currentUserId = currentUserId,
                    googleDisplayName = googleDisplayName,
                    googleEmail = googleEmail
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val budgetsState by viewModel.budgetsState.collectAsStateWithLifecycle()
    val investmentsState by viewModel.investmentsState.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val aiMessagesState by viewModel.aiMessagesState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()

    val chatStreamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val selectedAiMode by viewModel.selectedAiMode.collectAsStateWithLifecycle()
    val studyState by viewModel.studyState.collectAsStateWithLifecycle()
    val studyToolOutput by viewModel.studyToolOutput.collectAsStateWithLifecycle()
    val creativeState by viewModel.creativeState.collectAsStateWithLifecycle()
    val creativeImageState by viewModel.creativeImageState.collectAsStateWithLifecycle()
    val codingState by viewModel.codingState.collectAsStateWithLifecycle()
    val helperInsightState by viewModel.helperInsightState.collectAsStateWithLifecycle()
    val actionFeedback by viewModel.actionFeedback.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val isDarkTheme = profile?.darkModeEnabled ?: true
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NexoraDestination.Dashboard.route
    val currentDestination = NexoraDestination.entries.firstOrNull { it.route == currentRoute }
        ?: NexoraDestination.Dashboard

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionFeedback) {
        val msg = actionFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val navigateTo: (NexoraDestination) -> Unit = { dest ->
        viewModel.clearHelperInsight()
        if (currentDestination != dest) {
            navController.navigate(dest.route) {
                popUpTo(NexoraDestination.Dashboard.route) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    if (currentDestination != NexoraDestination.Dashboard) {
        BackHandler {
            navigateTo(NexoraDestination.Dashboard)
        }
    }

    NexoraOneTheme(darkTheme = isDarkTheme) {
        val colors = NexoraTheme.colors
        NexoraShell(
            currentDestination = currentDestination,
            userDisplayName = profile?.displayName?.ifBlank { googleDisplayName } ?: googleDisplayName,
            snackbarHostState = snackbarHostState,
            unreadNotificationsCount = unreadCount,
            isDarkTheme = isDarkTheme,
            onToggleTheme = viewModel::toggleThemeMode,
            onOpenNotifications = { showNotificationsSheet = true },
            onNavigate = navigateTo
        ) { contentModifier ->
            NavHost(
                navController = navController,
                startDestination = NexoraDestination.Dashboard.route,
                modifier = contentModifier
            ) {
                composable(NexoraDestination.Dashboard.route) {
                    DashboardScreen(
                        profileState = profileState,
                        tasksState = tasksState,
                        transactionsState = transactionsState,
                        documentsState = documentsState,
                        activitiesState = activitiesState,
                        fallbackDisplayName = googleDisplayName,
                        onNavigate = navigateTo,
                        onQuickAiPrompt = { prompt ->
                            navigateTo(NexoraDestination.AiAssistant)
                            viewModel.sendAiMessage(prompt, startFresh = true)
                        },
                        conversationsState = conversationsState,
                        notificationsState = notificationsState,
                        onSelectConversation = viewModel::selectConversation,
                        onMarkNotificationRead = viewModel::markNotificationRead
                    )
                }
                composable(NexoraDestination.AiAssistant.route) {
                    AiAssistantScreen(
                        conversationsState = conversationsState,
                        activeConversationId = activeConversationId,
                        messagesState = aiMessagesState,
                        streamState = chatStreamState,
                        selectedMode = selectedAiMode,
                        onSelectMode = viewModel::setAiMode,
                        onSendPrompt = { prompt -> viewModel.sendAiMessage(prompt) },
                        onNewChat = viewModel::startNewChat,
                        onSelectConversation = viewModel::selectConversation,
                        onDeleteConversation = viewModel::deleteConversation,
                        onSaveReplyToDocs = { title, content ->
                            viewModel.saveDocument(title, content, DocumentWorkspace.GENERAL, "AI", "Assistant")
                        },
                        onNotifyCopied = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard")
                            }
                        },
                        onRetryLastPrompt = viewModel::retryLastAiMessage,
                        onDismissError = viewModel::dismissAiError,
                        onRenameConversation = viewModel::renameConversation,
                        onRegenerateLastResponse = viewModel::regenerateLastResponse,
                        voiceSpeechRate = (profile?.speechRate ?: 1.0).toFloat(),
                        autoSpeakAi = profile?.autoSpeakAi ?: false
                    )
                }
                composable(NexoraDestination.StudyCentre.route) {
                    StudyCentreScreen(
                        studyState = studyState,
                        onGenerateStudyGuide = viewModel::generateStudyGuide,
                        onSaveStudyToDocs = { title, content ->
                            viewModel.saveDocument(title, content, DocumentWorkspace.STUDY, "StudyGuide", "Study")
                        },
                        onNotifyCopied = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard")
                            }
                        },
                        onResetStudy = viewModel::resetStudyGuide,
                        studyToolOutput = studyToolOutput,
                        onGenerateRevisionPlan = viewModel::generateRevisionPlan,
                        onAskStudyMaterial = viewModel::askStudyMaterial,
                        onClearStudyToolOutput = viewModel::clearStudyToolOutput
                    )
                }
                composable(NexoraDestination.CreativeStudio.route) {
                    CreativeStudioScreen(
                        creativeState = creativeState,
                        onGenerateCreative = viewModel::generateCreativeOutput,
                        onSaveToDocs = { title, content ->
                            viewModel.saveDocument(title, content, DocumentWorkspace.CREATIVE, "Creative", "Creative")
                        },
                        creativeImageState = creativeImageState,
                        onGenerateCreativeImage = viewModel::generateCreativeImage,
                        onClearCreativeImage = viewModel::clearCreativeImage
                    )
                }
                composable(NexoraDestination.CodingLab.route) {
                    CodingLabScreen(
                        codingState = codingState,
                        onRunCodingPrompt = viewModel::generateCodeOutput,
                        onSaveCodeToDocs = { title, content ->
                            viewModel.saveDocument(title, content, DocumentWorkspace.CODE, "Code", "Coding")
                        },
                        onNotifyCopied = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard")
                            }
                        },
                        onClearOutput = viewModel::resetCodingOutput
                    )
                }
                composable(NexoraDestination.DocumentHub.route) {
                    DocumentHubScreen(
                        documentsState = documentsState,
                        helperInsightState = helperInsightState,
                        onCreateDocument = { title, content, ws, tag ->
                            viewModel.saveDocument(title, content, ws, tag)
                        },
                        onUpdateDocument = { docId, title, content, ws, tag ->
                            viewModel.updateDocument(docId, title, content, ws, tag)
                        },
                        onDeleteDocument = viewModel::deleteDocument,
                        onSummarizeDocument = viewModel::summarizeDocument,
                        onDismissInsight = viewModel::clearHelperInsight,
                        onNotifyCopied = {
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard")
                            }
                        },
                        onCreateDocumentInFolder = { title, content, ws, tag, folder ->
                            viewModel.saveDocument(title, content, ws, tag, "Documents", folder)
                        },
                        onUpdateDocumentInFolder = { docId, title, content, ws, tag, folder ->
                            viewModel.updateDocument(docId, title, content, ws, tag, folder)
                        },
                        onAskDocumentQuestion = viewModel::askDocumentQuestion,
                        onExtractDocumentKeyInfo = viewModel::extractDocumentKeyInfo,
                        onImportPdfDocument = viewModel::importAndAnalyzePdf
                    )
                }
                composable(NexoraDestination.TaskManager.route) {
                    TaskManagerScreen(
                        tasksState = tasksState,
                        helperInsightState = helperInsightState,
                        onAddTask = { title, notes, category, priority ->
                            viewModel.addTask(title, notes, category, priority)
                        },
                        onUpdateTask = { id, title, notes, category, priority ->
                            viewModel.updateTask(id, title, notes, category, priority)
                        },
                        onToggleTask = viewModel::toggleTask,
                        onDeleteTask = viewModel::deleteTask,
                        onBreakDownTask = viewModel::breakDownTask,
                        onDismissInsight = viewModel::clearHelperInsight,
                        onAddTaskFull = viewModel::addTask,
                        onUpdateTaskFull = viewModel::updateTask
                    )
                }
                composable(NexoraDestination.FinanceTracker.route) {
                    val savingsGoalCents = profile?.savingsGoalCents ?: 0L
                    FinanceTrackerScreen(
                        transactionsState = transactionsState,
                        savingsGoalCents = savingsGoalCents,
                        helperInsightState = helperInsightState,
                        onAddTransaction = viewModel::addTransaction,
                        onUpdateTransaction = viewModel::updateTransaction,
                        onDeleteTransaction = viewModel::deleteTransaction,
                        onUpdateSavingsGoal = viewModel::updateSavingsGoal,
                        onAnalyzeBudget = viewModel::analyzeBudget,
                        onDismissInsight = viewModel::clearHelperInsight,
                        budgetsState = budgetsState,
                        investmentsState = investmentsState,
                        onUpsertBudget = viewModel::upsertBudget,
                        onDeleteBudget = viewModel::deleteBudget,
                        onAddInvestment = viewModel::addInvestment,
                        onUpdateInvestment = viewModel::updateInvestment,
                        onDeleteInvestment = viewModel::deleteInvestment
                    )
                }
                composable(NexoraDestination.ProfileSettings.route) {
                    ProfileSettingsScreen(
                        profileState = profileState,
                        googleDisplayName = googleDisplayName,
                        googleEmail = googleEmail,
                        onSaveProfile = { name, role, tone, compact ->
                            viewModel.updateProfile(name, role, tone, compact)
                        },
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        },
                        onSaveProfileFull = viewModel::updateProfile,
                        onUpdatePlanTier = viewModel::updatePlanTier
                    )
                }
            }
        }

        if (showNotificationsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showNotificationsSheet = false },
                sheetState = sheetState,
                containerColor = colors.graphite,
                contentColor = colors.silver
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Notifications ($unreadCount unread)",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.silver
                    )
                    HorizontalDivider(color = colors.slateBorder.copy(alpha = 0.7f))
                    if (notifications.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationsNone, contentDescription = null, tint = colors.silverMuted)
                            Text(
                                text = "No notifications yet. Adding tasks with reminders will create alerts here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.silverMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(notifications, key = { it.id.ifBlank { it.hashCode().toString() } }) { notif ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (notif.read) colors.abyss else colors.blueContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (notif.read) colors.slateBorder else colors.electricBlue.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(notif.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.electricBlue)
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(notif.title, style = MaterialTheme.typography.titleSmall, color = colors.silver)
                                            if (notif.message.isNotBlank()) {
                                                Text(notif.message, style = MaterialTheme.typography.bodySmall, color = colors.silverMuted)
                                            }
                                        }
                                        Row {
                                            if (!notif.read) {
                                                IconButton(onClick = { viewModel.markNotificationRead(notif.id) }) {
                                                    Icon(Icons.Outlined.Check, contentDescription = "Mark read", tint = colors.emerald, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            IconButton(onClick = { viewModel.deleteNotification(notif.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete notification", tint = colors.rose, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
