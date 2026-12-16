package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DocumentWorkspace
import com.example.data.model.UiState
import com.example.data.model.WorkspaceDocument
import com.example.ui.AiStreamState
import com.example.ui.components.AiOutputCard
import com.example.ui.components.ComingSoonModuleCard
import com.example.ui.components.NexoraCard
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.NexoraTheme

private const val MAX_IMPORT_PDF_BYTES = 10 * 1024 * 1024
private const val MAX_IMPORT_TEXT_BYTES = 200 * 1024

@Composable
fun DocumentHubScreen(
    documentsState: UiState<List<WorkspaceDocument>>,
    helperInsightState: AiStreamState,
    onCreateDocument: (title: String, content: String, workspace: DocumentWorkspace, tag: String) -> Unit,
    onUpdateDocument: (docId: String, title: String, content: String, workspace: DocumentWorkspace, tag: String) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onSummarizeDocument: (WorkspaceDocument) -> Unit,
    onDismissInsight: () -> Unit,
    onNotifyCopied: () -> Unit = {},
    onCreateDocumentInFolder: ((title: String, content: String, workspace: DocumentWorkspace, tag: String, folder: String) -> Unit)? = null,
    onUpdateDocumentInFolder: ((docId: String, title: String, content: String, workspace: DocumentWorkspace, tag: String, folder: String) -> Unit)? = null,
    onAskDocumentQuestion: (WorkspaceDocument, String) -> Unit = { _, _ -> },
    onExtractDocumentKeyInfo: (WorkspaceDocument) -> Unit = {},
    onImportPdfDocument: (fileName: String, pdfBytes: ByteArray, workspace: DocumentWorkspace, folder: String) -> Unit = { _, _, _, _ -> }
) {
    val colors = NexoraTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<DocumentWorkspace?>(null) }
    var selectedFolder by remember { mutableStateOf("All") }
    var editingDoc by remember { mutableStateOf<WorkspaceDocument?>(null) }
    var viewingDoc by remember { mutableStateOf<WorkspaceDocument?>(null) }
    var askQuestionDoc by remember { mutableStateOf<WorkspaceDocument?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var importErrorMessage by remember { mutableStateOf<String?>(null) }
    var exportPendingDoc by remember { mutableStateOf<WorkspaceDocument?>(null) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        importErrorMessage = null
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: ""
            var displayName = "Imported Document"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected file.")
            val targetWorkspace = selectedFilter ?: DocumentWorkspace.GENERAL
            val targetFolder = if (selectedFolder == "All") "General" else selectedFolder

            if (mimeType == "application/pdf" || displayName.endsWith(".pdf", ignoreCase = true)) {
                if (bytes.size > MAX_IMPORT_PDF_BYTES) {
                    importErrorMessage = "PDF exceeds 10 MB upload limit."
                } else {
                    onImportPdfDocument(displayName, bytes, targetWorkspace, targetFolder)
                }
            } else {
                if (bytes.size > MAX_IMPORT_TEXT_BYTES) {
                    importErrorMessage = "Text/Markdown file exceeds 200 KB document limit."
                } else {
                    val content = bytes.toString(Charsets.UTF_8)
                    val cleanTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
                    if (onCreateDocumentInFolder != null) {
                        onCreateDocumentInFolder(cleanTitle, content, targetWorkspace, "Imported", targetFolder)
                    } else {
                        onCreateDocument(cleanTitle, content, targetWorkspace, "Imported")
                    }
                }
            }
        }.onFailure { err ->
            importErrorMessage = err.localizedMessage ?: "Failed to import file."
        }
    }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri: Uri? ->
        val doc = exportPendingDoc ?: return@rememberLauncherForActivityResult
        exportPendingDoc = null
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                val payload = "# ${doc.title}\n\n${doc.content}"
                out.write(payload.toByteArray(Charsets.UTF_8))
            }
        }
    }

    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val folders = remember(docs) {
        val base = listOf("All", "General", "Research", "Engineering", "Creative", "Finance")
        val extras = docs.map { it.folder.ifBlank { "General" } }.distinct().filterNot { it in base }
        base + extras
    }

    val filteredDocs = remember(docs, searchQuery, selectedFilter, selectedFolder) {
        docs.filter { doc ->
            val matchesWs = selectedFilter == null || doc.workspace == selectedFilter?.name
            val docFolder = doc.folder.ifBlank { "General" }
            val matchesFolder = selectedFolder == "All" || docFolder.equals(selectedFolder, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                doc.title.contains(searchQuery, ignoreCase = true) ||
                doc.content.contains(searchQuery, ignoreCase = true) ||
                doc.tag.contains(searchQuery, ignoreCase = true) ||
                docFolder.contains(searchQuery, ignoreCase = true)
            matchesWs && matchesFolder && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("documents_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search documents & folders...", color = colors.silverMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.silverMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.electricBlue,
                            unfocusedBorderColor = colors.slateBorder,
                            focusedTextColor = colors.silver,
                            unfocusedTextColor = colors.silver,
                            focusedContainerColor = colors.graphite,
                            unfocusedContainerColor = colors.graphite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            openDocumentLauncher.launch(arrayOf("text/plain", "text/markdown", "application/pdf"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("import_document_button")
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = "Import PDF or text file", tint = colors.electricBlue)
                    }
                    Button(
                        onClick = {
                            editingDoc = null
                            showEditorDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.electricBlue,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("add_document_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New Document")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }

                if (importErrorMessage != null) {
                    Text(
                        text = importErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.rose
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        val active = selectedFilter == null
                        FilterChip(
                            selected = active,
                            onClick = { selectedFilter = null },
                            label = { Text("All (${docs.size})") },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                    items(DocumentWorkspace.entries) { ws ->
                        val active = selectedFilter == ws
                        FilterChip(
                            selected = active,
                            onClick = { selectedFilter = ws },
                            label = { Text(ws.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders) { folder ->
                        val active = folder == selectedFolder
                        FilterChip(
                            selected = active,
                            onClick = { selectedFolder = folder },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(folder) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active),
                            modifier = Modifier.testTag("folder_chip_${folder.lowercase()}")
                        )
                    }
                }
            }
        }

        if (helperInsightState !is AiStreamState.Idle) {
            item {
                AiOutputCard(
                    state = helperInsightState,
                    headerTitle = "Document AI Intelligence",
                    modifier = Modifier.widthIn(max = 860.dp),
                    trailingAction = {
                        TextButton(onClick = onDismissInsight) {
                            Text("Dismiss", color = colors.electricBlue)
                        }
                    }
                )
            }
        }

        when (documentsState) {
            is UiState.Loading -> {
                item {
                    CircularProgressIndicator(color = colors.electricBlue)
                }
            }
            is UiState.Error -> {
                item {
                    NexoraCard(modifier = Modifier.widthIn(max = 860.dp)) {
                        Text(documentsState.message, color = colors.rose)
                    }
                }
            }
            is UiState.Success -> {
                if (filteredDocs.isEmpty()) {
                    item {
                        NexoraCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = colors.electricBlue,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No documents found",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.silver
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create a note, import a .txt/.md/.pdf file, or save outputs directly from AI Core, Study Centre, Creative Studio, or Coding Lab.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.silverMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    editingDoc = null
                                    showEditorDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.electricBlue,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Document")
                            }
                        }
                    }
                } else {
                    items(filteredDocs, key = { it.id.ifBlank { it.hashCode().toString() } }) { doc ->
                        NexoraCard(
                            onClick = { viewingDoc = doc },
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
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.blueContainer
                                    ) {
                                        Text(
                                            text = doc.workspace,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.electricBlue,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.abyss
                                    ) {
                                        Text(
                                            text = doc.folder.ifBlank { "General" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.silverMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (doc.tag.isNotBlank()) {
                                        Text(
                                            text = "#${doc.tag}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.silverMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = { onSummarizeDocument(doc) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = "Summarize with Gemini",
                                            tint = colors.electricBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { askQuestionDoc = doc },
                                        modifier = Modifier.testTag("ask_doc_${doc.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.QuestionAnswer,
                                            contentDescription = "Ask document question",
                                            tint = colors.cyanGlow,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        editingDoc = doc
                                        showEditorDialog = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit document",
                                            tint = colors.silverMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteDocument(doc.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete document",
                                            tint = colors.rose,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = doc.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.silver
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = doc.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.silverMuted,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            ComingSoonModuleCard(
                title = "Camera OCR Document Scanner",
                description = "Live optical character recognition from camera captures is scheduled for a future update. PDF, Markdown, and text import are live now.",
                modifier = Modifier.widthIn(max = 860.dp)
            )
        }
    }

    val activeViewDoc = viewingDoc
    if (activeViewDoc != null) {
        DocumentViewerDialog(
            doc = activeViewDoc,
            onDismiss = { viewingDoc = null },
            onCopy = {
                clipboard.setText(AnnotatedString("${activeViewDoc.title}\n\n${activeViewDoc.content}"))
                onNotifyCopied()
            },
            onSummarize = {
                viewingDoc = null
                onSummarizeDocument(activeViewDoc)
            },
            onExtractKeyInfo = {
                viewingDoc = null
                onExtractDocumentKeyInfo(activeViewDoc)
            },
            onExport = {
                exportPendingDoc = activeViewDoc
                val safeFileName = activeViewDoc.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40) + ".md"
                exportDocumentLauncher.launch(safeFileName)
            },
            onEdit = {
                viewingDoc = null
                editingDoc = activeViewDoc
                showEditorDialog = true
            }
        )
    }

    val qaTarget = askQuestionDoc
    if (qaTarget != null) {
        DocumentQuestionDialog(
            doc = qaTarget,
            onDismiss = { askQuestionDoc = null },
            onSubmit = { q ->
                onAskDocumentQuestion(qaTarget, q)
                askQuestionDoc = null
            }
        )
    }

    if (showEditorDialog) {
        DocumentEditorDialog(
            initialDoc = editingDoc,
            defaultFolder = if (selectedFolder == "All") "General" else selectedFolder,
            onDismiss = { showEditorDialog = false },
            onSave = { title, content, workspace, tag, folder ->
                val existing = editingDoc
                if (existing == null) {
                    if (onCreateDocumentInFolder != null) {
                        onCreateDocumentInFolder(title, content, workspace, tag, folder)
                    } else {
                        onCreateDocument(title, content, workspace, tag)
                    }
                } else {
                    if (onUpdateDocumentInFolder != null) {
                        onUpdateDocumentInFolder(existing.id, title, content, workspace, tag, folder)
                    } else {
                        onUpdateDocument(existing.id, title, content, workspace, tag)
                    }
                }
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun DocumentQuestionDialog(
    doc: WorkspaceDocument,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val colors = NexoraTheme.colors
    var question by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = { Text("Ask Document") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricBlue
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Question about this document") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_doc_question_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(question) },
                enabled = question.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Ask Gemini")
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
private fun DocumentViewerDialog(
    doc: WorkspaceDocument,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onSummarize: () -> Unit,
    onExtractKeyInfo: () -> Unit,
    onExport: () -> Unit,
    onEdit: () -> Unit
) {
    val colors = NexoraTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                text = doc.workspace,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.electricBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.abyss
                        ) {
                            Text(
                                text = doc.folder.ifBlank { "General" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.silverMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onExport) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Export Markdown",
                                tint = colors.electricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy document text",
                                tint = colors.silverMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Text(doc.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = doc.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.silver
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onEdit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Edit")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onExtractKeyInfo) {
                    Text("Key Info", color = colors.cyanGlow)
                }
                TextButton(onClick = onSummarize) {
                    Text("Summarize", color = colors.electricBlue)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = colors.silverMuted)
                }
            }
        }
    )
}

@Composable
private fun DocumentEditorDialog(
    initialDoc: WorkspaceDocument?,
    defaultFolder: String,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, workspace: DocumentWorkspace, tag: String, folder: String) -> Unit
) {
    val colors = NexoraTheme.colors
    var title by remember(initialDoc) { mutableStateOf(initialDoc?.title ?: "") }
    var content by remember(initialDoc) { mutableStateOf(initialDoc?.content ?: "") }
    var tag by remember(initialDoc) { mutableStateOf(initialDoc?.tag ?: "") }
    var folder by remember(initialDoc) { mutableStateOf(initialDoc?.folder?.ifBlank { "General" } ?: defaultFolder) }
    var workspace by remember(initialDoc) {
        mutableStateOf(DocumentWorkspace.fromRaw(initialDoc?.workspace))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = {
            Text(if (initialDoc == null) "New Document" else "Edit Document")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DocumentWorkspace.entries) { ws ->
                        val active = workspace == ws
                        FilterChip(
                            selected = active,
                            onClick = { workspace = ws },
                            label = { Text(ws.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = folder,
                        onValueChange = { folder = it },
                        label = { Text("Folder") },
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
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text("Tag") },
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
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Content") },
                    minLines = 4,
                    maxLines = 8,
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
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, workspace, tag, folder.ifBlank { "General" }) },
                enabled = title.isNotBlank() && content.isNotBlank(),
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
