package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActivityEntry
import com.example.data.model.AiConversation
import com.example.data.model.FinanceTransaction
import com.example.data.model.NexoraNotification
import com.example.data.model.PlanTier
import com.example.data.model.TaskItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceDocument
import com.example.data.model.calculateFinanceSummary
import com.example.ui.components.NexoraCard
import com.example.ui.components.NexoraMetricTile
import com.example.ui.components.UsageTelemetryBarChart
import com.example.ui.components.formatUsdCents
import com.example.ui.navigation.NexoraDestination
import com.example.ui.theme.NexoraTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    profileState: UiState<UserProfile?>,
    tasksState: UiState<List<TaskItem>>,
    transactionsState: UiState<List<FinanceTransaction>>,
    documentsState: UiState<List<WorkspaceDocument>>,
    activitiesState: UiState<List<ActivityEntry>>,
    fallbackDisplayName: String,
    onNavigate: (NexoraDestination) -> Unit,
    onQuickAiPrompt: (String) -> Unit,
    conversationsState: UiState<List<AiConversation>> = UiState.Success(emptyList()),
    notificationsState: UiState<List<NexoraNotification>> = UiState.Success(emptyList()),
    onSelectConversation: (String) -> Unit = {},
    onMarkNotificationRead: (String) -> Unit = {}
) {
    val colors = NexoraTheme.colors
    val profile = (profileState as? UiState.Success)?.data
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val documents = (documentsState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifications = remember(notifications) { notifications.filter { !it.read } }

    val isCompact = profile?.compactMode == true
    val isInitialLoading = tasksState is UiState.Loading ||
        transactionsState is UiState.Loading ||
        documentsState is UiState.Loading
    val syncErrorMessage = listOf(profileState, tasksState, transactionsState, documentsState, activitiesState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()
        ?.message

    val userName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
    val pendingTasks = tasks.count { !it.completed }
    val completedTasks = tasks.count { it.completed }
    val financeSummary = remember(transactions, profile?.savingsGoalCents) {
        calculateFinanceSummary(transactions, profile?.savingsGoalCents ?: 0L)
    }
    val netBalanceCents = financeSummary.netSavingsCents
    val aiQueries = (profile?.aiQueriesCount ?: 0L).toInt()
    val planTier = PlanTier.fromRaw(profile?.planTier)

    var quickPrompt by remember { mutableStateOf("") }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(if (isCompact) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.graphite,
                border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_nexora_hero_1797448753693),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (colors.isDark) 0.24f else 0.12f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        colors.abyss.copy(alpha = 0.92f),
                                        colors.abyss.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.blueContainer,
                                border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "SYSTEM ONLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.electricBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.graphiteElevated,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Text(
                                    text = planTier.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.silverMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = profile?.roleTitle?.ifBlank { "Intelligence Workspace" } ?: "Intelligence Workspace",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.silverMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "$greeting, ${userName.split(" ").firstOrNull() ?: userName}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.silver
                        )
                        Text(
                            text = when {
                                isInitialLoading -> "Synchronizing workspace telemetry with Firestore..."
                                pendingTasks == 0 && documents.isEmpty() ->
                                    "Your command deck is ready. Launch Gemini AI or create your first task, ledger entry, or study guide."
                                else ->
                                    "You have $pendingTasks active tasks, ${documents.size} saved documents, and $aiQueries AI intelligence runs."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.silverMuted
                        )
                    }
                }
            }
        }

        if (unreadNotifications.isNotEmpty()) {
            item {
                NexoraCard(
                    highlightAccent = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 920.dp)
                        .testTag("dashboard_notifications_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = colors.amber, modifier = Modifier.size(18.dp))
                            Text(
                                text = "WORKSPACE ALERTS (${unreadNotifications.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.amber
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        unreadNotifications.take(3).forEach { notif ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(notif.title, style = MaterialTheme.typography.titleSmall, color = colors.silver)
                                        if (notif.message.isNotBlank()) {
                                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = colors.silverMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    TextButton(onClick = { onMarkNotificationRead(notif.id) }) {
                                        Text("Acknowledge", color = colors.electricBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!syncErrorMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.rose.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.rose.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 920.dp)
                ) {
                    Text(
                        text = "Cloud sync notice: $syncErrorMessage",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.rose,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            NexoraCard(
                highlightAccent = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.electricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "AI Assistant Quick-Access",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.silver
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { onNavigate(NexoraDestination.AiAssistant) }
                            .testTag("open_ai_assistant_chip")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.blueContainer
                        ) {
                            Text(
                                text = "Open Full Console",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.electricBlue,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = quickPrompt,
                        onValueChange = { quickPrompt = it },
                        placeholder = {
                            Text(
                                "Ask Nexora Gemini anything...",
                                color = colors.silverMuted
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.electricBlue,
                            unfocusedBorderColor = colors.slateBorder,
                            focusedTextColor = colors.silver,
                            unfocusedTextColor = colors.silver,
                            focusedContainerColor = colors.abyss,
                            unfocusedContainerColor = colors.abyss
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_quick_ai_input")
                    )
                    FilledIconButton(
                        onClick = {
                            if (quickPrompt.isNotBlank()) {
                                val prompt = quickPrompt
                                quickPrompt = ""
                                onQuickAiPrompt(prompt)
                            } else {
                                onNavigate(NexoraDestination.AiAssistant)
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = colors.electricBlue,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("dashboard_quick_ai_send")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Launch AI prompt"
                        )
                    }
                }
            }
        }

        item {
            val balanceText = if (transactionsState is UiState.Loading) "..." else formatUsdCents(netBalanceCents)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 2
            ) {
                NexoraMetricTile(
                    label = "Active Tasks",
                    value = if (tasksState is UiState.Loading) "..." else pendingTasks.toString(),
                    subtitle = "$completedTasks completed",
                    icon = Icons.Outlined.TaskAlt,
                    accent = colors.electricBlue,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp),
                    onClick = { onNavigate(NexoraDestination.TaskManager) }
                )
                NexoraMetricTile(
                    label = "Net Savings",
                    value = balanceText,
                    subtitle = if (financeSummary.incomeCents > 0L) {
                        String.format(Locale.US, "%.0f%% savings rate", financeSummary.savingsRatePercent)
                    } else {
                        "${transactions.size} ledger entries"
                    },
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accent = if (netBalanceCents >= 0L) colors.emerald else colors.rose,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp),
                    onClick = { onNavigate(NexoraDestination.FinanceTracker) }
                )
                NexoraMetricTile(
                    label = "Document Hub",
                    value = if (documentsState is UiState.Loading) "..." else documents.size.toString(),
                    subtitle = "Notes, PDFs & code",
                    icon = Icons.Outlined.Description,
                    accent = colors.violet,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp),
                    onClick = { onNavigate(NexoraDestination.DocumentHub) }
                )
                NexoraMetricTile(
                    label = "AI Queries",
                    value = if (profileState is UiState.Loading) "..." else aiQueries.toString(),
                    subtitle = "${planTier.label} (${aiQueries}/${planTier.dailyAiQuota})",
                    icon = Icons.Outlined.Bolt,
                    accent = colors.electricBlue,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp),
                    onClick = { onNavigate(NexoraDestination.AiAssistant) }
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "QUICK-ACCESS WORKSPACES",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.silverMuted
                )

                val quickWorkspaces = remember {
                    listOf(
                        NexoraDestination.StudyCentre to Icons.Outlined.School,
                        NexoraDestination.CreativeStudio to Icons.Outlined.Palette,
                        NexoraDestination.CodingLab to Icons.Outlined.Code,
                        NexoraDestination.DocumentHub to Icons.Outlined.Description,
                        NexoraDestination.TaskManager to Icons.Outlined.TaskAlt,
                        NexoraDestination.FinanceTracker to Icons.Outlined.AccountBalanceWallet
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    maxItemsInEachRow = 3
                ) {
                    quickWorkspaces.forEach { (dest, icon) ->
                        NexoraCard(
                            onClick = { onNavigate(dest) },
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 148.dp)
                                .testTag("quick_card_${dest.route}")
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = dest.title,
                                tint = colors.electricBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = dest.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.silver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dest.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.silverMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (conversations.isNotEmpty()) {
            item {
                NexoraCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 920.dp)
                        .testTag("dashboard_recent_conversations")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT CONVERSATIONS",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.silverMuted
                        )
                        TextButton(onClick = { onNavigate(NexoraDestination.AiAssistant) }) {
                            Text("View All", color = colors.electricBlue)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        conversations.take(3).forEach { conv ->
                            Surface(
                                onClick = {
                                    onSelectConversation(conv.id)
                                    onNavigate(NexoraDestination.AiAssistant)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.silver,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (conv.lastMessagePreview.isNotBlank()) {
                                            Text(
                                                text = conv.lastMessagePreview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.silverMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(conv.mode.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.electricBlue)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (documents.isNotEmpty()) {
            item {
                NexoraCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 920.dp)
                        .testTag("dashboard_recent_documents")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT DOCUMENTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.silverMuted
                        )
                        TextButton(onClick = { onNavigate(NexoraDestination.DocumentHub) }) {
                            Text("Open Hub", color = colors.electricBlue)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        documents.take(3).forEach { doc ->
                            Surface(
                                onClick = { onNavigate(NexoraDestination.DocumentHub) },
                                shape = RoundedCornerShape(12.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Description, contentDescription = null, tint = colors.violet, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.title, style = MaterialTheme.typography.titleSmall, color = colors.silver, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${doc.workspace} • ${doc.folder.ifBlank { "General" }}", style = MaterialTheme.typography.bodySmall, color = colors.silverMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                Text(
                    text = "USAGE STATISTICS",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.silverMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Workspace Activity Distribution",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.silver
                )
                Spacer(modifier = Modifier.height(10.dp))
                val quotaRatio = (aiQueries.toFloat() / planTier.dailyAiQuota.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${planTier.label} Allowance", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                    Text("$aiQueries / ${planTier.dailyAiQuota} AI runs", style = MaterialTheme.typography.labelSmall, color = colors.electricBlue)
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { quotaRatio },
                    color = colors.electricBlue,
                    trackColor = colors.abyss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                UsageTelemetryBarChart(
                    bars = listOf(
                        "AI" to aiQueries,
                        "Tasks" to tasks.size,
                        "Done" to completedTasks,
                        "Docs" to documents.size,
                        "Ledger" to transactions.size
                    )
                )
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
            ) {
                Text(
                    text = "RECENT ACTIVITIES",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.silverMuted
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (activities.isEmpty()) {
                    Text(
                        text = "No activity recorded yet. Start by asking Gemini AI, adding a task, or logging an expense.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.silverMuted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    val timeFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        activities.take(6).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.blueContainer
                                    ) {
                                        Text(
                                            text = entry.module.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.electricBlue,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = entry.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.silver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = entry.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "Now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.silverMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
