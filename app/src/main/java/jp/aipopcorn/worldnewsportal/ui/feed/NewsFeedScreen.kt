package jp.aipopcorn.worldnewsportal.ui.feed

import android.content.res.Configuration
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import jp.aipopcorn.worldnewsportal.ui.theme.AppIcons
import jp.aipopcorn.worldnewsportal.ui.theme.WorldNewsPortalTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFeedScreen(
    uiState: NewsUiState,
    onDisplayModeSelected: (NewsDisplayMode) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onBookmarkToggle: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onUserMessageShown: (Long) -> Unit,
    onArticleClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val successState = uiState as? NewsUiState.Success
    val searchQuery = successState?.searchQuery.orEmpty()
    val updatedAtLabel = successState?.updatedAtLabel
    val userMessage = successState?.userMessage

    LaunchedEffect(userMessage?.id) {
        if (userMessage != null) {
            snackbarHostState.showSnackbar(userMessage.message)
            onUserMessageShown(userMessage.id)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            NewsFeedTopBar(
                isSearchActive = isSearchActive,
                searchQuery = searchQuery,
                displayMode = successState?.displayMode ?: NewsDisplayMode.ALL,
                updatedAtLabel = updatedAtLabel,
                searchEnabled = successState != null,
                onSearchOpen = { isSearchActive = true },
                onSearchClose = {
                    isSearchActive = false
                    if (searchQuery.isNotEmpty()) {
                        onSearchQueryChanged("")
                    }
                },
                onSearchQueryChanged = onSearchQueryChanged,
                onSettingsClick = onSettingsClick,
            )
        },
        bottomBar = {
            if (successState != null) {
                NewsFeedNavigationBar(
                    displayMode = successState.displayMode,
                    bookmarkCount = successState.bookmarkCount,
                    onDisplayModeSelected = onDisplayModeSelected,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState) {
                NewsUiState.Loading -> {
                    NewsFeedLoadingContent()
                }

                is NewsUiState.Error -> {
                    NewsFeedErrorContent(
                        message = uiState.message,
                        onRetry = onRetry,
                    )
                }

                is NewsUiState.Success -> {
                    NewsFeedSuccessContent(
                        uiState = uiState,
                        onCategorySelected = onCategorySelected,
                        onClearFilters = {
                            onCategorySelected(null)
                            onSearchQueryChanged("")
                            isSearchActive = false
                        },
                        onBookmarkToggle = onBookmarkToggle,
                        onRefresh = onRefresh,
                        onArticleClick = onArticleClick,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewsFeedTopBar(
    isSearchActive: Boolean,
    searchQuery: String,
    displayMode: NewsDisplayMode,
    updatedAtLabel: String?,
    searchEnabled: Boolean,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSettingsClick: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }

    val topBarTitle = when (displayMode) {
        NewsDisplayMode.ALL -> "World News Portal"
        NewsDisplayMode.BOOKMARKS -> "ブックマーク"
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        title = {
            if (isSearchActive) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            text = when (displayMode) {
                                NewsDisplayMode.ALL -> "キーワード・メディア名で検索"
                                NewsDisplayMode.BOOKMARKS -> "ブックマーク内を検索"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { keyboardController?.hide() },
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
            } else {
                Column {
                    Text(
                        text = topBarTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (displayMode == NewsDisplayMode.ALL && !updatedAtLabel.isNullOrBlank()) {
                        Text(
                            text = "最終更新 $updatedAtLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        actions = {
            if (isSearchActive) {
                IconButton(onClick = onSearchClose) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "検索を閉じる",
                    )
                }
            } else {
                if (searchEnabled) {
                    IconButton(onClick = onSearchOpen) {
                        Icon(
                            imageVector = AppIcons.Search,
                            contentDescription = "記事を検索",
                        )
                    }
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = AppIcons.Settings,
                        contentDescription = "設定",
                    )
                }
            }
        },
    )
}

@Composable
private fun NewsFeedNavigationBar(
    displayMode: NewsDisplayMode,
    bookmarkCount: Int,
    onDisplayModeSelected: (NewsDisplayMode) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        NavigationBarItem(
            selected = displayMode == NewsDisplayMode.ALL,
            onClick = { onDisplayModeSelected(NewsDisplayMode.ALL) },
            icon = {
                Icon(
                    imageVector = AppIcons.Feed,
                    contentDescription = "すべての記事",
                )
            },
            label = { Text(text = "すべて") },
        )
        NavigationBarItem(
            selected = displayMode == NewsDisplayMode.BOOKMARKS,
            onClick = { onDisplayModeSelected(NewsDisplayMode.BOOKMARKS) },
            icon = {
                BadgedBox(
                    badge = {
                        if (bookmarkCount > 0) {
                            Badge {
                                Text(text = bookmarkCount.toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (displayMode == NewsDisplayMode.BOOKMARKS) {
                            AppIcons.Bookmark
                        } else {
                            AppIcons.BookmarkBorder
                        },
                        contentDescription = "ブックマーク済み",
                    )
                }
            },
            label = { Text(text = "ブックマーク") },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewsFeedSuccessContent(
    uiState: NewsUiState.Success,
    onCategorySelected: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onBookmarkToggle: (String) -> Unit,
    onRefresh: () -> Unit,
    onArticleClick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.availableCategories.size > 1) {
            CategoryFilterRow(
                categories = uiState.availableCategories,
                selectedCategoryId = uiState.selectedCategoryId,
                onCategorySelected = onCategorySelected,
            )
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                uiState.displayMode == NewsDisplayMode.BOOKMARKS && uiState.totalArticleCountInMode == 0 -> {
                    EmptyBookmarksContent()
                }

                uiState.articles.isEmpty() -> {
                    EmptyFilterResultContent(
                        hasActiveFilter = uiState.selectedCategoryId != null || uiState.searchQuery.isNotBlank(),
                        onClearFilters = onClearFilters,
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 12.dp,
                            end = 16.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "feed_count_header") {
                            val headerText = when (uiState.displayMode) {
                                NewsDisplayMode.ALL -> "${uiState.articles.size}件の記事"
                                NewsDisplayMode.BOOKMARKS -> "${uiState.articles.size}件のブックマーク"
                            }
                            Text(
                                text = headerText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }

                        items(
                            items = uiState.articles,
                            key = { it.url },
                        ) { article ->
                            NewsArticleCard(
                                article = article,
                                onClick = { onArticleClick(article.url) },
                                onBookmarkClick = { onBookmarkToggle(article.url) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    categories: List<NewsCategory>,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = categories,
            key = { it.id ?: "all" },
        ) { category ->
            val selected = category.id == selectedCategoryId
            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(category.id) },
                label = {
                    Text(
                        text = "${category.label} (${category.count})",
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun NewsArticleCard(
    article: NewsArticleUiModel,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (article.heroImageUrl != null) {
                HeroArticleThumbnail(
                    imageUrl = article.heroImageUrl,
                    contentDescription = article.title,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (article.heroImageUrl == null) {
                        PublisherThumbnail(
                            faviconUrl = article.faviconUrl,
                            sourceInitials = article.sourceInitials,
                            sourceName = article.source,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ArticleMetadataRow(
                            regionLabel = article.regionLabel,
                            source = article.source,
                            publishedAt = article.publishedAtFormatted,
                            faviconUrl = if (article.heroImageUrl != null) article.faviconUrl else null,
                        )

                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = onBookmarkClick,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (article.isBookmarked) {
                                AppIcons.Bookmark
                            } else {
                                AppIcons.BookmarkBorder
                            },
                            contentDescription = if (article.isBookmarked) {
                                "ブックマークを解除"
                            } else {
                                "ブックマークに保存"
                            },
                            tint = if (article.isBookmarked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                if (article.summary.isNotBlank()) {
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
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
                    Text(
                        text = article.originalTitle.ifBlank { article.source },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "元記事",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = AppIcons.OpenInNew,
                            contentDescription = "ブラウザで開く",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberCachedImageRequest(imageUrl: String): ImageRequest {
    val platformContext = LocalPlatformContext.current
    return remember(platformContext, imageUrl) {
        ImageRequest.Builder(platformContext)
            .data(imageUrl)
            .memoryCacheKey(imageUrl)
            .diskCacheKey(imageUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }
}

@Composable
private fun rememberGradientPlaceholderPainter(
    startColor: Color,
    endColor: Color,
): Painter {
    return remember(startColor, endColor) {
        object : Painter() {
            override val intrinsicSize: Size = Size.Unspecified

            override fun DrawScope.onDraw() {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(startColor, endColor),
                    ),
                )
            }
        }
    }
}

@Composable
private fun HeroArticleThumbnail(
    imageUrl: String,
    contentDescription: String,
) {
    var hasLoadedImage by remember(imageUrl) { mutableStateOf(false) }
    val imageRequest = rememberCachedImageRequest(imageUrl)
    val gradientStart = MaterialTheme.colorScheme.surfaceVariant
    val gradientEnd = MaterialTheme.colorScheme.secondaryContainer
    val placeholderPainter = rememberGradientPlaceholderPainter(
        startColor = gradientStart,
        endColor = gradientEnd,
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(gradientStart, gradientEnd),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription,
            placeholder = placeholderPainter,
            error = placeholderPainter,
            fallback = placeholderPainter,
            contentScale = ContentScale.Crop,
            onSuccess = { hasLoadedImage = true },
            onError = { hasLoadedImage = false },
            modifier = Modifier.fillMaxSize(),
        )
        if (!hasLoadedImage) {
            Icon(
                imageVector = AppIcons.Feed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

@Composable
private fun PublisherThumbnail(
    faviconUrl: String?,
    sourceInitials: String,
    sourceName: String,
) {
    var hasLoadedImage by remember(faviconUrl) { mutableStateOf(false) }
    val gradientStart = MaterialTheme.colorScheme.primaryContainer
    val gradientEnd = MaterialTheme.colorScheme.secondaryContainer
    val fallbackPainter = rememberGradientPlaceholderPainter(
        startColor = Color.Transparent,
        endColor = Color.Transparent,
    )

    Surface(
        modifier = Modifier.size(56.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(gradientStart, gradientEnd),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (!hasLoadedImage) {
                Text(
                    text = sourceInitials,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            if (faviconUrl != null) {
                val imageRequest = rememberCachedImageRequest(faviconUrl)
                AsyncImage(
                    model = imageRequest,
                    contentDescription = sourceName,
                    placeholder = fallbackPainter,
                    error = fallbackPainter,
                    fallback = fallbackPainter,
                    contentScale = ContentScale.Fit,
                    onSuccess = { hasLoadedImage = true },
                    onError = { hasLoadedImage = false },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
        }
    }
}

@Composable
private fun ArticleMetadataRow(
    regionLabel: String,
    source: String,
    publishedAt: String,
    faviconUrl: String?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = regionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                maxLines = 1,
            )
        }

        if (faviconUrl != null) {
            val imageRequest = rememberCachedImageRequest(faviconUrl)
            val iconFallback = rememberVectorPainter(AppIcons.Feed)
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                placeholder = iconFallback,
                error = iconFallback,
                fallback = iconFallback,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape),
            )
        }

        Text(
            text = source,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )

        Text(
            text = "•",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = publishedAt,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun NewsFeedLoadingContent() {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .alpha(pulseAlpha),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(4) {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.8f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsFeedErrorContent(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = AppIcons.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(52.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "ニュースを読み込めませんでした",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRetry) {
            Icon(
                imageVector = AppIcons.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "再試行")
        }
    }
}

@Composable
private fun EmptyBookmarksContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = AppIcons.BookmarkBorder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "ブックマークした記事はまだありません",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "記事カードのブックマークアイコンをタップすると、あとで読むリストに保存できます。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyFilterResultContent(
    hasActiveFilter: Boolean,
    onClearFilters: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = AppIcons.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(44.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "条件に一致する記事が見つかりませんでした",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (hasActiveFilter) {
            Spacer(modifier = Modifier.height(16.dp))
            FilledTonalButton(onClick = onClearFilters) {
                Text(text = "フィルタを解除")
            }
        }
    }
}

private val previewSampleArticles = listOf(
    NewsArticleUiModel(
        url = "https://www.channelnewsasia.com/business/china-stocks-rally-beijing-stronger-market-support-6586971",
        title = "中国政府が市場支援の強化を誓約する中、中国株はここ2年で最も大幅に上昇",
        originalTitle = "China stocks surge most in two years as Beijing vows stronger market support",
        summary = "中国政府が市場への支援強化を示唆したことを受けて、中国の基準株価指数は約4％上昇し、2年以上ぶりの1日当たりの上昇幅を記録した。",
        source = "CNA",
        regionCode = "sea",
        regionLabel = "東南アジア",
        publishedAtFormatted = "11/27 17:31",
        heroImageUrl = null,
        faviconUrl = "https://www.google.com/s2/favicons?domain=www.channelnewsasia.com&sz=128",
        sourceInitials = "CN",
        isBookmarked = true,
    ),
    NewsArticleUiModel(
        url = "https://www.euronews.com/business/2026/11/27/eu-clean-tech-investment",
        title = "欧州連合、次世代クリーンエネルギー技術への共同投資計画を採択",
        originalTitle = "EU adopts joint investment package for next-generation clean energy tech",
        summary = "欧州委員会は域内の再生可能エネルギー供給網を強化するため、加盟国間の新たな共同ファンド設立を発表した。",
        source = "Euronews",
        regionCode = "eu",
        regionLabel = "欧州",
        publishedAtFormatted = "11/27 16:45",
        heroImageUrl = null,
        faviconUrl = "https://www.google.com/s2/favicons?domain=www.euronews.com&sz=128",
        sourceInitials = "EU",
        isBookmarked = false,
    ),
    NewsArticleUiModel(
        url = "https://www.nytimes.com/2026/11/27/technology/ai-research-summit.html",
        title = "米主要研究機関、次世代AI安全性評価の国際標準フレームワークを公表",
        originalTitle = "US research consortium releases international framework for AI safety benchmarks",
        summary = "日米欧の大学と研究機関が連携し、大規模モデルの透明性と検証可能性を高める新たな共通指標をまとめた。",
        source = "The New York Times",
        regionCode = "us",
        regionLabel = "米国",
        publishedAtFormatted = "11/27 15:10",
        heroImageUrl = null,
        faviconUrl = "https://www.google.com/s2/favicons?domain=www.nytimes.com&sz=128",
        sourceInitials = "TN",
        isBookmarked = true,
    ),
)

private val previewSampleCategories = listOf(
    NewsCategory(id = null, label = "すべて", count = 120),
    NewsCategory(id = "us", label = "米国", count = 14),
    NewsCategory(id = "eu", label = "欧州", count = 12),
    NewsCategory(id = "china", label = "中国", count = 10),
    NewsCategory(id = "sea", label = "東南アジア", count = 21),
    NewsCategory(id = "india", label = "インド", count = 28),
    NewsCategory(id = "mideast", label = "中東", count = 28),
    NewsCategory(id = "latam", label = "中南米", count = 7),
)

@Preview(name = "Success - All (Light)", showBackground = true)
@Composable
private fun NewsFeedScreenSuccessPreview() {
    WorldNewsPortalTheme(darkTheme = false) {
        NewsFeedScreen(
            uiState = NewsUiState.Success(
                articles = previewSampleArticles,
                totalArticleCountInMode = 120,
                bookmarkCount = 2,
                displayMode = NewsDisplayMode.ALL,
                availableCategories = previewSampleCategories,
                selectedCategoryId = null,
                searchQuery = "",
                updatedAtLabel = "11/27 17:38",
                isRefreshing = false,
            ),
            onDisplayModeSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onSettingsClick = {},
        )
    }
}

@Preview(
    name = "Success - Bookmarks (Dark)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun NewsFeedScreenBookmarksDarkPreview() {
    val bookmarkedOnly = previewSampleArticles.filter { it.isBookmarked }
    WorldNewsPortalTheme(darkTheme = true) {
        NewsFeedScreen(
            uiState = NewsUiState.Success(
                articles = bookmarkedOnly,
                totalArticleCountInMode = bookmarkedOnly.size,
                bookmarkCount = bookmarkedOnly.size,
                displayMode = NewsDisplayMode.BOOKMARKS,
                availableCategories = listOf(
                    NewsCategory(id = null, label = "すべて", count = 2),
                    NewsCategory(id = "us", label = "米国", count = 1),
                    NewsCategory(id = "sea", label = "東南アジア", count = 1),
                ),
                selectedCategoryId = null,
                searchQuery = "",
                updatedAtLabel = "11/27 17:38",
                isRefreshing = false,
            ),
            onDisplayModeSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onSettingsClick = {},
        )
    }
}

@Preview(name = "Loading", showBackground = true)
@Composable
private fun NewsFeedScreenLoadingPreview() {
    WorldNewsPortalTheme {
        NewsFeedScreen(
            uiState = NewsUiState.Loading,
            onDisplayModeSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onSettingsClick = {},
        )
    }
}

@Preview(name = "Error", showBackground = true)
@Composable
private fun NewsFeedScreenErrorPreview() {
    WorldNewsPortalTheme {
        NewsFeedScreen(
            uiState = NewsUiState.Error(
                message = "サーバーに接続できませんでした。ネットワーク接続を確認してもう一度お試しください。",
            ),
            onDisplayModeSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onSettingsClick = {},
        )
    }
}
