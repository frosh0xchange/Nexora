package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.ui.AiStreamState
import com.example.ui.components.ComingSoonModuleCard
import com.example.ui.components.NexoraCard
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NexoraTheme

private data class CodeSnippetTemplate(
    val language: String,
    val title: String,
    val code: String
)

private val REUSABLE_SNIPPETS = listOf(
    CodeSnippetTemplate(
        language = "Kotlin",
        title = "Exponential Backoff Retry",
        code = "suspend fun <T> retryWithBackoff(times: Int = 3, block: suspend () -> T): T {\n    var delayMs = 250L\n    repeat(times - 1) {\n        runCatching { return block() }\n        kotlinx.coroutines.delay(delayMs)\n        delayMs *= 2\n    }\n    return block()\n}"
    ),
    CodeSnippetTemplate(
        language = "Python",
        title = "Async HTTP Fetch with Timeout",
        code = "import asyncio, urllib.request\n\nasync def fetch_text(url: str) -> str:\n    return await asyncio.to_thread(\n        lambda: urllib.request.urlopen(url, timeout=10).read().decode('utf-8')\n    )"
    ),
    CodeSnippetTemplate(
        language = "HTML/CSS/JS",
        title = "Responsive Glassmorphism Card",
        code = "<section class=\"card\">\n  <h2>NEXORA Module</h2>\n  <button onclick=\"console.log('Active')\">Launch</button>\n</section>\n<style>.card { padding: 1.5rem; border-radius: 16px; background: #121722; color: #E6ECF5; }</style>"
    ),
    CodeSnippetTemplate(
        language = "TypeScript",
        title = "Typed Debounce Helper",
        code = "export function debounce<T extends (...args: unknown[]) => void>(fn: T, ms = 300) {\n  let timer: ReturnType<typeof setTimeout> | undefined;\n  return (...args: Parameters<T>) => {\n    if (timer) clearTimeout(timer);\n    timer = setTimeout(() => fn(...args), ms);\n  };\n}"
    ),
    CodeSnippetTemplate(
        language = "SQL",
        title = "30-Day Active Cohorts Query",
        code = "SELECT DATE_TRUNC('week', created_at) AS cohort_week,\n       COUNT(DISTINCT user_id) AS active_users\nFROM activity_events\nWHERE created_at >= CURRENT_DATE - INTERVAL '30 days'\nGROUP BY 1 ORDER BY 1 DESC;"
    )
)

@Composable
fun CodingLabScreen(
    codingState: AiStreamState,
    onRunCodingPrompt: (language: String, taskType: String, prompt: String) -> Unit,
    onSaveCodeToDocs: (title: String, content: String) -> Unit,
    onNotifyCopied: () -> Unit,
    onClearOutput: () -> Unit
) {
    val colors = NexoraTheme.colors
    val languages = remember { listOf("Kotlin", "Python", "HTML/CSS/JS", "TypeScript", "SQL") }
    val taskTypes = remember { listOf("Generate", "Debug", "Refactor", "Explain", "Tests", "Tutorial", "Project Ideas") }
    val quickPrompts = remember {
        listOf(
            "Thread-safe LRU cache with O(1) get/put",
            "Debounced Flow search helper for Compose",
            "Responsive dashboard card grid in HTML/CSS/JS",
            "SQL query for 30-day cohort retention"
        )
    }

    var selectedLanguage by remember { mutableStateOf(languages.first()) }
    var selectedTask by remember { mutableStateOf(taskTypes.first()) }
    var promptInput by remember { mutableStateOf("") }
    var showSnippetsLibrary by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    val isLoading = codingState is AiStreamState.Loading || codingState is AiStreamState.Streaming
    val visibleSnippets = remember(selectedLanguage) {
        REUSABLE_SNIPPETS.sortedByDescending { it.language == selectedLanguage }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("coding_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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
                        text = "GEMINI CODE ARCHITECT",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.electricBlue
                    )
                    TextButton(
                        onClick = { showSnippetsLibrary = !showSnippetsLibrary },
                        modifier = Modifier.testTag("toggle_snippets_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LibraryBooks,
                            contentDescription = null,
                            tint = colors.electricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Snippets", color = colors.electricBlue)
                        Icon(
                            imageVector = if (showSnippetsLibrary) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = colors.electricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(languages) { lang ->
                        val active = lang == selectedLanguage
                        FilterChip(
                            selected = active,
                            onClick = { selectedLanguage = lang },
                            label = { Text(lang) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(taskTypes) { task ->
                        val active = task == selectedTask
                        FilterChip(
                            selected = active,
                            onClick = { selectedTask = task },
                            label = { Text(task) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { starter ->
                        val active = promptInput == starter
                        FilterChip(
                            selected = active,
                            onClick = { promptInput = starter },
                            label = { Text(starter) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("Describe the function, bug, snippet to debug, or architecture...", color = colors.silverMuted) },
                    minLines = 3,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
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
                        .testTag("coding_prompt_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        item {
            Button(
                onClick = { onRunCodingPrompt(selectedLanguage, selectedTask, promptInput) },
                enabled = promptInput.isNotBlank() && !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .height(48.dp)
                    .testTag("coding_run_button")
            ) {
                Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isLoading) "Analyzing..." else "$selectedTask • $selectedLanguage")
            }
        }

        if (showSnippetsLibrary) {
            item {
                NexoraCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "REUSABLE SNIPPETS LIBRARY",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.silverMuted
                        )
                        visibleSnippets.forEach { snippet ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${snippet.language} • ${snippet.title}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.electricBlue
                                        )
                                        Row {
                                            TextButton(
                                                onClick = {
                                                    selectedLanguage = snippet.language
                                                    promptInput = snippet.code
                                                    showSnippetsLibrary = false
                                                }
                                            ) {
                                                Text("Insert", color = colors.electricBlue)
                                            }
                                            TextButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(snippet.code))
                                                    onNotifyCopied()
                                                }
                                            ) {
                                                Text("Copy", color = colors.silverMuted)
                                            }
                                        }
                                    }
                                    Text(
                                        text = snippet.code,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = colors.silverMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (codingState !is AiStreamState.Idle) {
            item {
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
                            text = "$selectedLanguage • $selectedTask OUTPUT",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.electricBlue
                        )
                        TextButton(onClick = onClearOutput) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, tint = colors.silverMuted, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", color = colors.silverMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    when (codingState) {
                        is AiStreamState.Loading -> Text(
                            text = "Compiling intelligence response...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.silverMuted
                        )
                        is AiStreamState.Streaming -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Text(
                                    text = codingState.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = colors.silver,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }
                        is AiStreamState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Text(
                                    text = codingState.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = colors.silver,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(codingState.text))
                                        onNotifyCopied()
                                    },
                                    border = BorderStroke(1.dp, colors.slateBorder),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy code", tint = colors.silver, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy", color = colors.silver)
                                }
                                OutlinedButton(
                                    onClick = { onSaveCodeToDocs("$selectedLanguage $selectedTask", codingState.text) },
                                    border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.5f)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save code", tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save", color = colors.electricBlue)
                                }
                            }
                        }
                        is AiStreamState.Error -> Text(
                            text = codingState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.rose
                        )
                        AiStreamState.Idle -> Unit
                    }
                }
            }
        }

        item {
            ComingSoonModuleCard(
                title = "Cloud Sandbox Execution & GitHub Repository Sync",
                description = "Live container code execution and direct repository pull-request diffs are planned for an upcoming release.",
                modifier = Modifier.widthIn(max = 860.dp)
            )
        }
    }
}
