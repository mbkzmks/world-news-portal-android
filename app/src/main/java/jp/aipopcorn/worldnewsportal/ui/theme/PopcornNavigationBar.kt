package jp.aipopcorn.worldnewsportal.ui.theme

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class AppTab {
    NEWS,
    BOOKMARKS,
    SETTINGS,
}

@Composable
fun PopcornBottomBar(
    selectedTab: AppTab,
    bookmarkCount: Int,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.secondary,
        selectedTextColor = MaterialTheme.colorScheme.secondary,
        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = selectedTab == AppTab.NEWS,
            onClick = { onTabSelected(AppTab.NEWS) },
            colors = itemColors,
            icon = {
                Icon(
                    imageVector = AppIcons.Feed,
                    contentDescription = "ニュース",
                )
            },
            label = {
                Text(
                    text = "ニュース",
                    style = MaterialTheme.typography.labelMedium,
                )
            },
        )

        NavigationBarItem(
            selected = selectedTab == AppTab.BOOKMARKS,
            onClick = { onTabSelected(AppTab.BOOKMARKS) },
            colors = itemColors,
            icon = {
                BadgedBox(
                    badge = {
                        if (bookmarkCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ) {
                                Text(text = bookmarkCount.toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (selectedTab == AppTab.BOOKMARKS) {
                            AppIcons.Bookmark
                        } else {
                            AppIcons.BookmarkBorder
                        },
                        contentDescription = "ブックマーク",
                    )
                }
            },
            label = {
                Text(
                    text = "ブックマーク",
                    style = MaterialTheme.typography.labelMedium,
                )
            },
        )

        NavigationBarItem(
            selected = selectedTab == AppTab.SETTINGS,
            onClick = { onTabSelected(AppTab.SETTINGS) },
            colors = itemColors,
            icon = {
                Icon(
                    imageVector = AppIcons.Settings,
                    contentDescription = "設定",
                )
            },
            label = {
                Text(
                    text = "設定",
                    style = MaterialTheme.typography.labelMedium,
                )
            },
        )
    }
}
