package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.ui.graphics.vector.ImageVector

enum class NexoraGroup(val label: String) {
    CORE("CORE"),
    WORKSPACES("WORKSPACES"),
    OPERATIONS("OPERATIONS"),
    SYSTEM("SYSTEM")
}

enum class NexoraDestination(
    val route: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val group: NexoraGroup,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Dashboard(
        route = "dashboard",
        title = "Dashboard",
        shortTitle = "Home",
        subtitle = "Overview & telemetry",
        group = NexoraGroup.CORE,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    AiAssistant(
        route = "assistant",
        title = "AI Assistant",
        shortTitle = "AI",
        subtitle = "Gemini reasoning core",
        group = NexoraGroup.CORE,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    StudyCentre(
        route = "study",
        title = "Study Centre",
        shortTitle = "Study",
        subtitle = "Guides & flashcards",
        group = NexoraGroup.WORKSPACES,
        selectedIcon = Icons.Filled.School,
        unselectedIcon = Icons.Outlined.School
    ),
    CreativeStudio(
        route = "creative",
        title = "Creative Studio",
        shortTitle = "Creative",
        subtitle = "Copy & ideation",
        group = NexoraGroup.WORKSPACES,
        selectedIcon = Icons.Filled.Palette,
        unselectedIcon = Icons.Outlined.Palette
    ),
    CodingLab(
        route = "coding",
        title = "Coding Lab",
        shortTitle = "Code",
        subtitle = "Architecture & debug",
        group = NexoraGroup.WORKSPACES,
        selectedIcon = Icons.Filled.Code,
        unselectedIcon = Icons.Outlined.Code
    ),
    DocumentHub(
        route = "documents",
        title = "Document Hub",
        shortTitle = "Docs",
        subtitle = "Synced knowledge base",
        group = NexoraGroup.WORKSPACES,
        selectedIcon = Icons.Filled.Description,
        unselectedIcon = Icons.Outlined.Description
    ),
    TaskManager(
        route = "tasks",
        title = "Task Manager",
        shortTitle = "Tasks",
        subtitle = "Priorities & execution",
        group = NexoraGroup.OPERATIONS,
        selectedIcon = Icons.Filled.TaskAlt,
        unselectedIcon = Icons.Outlined.TaskAlt
    ),
    FinanceTracker(
        route = "finance",
        title = "Finance Tracker",
        shortTitle = "Finance",
        subtitle = "Personal cashflow ledger",
        group = NexoraGroup.OPERATIONS,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    ),
    ProfileSettings(
        route = "profile",
        title = "Profile & Settings",
        shortTitle = "Profile",
        subtitle = "Identity & preferences",
        group = NexoraGroup.SYSTEM,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    );

    companion object {
        val primaryBottomDestinations = listOf(
            Dashboard,
            AiAssistant,
            TaskManager,
            FinanceTracker,
            DocumentHub
        )
    }
}
