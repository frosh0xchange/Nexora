package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.NexoraAbyss
import com.example.ui.theme.NexoraBlueContainer
import com.example.ui.theme.NexoraCobalt
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraGraphite
import com.example.ui.theme.NexoraObsidian
import com.example.ui.theme.NexoraRose
import com.example.ui.theme.NexoraSilver
import com.example.ui.theme.NexoraSilverMuted
import com.example.ui.theme.NexoraSlateBorder

private data class LandingCapability(
    val title: String,
    val detail: String,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LandingAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isAutoChecking by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAutoChecking = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isAutoChecking = false
            },
            scope = scope
        )
    }

    val capabilities = remember {
        listOf(
            LandingCapability("AI Core", "Streaming Gemini workspace assistant", Icons.Outlined.AutoAwesome),
            LandingCapability("Study Centre", "Guides & active-recall flashcards", Icons.Outlined.School),
            LandingCapability("Creative Studio", "Copy, scripts & campaign concepts", Icons.Outlined.Palette),
            LandingCapability("Coding Lab", "Code architecture & review", Icons.Outlined.Code),
            LandingCapability("Document Hub", "Cloud-synced notes & summaries", Icons.Outlined.Description),
            LandingCapability("Tasks & Finance", "Priorities & cashflow telemetry", Icons.Outlined.TaskAlt)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NexoraObsidian)
    ) {
        // Subtle atmospheric hero image at top
        Image(
            painter = painterResource(id = R.drawable.img_nexora_hero_1797448753693),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .alpha(0.38f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            NexoraObsidian.copy(alpha = 0.72f),
                            NexoraObsidian
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Top Brand Lockup
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NexoraAbyss,
                        border = BorderStroke(1.dp, NexoraElectricBlue.copy(alpha = 0.45f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_nexora_emblem_1797448758166),
                            contentDescription = "NEXORA ONE Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column {
                        Text(
                            text = "NEXORA ONE",
                            style = MaterialTheme.typography.titleLarge,
                            color = NexoraSilver
                        )
                        Text(
                            text = "INTELLIGENCE PLATFORM // V1.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = NexoraElectricBlue
                        )
                    }
                }

                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 })
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = NexoraBlueContainer,
                            border = BorderStroke(1.dp, NexoraElectricBlue.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "UNIFIED AI WORKSPACE",
                                style = MaterialTheme.typography.labelMedium,
                                color = NexoraElectricBlue,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Text(
                            text = "Command your thinking, work, and capital in one obsidian workspace.",
                            style = MaterialTheme.typography.displaySmall,
                            color = NexoraSilver
                        )

                        Text(
                            text = "Powered by real-time Gemini intelligence, synced across your cloud workspace with zero exposed keys.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = NexoraSilverMuted
                        )
                    }
                }

                // Sign-In Action Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = NexoraGraphite.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, NexoraSlateBorder),
                    tonalElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Enter Nexora Workspace",
                            style = MaterialTheme.typography.titleLarge,
                            color = NexoraSilver
                        )
                        Text(
                            text = "Sign in with Google to synchronize your AI sessions, tasks, finance ledger, and document hub.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NexoraSilverMuted
                        )

                        if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NexoraRose.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NexoraRose.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexoraRose,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading && !isAutoChecking,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NexoraElectricBlue,
                                contentColor = NexoraObsidian,
                                disabledContainerColor = NexoraElectricBlue.copy(alpha = 0.45f)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading || isAutoChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = NexoraObsidian,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isAutoChecking) "Checking session..." else "Authenticating...",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Text(
                                    text = "Sign in with Google",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Modules Grid
                Text(
                    text = "INCLUDED WORKSPACES",
                    style = MaterialTheme.typography.labelMedium,
                    color = NexoraSilverMuted
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    maxItemsInEachRow = 2
                ) {
                    capabilities.forEach { cap ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NexoraAbyss,
                            border = BorderStroke(1.dp, NexoraSlateBorder.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 148.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = cap.icon,
                                    contentDescription = null,
                                    tint = NexoraElectricBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = cap.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NexoraSilver
                                )
                                Text(
                                    text = cap.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexoraSilverMuted
                                )
                            }
                        }
                    }
                }

                // Bottom security note
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = NexoraCobalt,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "App Check attested Gemini AI • Isolated per-user Firestore cloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexoraSilverMuted
                    )
                }
            }
        }
    }
}
