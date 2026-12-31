package com.shokhrukhyusupov.music.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.shokhrukhyusupov.music.core.navigation.AppRoute

private val AvatarAccentColor = Color(0xFFE85D2A)

@Composable
fun AppDrawer(
    drawerState: DrawerState,
    currentDestination: NavDestination?,
    gesturesEnabled: Boolean,
    onOpenRoute: (AppRoute.Main) -> Unit,
    modifier: Modifier = Modifier,
    userName: String = "Шохрух Юсупов",
    userInitial: String = "Ш",
    onProfileClick: () -> Unit = {},
    onAddAccountClick: () -> Unit = {},
    onWhatsNewClick: () -> Unit = {},
    onListeningStatsClick: () -> Unit = {},
    onRecentsClick: () -> Unit = {},
    onUpdatesClick: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val guest = com.shokhrukhyusupov.music.presentation.root.LocalGuest.current
    val profile = if (guest) androidx.compose.ui.res.stringResource(com.shokhrukhyusupov.music.R.string.device_guest) else userName
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        modifier = modifier,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        drawerContent = {
            ModalDrawerSheet(
                drawerShape = RectangleShape,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                windowInsets = WindowInsets(0),
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 20.dp),
                ) {
                    DrawerProfileHeader(
                        name = profile,
                        initial = if (guest) profile.take(1) else userInitial.take(1).uppercase(),
                        onClick = onProfileClick,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    DrawerActionRow(
                        icon = Icons.Outlined.Add,
                        label = "Add account",
                        onClick = onAddAccountClick,
                    )
                    DrawerActionRow(
                        icon = Icons.Outlined.Bolt,
                        label = "What's new",
                        onClick = onWhatsNewClick,
                    )
                    DrawerActionRow(
                        icon = Icons.Outlined.QueryStats,
                        label = "Listening stats",
                        onClick = onListeningStatsClick,
                    )
                    DrawerActionRow(
                        icon = Icons.Outlined.History,
                        label = "Recents",
                        onClick = onRecentsClick,
                    )
                    DrawerActionRow(
                        icon = Icons.Outlined.Campaign,
                        label = "Your Updates",
                        onClick = onUpdatesClick,
                    )
                    DrawerActionRow(
                        icon = Icons.Outlined.Settings,
                        label = androidx.compose.ui.res.stringResource(com.shokhrukhyusupov.music.R.string.settings_screen_title),
                        selected = currentDestination?.hasRoute<AppRoute.Main.Settings>() == true,
                        onClick = { onOpenRoute(AppRoute.Main.Settings) },
                    )
                }
            }
        },
        content = content,
    )
}

@Composable
private fun DrawerProfileHeader(
    name: String,
    initial: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(AvatarAccentColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = Color(0xFF141414),
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "View profile",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DrawerActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp),
        )

        Spacer(modifier = Modifier.width(20.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
