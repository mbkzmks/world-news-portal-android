package jp.aipopcorn.worldnewsportal.ui.feed

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import jp.aipopcorn.worldnewsportal.ui.theme.AppIcons
import jp.aipopcorn.worldnewsportal.ui.theme.AppTab
import jp.aipopcorn.worldnewsportal.ui.theme.LocalDarkTheme
import jp.aipopcorn.worldnewsportal.ui.theme.PopcornBottomBar
import jp.aipopcorn.worldnewsportal.ui.theme.WorldNewsPortalTheme
import jp.aipopcorn.worldnewsportal.ui.theme.regionBadgePaletteFor
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFeedScreen(
    uiState: NewsUiState,
    activeTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onBookmarkToggle: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onUserMessageShown: (Long) -> Unit,
    onArticleClick: (String) -> Unit,
    onArticleDetailDismiss: () -> Unit,
    onShareArticle: (title: String, url: String) -> Unit,
    onOpenOriginalArticle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val successState = uiState as? NewsUiState.Success
    val searchQuery = successState?.searchQuery.orEmpty()
    val userMessage = successState?.userMessage
    val bookmarkCount = successState?.bookmarkCount ?: 0
    val displayMode = when (activeTab) {
        AppTab.BOOKMARKS -> NewsDisplayMode.BOOKMARKS
        else -> NewsDisplayMode.ALL
    }

    LaunchedEffect(userMessage?.id) {
        if (userMessage != null) {
            snackbarHostState.showSnackbar(userMessage.message)
            onUserMessageShown(userMessage.id)
        }
    }

    val selectedArticle = successState?.selectedArticle
    if (selectedArticle != null) {
        ArticleDetailSheet(
            article = selectedArticle,
            onDismiss = onArticleDetailDismiss,
            onBookmarkToggle = { onBookmarkToggle(selectedArticle.url) },
            onShareClick = { onShareArticle(selectedArticle.title, selectedArticle.url) },
            onOpenOriginalClick = { onOpenOriginalArticle(selectedArticle.url) },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            PopcornTopBar(
                isSearchActive = isSearchActive,
                searchQuery = searchQuery,
                displayMode = displayMode,
                searchEnabled = successState != null,
                scrollBehavior = scrollBehavior,
                onSearchOpen = { isSearchActive = true },
                onSearchClose = {
                    isSearchActive = false
                    if (searchQuery.isNotEmpty()) {
                        onSearchQueryChanged("")
                    }
                },
                onSearchQueryChanged = onSearchQueryChanged,
            )
        },
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                PopcornBottomBar(
                    selectedTab = activeTab,
                    bookmarkCount = bookmarkCount,
                    onTabSelected = onTabSelected,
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
private fun PopcornTopBar(
    isSearchActive: Boolean,
    searchQuery: String,
    displayMode: NewsDisplayMode,
    searchEnabled: Boolean,
    scrollBehavior: TopAppBarScrollBehavior,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }

    TopAppBar(
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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
                                NewsDisplayMode.ALL -> "気になるニュースを探す"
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
                when (displayMode) {
                    NewsDisplayMode.ALL -> PopcornBrandTitle()
                    NewsDisplayMode.BOOKMARKS -> {
                        Column {
                            Text(
                                text = "SAVED ARTICLES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = "ブックマーク",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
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
            } else if (searchEnabled) {
                IconButton(onClick = onSearchOpen) {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = "ニュースを検索",
                    )
                }
            }
        },
    )
}

@Composable
private fun PopcornBrandTitle() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier
                .size(34.dp)
                .rotate(-7f),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "🍿",
                    fontSize = 18.sp,
                )
            }
        }
        Column {
            Text(
                text = "海外ニュースポータル",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = buildAnnotatedString {
                    append("ポップコーン")
                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Black,
                        ),
                    ) {
                        append(".")
                    }
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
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
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.selectedCategoryId, uiState.displayMode) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.animateScrollToItem(0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.availableCategories.size > 1) {
            RegionCategoryTabRow(
                categories = uiState.availableCategories,
                selectedCategoryId = uiState.selectedCategoryId,
                onCategorySelected = onCategorySelected,
            )
        } else {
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
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 14.dp,
                            end = 16.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "portal_section_header") {
                            PortalSectionHeader(
                                eyebrow = uiState.sectionEyebrow,
                                title = uiState.sectionTitle,
                                count = uiState.articles.size,
                                updatedAtLabel = uiState.updatedAtLabel,
                                showUpdateInfo = uiState.displayMode == NewsDisplayMode.ALL,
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
private fun RegionCategoryTabRow(
    categories: List<NewsCategory>,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
) {
    val selectedIndex = categories.indexOfFirst { it.id == selectedCategoryId }.coerceAtLeast(0)

    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        edgePadding = 12.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.secondary,
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = true),
                width = 48.dp,
                height = 3.dp,
                color = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
            )
        },
        divider = {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        },
    ) {
        categories.forEachIndexed { index, category ->
            val selected = index == selectedIndex
            Tab(
                selected = selected,
                onClick = { onCategorySelected(category.id) },
                selectedContentColor = MaterialTheme.colorScheme.secondary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = category.icon,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun PortalSectionHeader(
    eyebrow: String,
    title: String,
    count: Int,
    updatedAtLabel: String,
    showUpdateInfo: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
            )
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${count}件",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }

        if (showUpdateInfo && updatedAtLabel.isNotBlank()) {
            Text(
                text = "世界のいまを、ひとつまみ。  •  最終更新 $updatedAtLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp),
            thickness = 2.dp,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun NewsArticleCard(
    article: NewsArticleUiModel,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalDarkTheme.current
    val regionPalette = remember(article.regionCode, isDark) {
        regionBadgePaletteFor(article.regionCode, isDark)
    }

    OutlinedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.outlinedCardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (article.heroImageUrl != null) {
                HeroArticleThumbnail(
                    imageUrl = article.heroImageUrl,
                    contentDescription = article.title,
                    modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ArticleMetadataRow(
                    regionIcon = article.regionIcon,
                    regionLabel = article.regionLabel,
                    regionContainerColor = regionPalette.containerColor,
                    regionContentColor = regionPalette.contentColor,
                    source = article.source,
                    relativeTimeLabel = article.relativeTimeLabel,
                    faviconUrl = if (article.heroImageUrl != null) article.faviconUrl else null,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (article.summary.isNotBlank()) {
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (article.heroImageUrl == null) {
                        PublisherSquareThumbnail(
                            faviconUrl = article.faviconUrl,
                            sourceInitials = article.sourceInitials,
                            sourceName = article.source,
                            accentContainerColor = regionPalette.containerColor,
                            accentContentColor = regionPalette.contentColor,
                        )
                    }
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
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = article.originalTitle.ifBlank { article.source },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            imageVector = AppIcons.OpenInNew,
                            contentDescription = "元記事を開く",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    AnimatedBookmarkButton(
                        isBookmarked = article.isBookmarked,
                        onClick = onBookmarkClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedBookmarkButton(
    isBookmarked: Boolean,
    onClick: () -> Unit,
) {
    var isBouncing by remember { mutableStateOf(false) }

    LaunchedEffect(isBouncing) {
        if (isBouncing) {
            delay(140)
            isBouncing = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isBouncing) 1.28f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bookmark_scale",
    )

    val tint by animateColorAsState(
        targetValue = if (isBookmarked) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "bookmark_tint",
    )

    IconButton(
        onClick = {
            isBouncing = true
            onClick()
        },
        modifier = Modifier.size(36.dp),
    ) {
        Icon(
            imageVector = if (isBookmarked) AppIcons.Bookmark else AppIcons.BookmarkBorder,
            contentDescription = if (isBookmarked) "ブックマークを解除" else "ブックマークに保存",
            tint = tint,
            modifier = Modifier
                .size(21.dp)
                .scale(scale),
        )
    }
}

@Composable
internal fun rememberCachedImageRequest(imageUrl: String): ImageRequest {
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
internal fun rememberGradientPlaceholderPainter(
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
    modifier: Modifier = Modifier,
) {
    var hasLoadedImage by remember(imageUrl) { mutableStateOf(false) }
    val imageRequest = rememberCachedImageRequest(imageUrl)
    val gradientStart = MaterialTheme.colorScheme.surfaceContainerLow
    val gradientEnd = MaterialTheme.colorScheme.secondaryContainer
    val placeholderPainter = rememberGradientPlaceholderPainter(
        startColor = gradientStart,
        endColor = gradientEnd,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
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
private fun PublisherSquareThumbnail(
    faviconUrl: String?,
    sourceInitials: String,
    sourceName: String,
    accentContainerColor: Color,
    accentContentColor: Color,
) {
    var hasLoadedImage by remember(faviconUrl) { mutableStateOf(false) }
    val secondaryEnd = MaterialTheme.colorScheme.surfaceContainerLow
    val fallbackPainter = rememberGradientPlaceholderPainter(
        startColor = Color.Transparent,
        endColor = Color.Transparent,
    )

    Surface(
        modifier = Modifier.size(72.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(accentContainerColor, secondaryEnd),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (!hasLoadedImage) {
                Text(
                    text = sourceInitials,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentContentColor,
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
        }
    }
}

@Composable
private fun ArticleMetadataRow(
    regionIcon: String,
    regionLabel: String,
    regionContainerColor: Color,
    regionContentColor: Color,
    source: String,
    relativeTimeLabel: String,
    faviconUrl: String?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = regionContainerColor,
        ) {
            Text(
                text = "$regionIcon $regionLabel",
                style = MaterialTheme.typography.labelMedium,
                color = regionContentColor,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Text(
            text = relativeTimeLabel,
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
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .width(74.dp)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(4) {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .height(13.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                        }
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
            Text(text = "もう一度読み込む")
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
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "ブックマークした記事はまだありません",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "気になるニュースカードのブックマークアイコンをタップすると、オフラインでも読めるリストに保存できます。",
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
            text = "該当するニュースがありません",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "別のキーワードや地域で探してみてください。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (hasActiveFilter) {
            Spacer(modifier = Modifier.height(16.dp))
            FilledTonalButton(onClick = onClearFilters) {
                Text(text = "すべてのニュースを見る")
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
        regionIcon = "🌏",
        publishedAtFormatted = "11/30 08:31",
        relativeTimeLabel = "2時間前",
        heroImageUrl = null,
        faviconUrl = "https://www.google.com/s2/favicons?domain=www.channelnewsasia.com&sz=128",
        sourceInitials = "CN",
        isBookmarked = true,
    ),
    NewsArticleUiModel(
        url = "https://www.euronews.com/business/2026/11/30/eu-clean-tech-investment",
        title = "欧州連合、次世代クリーンエネルギー技術への共同投資計画を採択",
        originalTitle = "EU adopts joint investment package for next-generation clean energy tech",
        summary = "欧州委員会は域内の再生可能エネルギー供給網を強化するため、加盟国間の新たな共同ファンド設立を発表した。",
        source = "Euronews",
        regionCode = "eu",
        regionLabel = "EU",
        regionIcon = "🇪🇺",
        publishedAtFormatted = "11/30 07:45",
        relativeTimeLabel = "3時間前",
        heroImageUrl = null,
        faviconUrl = "https://www.google.com/s2/favicons?domain=www.euronews.com&sz=128",
        sourceInitials = "EU",
        isBookmarked = false,
    ),
    NewsArticleUiModel(
        url = "https://www.nytimes.com/2026/11/30/technology/ai-research-summit.html",
        title = "米主要研究機関、次世代AI安全性評価の国際標準フレームワークを公表",
        originalTitle = "US research consortium releases international framework for AI safety benchmarks",
        summary = "日米欧の大学と研究機関が連携し、大規模モデルの透明性と検証可能性を高める新たな共通指標をまとめた。",
        source = "The New York Times",
        regionCode = "us",
        regionLabel = "アメリカ",
        regionIcon = "🇺🇸",
        publishedAtFormatted = "11/30 05:10",
        relativeTimeLabel = "5時間前",
        heroImageUrl = null,
        faviconUrl = "https://www.google.com/s2/favicons?domain=www.nytimes.com&sz=128",
        sourceInitials = "TN",
        isBookmarked = true,
    ),
)

private val previewSampleCategories = listOf(
    NewsCategory(id = null, label = "すべて", icon = "🌐", englishLabel = "WORLD", count = 120),
    NewsCategory(id = "us", label = "アメリカ", icon = "🇺🇸", englishLabel = "AMERICA", count = 14),
    NewsCategory(id = "eu", label = "EU", icon = "🇪🇺", englishLabel = "EUROPE", count = 12),
    NewsCategory(id = "china", label = "中国", icon = "🇨🇳", englishLabel = "CHINA", count = 10),
    NewsCategory(id = "sea", label = "東南アジア", icon = "🌏", englishLabel = "SOUTHEAST ASIA", count = 21),
    NewsCategory(id = "india", label = "インド", icon = "🇮🇳", englishLabel = "INDIA", count = 28),
    NewsCategory(id = "mideast", label = "中東", icon = "🕌", englishLabel = "MIDDLE EAST", count = 28),
    NewsCategory(id = "latam", label = "南米", icon = "🌎", englishLabel = "SOUTH AMERICA", count = 7),
)

@Preview(name = "News Feed - Light", showBackground = true)
@Composable
private fun NewsFeedScreenLightPreview() {
    WorldNewsPortalTheme(darkTheme = false) {
        NewsFeedScreen(
            uiState = NewsUiState.Success(
                articles = previewSampleArticles,
                totalArticleCountInMode = 120,
                bookmarkCount = 2,
                displayMode = NewsDisplayMode.ALL,
                sectionEyebrow = "THE LATEST",
                sectionTitle = "世界の最新ニュース",
                availableCategories = previewSampleCategories,
                selectedCategoryId = null,
                searchQuery = "",
                updatedAtLabel = "11/30 08:38",
                isRefreshing = false,
            ),
            activeTab = AppTab.NEWS,
            onTabSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onArticleDetailDismiss = {},
            onShareArticle = { _, _ -> },
            onOpenOriginalArticle = {},
        )
    }
}

@Preview(
    name = "News Feed - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun NewsFeedScreenDarkPreview() {
    WorldNewsPortalTheme(darkTheme = true) {
        NewsFeedScreen(
            uiState = NewsUiState.Success(
                articles = previewSampleArticles,
                totalArticleCountInMode = 120,
                bookmarkCount = 2,
                displayMode = NewsDisplayMode.ALL,
                sectionEyebrow = "SOUTHEAST ASIA",
                sectionTitle = "東南アジアの最新ニュース",
                availableCategories = previewSampleCategories,
                selectedCategoryId = "sea",
                searchQuery = "",
                updatedAtLabel = "11/30 08:38",
                isRefreshing = false,
            ),
            activeTab = AppTab.NEWS,
            onTabSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onArticleDetailDismiss = {},
            onShareArticle = { _, _ -> },
            onOpenOriginalArticle = {},
        )
    }
}

@Preview(name = "Bookmarks - Light", showBackground = true)
@Composable
private fun BookmarksScreenLightPreview() {
    val bookmarkedOnly = previewSampleArticles.filter { it.isBookmarked }
    WorldNewsPortalTheme(darkTheme = false) {
        NewsFeedScreen(
            uiState = NewsUiState.Success(
                articles = bookmarkedOnly,
                totalArticleCountInMode = bookmarkedOnly.size,
                bookmarkCount = bookmarkedOnly.size,
                displayMode = NewsDisplayMode.BOOKMARKS,
                sectionEyebrow = "SAVED ARTICLES",
                sectionTitle = "ブックマークした記事",
                availableCategories = listOf(
                    NewsCategory(id = null, label = "すべて", icon = "🌐", englishLabel = "WORLD", count = 2),
                    NewsCategory(id = "us", label = "アメリカ", icon = "🇺🇸", englishLabel = "AMERICA", count = 1),
                    NewsCategory(id = "sea", label = "東南アジア", icon = "🌏", englishLabel = "SOUTHEAST ASIA", count = 1),
                ),
                selectedCategoryId = null,
                searchQuery = "",
                updatedAtLabel = "11/30 08:38",
                isRefreshing = false,
            ),
            activeTab = AppTab.BOOKMARKS,
            onTabSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onArticleDetailDismiss = {},
            onShareArticle = { _, _ -> },
            onOpenOriginalArticle = {},
        )
    }
}

@Preview(
    name = "Bookmarks - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BookmarksScreenDarkPreview() {
    val bookmarkedOnly = previewSampleArticles.filter { it.isBookmarked }
    WorldNewsPortalTheme(darkTheme = true) {
        NewsFeedScreen(
            uiState = NewsUiState.Success(
                articles = bookmarkedOnly,
                totalArticleCountInMode = bookmarkedOnly.size,
                bookmarkCount = bookmarkedOnly.size,
                displayMode = NewsDisplayMode.BOOKMARKS,
                sectionEyebrow = "SAVED ARTICLES",
                sectionTitle = "ブックマークした記事",
                availableCategories = listOf(
                    NewsCategory(id = null, label = "すべて", icon = "🌐", englishLabel = "WORLD", count = 2),
                    NewsCategory(id = "us", label = "アメリカ", icon = "🇺🇸", englishLabel = "AMERICA", count = 1),
                    NewsCategory(id = "sea", label = "東南アジア", icon = "🌏", englishLabel = "SOUTHEAST ASIA", count = 1),
                ),
                selectedCategoryId = null,
                searchQuery = "",
                updatedAtLabel = "11/30 08:38",
                isRefreshing = false,
            ),
            activeTab = AppTab.BOOKMARKS,
            onTabSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onArticleDetailDismiss = {},
            onShareArticle = { _, _ -> },
            onOpenOriginalArticle = {},
        )
    }
}

@Preview(name = "Loading", showBackground = true)
@Composable
private fun NewsFeedScreenLoadingPreview() {
    WorldNewsPortalTheme {
        NewsFeedScreen(
            uiState = NewsUiState.Loading,
            activeTab = AppTab.NEWS,
            onTabSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onArticleDetailDismiss = {},
            onShareArticle = { _, _ -> },
            onOpenOriginalArticle = {},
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
            activeTab = AppTab.NEWS,
            onTabSelected = {},
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onBookmarkToggle = {},
            onRefresh = {},
            onRetry = {},
            onUserMessageShown = {},
            onArticleClick = {},
            onArticleDetailDismiss = {},
            onShareArticle = { _, _ -> },
            onOpenOriginalArticle = {},
        )
    }
}
