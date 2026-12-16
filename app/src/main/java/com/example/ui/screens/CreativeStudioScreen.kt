package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.AiStreamState
import com.example.ui.CreativeImageUiState
import com.example.ui.components.AiOutputCard
import com.example.ui.components.NexoraCard
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.NexoraTheme

@Composable
fun CreativeStudioScreen(
    creativeState: AiStreamState,
    onGenerateCreative: (format: String, tone: String, brief: String) -> Unit,
    onSaveToDocs: (title: String, content: String) -> Unit,
    creativeImageState: CreativeImageUiState = CreativeImageUiState.Idle,
    onGenerateCreativeImage: (prompt: String) -> Unit = {},
    onClearCreativeImage: () -> Unit = {}
) {
    val colors = NexoraTheme.colors
    val formats = remember {
        listOf(
            "Launch Copy",
            "Social Captions",
            "Ad Copy",
            "Business Bio",
            "Marketing Strategy",
            "Brand Naming",
            "Content Ideas",
            "Product Description",
            "Poster / Flyer Brief",
            "Video Script",
            "Social Content Planner"
        )
    }
    val tones = remember { listOf("Futuristic", "Editorial", "Minimalist", "Bold", "Executive", "Playful") }
    val imageStarters = remember {
        listOf(
            "Minimalist obsidian & electric blue product launch hero banner, sleek studio lighting",
            "Futuristic geometric emblem on dark brushed titanium backdrop, ultra-clean vector style",
            "Architectural tech workspace visualization at dusk, glass, silver aluminum, subtle cyan glow"
        )
    }

    var selectedFormat by remember { mutableStateOf(formats.first()) }
    var selectedTone by remember { mutableStateOf(tones.first()) }
    var briefInput by remember { mutableStateOf("") }
    var imagePromptInput by remember { mutableStateOf("") }

    val isLoading = creativeState is AiStreamState.Loading || creativeState is AiStreamState.Streaming
    val isGeneratingImage = creativeImageState is CreativeImageUiState.Loading

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("creative_list"),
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
                Text(
                    text = "CREATIVE COPY & STRATEGY ENGINE",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricBlue
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Format",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.silverMuted
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(formats) { fmt ->
                        val active = fmt == selectedFormat
                        FilterChip(
                            selected = active,
                            onClick = { selectedFormat = fmt },
                            label = { Text(fmt) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Aesthetic Tone",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.silverMuted
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tones) { tone ->
                        val active = tone == selectedTone
                        FilterChip(
                            selected = active,
                            onClick = { selectedTone = tone },
                            label = { Text(tone) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = briefInput,
                    onValueChange = { briefInput = it },
                    placeholder = { Text("Describe the product, target audience, or campaign goal...", color = colors.silverMuted) },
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creative_brief_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onGenerateCreative(selectedFormat, selectedTone, briefInput) },
                    enabled = briefInput.isNotBlank() && !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.electricBlue,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("creative_generate_button")
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isLoading) "Composing..." else "Generate $selectedFormat")
                }
            }
        }

        item {
            AiOutputCard(
                state = creativeState,
                headerTitle = "$selectedFormat • $selectedTone",
                modifier = Modifier.widthIn(max = 860.dp),
                trailingAction = { text ->
                    OutlinedButton(
                        onClick = { onSaveToDocs("$selectedFormat ($selectedTone)", text) },
                        border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.5f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = "Save creative draft",
                            tint = colors.electricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save to Document Hub", color = colors.electricBlue)
                    }
                }
            )
        }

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, tint = colors.electricBlue)
                        Text(
                            text = "AI VISUAL STUDIO • GEMINI IMAGE GENERATION",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.electricBlue
                        )
                    }
                    if (creativeImageState !is CreativeImageUiState.Idle) {
                        TextButton(onClick = onClearCreativeImage) {
                            Text("Clear", color = colors.silverMuted)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Generate concept posters, campaign hero visuals, or logo art via Firebase AI Logic (requires Blaze billing on the Firebase project).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.silverMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(imageStarters) { starter ->
                        val active = imagePromptInput == starter
                        FilterChip(
                            selected = active,
                            onClick = { imagePromptInput = starter },
                            label = { Text(starter.take(30) + "...") },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = imagePromptInput,
                    onValueChange = { imagePromptInput = it },
                    placeholder = { Text("Describe the artwork, lighting, composition, and mood...", color = colors.silverMuted) },
                    minLines = 2,
                    maxLines = 4,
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
                        .testTag("creative_image_prompt_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onGenerateCreativeImage(imagePromptInput) },
                    enabled = imagePromptInput.isNotBlank() && !isGeneratingImage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cobalt,
                        contentColor = colors.silver
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("creative_image_generate_button")
                ) {
                    if (isGeneratingImage) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = colors.silver, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Synthesizing Visual (20-45s)...")
                    } else {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Artwork")
                    }
                }

                when (creativeImageState) {
                    is CreativeImageUiState.Success -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Image(
                            bitmap = creativeImageState.bitmap.asImageBitmap(),
                            contentDescription = creativeImageState.prompt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    is CreativeImageUiState.Error -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = creativeImageState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.rose
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
