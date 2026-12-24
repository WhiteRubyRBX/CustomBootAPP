package com.whiteruby.customboot

import com.whiteruby.customboot.model.Tab

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.whiteruby.customboot.ui.theme.LocalReduceMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppShell(
    tab: Tab,
    avatarUri: String,
    avatarIsVideo: Boolean,
    showChrome: Boolean,
    snackbarHostState: SnackbarHostState,
    onProfileClick: () -> Unit,
    onTabSelected: (Tab) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showChrome) TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            when (tab) {
                                Tab.HOME -> "CustomBoot"
                                Tab.CREATE -> "Criar animação"
                                Tab.PROJECTS -> "Projetos"
                                Tab.SETTINGS -> "Ajustes"
                                Tab.PROFILE -> "Perfil"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            when (tab) {
                                Tab.HOME -> "Seu estúdio criativo"
                                Tab.CREATE -> "Do vídeo ao arquivo MRC"
                                Tab.PROJECTS -> "Sua biblioteca pessoal"
                                Tab.SETTINGS -> "Personalize sua experiência"
                                Tab.PROFILE -> "Sua identidade no app"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        if (avatarUri.isNotBlank()) {
                            AvatarMedia(
                                avatarUri,
                                avatarIsVideo,
                                Modifier.size(34.dp).clip(CircleShape)
                            )
                        } else {
                            Icon(Icons.Rounded.AccountCircle, "Abrir perfil")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (showChrome) NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                Tab.entries.filter { it != Tab.PROFILE }.forEach { destination ->
                    val icon = when (destination) {
                        Tab.HOME -> Icons.Rounded.Home
                        Tab.CREATE -> Icons.Rounded.Add
                        Tab.PROJECTS -> Icons.Rounded.Folder
                        Tab.SETTINGS -> Icons.Rounded.Settings
                        Tab.PROFILE -> Icons.Rounded.Person
                    }
                    val iconScale = animateFloatAsState(
                        targetValue = if (tab == destination) 1.08f else 1f,
                        animationSpec = if (reduceMotion) snap() else spring(
                            dampingRatio = .62f,
                            stiffness = 520f
                        ),
                        label = "navigation-icon-${destination.name}"
                    )
                    NavigationBarItem(
                        selected = tab == destination,
                        onClick = { onTabSelected(destination) },
                        icon = {
                            Icon(
                                icon,
                                contentDescription = destination.title,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale.value
                                    scaleY = iconScale.value
                                }
                            )
                        },
                        label = { Text(destination.title) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        },
        content = content
    )
}
