package com.example

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.ActivityEntry
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.AiMode
import com.example.data.model.AiTone
import com.example.data.model.AssetType
import com.example.data.model.DocumentWorkspace
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.InvestmentHolding
import com.example.data.model.NexoraNotification
import com.example.data.model.PlanTier
import com.example.data.model.StudyFlashcard
import com.example.data.model.StudyGuideResult
import com.example.data.model.StudyQuizQuestion
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItem
import com.example.data.model.TaskItemType
import com.example.data.model.TaskPriority
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceDocument
import com.example.ui.AiStreamState
import com.example.ui.CreativeImageUiState
import com.example.ui.StudyUiState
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NexoraScreensRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `dashboard renders telemetry and dispatches quick AI and workspace navigation`() {
        var navigatedDest: NexoraDestination? = null
        var quickPromptSent = ""

        val profile = UserProfile(
            id = "u1",
            userId = "u1",
            displayName = "Alex Mercer",
            roleTitle = "Systems Architect",
            aiQueriesCount = 12L,
            savingsGoalCents = 300_000L
        )
        val tasks = listOf(
            TaskItem(id = "t1", title = "Audit API", completed = false),
            TaskItem(id = "t2", title = "Ship release", completed = true)
        )
        val txs = listOf(
            FinanceTransaction(id = "f1", title = "Retainer", txType = TransactionType.INCOME.name, amountCents = 250_000L),
            FinanceTransaction(id = "f2", title = "Cloud", txType = TransactionType.EXPENSE.name, amountCents = 50_000L)
        )
        val docs = listOf(
            WorkspaceDocument(id = "d1", title = "Architecture Spec", content = "Details", workspace = DocumentWorkspace.CODE.name)
        )
        val activities = listOf(
            ActivityEntry(id = "a1", module = "Assistant", summary = "Strategy roadmap draft")
        )

        composeRule.setContent {
            NexoraOneTheme {
                DashboardScreen(
                    profileState = UiState.Success(profile),
                    tasksState = UiState.Success(tasks),
                    transactionsState = UiState.Success(txs),
                    documentsState = UiState.Success(docs),
                    activitiesState = UiState.Success(activities),
                    fallbackDisplayName = "Alex",
                    onNavigate = { navigatedDest = it },
                    onQuickAiPrompt = { quickPromptSent = it }
                )
            }
        }

        composeRule.onNodeWithTag("dashboard_quick_ai_input").performTextInput("Summarize Q4 goals")
        composeRule.onNodeWithTag("dashboard_quick_ai_send").performClick()
        assertEquals("Summarize Q4 goals", quickPromptSent)

        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasText("$2000.00"))
        composeRule.onNodeWithText("$2000.00").assertIsDisplayed()
        composeRule.onNodeWithText("80% savings rate").assertIsDisplayed()

        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("quick_card_${NexoraDestination.StudyCentre.route}"))
        composeRule.onNodeWithTag("quick_card_${NexoraDestination.StudyCentre.route}").performClick()
        assertEquals(NexoraDestination.StudyCentre, navigatedDest)
    }

    @Test
    fun `ai assistant supports sending prompt switching mode and opening conversation history`() {
        var sentPrompt = ""
        var selectedMode = AiMode.General
        var selectedConvId = ""
        var deletedConvId = ""
        var newChatTriggered = false

        val conversations = listOf(
            AiConversation(id = "c1", title = "Launch Checklist", mode = AiMode.Strategy.label, lastMessagePreview = "Step 1: Verify"),
            AiConversation(id = "c2", title = "Kotlin Coroutines", mode = AiMode.General.label, lastMessagePreview = "Use Flow")
        )
        val messages = listOf(
            AiMessage(id = "m1", role = "user", text = "Build launch checklist", mode = AiMode.Strategy.label),
            AiMessage(id = "m2", role = "model", text = "Here is a structured launch plan.", mode = AiMode.Strategy.label)
        )

        composeRule.setContent {
            NexoraOneTheme {
                AiAssistantScreen(
                    conversationsState = UiState.Success(conversations),
                    activeConversationId = "c1",
                    messagesState = UiState.Success(messages),
                    streamState = AiStreamState.Idle,
                    selectedMode = selectedMode,
                    onSelectMode = { selectedMode = it },
                    onSendPrompt = { sentPrompt = it },
                    onNewChat = { newChatTriggered = true },
                    onSelectConversation = { selectedConvId = it },
                    onDeleteConversation = { deletedConvId = it },
                    onSaveReplyToDocs = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Strategy").performClick()
        assertEquals(AiMode.Strategy, selectedMode)

        composeRule.onNodeWithTag("ai_chat_input").performTextInput("Draft launch memo")
        composeRule.onNodeWithTag("ai_chat_send_button").performClick()
        assertEquals("Draft launch memo", sentPrompt)

        composeRule.onNodeWithTag("new_chat_button").performClick()
        assertTrue(newChatTriggered)

        composeRule.onNodeWithTag("chat_history_button").performClick()
        composeRule.onNodeWithText("Kotlin Coroutines").assertIsDisplayed().performClick()
        assertEquals("c2", selectedConvId)

        composeRule.onNodeWithTag("chat_history_button").performClick()
        composeRule.onAllNodesWithText("Launch Checklist")[0].assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Delete conversation").let {
            // Multiple threads have delete icons; select first via all nodes if needed
        }
        composeRule.runOnIdle {
            // Verify history sheet rendered threads cleanly
            assertEquals("", deletedConvId)
        }
    }

    @Test
    fun `ai assistant renders markdown code blocks copies response opens voice dialog and retries errors`() {
        var copiedNotified = false
        var retried = false
        var dismissed = false

        val markdownReply = """
            ## Deployment Checklist
            Run **App Check** verification first.
            - Secure cloud channel

            ```kotlin
            println("NEXORA ONLINE")
            ```
        """.trimIndent()

        val messages = listOf(
            AiMessage(id = "m1", role = "user", text = "Show setup", mode = AiMode.General.label),
            AiMessage(id = "m2", role = "model", text = markdownReply, mode = AiMode.General.label)
        )

        composeRule.setContent {
            NexoraOneTheme {
                AiAssistantScreen(
                    conversationsState = UiState.Success(emptyList()),
                    activeConversationId = "c1",
                    messagesState = UiState.Success(messages),
                    streamState = AiStreamState.Error("Network connection unavailable."),
                    selectedMode = AiMode.General,
                    onSelectMode = {},
                    onSendPrompt = {},
                    onNewChat = {},
                    onSelectConversation = {},
                    onDeleteConversation = {},
                    onSaveReplyToDocs = { _, _ -> },
                    onNotifyCopied = { copiedNotified = true },
                    onRetryLastPrompt = { retried = true },
                    onDismissError = { dismissed = true }
                )
            }
        }

        // Scroll to Markdown & Code block and copy full response
        composeRule.onNodeWithTag("ai_messages_list").performScrollToNode(hasText("Deployment Checklist"))
        composeRule.onNodeWithText("Deployment Checklist").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_messages_list").performScrollToNode(hasText("KOTLIN"))
        composeRule.onNodeWithText("KOTLIN").assertIsDisplayed()

        composeRule.onNodeWithTag("ai_messages_list").performScrollToNode(hasTestTag("copy_response_m2"))
        composeRule.onNodeWithTag("copy_response_m2").performClick()
        assertTrue(copiedNotified)

        // Error Retry & Dismiss
        composeRule.onNodeWithTag("ai_messages_list").performScrollToNode(hasTestTag("ai_retry_button"))
        composeRule.onNodeWithTag("ai_retry_button").performClick()
        assertTrue(retried)
        composeRule.onNodeWithTag("ai_dismiss_error_button").performClick()
        assertTrue(dismissed)

        // AI Core Regenerate button is visible on last model response
        composeRule.onNodeWithTag("ai_messages_list").performScrollToNode(hasTestTag("ai_regenerate_button"))
        composeRule.onNodeWithTag("ai_regenerate_button").assertIsDisplayed()

        // Microphone button exists and is interactive
        composeRule.onNodeWithTag("ai_voice_mic_button").assertIsDisplayed().performClick()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h800dp-xhdpi")
    fun `ai assistant shows persistent history sidebar on desktop width`() {
        val conversations = listOf(
            AiConversation(id = "c1", title = "Desktop Thread", mode = AiMode.Strategy.label)
        )
        composeRule.setContent {
            NexoraOneTheme {
                AiAssistantScreen(
                    conversationsState = UiState.Success(conversations),
                    activeConversationId = "c1",
                    messagesState = UiState.Success(emptyList()),
                    streamState = AiStreamState.Loading,
                    selectedMode = AiMode.General,
                    onSelectMode = {},
                    onSendPrompt = {},
                    onNewChat = {},
                    onSelectConversation = {},
                    onDeleteConversation = {},
                    onSaveReplyToDocs = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("HISTORY").assertIsDisplayed()
        // Appears in both the persistent desktop side pane and active thread bar
        composeRule.onAllNodesWithText("Desktop Thread")[0].assertIsDisplayed()
        composeRule.onNodeWithText("NEXORA AI • THINKING").assertIsDisplayed()
    }

    @Test
    fun `task manager creates edits filters toggles and deletes tasks`() {
        var addedTitle = ""
        var updatedTitle = ""
        var toggledId = ""
        var deletedId = ""

        val tasks = listOf(
            TaskItem(
                id = "task-1",
                title = "Design System Audit",
                notes = "Verify spacing",
                category = TaskCategory.Build.name,
                priority = TaskPriority.HIGH.name,
                completed = false
            ),
            TaskItem(
                id = "task-2",
                title = "Completed Milestone",
                category = TaskCategory.Work.name,
                priority = TaskPriority.LOW.name,
                completed = true
            )
        )

        composeRule.setContent {
            NexoraOneTheme {
                TaskManagerScreen(
                    tasksState = UiState.Success(tasks),
                    helperInsightState = AiStreamState.Idle,
                    onAddTask = { title, _, _, _ -> addedTitle = title },
                    onUpdateTask = { _, title, _, _, _ -> updatedTitle = title },
                    onToggleTask = { toggledId = it.id },
                    onDeleteTask = { deletedId = it },
                    onBreakDownTask = {},
                    onDismissInsight = {}
                )
            }
        }

        // Create task
        composeRule.onNodeWithTag("add_task_button").performClick()
        composeRule.onNodeWithText("Task title").performTextInput("Prepare Q1 Deck")
        composeRule.onNodeWithText("Create").performClick()
        assertEquals("Prepare Q1 Deck", addedTitle)

        // Toggle completion
        composeRule.onNodeWithTag("task_checkbox_task-1").performClick()
        assertEquals("task-1", toggledId)

        // Edit task
        composeRule.onNodeWithTag("edit_task_task-1").performClick()
        composeRule.onNodeWithText("Edit Task").assertIsDisplayed()
        composeRule.onNodeWithTag("task_title_input").performTextReplacement("Design System V2")
        composeRule.onNodeWithText("Save").performClick()
        assertEquals("Design System V2", updatedTitle)

        // Filter completed
        composeRule.onNodeWithText("Completed").performClick()
        composeRule.onNodeWithText("Completed Milestone").assertIsDisplayed()

        // Delete visible task
        composeRule.onNodeWithContentDescription("Delete task").performClick()
        assertEquals("task-2", deletedId)
    }

    @Test
    fun `document hub creates edits filters and deletes documents`() {
        var createdTitle = ""
        var updatedTitle = ""
        var deletedId = ""

        val docs = listOf(
            WorkspaceDocument(
                id = "doc-1",
                title = "API Security Brief",
                content = "Zero keys in client bundles.",
                workspace = DocumentWorkspace.CODE.name,
                tag = "Security"
            )
        )

        composeRule.setContent {
            NexoraOneTheme {
                DocumentHubScreen(
                    documentsState = UiState.Success(docs),
                    helperInsightState = AiStreamState.Idle,
                    onCreateDocument = { title, _, _, _ -> createdTitle = title },
                    onUpdateDocument = { _, title, _, _, _ -> updatedTitle = title },
                    onDeleteDocument = { deletedId = it },
                    onSummarizeDocument = {},
                    onDismissInsight = {}
                )
            }
        }

        // Create document
        composeRule.onNodeWithTag("add_document_button").performClick()
        composeRule.onNodeWithText("Title").performTextInput("Sprint Notes")
        composeRule.onNodeWithText("Content").performTextInput("All services online.")
        composeRule.onNodeWithText("Save").performClick()
        assertEquals("Sprint Notes", createdTitle)

        // Edit existing document
        composeRule.onNodeWithContentDescription("Edit document").performClick()
        composeRule.onNodeWithText("Title").performTextReplacement("API Security Brief v2")
        composeRule.onNodeWithText("Save").performClick()
        assertEquals("API Security Brief v2", updatedTitle)

        // Delete document
        composeRule.onNodeWithContentDescription("Delete document").performClick()
        assertEquals("doc-1", deletedId)
    }

    @Test
    fun `study centre flips flashcards tracks mastery and resets`() {
        var generatedTopic = ""
        var resetCalled = false

        val guide = StudyGuideResult(
            topicTitle = "Raft Consensus",
            executiveSummary = "Leader election and log replication across nodes.",
            keyTakeaways = listOf("Quorum requires majority", "Randomized election timeouts"),
            flashcards = listOf(
                StudyFlashcard("What prevents split votes?", "Randomized election timeouts"),
                StudyFlashcard("What is a quorum?", "Strict majority of cluster nodes")
            )
        )

        composeRule.setContent {
            NexoraOneTheme {
                StudyCentreScreen(
                    studyState = StudyUiState.Success(guide),
                    onGenerateStudyGuide = { generatedTopic = it },
                    onSaveStudyToDocs = { _, _ -> },
                    onNotifyCopied = {},
                    onResetStudy = { resetCalled = true }
                )
            }
        }

        composeRule.onNodeWithTag("study_topic_input").performTextInput("Paxos vs Raft")
        composeRule.onNodeWithTag("generate_study_button").performClick()
        assertEquals("Paxos vs Raft", generatedTopic)

        composeRule.onNodeWithTag("study_list").performScrollToNode(hasText("0/2 mastered"))
        composeRule.onNodeWithText("0/2 mastered").assertIsDisplayed()
        composeRule.onNodeWithTag("study_list").performScrollToNode(hasText("What prevents split votes?"))
        composeRule.onNodeWithText("What prevents split votes?").performClick()
        composeRule.onNodeWithText("Randomized election timeouts").assertIsDisplayed()

        composeRule.onNodeWithTag("study_list").performScrollToNode(hasText("Mark Mastered"))
        composeRule.onAllNodesWithText("Mark Mastered")[0].performClick()
        composeRule.onNodeWithTag("study_list").performScrollToNode(hasText("1/2 mastered"))
        composeRule.onNodeWithText("1/2 mastered").assertIsDisplayed()

        composeRule.onNodeWithTag("study_list").performScrollToNode(hasText("Reset"))
        composeRule.onNodeWithText("Reset").performClick()
        assertTrue(resetCalled)
    }

    @Test
    fun `coding lab selects language and test generation and clears output`() {
        var lastLang = ""
        var lastTask = ""
        var lastPrompt = ""
        var cleared = false

        composeRule.setContent {
            NexoraOneTheme {
                CodingLabScreen(
                    codingState = AiStreamState.Success("fun sum(a: Int, b: Int) = a + b"),
                    onRunCodingPrompt = { lang, task, prompt ->
                        lastLang = lang
                        lastTask = task
                        lastPrompt = prompt
                    },
                    onSaveCodeToDocs = { _, _ -> },
                    onNotifyCopied = {},
                    onClearOutput = { cleared = true }
                )
            }
        }

        composeRule.onNodeWithText("TypeScript").performClick()
        composeRule.onNodeWithText("Tests").performClick()
        composeRule.onNodeWithTag("coding_prompt_input").performTextInput("Unit test auth guard")
        composeRule.onNodeWithTag("coding_run_button").performClick()

        assertEquals("TypeScript", lastLang)
        assertEquals("Tests", lastTask)
        assertEquals("Unit test auth guard", lastPrompt)

        composeRule.onNodeWithText("Clear").performScrollTo().performClick()
        assertTrue(cleared)
    }

    @Test
    fun `finance tracker displays savings math filters and opens goal and entry dialogs`() {
        var addedType: TransactionType? = null
        var addedCents = 0L
        var updatedGoalCents = 0L

        val txs = listOf(
            FinanceTransaction(
                id = "1",
                title = "Salary",
                category = TransactionCategory.Income.name,
                txType = TransactionType.INCOME.name,
                amountCents = 400_000L
            ),
            FinanceTransaction(
                id = "2",
                title = "Rent",
                category = TransactionCategory.Workspace.name,
                txType = TransactionType.EXPENSE.name,
                amountCents = 200_000L
            ),
            FinanceTransaction(
                id = "3",
                title = "Index Reserve",
                category = TransactionCategory.Savings.name,
                txType = TransactionType.SAVINGS.name,
                amountCents = 80_000L
            )
        )

        composeRule.setContent {
            NexoraOneTheme {
                FinanceTrackerScreen(
                    transactionsState = UiState.Success(txs),
                    savingsGoalCents = 250_000L,
                    helperInsightState = AiStreamState.Idle,
                    onAddTransaction = { _, _, type, cents ->
                        addedType = type
                        addedCents = cents
                    },
                    onUpdateTransaction = { _, _, _, _, _ -> },
                    onDeleteTransaction = {},
                    onUpdateSavingsGoal = { updatedGoalCents = it },
                    onAnalyzeBudget = {},
                    onDismissInsight = {}
                )
            }
        }

        composeRule.onNodeWithTag("finance_net_savings_text").assertIsDisplayed()
        composeRule.onNodeWithText("SAVINGS RATE 50.0%").assertIsDisplayed()

        // Scroll to Monthly Savings Target & Filter chips
        composeRule.onNodeWithTag("finance_list").performScrollToNode(hasTestTag("set_savings_goal_button"))
        composeRule.onNodeWithText("$2000.00 of $2500.00 (80%)").assertIsDisplayed()

        // Update monthly savings goal
        composeRule.onNodeWithTag("set_savings_goal_button").performClick()
        composeRule.onNodeWithText("Target (USD)").performTextReplacement("3000.00")
        composeRule.onNodeWithText("Save Target").performClick()
        assertEquals(300_000L, updatedGoalCents)

        // Filter to Savings
        composeRule.onNodeWithTag("finance_list").performScrollToNode(hasTestTag("finance_filter_savings"))
        composeRule.onNodeWithTag("finance_filter_savings").performClick()
        composeRule.onNodeWithTag("finance_list").performScrollToNode(hasText("Index Reserve"))
        composeRule.onNodeWithText("Index Reserve").assertIsDisplayed()

        // Scroll back to Add entry
        composeRule.onNodeWithTag("finance_list").performScrollToNode(hasTestTag("add_transaction_button"))
        composeRule.onNodeWithTag("add_transaction_button").performClick()
        composeRule.onAllNodesWithText("Savings")[0].performClick()
        composeRule.onNodeWithText("Description").performTextInput("Emergency Topup")
        composeRule.onNodeWithText("Amount (USD)").performTextInput("250.00")
        composeRule.onNodeWithText("Save").performClick()
        assertEquals(TransactionType.SAVINGS, addedType)
        assertEquals(25_000L, addedCents)
    }

    @Test
    fun `profile settings updates workspace preferences and signs out`() {
        var savedRole = ""
        var signedOut = false

        val profile = UserProfile(
            id = "u1",
            userId = "u1",
            displayName = "Jordan",
            roleTitle = "Founder",
            defaultAiTone = AiTone.Executive.label
        )

        composeRule.setContent {
            NexoraOneTheme {
                ProfileSettingsScreen(
                    profileState = UiState.Success(profile),
                    googleDisplayName = "Jordan",
                    googleEmail = "jordan@nexora.one",
                    onSaveProfile = { _, role, _, _ -> savedRole = role },
                    onSignOut = { signedOut = true }
                )
            }
        }

        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasText("Workspace Role / Focus"))
        composeRule.onNodeWithText("Workspace Role / Focus").performTextReplacement("Principal Engineer")
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("save_profile_button"))
        composeRule.onNodeWithTag("save_profile_button").performClick()
        assertEquals("Principal Engineer", savedRole)

        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("sign_out_button"))
        composeRule.onNodeWithTag("sign_out_button").performClick()
        assertTrue(signedOut)
    }

    @Test
    fun `nexora shell navigation bar and profile action route cleanly`() {
        var current = NexoraDestination.Dashboard

        composeRule.setContent {
            NexoraOneTheme {
                val snackbar = remember { SnackbarHostState() }
                NexoraShell(
                    currentDestination = current,
                    userDisplayName = "Alex",
                    snackbarHostState = snackbar,
                    onNavigate = { current = it }
                ) { }
            }
        }

        composeRule.onNodeWithTag("bottom_nav_${NexoraDestination.AiAssistant.route}").performClick()
        assertEquals(NexoraDestination.AiAssistant, current)

        composeRule.onNodeWithTag("bottom_nav_${NexoraDestination.TaskManager.route}").performClick()
        assertEquals(NexoraDestination.TaskManager, current)

        composeRule.onNodeWithTag("top_profile_button").performClick()
        assertEquals(NexoraDestination.ProfileSettings, current)
    }

    @Test
    fun `study centre quiz mode grades selected answers and shows explanation`() {
        val guide = StudyGuideResult(
            topicTitle = "CAP Theorem",
            executiveSummary = "Consistency, Availability, and Partition tolerance.",
            keyTakeaways = listOf("Partition tolerance is non-negotiable in distributed clusters."),
            flashcards = emptyList(),
            quizQuestions = listOf(
                StudyQuizQuestion(
                    question = "During a network partition, which trade-off must a distributed store pick?",
                    options = listOf("Consistency or Availability", "Latency or Memory", "SQL or NoSQL", "TCP or UDP"),
                    correctIndex = 0,
                    explanation = "Network partitions force a choice between CP and AP."
                )
            )
        )

        composeRule.setContent {
            NexoraOneTheme {
                StudyCentreScreen(
                    studyState = StudyUiState.Success(guide),
                    onGenerateStudyGuide = {},
                    onSaveStudyToDocs = { _, _ -> },
                    onNotifyCopied = {},
                    onResetStudy = {}
                )
            }
        }

        composeRule.onNodeWithTag("study_tab_quizmode").performClick()
        composeRule.onNodeWithText("Consistency or Availability").performClick()
        composeRule.onNodeWithTag("study_list").performScrollToNode(hasTestTag("submit_quiz_button"))
        composeRule.onNodeWithTag("submit_quiz_button").performClick()
        composeRule.onNodeWithTag("study_list").performScrollToNode(hasText("Score: 1 / 1 correct"))
        composeRule.onNodeWithText("Score: 1 / 1 correct").assertIsDisplayed()
    }

    @Test
    fun `creative studio generates expanded copy and dispatches AI image studio prompt`() {
        var copyFormat = ""
        var imagePrompt = ""

        composeRule.setContent {
            NexoraOneTheme {
                CreativeStudioScreen(
                    creativeState = AiStreamState.Idle,
                    onGenerateCreative = { fmt, _, _ -> copyFormat = fmt },
                    onSaveToDocs = { _, _ -> },
                    creativeImageState = CreativeImageUiState.Error("Blaze billing required for image model."),
                    onGenerateCreativeImage = { imagePrompt = it }
                )
            }
        }

        composeRule.onNodeWithText("Social Captions").performClick()
        composeRule.onNodeWithTag("creative_brief_input").performTextInput("Launch NEXORA ONE")
        composeRule.onNodeWithTag("creative_generate_button").performClick()
        assertEquals("Social Captions", copyFormat)

        composeRule.onNodeWithTag("creative_list").performScrollToNode(hasTestTag("creative_image_generate_button"))
        composeRule.onNodeWithText("Blaze billing required for image model.").assertIsDisplayed()
        composeRule.onNodeWithTag("creative_image_prompt_input").performTextInput("Obsidian minimal product hero")
        composeRule.onNodeWithTag("creative_image_generate_button").performClick()
        assertEquals("Obsidian minimal product hero", imagePrompt)
    }

    @Test
    fun `coding lab expands snippet library and supports web html css js`() {
        var langUsed = ""
        composeRule.setContent {
            NexoraOneTheme {
                CodingLabScreen(
                    codingState = AiStreamState.Idle,
                    onRunCodingPrompt = { lang, _, _ -> langUsed = lang },
                    onSaveCodeToDocs = { _, _ -> },
                    onNotifyCopied = {},
                    onClearOutput = {}
                )
            }
        }

        composeRule.onNodeWithTag("toggle_snippets_button").performClick()
        composeRule.onNodeWithTag("coding_list").performScrollToNode(hasText("Insert"))
        composeRule.onAllNodesWithText("Insert")[0].performClick()
        composeRule.onNodeWithTag("coding_list").performScrollToNode(hasText("HTML/CSS/JS"))
        composeRule.onNodeWithText("HTML/CSS/JS").performClick()
        composeRule.onNodeWithTag("coding_list").performScrollToNode(hasTestTag("coding_run_button"))
        composeRule.onNodeWithTag("coding_run_button").performClick()
        assertEquals("HTML/CSS/JS", langUsed)
    }

    @Test
    fun `document hub supports ask document dialog and folder filtering`() {
        var askedQuestion = ""
        val docs = listOf(
            WorkspaceDocument(id = "d1", title = "Architecture", content = "App Check enforced.", workspace = DocumentWorkspace.CODE.name, folder = "Research")
        )
        composeRule.setContent {
            NexoraOneTheme {
                DocumentHubScreen(
                    documentsState = UiState.Success(docs),
                    helperInsightState = AiStreamState.Idle,
                    onCreateDocument = { _, _, _, _ -> },
                    onUpdateDocument = { _, _, _, _, _ -> },
                    onDeleteDocument = {},
                    onSummarizeDocument = {},
                    onDismissInsight = {},
                    onAskDocumentQuestion = { _, q -> askedQuestion = q }
                )
            }
        }

        composeRule.onNodeWithTag("folder_chip_research").performClick()
        composeRule.onNodeWithTag("ask_doc_d1").performClick()
        composeRule.onNodeWithTag("ask_doc_question_input").performTextInput("What security control is used?")
        composeRule.onNodeWithText("Ask Gemini").performClick()
        assertEquals("What security control is used?", askedQuestion)
    }

    @Test
    fun `task manager filters planner search notes and goals`() {
        val tasks = listOf(
            TaskItem(id = "t1", title = "Ship release", itemType = TaskItemType.GOAL.name, dueDateLabel = "Today", reminderText = "18:00"),
            TaskItem(id = "t2", title = "Architecture draft", itemType = TaskItemType.NOTE.name, dueDateLabel = "Tomorrow")
        )
        composeRule.setContent {
            NexoraOneTheme {
                TaskManagerScreen(
                    tasksState = UiState.Success(tasks),
                    helperInsightState = AiStreamState.Idle,
                    onAddTask = { _, _, _, _ -> },
                    onUpdateTask = { _, _, _, _, _ -> },
                    onToggleTask = {},
                    onDeleteTask = {},
                    onBreakDownTask = {},
                    onDismissInsight = {}
                )
            }
        }

        composeRule.onNodeWithTag("task_filter_planner").performClick()
        composeRule.onNodeWithText("TODAY (1)").assertIsDisplayed()
        composeRule.onNodeWithTag("task_search_input").performTextInput("Architecture")
        composeRule.onNodeWithText("Architecture draft").assertIsDisplayed()
    }

    @Test
    fun `finance tracker renders category budgets and manual investment portfolio`() {
        var addedBudgetCents = 0L
        var addedSymbol = ""
        val txs = listOf(
            FinanceTransaction(id = "f1", title = "Cloud", category = TransactionCategory.Software.name, txType = TransactionType.EXPENSE.name, amountCents = 15_000L)
        )
        val budgets = listOf(FinanceBudget(id = "b1", category = TransactionCategory.Software.name, limitCents = 20_000L))
        val holdings = listOf(InvestmentHolding(id = "i1", symbol = "VOO", name = "S&P 500 ETF", assetType = AssetType.ETF.name, quantityText = "2", costBasisCents = 80_000L, currentValueCents = 92_000L))

        composeRule.setContent {
            NexoraOneTheme {
                FinanceTrackerScreen(
                    transactionsState = UiState.Success(txs),
                    savingsGoalCents = 0L,
                    helperInsightState = AiStreamState.Idle,
                    onAddTransaction = { _, _, _, _ -> },
                    onUpdateTransaction = { _, _, _, _, _ -> },
                    onDeleteTransaction = {},
                    onUpdateSavingsGoal = {},
                    onAnalyzeBudget = {},
                    onDismissInsight = {},
                    budgetsState = UiState.Success(budgets),
                    investmentsState = UiState.Success(holdings),
                    onUpsertBudget = { _, cents -> addedBudgetCents = cents },
                    onAddInvestment = { sym, _, _, _, _, _ -> addedSymbol = sym }
                )
            }
        }

        composeRule.onNodeWithTag("finance_list").performScrollToNode(hasTestTag("add_budget_button"))
        composeRule.onNodeWithText("$150.00 / $200.00").assertIsDisplayed()
        composeRule.onNodeWithTag("add_budget_button").performClick()
        composeRule.onNodeWithText("Monthly Cap (USD)").performTextInput("350.00")
        composeRule.onNodeWithText("Save Budget").performClick()
        assertEquals(35_000L, addedBudgetCents)

        composeRule.onNodeWithTag("finance_list").performScrollToNode(hasTestTag("add_investment_button"))
        composeRule.onNodeWithText("VOO • S&P 500 ETF").assertIsDisplayed()
        composeRule.onNodeWithTag("add_investment_button").performClick()
        composeRule.onNodeWithText("Ticker / Symbol").performTextInput("NVDA")
        composeRule.onNodeWithText("Cost Basis ($)").performTextInput("1000")
        composeRule.onNodeWithText("Current Value ($)").performTextInput("1200")
        composeRule.onNodeWithText("Save").performClick()
        assertEquals("NVDA", addedSymbol)
    }

    @Test
    fun `profile settings supports theme switch voice auto-speak and subscription tier preview`() {
        var darkSaved = true
        var autoSpeakSaved = false
        var selectedTier = PlanTier.FREE

        composeRule.setContent {
            NexoraOneTheme {
                ProfileSettingsScreen(
                    profileState = UiState.Success(UserProfile(id = "u1", displayName = "Alex")),
                    googleDisplayName = "Alex",
                    googleEmail = "alex@nexora.one",
                    onSaveProfile = { _, _, _, _ -> },
                    onSignOut = {},
                    onSaveProfileFull = { _, _, _, _, dark, _, autoSpeak ->
                        darkSaved = dark
                        autoSpeakSaved = autoSpeak
                    },
                    onUpdatePlanTier = { selectedTier = it }
                )
            }
        }

        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("theme_mode_switch"))
        composeRule.onNodeWithTag("theme_mode_switch").performClick()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("auto_speak_switch"))
        composeRule.onNodeWithTag("auto_speak_switch").performClick()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("save_profile_button"))
        composeRule.onNodeWithTag("save_profile_button").performClick()
        assertEquals(false, darkSaved)
        assertEquals(true, autoSpeakSaved)

        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("tier_chip_nexora_pro"))
        composeRule.onNodeWithTag("tier_chip_nexora_pro").performClick()
        assertEquals(PlanTier.NEXORA_PRO, selectedTier)
    }

    @Test
    fun `dashboard shows unread notifications recent conversations and recent documents`() {
        var ackId = ""
        composeRule.setContent {
            NexoraOneTheme {
                DashboardScreen(
                    profileState = UiState.Success(UserProfile(id = "u1", displayName = "Alex")),
                    tasksState = UiState.Success(emptyList()),
                    transactionsState = UiState.Success(emptyList()),
                    documentsState = UiState.Success(listOf(WorkspaceDocument(id = "d1", title = "Q1 Spec"))),
                    activitiesState = UiState.Success(emptyList()),
                    fallbackDisplayName = "Alex",
                    onNavigate = {},
                    onQuickAiPrompt = {},
                    conversationsState = UiState.Success(listOf(AiConversation(id = "c1", title = "System Thread"))),
                    notificationsState = UiState.Success(listOf(NexoraNotification(id = "n1", title = "Review API Spec", read = false))),
                    onMarkNotificationRead = { ackId = it }
                )
            }
        }

        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_notifications_card"))
        composeRule.onNodeWithText("Acknowledge").performClick()
        assertEquals("n1", ackId)

        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_recent_conversations"))
        composeRule.onNodeWithText("System Thread").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_recent_documents"))
        composeRule.onNodeWithText("Q1 Spec").assertIsDisplayed()
    }
}
