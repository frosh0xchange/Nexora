package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.ui.AiStreamState
import com.example.ui.StudyUiState
import com.example.ui.components.AiOutputCard
import com.example.ui.components.ComingSoonModuleCard
import com.example.ui.components.NexoraCard
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.NexoraTheme

private enum class StudyModeTab(val label: String) {
    GuideAndCards("Guide & Cards"),
    QuizMode("Quiz Mode"),
    RevisionPlanner("Revision Planner"),
    MaterialQa("Material Q&A")
}

private const val MAX_STUDY_PDF_BYTES = 10 * 1024 * 1024
private const val MAX_STUDY_TEXT_CHARS = 150_000

@Composable
fun StudyCentreScreen(
    studyState: StudyUiState,
    onGenerateStudyGuide: (String) -> Unit,
    onSaveStudyToDocs: (String, String) -> Unit,
    onNotifyCopied: () -> Unit,
    onResetStudy: () -> Unit,
    studyToolOutput: AiStreamState = AiStreamState.Idle,
    onGenerateRevisionPlan: (subject: String, hoursPerWeek: String, goalDate: String) -> Unit = { _, _, _ -> },
    onAskStudyMaterial: (title: String, textContent: String?, pdfBytes: ByteArray?, question: String) -> Unit = { _, _, _, _ -> },
    onClearStudyToolOutput: () -> Unit = {}
) {
    val colors = NexoraTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var activeTab by remember { mutableStateOf(StudyModeTab.GuideAndCards) }
    var topicInput by remember { mutableStateOf("") }
    val revealedCards = remember(studyState) { mutableStateMapOf<Int, Boolean>() }
    val masteredCards = remember(studyState) { mutableStateMapOf<Int, Boolean>() }

    // Quiz Mode state
    val selectedQuizAnswers = remember(studyState) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by remember(studyState) { mutableStateOf(false) }

    // Revision Planner state
    var planSubject by remember { mutableStateOf("") }
    var planHours by remember { mutableStateOf("8 hours/week") }
    var planGoalDate by remember { mutableStateOf("In 2 weeks") }

    // Material Q&A state
    var materialTitle by remember { mutableStateOf("Study Notes") }
    var materialText by remember { mutableStateOf("") }
    var materialPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var materialQuestion by remember { mutableStateOf("") }
    var materialFileError by remember { mutableStateOf<String?>(null) }

    val materialPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        materialFileError = null
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: ""
            var displayName = "Imported Material"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected file.")

            if (mimeType == "application/pdf" || displayName.endsWith(".pdf", ignoreCase = true)) {
                if (bytes.size > MAX_STUDY_PDF_BYTES) {
                    materialFileError = "PDF exceeds 10 MB limit for inline Gemini study analysis."
                } else {
                    materialTitle = displayName
                    materialPdfBytes = bytes
                    materialText = ""
                }
            } else {
                val decoded = bytes.toString(Charsets.UTF_8)
                if (decoded.isBlank()) {
                    materialFileError = "Selected file is empty."
                } else {
                    materialTitle = displayName
                    materialPdfBytes = null
                    materialText = decoded.take(MAX_STUDY_TEXT_CHARS)
                }
            }
        }.onFailure { err ->
            materialFileError = err.localizedMessage ?: "Failed to load study file."
        }
    }

    val quickTopics = remember {
        listOf(
            "Distributed Consensus & Raft",
            "Kotlin Coroutines & Flow",
            "SaaS Unit Economics",
            "Transformer Attention Mechanism"
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("study_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(StudyModeTab.entries) { tab ->
                    val selected = tab == activeTab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        colors = nexoraFilterChipColors(),
                        border = nexoraFilterChipBorder(selected),
                        modifier = Modifier.testTag("study_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            StudyModeTab.GuideAndCards -> {
                item {
                    NexoraCard(
                        highlightAccent = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GEMINI STUDY SYNTHESIZER",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.electricBlue
                            )
                            if (studyState !is StudyUiState.Idle) {
                                TextButton(onClick = onResetStudy) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = colors.silverMuted, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset", color = colors.silverMuted)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Enter a subject, concept, or lecture notes to generate an executive summary, 4 interactive flashcards, and an MCQ quiz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.silverMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickTopics) { topic ->
                                val selected = topicInput == topic
                                FilterChip(
                                    selected = selected,
                                    onClick = { topicInput = topic },
                                    label = { Text(topic) },
                                    colors = nexoraFilterChipColors(),
                                    border = nexoraFilterChipBorder(selected)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            placeholder = { Text("e.g. Distributed Consensus & Raft Algorithm", color = colors.silverMuted) },
                            minLines = 2,
                            maxLines = 5,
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
                                .fillMaxWidth()
                                .testTag("study_topic_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                revealedCards.clear()
                                masteredCards.clear()
                                selectedQuizAnswers.clear()
                                quizSubmitted = false
                                onGenerateStudyGuide(topicInput)
                            },
                            enabled = topicInput.isNotBlank() && studyState !is StudyUiState.Loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.electricBlue,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("generate_study_button")
                        ) {
                            if (studyState is StudyUiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = colors.onAccent,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating Study Set...")
                            } else {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Study Guide & Quiz")
                            }
                        }
                    }
                }

                when (studyState) {
                    is StudyUiState.Error -> {
                        item {
                            NexoraCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 860.dp)
                            ) {
                                Text(
                                    text = studyState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.rose
                                )
                            }
                        }
                    }
                    is StudyUiState.Success -> {
                        val guide = studyState.guide
                        item {
                            val compiledText = remember(guide) {
                                buildString {
                                    appendLine(guide.executiveSummary)
                                    appendLine()
                                    appendLine("Key Takeaways:")
                                    guide.keyTakeaways.forEach { appendLine("• $it") }
                                    appendLine()
                                    appendLine("Flashcards:")
                                    guide.flashcards.forEachIndexed { idx, c ->
                                        appendLine("${idx + 1}. Q: ${c.question}")
                                        appendLine("   A: ${c.answer}")
                                    }
                                }
                            }
                            NexoraCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 860.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = guide.topicTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = colors.silver,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(compiledText))
                                            onNotifyCopied()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy study guide",
                                            tint = colors.silverMuted
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onSaveStudyToDocs(guide.topicTitle, compiledText) },
                                        border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.5f)),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkAdd,
                                            contentDescription = "Save study guide",
                                            tint = colors.electricBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save", color = colors.electricBlue)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = guide.executiveSummary,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.silver
                                )

                                if (guide.keyTakeaways.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "KEY TAKEAWAYS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.electricBlue
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        guide.keyTakeaways.forEach { point ->
                                            Text(
                                                text = "• $point",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.silverMuted
                                            )
                                        }
                                    }
                                }

                                if (guide.quizQuestions.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { activeTab = StudyModeTab.QuizMode },
                                        border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.5f)),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Quiz, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Start ${guide.quizQuestions.size}-Question Quiz", color = colors.electricBlue)
                                    }
                                }
                            }
                        }

                        if (guide.flashcards.isNotEmpty()) {
                            val masteredCount = guide.flashcards.indices.count { masteredCards[it] == true }
                            val progress = masteredCount.toFloat() / guide.flashcards.size.toFloat()
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 860.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "ACTIVE-RECALL FLASHCARDS (TAP TO REVEAL)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.silverMuted
                                        )
                                        Text(
                                            text = "$masteredCount/${guide.flashcards.size} mastered",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.emerald
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = colors.emerald,
                                        trackColor = colors.abyss,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                    )
                                }
                            }
                            itemsIndexed(guide.flashcards) { index, card ->
                                val isRevealed = revealedCards[index] == true
                                val isMastered = masteredCards[index] == true
                                NexoraCard(
                                    onClick = { revealedCards[index] = !isRevealed },
                                    highlightAccent = isRevealed || isMastered,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 860.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = colors.blueContainer
                                            ) {
                                                Text(
                                                    text = "CARD 0${index + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.electricBlue,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            if (isMastered) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = colors.emerald.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "MASTERED",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.emerald,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.Flip,
                                            contentDescription = "Flip flashcard",
                                            tint = colors.silverMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = card.question,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.silver
                                    )
                                    AnimatedVisibility(visible = isRevealed) {
                                        Column {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = colors.emerald.copy(alpha = 0.1f),
                                                border = BorderStroke(1.dp, colors.emerald.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = card.answer,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.silver,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(
                                                    onClick = { masteredCards[index] = !isMastered }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CheckCircleOutline,
                                                        contentDescription = null,
                                                        tint = if (isMastered) colors.silverMuted else colors.emerald,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = if (isMastered) "Unmark Mastered" else "Mark Mastered",
                                                        color = if (isMastered) colors.silverMuted else colors.emerald
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }

            StudyModeTab.QuizMode -> {
                val guide = (studyState as? StudyUiState.Success)?.guide
                val questions = guide?.quizQuestions.orEmpty()
                if (guide == null || questions.isEmpty()) {
                    item {
                        NexoraCard(
                            highlightAccent = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Icon(Icons.Outlined.Quiz, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Interactive MCQ Quiz Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.silver
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Generate a Study Set in 'Guide & Cards' first to unlock 4 AI-authored multiple-choice questions with instant grading and explanations.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.silverMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { activeTab = StudyModeTab.GuideAndCards },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.electricBlue,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Open Study Synthesizer")
                            }
                        }
                    }
                } else {
                    val correctCount = questions.indices.count { idx ->
                        selectedQuizAnswers[idx] == questions[idx].correctIndex
                    }
                    item {
                        NexoraCard(
                            highlightAccent = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ASSESSMENT • ${guide.topicTitle.uppercase()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.electricBlue
                                    )
                                    Text(
                                        text = if (quizSubmitted) {
                                            "Score: $correctCount / ${questions.size} correct"
                                        } else {
                                            "${selectedQuizAnswers.size} / ${questions.size} answered"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (quizSubmitted) colors.emerald else colors.silver
                                    )
                                }
                                if (quizSubmitted) {
                                    TextButton(
                                        onClick = {
                                            selectedQuizAnswers.clear()
                                            quizSubmitted = false
                                        }
                                    ) {
                                        Text("Retake", color = colors.electricBlue)
                                    }
                                }
                            }
                        }
                    }

                    questions.forEachIndexed { qIdx, q ->
                        item(key = "quiz_$qIdx") {
                            val chosen = selectedQuizAnswers[qIdx]
                            NexoraCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 860.dp)
                            ) {
                                Text(
                                    text = "QUESTION 0${qIdx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.electricBlue
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = q.question,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.silver
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    q.options.forEachIndexed { optIdx, optText ->
                                        val isChosen = chosen == optIdx
                                        val isRightAnswer = optIdx == q.correctIndex
                                        val borderCol = when {
                                            quizSubmitted && isRightAnswer -> colors.emerald
                                            quizSubmitted && isChosen && !isRightAnswer -> colors.rose
                                            isChosen -> colors.electricBlue
                                            else -> colors.slateBorder
                                        }
                                        val bgCol = when {
                                            quizSubmitted && isRightAnswer -> colors.emerald.copy(alpha = 0.12f)
                                            quizSubmitted && isChosen && !isRightAnswer -> colors.rose.copy(alpha = 0.12f)
                                            isChosen -> colors.blueContainer
                                            else -> colors.abyss
                                        }
                                        Surface(
                                            onClick = { if (!quizSubmitted) selectedQuizAnswers[qIdx] = optIdx },
                                            shape = RoundedCornerShape(12.dp),
                                            color = bgCol,
                                            border = BorderStroke(1.dp, borderCol)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isChosen,
                                                    onClick = { if (!quizSubmitted) selectedQuizAnswers[qIdx] = optIdx },
                                                    colors = RadioButtonDefaults.colors(
                                                        selectedColor = colors.electricBlue,
                                                        unselectedColor = colors.silverMuted
                                                    )
                                                )
                                                Text(
                                                    text = optText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.silver,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (quizSubmitted && q.explanation.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.abyss,
                                        border = BorderStroke(1.dp, colors.slateBorder)
                                    ) {
                                        Text(
                                            text = "Explanation: ${q.explanation}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.silverMuted,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { quizSubmitted = true },
                            enabled = selectedQuizAnswers.size == questions.size && !quizSubmitted,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.electricBlue,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                                .height(48.dp)
                                .testTag("submit_quiz_button")
                        ) {
                            Text(if (quizSubmitted) "Quiz Graded ($correctCount/${questions.size})" else "Check Quiz Answers")
                        }
                    }
                }
            }

            StudyModeTab.RevisionPlanner -> {
                item {
                    NexoraCard(
                        highlightAccent = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = colors.electricBlue)
                            Text(
                                text = "AI REVISION PLANNER & TIMETABLE",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.electricBlue
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = planSubject,
                            onValueChange = { planSubject = it },
                            label = { Text("Subject / Exam Scope") },
                            placeholder = { Text("e.g. System Design & Concurrency", color = colors.silverMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.electricBlue,
                                unfocusedBorderColor = colors.slateBorder,
                                focusedTextColor = colors.silver,
                                unfocusedTextColor = colors.silver,
                                focusedContainerColor = colors.abyss,
                                unfocusedContainerColor = colors.abyss
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("revision_subject_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = planHours,
                                onValueChange = { planHours = it },
                                label = { Text("Weekly Budget") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.electricBlue,
                                    unfocusedBorderColor = colors.slateBorder,
                                    focusedTextColor = colors.silver,
                                    unfocusedTextColor = colors.silver,
                                    focusedContainerColor = colors.abyss,
                                    unfocusedContainerColor = colors.abyss
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = planGoalDate,
                                onValueChange = { planGoalDate = it },
                                label = { Text("Target Date") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.electricBlue,
                                    unfocusedBorderColor = colors.slateBorder,
                                    focusedTextColor = colors.silver,
                                    unfocusedTextColor = colors.silver,
                                    focusedContainerColor = colors.abyss,
                                    unfocusedContainerColor = colors.abyss
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onGenerateRevisionPlan(planSubject, planHours, planGoalDate) },
                            enabled = planSubject.isNotBlank() && studyToolOutput !is AiStreamState.Loading && studyToolOutput !is AiStreamState.Streaming,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.electricBlue,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("generate_revision_plan_button")
                        ) {
                            Text("Build Revision Timetable")
                        }
                    }
                }

                if (studyToolOutput !is AiStreamState.Idle) {
                    item {
                        AiOutputCard(
                            state = studyToolOutput,
                            headerTitle = "Revision Timetable",
                            modifier = Modifier.widthIn(max = 860.dp),
                            trailingAction = { text ->
                                Row {
                                    TextButton(onClick = { onSaveStudyToDocs("Revision Plan: $planSubject", text) }) {
                                        Text("Save", color = colors.electricBlue)
                                    }
                                    TextButton(onClick = onClearStudyToolOutput) {
                                        Text("Clear", color = colors.silverMuted)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            StudyModeTab.MaterialQa -> {
                item {
                    NexoraCard(
                        highlightAccent = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STUDY MATERIAL Q&A (PDF / TXT / MD)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.electricBlue
                            )
                            OutlinedButton(
                                onClick = {
                                    materialPicker.launch(arrayOf("text/plain", "text/markdown", "application/pdf"))
                                },
                                border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("upload_study_material_button")
                            ) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload File", color = colors.electricBlue)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (materialPdfBytes != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.blueContainer,
                                border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "PDF loaded: $materialTitle (${(materialPdfBytes?.size ?: 0) / 1024} KB) — Multimodal Gemini Ready",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.electricBlue,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = materialText,
                                onValueChange = { materialText = it },
                                label = { Text("Paste study notes or load .txt/.md/.pdf above") },
                                minLines = 3,
                                maxLines = 6,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.electricBlue,
                                    unfocusedBorderColor = colors.slateBorder,
                                    focusedTextColor = colors.silver,
                                    unfocusedTextColor = colors.silver,
                                    focusedContainerColor = colors.abyss,
                                    unfocusedContainerColor = colors.abyss
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (materialFileError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = materialFileError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.rose
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = materialQuestion,
                            onValueChange = { materialQuestion = it },
                            label = { Text("Ask a question about this material") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.electricBlue,
                                unfocusedBorderColor = colors.slateBorder,
                                focusedTextColor = colors.silver,
                                unfocusedTextColor = colors.silver,
                                focusedContainerColor = colors.abyss,
                                unfocusedContainerColor = colors.abyss
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("study_material_question_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onAskStudyMaterial(materialTitle, materialText, materialPdfBytes, materialQuestion)
                            },
                            enabled = materialQuestion.isNotBlank() && (materialText.isNotBlank() || materialPdfBytes != null),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.electricBlue,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("study_material_ask_button")
                        ) {
                            Text("Ask Gemini About Material")
                        }
                    }
                }

                if (studyToolOutput !is AiStreamState.Idle) {
                    item {
                        AiOutputCard(
                            state = studyToolOutput,
                            headerTitle = "Material Tutor Response",
                            modifier = Modifier.widthIn(max = 860.dp),
                            trailingAction = { text ->
                                Row {
                                    TextButton(onClick = { onSaveStudyToDocs("Q&A: $materialTitle", text) }) {
                                        Text("Save", color = colors.electricBlue)
                                    }
                                    TextButton(onClick = onClearStudyToolOutput) {
                                        Text("Clear", color = colors.silverMuted)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ComingSoonModuleCard(
                    title = "Automated SM-2 Calendar Push & Anki Deck Sync",
                    description = "Background spaced-repetition calendar reminders and Anki package export are planned for a future update."
                )
            }
        }
    }
}
