package jp.aipopcorn.worldnewsportal.ui.feed

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import jp.aipopcorn.worldnewsportal.ui.theme.AppIcons
import jp.aipopcorn.worldnewsportal.ui.theme.LocalDarkTheme
import jp.aipopcorn.worldnewsportal.ui.theme.WorldNewsPortalTheme
import jp.aipopcorn.worldnewsportal.ui.theme.regionBadgePaletteFor

private const val EMPTY_SUMMARY_MESSAGE =
    "要約テキストはありません。元記事から詳細をご確認ください。"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailSheet(
    article: NewsArticleUiModel,
    onDismiss: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onShareClick: () -> Unit,
    onOpenOriginalClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        ArticleDetailSheetContent(
            article = article,
            onBookmarkToggle = onBookmarkToggle,
            onShareClick = onShareClick,
            onOpenOriginalClick = onOpenOriginalClick,
        )
    }
}

@Composable
internal fun ArticleDetailSheetContent(
    article: NewsArticleUiModel,
    onBookmarkToggle: () -> Unit,
    onShareClick: () -> Unit,
    onOpenOriginalClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalDarkTheme.current
    val regionPalette = remember(article.regionCode, isDark) {
        regionBadgePaletteFor(article.regionCode, isDark)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        // Scrollable reader area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (article.heroImageUrl != null) {
                ReaderHeroImage(
                    imageUrl = article.heroImageUrl,
                    contentDescription = article.title,
                )
            }

            // Metadata row: Region pill + source favicon & name + timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = regionPalette.containerColor,
                ) {
                    Text(
                        text = "${article.regionIcon} ${article.regionLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = regionPalette.contentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1,
                    )
                }

                if (article.faviconUrl != null) {
                    val faviconRequest = rememberCachedImageRequest(article.faviconUrl)
                    val iconFallback = rememberVectorPainter(AppIcons.Feed)
                    AsyncImage(
                        model = faviconRequest,
                        contentDescription = null,
                        placeholder = iconFallback,
                        error = iconFallback,
                        fallback = iconFallback,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape),
                    )
                }

                Text(
                    text = article.source,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Text(
                    text = article.relativeTimeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            // Full Japanese headline (no truncation)
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Original title & formatted timestamp subtitle
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (article.originalTitle.isNotBlank() && article.originalTitle != article.title) {
                    Text(
                        text = article.originalTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (article.publishedAtFormatted.isNotBlank()) {
                    Text(
                        text = "公開日時: ${article.publishedAtFormatted}",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.3.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            // Summary section eyebrow + full text (no truncation)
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
                    text = "SUMMARY / 要約",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Text(
                text = article.summary.ifBlank { EMPTY_SUMMARY_MESSAGE },
                style = MaterialTheme.typography.bodyLarge,
                color = if (article.summary.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = "※ 見出し・要約は自動翻訳です。正確な内容は配信元の原文をご確認ください。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }

        // Fixed bottom action bar
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        ReaderBottomActionBar(
            isBookmarked = article.isBookmarked,
            onBookmarkToggle = onBookmarkToggle,
            onShareClick = onShareClick,
            onOpenOriginalClick = onOpenOriginalClick,
        )
    }
}

@Composable
private fun ReaderHeroImage(
    imageUrl: String,
    contentDescription: String,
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
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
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
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@Composable
private fun ReaderBottomActionBar(
    isBookmarked: Boolean,
    onBookmarkToggle: () -> Unit,
    onShareClick: () -> Unit,
    onOpenOriginalClick: () -> Unit,
) {
    val bookmarkContainerColor by animateColorAsState(
        targetValue = if (isBookmarked) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = tween(durationMillis = 180),
        label = "sheet_bookmark_container",
    )
    val bookmarkContentColor by animateColorAsState(
        targetValue = if (isBookmarked) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 180),
        label = "sheet_bookmark_content",
    )
    val bookmarkBorderColor by animateColorAsState(
        targetValue = if (isBookmarked) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 180),
        label = "sheet_bookmark_border",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onBookmarkToggle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, bookmarkBorderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = bookmarkContainerColor,
                    contentColor = bookmarkContentColor,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = if (isBookmarked) AppIcons.Bookmark else AppIcons.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isBookmarked) "保存済み" else "あとで読む",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }

            FilledTonalIconButton(
                onClick = onShareClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = AppIcons.Share,
                    contentDescription = "記事を共有",
                    modifier = Modifier.size(20.dp),
                )
            }

            Button(
                onClick = onOpenOriginalClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "元記事を開く",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = AppIcons.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private val previewReaderArticle = NewsArticleUiModel(
    url = "https://www.channelnewsasia.com/business/china-stocks-rally-beijing-stronger-market-support-6586971",
    title = "中国政府が市場支援の強化を誓約する中、中国株はここ2年で最も大幅に上昇",
    originalTitle = "China stocks surge most in two years as Beijing vows stronger market support",
    summary = "中国政府が市場への支援強化を示唆したことを受けて、中国の基準株価指数は約4％上昇し、2年以上ぶりの1日当たりの上昇幅を記録した。機関投資家向けの流動性供給策や長期資金の流入促進が好感され、香港市場でも主要ハイテク銘柄が軒並み急伸した。",
    source = "CNA",
    regionCode = "sea",
    regionLabel = "東南アジア",
    regionIcon = "🌏",
    publishedAtFormatted = "11/30 08:31",
    relativeTimeLabel = "2時間前",
    heroImageUrl = "https://example.com/hero-placeholder.jpg",
    faviconUrl = "https://www.google.com/s2/favicons?domain=www.channelnewsasia.com&sz=128",
    sourceInitials = "CN",
    isBookmarked = true,
)

@Preview(name = "Reader Sheet - Light (Saved)", showBackground = true)
@Composable
private fun ArticleDetailSheetLightPreview() {
    WorldNewsPortalTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                }
                ArticleDetailSheetContent(
                    article = previewReaderArticle,
                    onBookmarkToggle = {},
                    onShareClick = {},
                    onOpenOriginalClick = {},
                )
            }
        }
    }
}

@Preview(
    name = "Reader Sheet - Dark (Unsaved)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ArticleDetailSheetDarkPreview() {
    WorldNewsPortalTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                }
                ArticleDetailSheetContent(
                    article = previewReaderArticle.copy(
                        heroImageUrl = null,
                        regionCode = "eu",
                        regionLabel = "EU",
                        regionIcon = "🇪🇺",
                        source = "Euronews",
                        isBookmarked = false,
                    ),
                    onBookmarkToggle = {},
                    onShareClick = {},
                    onOpenOriginalClick = {},
                )
            }
        }
    }
}

@Preview(
    name = "Reader Sheet - Long Summary",
    showBackground = true,
    heightDp = 640,
)
@Composable
private fun ArticleDetailSheetLongSummaryPreview() {
    val longSummary = buildString {
        append("欧州連合（EU）は、域内の再生可能エネルギー供給網と次世代蓄電池インフラを強化するため、加盟国間で総額数百億ユーロ規模の共同投資フレームワークを正式に採択した。今回の合意は、エネルギー安全保障の確保と産業競争力の回復を同時に狙うものとして注目を集めている。\n\n")
        append("欧州委員会の発表によると、新しい共同ファンドは洋上風力発電の送電網整備、グリーン水素の製造拠点拡充、ならびに重要鉱物の域内リサイクル網構築の3分野を重点支援対象とする。加盟国ごとの補助金審査プロセスも大幅に簡素化され、中小のクリーンテック企業にも資金が行き渡りやすい設計となった。\n\n")
        append("一方で、財政余力に差がある加盟国間での負担割合や、域外からの安価な太陽光パネル輸入に対する通商措置のあり方を巡っては引き続き議論が残っている。アナリストらは、今後の実施スピードが欧州製造業の中長期的な競争力を左右すると指摘している。")
    }
    WorldNewsPortalTheme(darkTheme = false) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            ArticleDetailSheetContent(
                article = previewReaderArticle.copy(
                    title = "欧州連合、次世代クリーンエネルギー技術と域内送電網への大規模共同投資フレームワークを正式採択",
                    originalTitle = "EU formally adopts multi-billion joint investment framework for clean energy tech and cross-border grids",
                    summary = longSummary,
                    regionCode = "eu",
                    regionLabel = "EU",
                    regionIcon = "🇪🇺",
                    source = "Euronews",
                    isBookmarked = false,
                ),
                onBookmarkToggle = {},
                onShareClick = {},
                onOpenOriginalClick = {},
            )
        }
    }
}
