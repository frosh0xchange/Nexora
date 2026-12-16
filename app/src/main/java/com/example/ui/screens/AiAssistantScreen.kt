package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.AiMode
import com.example.data.model.UiState
import com.example.ui.AiStreamState
import com.example.ui.components.NexoraCard
import com.example.ui.components.NexoraMarkdownText
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.NexoraTheme
import com.example.ui.voice.rememberNexoraVoiceController
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    conversationsState: UiState<List<AiConversation>>,
    activeConversationId: String?,
    messagesState: UiState<List<AiMessage>>,
    streamState: AiStreamState,
    selectedMode: AiMode,
    onSelectMode: (AiMode) -> Unit,
    onSendPrompt: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSaveReplyToDocs: (String, String) -> Unit,
    onNotifyCopied: () -> Unit = {},
    onRetryLastPrompt: () -> Unit = {},
    onDismissError: () -> Unit = {},
    onRenameConversation: (String, String) -> Unit = { _, _ -> },
    onRegenerateLastResponse: () -> Unit = {},
    voiceSpeechRate: Float = 1.0f,
    autoSpeakAi: Boolean = false
) {
    val colors = NexoraTheme.colors
    var inputText by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var renamingConversation by remember { mutableStateOf<AiConversation?>(null) }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }
    var showVoiceFallbackBanner by remember { mutableStateOf(false) }
    var pendingAutoSpeak by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val voiceController = rememberNexoraVoiceController(initialSpeechRate = voiceSpeechRate)
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val activeConversation = conversations.firstOrNull { it.id == activeConversationId }
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val listState = rememberLazyListState()

    val isBusy = streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming
    val lastModelMessageId = messages.lastOrNull { it.role == "model" }?.id

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showVoiceFallbackBanner = false
            voiceController.startListening { transcript ->
                inputText = if (inputText.isBlank()) transcript else "$inputText $transcript"
            }
        } else {
            showVoiceFallbackBanner = true
        }
    }

    LaunchedEffect(voiceSpeechRate) {
        voiceController.updateSpeechRate(voiceSpeechRate)
    }

    LaunchedEffect(streamState, messages.size, autoSpeakAi) {
        if (streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming) {
            pendingAutoSpeak = true
        } else if (streamState is AiStreamState.Idle && pendingAutoSpeak) {
            pendingAutoSpeak = false
            if (autoSpeakAi) {
                val latestReply = messages.lastOrNull { it.role == "model" }
                if (latestReply != null) {
                    voiceController.speak(
                        messageId = latestReply.id.ifBlank { latestReply.text.hashCode().toString() },
                        rawText = latestReply.text
                    )
                }
            }
        }
    }

    LaunchedEffect(messages.size, streamState) {
        val totalItems = messages.size + if (streamState !is AiStreamState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val starterPrompts = remember {
        listOf(
            "Build a 90-minute deep work sprint plan for today",
            "Compare SQL vs NoSQL trade-offs with a sample schema",
            "Write a clean Kotlin coroutine retry helper with exponential backoff",
            "Draft a crisp executive status update for a product launch"
        )
    }

    fun submitCurrentPrompt() {
        if (inputText.isNotBlank() && !isBusy) {
            val prompt = inputText
            inputText = ""
            if (voiceController.isSpeaking) {
                voiceController.stopSpeaking()
            }
            onSendPrompt(prompt)
        }
    }

    fun handleMicToggle() {
        if (voiceController.isListening) {
            voiceController.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            showVoiceFallbackBanner = false
            voiceController.startListening { transcript ->
                inputText = if (inputText.isBlank()) transcript else "$inputText $transcript"
            }
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showSideHistory = maxWidth >= 780.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showSideHistory) {
                Surface(
                    color = colors.abyss,
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "HISTORY",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.electricBlue
                                )
                                Text(
                                    text = "${conversations.size} threads",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.silverMuted
                                )
                            }
                            IconButton(
                                onClick = onNewChat,
                                modifier = Modifier.testTag("desktop_new_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddComment,
                                    contentDescription = "New chat",
                                    tint = colors.electricBlue
                                )
                            }
                        }
                        HorizontalDivider(color = colors.slateBorder.copy(alpha = 0.7f))
                        ConversationHistoryContent(
                            conversationsState = conversationsState,
                            activeConversationId = activeConversationId,
                            onSelectConversation = onSelectConversation,
                            onRenameConversation = { renamingConversation = it },
                            onDeleteConversation = onDeleteConversation,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                VerticalDivider(color = colors.slateBorder)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 880.dp)
                ) {
                    // Mode selector + New Chat + History
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(AiMode.entries) { mode ->
                                val active = mode == selectedMode
                                FilterChip(
                                    selected = active,
                                    onClick = { onSelectMode(mode) },
                                    label = { Text(mode.label) },
                                    colors = nexoraFilterChipColors(),
                                    border = nexoraFilterChipBorder(active)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onNewChat,
                                modifier = Modifier.testTag("new_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddComment,
                                    contentDescription = "New chat",
                                    tint = colors.electricBlue
                                )
                            }
                            if (!showSideHistory) {
                                IconButton(
                                    onClick = { showHistorySheet = true },
                                    modifier = Modifier.testTag("chat_history_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = "Conversation history",
                                        tint = if (conversations.isNotEmpty()) colors.silver else colors.silverMuted
                                    )
                                }
                            }
                        }
                    }

                    if (activeConversation != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.abyss,
                            border = BorderStroke(1.dp, colors.slateBorder.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeConversation.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.silver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${conversations.size} saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.electricBlue
                                )
                                IconButton(
                                    onClick = { renamingConversation = activeConversation },
                                    modifier = Modifier.testTag("rename_active_conversation_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Rename conversation",
                                        tint = colors.silverMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Messages list
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("ai_messages_list"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        if (messagesState is UiState.Loading) {
                            item {
                                NexoraCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = colors.electricBlue,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Syncing conversation history...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.silverMuted
                                        )
                                    }
                                }
                            }
                        } else if (messagesState is UiState.Error) {
                            item {
                                NexoraCard {
                                    Text(
                                        text = messagesState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.rose
                                    )
                                }
                            }
                        } else if (messages.isEmpty() && streamState is AiStreamState.Idle) {
                            item {
                                NexoraCard(highlightAccent = true) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = colors.electricBlue
                                        )
                                        Text(
                                            text = "NEXORA Intelligence Core",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.silver
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Context-aware Gemini assistant with live streaming, voice interaction, Markdown & code formatting, and cloud-synced conversation history.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.silverMuted
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        starterPrompts.forEach { prompt ->
                                            Surface(
                                                onClick = { onSendPrompt(prompt) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = colors.abyss,
                                                border = BorderStroke(1.dp, colors.slateBorder)
                                            ) {
                                                Text(
                                                    text = prompt,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.silver,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                            val isUser = msg.role == "user"
                            val bubbleKey = msg.id.ifBlank { msg.text.hashCode().toString() }
                            val isSpeakingThis = voiceController.speakingMessageId == bubbleKey && voiceController.isSpeaking
                            val isLastModel = !isUser && msg.id == lastModelMessageId

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isUser) 18.dp else 4.dp,
                                        bottomEnd = if (isUser) 4.dp else 18.dp
                                    ),
                                    color = if (isUser) colors.blueContainer else colors.graphite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isUser) colors.electricBlue.copy(alpha = 0.45f) else colors.slateBorder
                                    ),
                                    modifier = Modifier.widthIn(max = 680.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (isUser) "YOU" else "NEXORA AI • ${msg.mode.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isUser) colors.electricBlue else colors.silverMuted
                                            )
                                            if (!isUser) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    IconButton(
                                                        onClick = {
                                                            if (isSpeakingThis) {
                                                                if (voiceController.isPaused) {
                                                                    voiceController.resumeSpeaking()
                                                                } else {
                                                                    voiceController.pauseSpeaking()
                                                                }
                                                            } else {
                                                                voiceController.speak(bubbleKey, msg.text)
                                                            }
                                                        },
                                                        modifier = Modifier.testTag("speak_response_$bubbleKey")
                                                    ) {
                                                        Icon(
                                                            imageVector = when {
                                                                isSpeakingThis && voiceController.isPaused -> Icons.Outlined.PlayArrow
                                                                isSpeakingThis -> Icons.Outlined.Pause
                                                                else -> Icons.Outlined.VolumeUp
                                                            },
                                                            contentDescription = if (isSpeakingThis) "Pause or resume voice" else "Speak response",
                                                            tint = if (isSpeakingThis) colors.electricBlue else colors.silverMuted,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(msg.text))
                                                            copiedMessageId = bubbleKey
                                                            onNotifyCopied()
                                                        },
                                                        modifier = Modifier.testTag("copy_response_$bubbleKey")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (copiedMessageId == bubbleKey) {
                                                                Icons.Outlined.Check
                                                            } else {
                                                                Icons.Outlined.ContentCopy
                                                            },
                                                            contentDescription = "Copy response",
                                                            tint = if (copiedMessageId == bubbleKey) colors.emerald else colors.silverMuted,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    if (isLastModel && !isBusy) {
                                                        IconButton(
                                                            onClick = onRegenerateLastResponse,
                                                            modifier = Modifier.testTag("ai_regenerate_button")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Refresh,
                                                                contentDescription = "Regenerate response",
                                                                tint = colors.silverMuted,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    TextButton(
                                                        onClick = {
                                                            onSaveReplyToDocs(
                                                                "AI Note (${msg.mode})",
                                                                msg.text
                                                            )
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.BookmarkAdd,
                                                            contentDescription = "Save to Document Hub",
                                                            tint = colors.electricBlue,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Save",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.electricBlue
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        if (isUser) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = colors.silver
                                            )
                                        } else {
                                            NexoraMarkdownText(
                                                markdown = msg.text,
                                                onCodeCopied = onNotifyCopied
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (streamState !is AiStreamState.Idle) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.graphiteElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (streamState is AiStreamState.Error) colors.rose else colors.electricBlue.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        when (streamState) {
                                            is AiStreamState.Loading -> {
                                                NexoraThinkingPulse(label = "NEXORA AI • THINKING")
                                            }
                                            is AiStreamState.Streaming -> {
                                                NexoraThinkingPulse(label = "NEXORA AI • STREAMING RESPONSE")
                                                Spacer(modifier = Modifier.height(10.dp))
                                                NexoraMarkdownText(
                                                    markdown = streamState.text,
                                                    onCodeCopied = onNotifyCopied
                                                )
                                            }
                                            is AiStreamState.Error -> {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.ErrorOutline,
                                                        contentDescription = null,
                                                        tint = colors.rose,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "CONNECTION / API ERROR",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.rose
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = streamState.message,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.silver
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(
                                                        onClick = onRetryLastPrompt,
                                                        border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.55f)),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier
                                                            .height(48.dp)
                                                            .testTag("ai_retry_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Refresh,
                                                            contentDescription = null,
                                                            tint = colors.electricBlue,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Retry", color = colors.electricBlue)
                                                    }
                                                    TextButton(
                                                        onClick = onDismissError,
                                                        modifier = Modifier
                                                            .height(48.dp)
                                                            .testTag("ai_dismiss_error_button")
                                                    ) {
                                                        Text("Dismiss", color = colors.silverMuted)
                                                    }
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Voice Assistant Status / TTS Playback / Text Fallback Bar
                    val voiceStatusText = voiceController.statusMessage
                    if (voiceController.isListening || voiceController.isSpeaking || voiceStatusText != null || showVoiceFallbackBanner) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.abyss,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    voiceController.isListening -> colors.emerald.copy(alpha = 0.6f)
                                    voiceController.isSpeaking -> colors.electricBlue.copy(alpha = 0.6f)
                                    else -> colors.amber.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .testTag("voice_assistant_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.GraphicEq,
                                        contentDescription = null,
                                        tint = when {
                                            voiceController.isListening -> colors.emerald
                                            voiceController.isSpeaking -> colors.electricBlue
                                            else -> colors.amber
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = when {
                                                voiceController.isListening -> "NEXORA Voice • Listening..."
                                                voiceController.isSpeaking && voiceController.isPaused -> "Voice Playback Paused"
                                                voiceController.isSpeaking -> "Speaking AI Response (${"%.2fx".format(voiceController.speechRate)})"
                                                showVoiceFallbackBanner -> "Microphone Permission Denied • Text Fallback Active"
                                                else -> "Voice Assistant Notice"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.silver
                                        )
                                        val subText = when {
                                            voiceController.isListening && voiceController.partialTranscript.isNotBlank() ->
                                                voiceController.partialTranscript
                                            voiceController.isListening -> "Speak clearly or tap Stop when finished."
                                            showVoiceFallbackBanner -> "Type directly below or enable Microphone permission in system settings."
                                            else -> voiceStatusText.orEmpty()
                                        }
                                        if (subText.isNotBlank()) {
                                            Text(
                                                text = subText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.silverMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (voiceController.isListening) {
                                        TextButton(
                                            onClick = { voiceController.stopListening() },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Stop Mic", color = colors.rose)
                                        }
                                    }
                                    if (voiceController.isSpeaking) {
                                        TextButton(
                                            onClick = {
                                                val nextRate = when {
                                                    voiceController.speechRate < 0.9f -> 1.0f
                                                    voiceController.speechRate < 1.2f -> 1.25f
                                                    voiceController.speechRate < 1.45f -> 1.5f
                                                    else -> 0.75f
                                                }
                                                voiceController.updateSpeechRate(nextRate)
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("${"%.2fx".format(voiceController.speechRate)}", color = colors.electricBlue)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (voiceController.isPaused) {
                                                    voiceController.resumeSpeaking()
                                                } else {
                                                    voiceController.pauseSpeaking()
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (voiceController.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                                contentDescription = if (voiceController.isPaused) "Resume speech" else "Pause speech",
                                                tint = colors.electricBlue
                                            )
                                        }
                                        IconButton(
                                            onClick = { voiceController.stopSpeaking() }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Stop,
                                                contentDescription = "Stop speech",
                                                tint = colors.rose
                                            )
                                        }
                                    }
                                    if (!voiceController.isListening && !voiceController.isSpeaking) {
                                        IconButton(
                                            onClick = {
                                                voiceController.clearStatus()
                                                showVoiceFallbackBanner = false
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Dismiss voice notice",
                                                tint = colors.silverMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Input composer bar with Voice Assistant Microphone & Send
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Ask Gemini in ${selectedMode.label} mode...", color = colors.silverMuted) },
                            maxLines = 4,
                            enabled = !isBusy,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitCurrentPrompt() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.electricBlue,
                                unfocusedBorderColor = colors.slateBorder,
                                focusedTextColor = colors.silver,
                                unfocusedTextColor = colors.silver,
                                focusedContainerColor = colors.graphite,
                                unfocusedContainerColor = colors.graphite
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (voiceController.isListening) colors.emerald.copy(alpha = 0.2f) else colors.graphite,
                            border = BorderStroke(
                                1.dp,
                                if (voiceController.isListening) colors.emerald else colors.slateBorder
                            ),
                            modifier = Modifier.size(54.dp)
                        ) {
                            IconButton(
                                onClick = { handleMicToggle() },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("ai_voice_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (voiceController.isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                    contentDescription = if (voiceController.isListening) "Stop voice input" else "Start voice input",
                                    tint = if (voiceController.isListening) colors.emerald else colors.electricBlue
                                )
                            }
                        }
                        FilledIconButton(
                            onClick = { submitCurrentPrompt() },
                            enabled = !isBusy && inputText.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = colors.electricBlue,
                                contentColor = colors.onAccent,
                                disabledContainerColor = colors.graphiteElevated
                            ),
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("ai_chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send prompt"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = colors.graphite,
            contentColor = colors.silver
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Conversation History",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.silver
                        )
                        Text(
                            text = "${conversations.size} cloud-synced threads",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.silverMuted
                        )
                    }
                    Button(
                        onClick = {
                            onNewChat()
                            showHistorySheet = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.electricBlue,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sheet_new_chat_button")
                    ) {
                        Icon(Icons.Outlined.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Chat")
                    }
                }

                HorizontalDivider(color = colors.slateBorder.copy(alpha = 0.7f))

                ConversationHistoryContent(
                    conversationsState = conversationsState,
                    activeConversationId = activeConversationId,
                    onSelectConversation = { id ->
                        onSelectConversation(id)
                        showHistorySheet = false
                    },
                    onRenameConversation = { renamingConversation = it },
                    onDeleteConversation = onDeleteConversation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                )
            }
        }
    }

    val targetRename = renamingConversation
    if (targetRename != null) {
        RenameConversationDialog(
            initialTitle = targetRename.title,
            onDismiss = { renamingConversation = null },
            onSave = { newTitle ->
                onRenameConversation(targetRename.id, newTitle)
                renamingConversation = null
            }
        )
    }
}

@Composable
private fun RenameConversationDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = NexoraTheme.colors
    var titleText by remember(initialTitle) { mutableStateOf(initialTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = { Text("Rename Conversation") },
        text = {
            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = { Text("Thread title") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.electricBlue,
                    unfocusedBorderColor = colors.slateBorder,
                    focusedTextColor = colors.silver,
                    unfocusedTextColor = colors.silver
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_conversation_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (titleText.isNotBlank()) onSave(titleText.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.silverMuted)
            }
        }
    )
}

@Composable
private fun NexoraThinkingPulse(label: String) {
    val colors = NexoraTheme.colors
    val transition = rememberInfiniteTransition(label = "nexora_ai_pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { idx ->
                val dist = kotlin.math.abs(phase - idx)
                val active = (1f - dist.coerceAtMost(1f))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .scale(0.8f + 0.45f * active)
                        .alpha(0.35f + 0.65f * active)
                        .background(colors.electricBlue, CircleShape)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.electricBlue
        )
    }
}

@Composable
private fun ConversationHistoryContent(
    conversationsState: UiState<List<AiConversation>>,
    activeConversationId: String?,
    onSelectConversation: (String) -> Unit,
    onRenameConversation: (AiConversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraTheme.colors
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    var searchQuery by remember { mutableStateOf("") }

    when (conversationsState) {
        is UiState.Loading -> {
            Box(
                modifier = modifier.padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.electricBlue)
            }
        }
        is UiState.Error -> {
            Text(
                text = conversationsState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.rose,
                modifier = modifier
            )
        }
        is UiState.Success -> {
            val allConversations = conversationsState.data
            val filtered = remember(allConversations, searchQuery) {
                val q = searchQuery.trim()
                if (q.isEmpty()) {
                    allConversations
                } else {
                    allConversations.filter {
                        it.title.contains(q, ignoreCase = true) ||
                            it.lastMessagePreview.contains(q, ignoreCase = true) ||
                            it.mode.contains(q, ignoreCase = true)
                    }
                }
            }

            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search threads...", color = colors.silverMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.silverMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.graphite,
                        unfocusedContainerColor = colors.graphite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = if (allConversations.isEmpty()) {
                            "No saved conversations yet. Start a prompt to create your first thread."
                        } else {
                            "No threads match \"$searchQuery\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.silverMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { conv ->
                            val isSelected = conv.id == activeConversationId
                            Surface(
                                onClick = { onSelectConversation(conv.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) colors.blueContainer else colors.graphite,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) colors.electricBlue else colors.slateBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = conv.mode.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.electricBlue
                                            )
                                            Text(
                                                text = "• ${conv.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: "Now"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.silverMuted
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onRenameConversation(conv) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Rename conversation",
                                                tint = colors.silverMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete conversation",
                                                tint = colors.rose,
                                                modifier = Modifier.size(18.dp)
                                            )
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
