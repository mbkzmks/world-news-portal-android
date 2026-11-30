package jp.aipopcorn.worldnewsportal.ui.settings

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import jp.aipopcorn.worldnewsportal.ui.theme.AppIcons
import jp.aipopcorn.worldnewsportal.ui.theme.WorldNewsPortalTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onClearCacheClick: () -> Unit,
    onDismissConfirmDialog: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onClearArticlesClick: () -> Unit,
    onDismissClearArticlesDialog: () -> Unit,
    onConfirmClearArticles: () -> Unit,
    onSnackbarMessageShown: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage = uiState.snackbarMessage

    LaunchedEffect(snackbarMessage?.id) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage.text)
            onSnackbarMessageShown(snackbarMessage.id)
        }
    }

    if (uiState.showConfirmDialog) {
        ClearImageCacheConfirmDialog(
            onDismiss = onDismissConfirmDialog,
            onConfirm = onConfirmClearCache,
        )
    }

    if (uiState.showClearArticlesDialog) {
        ClearArticlesConfirmDialog(
            unbookmarkedCount = uiState.unbookmarkedArticleCount,
            onDismiss = onDismissClearArticlesDialog,
            onConfirm = onConfirmClearArticles,
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                title = {
                    Text(
                        text = "設定",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "戻る",
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ImageCacheSection(
                uiState = uiState,
                onClearCacheClick = onClearCacheClick,
            )

            ArticleDataSection(
                uiState = uiState,
                onClearArticlesClick = onClearArticlesClick,
            )
        }
    }
}

@Composable
private fun ImageCacheSection(
    uiState: SettingsUiState,
    onClearCacheClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "ストレージ・キャッシュ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "画像キャッシュ使用量",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (uiState.isLoading) "計測中..." else uiState.cacheSizeText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                LinearProgressIndicator(
                    progress = { uiState.cacheUsageRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )

                Text(
                    text = "オフラインでもニュースのサムネイルを高速表示するため、端末内に画像をキャッシュしています。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedButton(
                    onClick = onClearCacheClick,
                    enabled = uiState.canClearCache,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    if (uiState.isClearing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "削除中...")
                    } else {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "画像キャッシュを削除")
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleDataSection(
    uiState: SettingsUiState,
    onClearArticlesClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "記事データ管理",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "キャッシュ記事数",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "全 ${uiState.totalArticleCount} 件（うち未ブックマーク ${uiState.unbookmarkedArticleCount} 件）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Bookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "ブックマーク記事数",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "${uiState.bookmarkedArticleCount} 件（保護対象）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = "ブックマーク済みの記事はキャッシュ削除の対象外となり、オフラインでも引き続き閲覧できます。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedButton(
                    onClick = onClearArticlesClick,
                    enabled = uiState.canClearArticles,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    if (uiState.isClearingArticles) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "削除中...")
                    } else {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "未ブックマークの記事キャッシュを削除")
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearImageCacheConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "画像キャッシュを削除",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = "キャッシュされたサムネイル画像をすべて削除しますか？オフライン時に画像が表示されなくなります。",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(text = "削除")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "キャンセル")
            }
        },
    )
}

@Composable
private fun ClearArticlesConfirmDialog(
    unbookmarkedCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "キャッシュ記事を削除",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = "ブックマーク以外のキャッシュ記事（${unbookmarkedCount}件）を削除しますか？ブックマーク済みの記事は保持されます。",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(text = "削除")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "キャンセル")
            }
        },
    )
}

@Preview(name = "Settings - Populated (Light)", showBackground = true)
@Composable
private fun SettingsScreenWithCachePreview() {
    WorldNewsPortalTheme(darkTheme = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                usedBytes = 25_690_112L,
                maxBytes = 157_286_400L,
                cacheSizeText = "24.5 MB / 150.0 MB",
                cacheUsageRatio = 0.163f,
                isLoading = false,
                isClearing = false,
                showConfirmDialog = false,
                totalArticleCount = 123,
                bookmarkedArticleCount = 5,
                unbookmarkedArticleCount = 118,
            ),
            onNavigateBack = {},
            onClearCacheClick = {},
            onDismissConfirmDialog = {},
            onConfirmClearCache = {},
            onClearArticlesClick = {},
            onDismissClearArticlesDialog = {},
            onConfirmClearArticles = {},
            onSnackbarMessageShown = {},
        )
    }
}

@Preview(
    name = "Settings - Bookmarks Only (Dark)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SettingsScreenEmptyCacheDarkPreview() {
    WorldNewsPortalTheme(darkTheme = true) {
        SettingsScreen(
            uiState = SettingsUiState(
                usedBytes = 0L,
                maxBytes = 157_286_400L,
                cacheSizeText = "0.0 MB / 150.0 MB",
                cacheUsageRatio = 0f,
                isLoading = false,
                isClearing = false,
                showConfirmDialog = false,
                totalArticleCount = 5,
                bookmarkedArticleCount = 5,
                unbookmarkedArticleCount = 0,
            ),
            onNavigateBack = {},
            onClearCacheClick = {},
            onDismissConfirmDialog = {},
            onConfirmClearCache = {},
            onClearArticlesClick = {},
            onDismissClearArticlesDialog = {},
            onConfirmClearArticles = {},
            onSnackbarMessageShown = {},
        )
    }
}

@Preview(name = "Settings - Clear Articles Dialog", showBackground = true)
@Composable
private fun SettingsScreenClearArticlesDialogPreview() {
    WorldNewsPortalTheme(darkTheme = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                usedBytes = 52_428_800L,
                maxBytes = 157_286_400L,
                cacheSizeText = "50.0 MB / 150.0 MB",
                cacheUsageRatio = 0.333f,
                isLoading = false,
                isClearing = false,
                totalArticleCount = 120,
                bookmarkedArticleCount = 8,
                unbookmarkedArticleCount = 112,
                showClearArticlesDialog = true,
            ),
            onNavigateBack = {},
            onClearCacheClick = {},
            onDismissConfirmDialog = {},
            onConfirmClearCache = {},
            onClearArticlesClick = {},
            onDismissClearArticlesDialog = {},
            onConfirmClearArticles = {},
            onSnackbarMessageShown = {},
        )
    }
}
