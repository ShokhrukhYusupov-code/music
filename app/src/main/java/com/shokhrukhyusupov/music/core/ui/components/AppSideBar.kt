package com.shokhrukhyusupov.music.core.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.navigation.AppRoute

sealed class SideBarItem(
    val route: AppRoute.Main,
    val icon: ImageVector,
    @param:StringRes val titleRes: Int
) {
    data object Settings : SideBarItem(
        route = AppRoute.Main.Settings,
        icon = Icons.Default.Settings,
        titleRes = R.string.settings
    )

    companion object {
        val items = listOf(
            Settings
        )
    }
}

@Composable
fun AppSideBar(
    items: List<SideBarItem>,
    onItemClick: (SideBarItem) -> Unit
) {
    ModalDrawerSheet {
        Spacer(Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.titleMedium
        )

        HorizontalDivider()

        items.forEach { item ->
            NavigationDrawerItem(
                selected = false,
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.titleRes)
                    )
                },
                label = {
                    Text(stringResource(item.titleRes))
                },
                onClick = {
                    onItemClick(item)
                },
                modifier = Modifier.padding(
                    NavigationDrawerItemDefaults.ItemPadding
                )
            )
        }
    }
}
