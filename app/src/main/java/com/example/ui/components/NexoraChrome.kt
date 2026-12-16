package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.navigation.NexoraDestination
import com.example.ui.navigation.NexoraGroup
import com.example.ui.theme.NexoraTheme
import kotlinx.coroutines.launch

@Composable
fun NexoraShell(
    currentDestination: NexoraDestination,
    userDisplayName: String,
    snackbarHostState: SnackbarHostState,
    unreadNotificationsCount: Int = 0,
    isDarkTheme: Boolean = true,
    onToggleTheme: (() -> Unit)? = null,
    onOpenNotifications: (() -> Unit)? = null,
    onNavigate: (NexoraDestination) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val colors = NexoraTheme.colors

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.obsidian)
    ) {
        val isWideScreen = maxWidth >= 600.dp
        var isSidebarCollapsed by remember { mutableStateOf(false) }

        if (isWideScreen) {
            val sidebarWidth by animateDpAsState(
                targetValue = if (isSidebarCollapsed) 78.dp else 252.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "sidebarWidth"
            )

            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = colors.abyss,
                    border = BorderStroke(1.dp, colors.slateBorder.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .width(sidebarWidth)
                        .fillMaxHeight()
                ) {
                    NexoraSidebarContent(
                        currentDestination = currentDestination,
                        isCollapsed = isSidebarCollapsed,
                        userDisplayName = userDisplayName,
                        onToggleCollapse = { isSidebarCollapsed = !isSidebarCollapsed },
                        onNavigate = onNavigate
                    )
                }

                Scaffold(
                    containerColor = colors.obsidian,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        NexoraTopBar(
                            destination = currentDestination,
                            userDisplayName = userDisplayName,
                            showMenuButton = false,
                            unreadNotificationsCount = unreadNotificationsCount,
                            isDarkTheme = isDarkTheme,
                            onMenuClick = {},
                            onToggleTheme = onToggleTheme,
                            onOpenNotifications = onOpenNotifications,
                            onProfileClick = { onNavigate(NexoraDestination.ProfileSettings) }
                        )
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    content(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }
        } else {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = colors.abyss,
                        drawerContentColor = colors.silver,
                        modifier = Modifier.width(292.dp)
                    ) {
                        NexoraSidebarContent(
                            currentDestination = currentDestination,
                            isCollapsed = false,
                            userDisplayName = userDisplayName,
                            onToggleCollapse = { scope.launch { drawerState.close() } },
                            onNavigate = { dest ->
                                scope.launch { drawerState.close() }
                                onNavigate(dest)
                            }
                        )
                    }
                }
            ) {
                Scaffold(
                    containerColor = colors.obsidian,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        NexoraTopBar(
                            destination = currentDestination,
                            userDisplayName = userDisplayName,
                            showMenuButton = true,
                            unreadNotificationsCount = unreadNotificationsCount,
                            isDarkTheme = isDarkTheme,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onToggleTheme = onToggleTheme,
                            onOpenNotifications = onOpenNotifications,
                            onProfileClick = { onNavigate(NexoraDestination.ProfileSettings) }
                        )
                    },
                    bottomBar = {
                        NexoraBottomBar(
                            currentDestination = currentDestination,
                            onNavigate = onNavigate
                        )
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    content(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun NexoraTopBar(
    destination: NexoraDestination,
    userDisplayName: String,
    showMenuButton: Boolean,
    unreadNotificationsCount: Int,
    isDarkTheme: Boolean,
    onMenuClick: () -> Unit,
    onToggleTheme: (() -> Unit)?,
    onOpenNotifications: (() -> Unit)?,
    onProfileClick: () -> Unit
) {
    val colors = NexoraTheme.colors

    Surface(
        color = colors.abyss.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colors.slateBorder.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (showMenuButton) {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.testTag("open_sidebar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open navigation menu",
                            tint = colors.silver,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Column {
                    Text(
                        text = destination.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.silver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = destination.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.silverMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onToggleTheme != null) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("top_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                            tint = colors.silverMuted
                        )
                    }
                }

                if (onOpenNotifications != null) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("top_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(
                                        containerColor = colors.electricBlue,
                                        contentColor = colors.onAccent
                                    ) {
                                        Text(unreadNotificationsCount.coerceAtMost(9).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = colors.silverMuted
                            )
                        }
                    }
                }

                val initials = userDisplayName
                    .trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { "NX" }

                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.testTag("top_profile_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.blueContainer,
                        border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.55f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.electricBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NexoraBottomBar(
    currentDestination: NexoraDestination,
    onNavigate: (NexoraDestination) -> Unit
) {
    val colors = NexoraTheme.colors

    Surface(
        color = colors.abyss,
        border = BorderStroke(1.dp, colors.slateBorder.copy(alpha = 0.6f))
    ) {
        NavigationBar(
            containerColor = colors.abyss,
            contentColor = colors.silver,
            windowInsets = WindowInsets.navigationBars,
            tonalElevation = 0.dp
        ) {
            NexoraDestination.primaryBottomDestinations.forEach { dest ->
                val selected = currentDestination == dest
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(dest) },
                    icon = {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.title
                        )
                    },
                    label = {
                        Text(
                            text = dest.shortTitle,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.electricBlue,
                        selectedTextColor = colors.electricBlue,
                        indicatorColor = colors.blueContainer,
                        unselectedIconColor = colors.silverMuted,
                        unselectedTextColor = colors.silverMuted
                    ),
                    modifier = Modifier.testTag("bottom_nav_${dest.route}")
                )
            }
        }
    }
}

@Composable
private fun NexoraSidebarContent(
    currentDestination: NexoraDestination,
    isCollapsed: Boolean,
    userDisplayName: String,
    onToggleCollapse: () -> Unit,
    onNavigate: (NexoraDestination) -> Unit
) {
    val colors = NexoraTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isCollapsed) Arrangement.Center else Arrangement.SpaceBetween
        ) {
            if (!isCollapsed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_nexora_emblem_1797448758166),
                        contentDescription = "NEXORA ONE",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Column {
                        Text(
                            text = "NEXORA ONE",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.silver
                        )
                        Text(
                            text = "INTELLIGENCE OS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.electricBlue
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleCollapse,
                modifier = Modifier.testTag("sidebar_collapse_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuOpen,
                    contentDescription = if (isCollapsed) "Expand sidebar" else "Collapse sidebar",
                    tint = colors.silverMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = colors.slateBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NexoraGroup.entries.forEach { group ->
                val items = NexoraDestination.entries.filter { it.group == group }
                AnimatedVisibility(
                    visible = !isCollapsed,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = group.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.silverMuted,
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp)
                    )
                }

                items.forEach { dest ->
                    val selected = currentDestination == dest
                    Surface(
                        onClick = { onNavigate(dest) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.blueContainer else Color.Transparent,
                        border = if (selected) {
                            BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.4f))
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sidebar_nav_${dest.route}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (isCollapsed) 0.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (isCollapsed) Arrangement.Center else Arrangement.Start
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.title,
                                tint = if (selected) colors.electricBlue else colors.silverMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            if (!isCollapsed) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = dest.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) colors.silver else colors.silverMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isCollapsed) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.graphite,
                border = BorderStroke(1.dp, colors.slateBorder),
                onClick = { onNavigate(NexoraDestination.ProfileSettings) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.graphiteElevated,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = userDisplayName.firstOrNull()?.uppercase() ?: "N",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.electricBlue
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName.ifBlank { "Nexora Explorer" },
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.silver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Workspace Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.electricBlue
                        )
                    }
                }
            }
        }
    }
}
