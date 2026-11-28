package com.lovelev.mediadock.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.lovelev.mediadock.data.tmdb.TmdbClient
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.lovelev.mediadock.R
import com.lovelev.mediadock.core.data.WorkCard
import com.lovelev.mediadock.data.repo.DetailFillState
import com.lovelev.mediadock.data.repo.ScanState
import com.lovelev.mediadock.data.repo.ScrapeState
import com.lovelev.mediadock.ui.common.EmptyState
import com.lovelev.mediadock.ui.common.InlineNotice
import com.lovelev.mediadock.ui.common.LocalSnackbarHost
import com.lovelev.mediadock.ui.common.NoticeTone
import com.lovelev.mediadock.ui.common.PageHeader
import com.lovelev.mediadock.ui.common.SectionHeader
import com.lovelev.mediadock.ui.common.StateKind
import com.lovelev.mediadock.ui.common.StateView
import com.lovelev.mediadock.ui.theme.LocalAppDensity
import com.lovelev.mediadock.ui.theme.Space
import kotlinx.coroutines.launch

/**
 * 首页（底部的「媒体库」Tab，也是 App 的起始页）。
 *
 * 海报墙由 **works 分页**驱动（Paging 3），随机推荐与分类行只取有界样本；
 * 不再把全库条目读进内存分组。整行内容跨满列，海报走网格。
 */
@Composable
fun LibraryScreen(
    vm: LibraryViewModel,
    onOpenDetail: (paths: List<String>) -> Unit,
    onAddSource: () -> Unit,
    onRelogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cards = vm.wall.collectAsLazyPagingItems()
    val scan by vm.scan.collectAsState()
    val scrape by vm.scrape.collectAsState()
    val fill by vm.fill.collectAsState()
    val online by vm.online.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val favoritePaths by vm.favoritePaths.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHost.current
    var actionCard by remember { mutableStateOf<WorkCard?>(null) }
    val genreSections by vm.genreSections.collectAsState()
    val totalCount by vm.totalCount.collectAsState()
    val recommended = vm.recommended
    val recommendReasons = vm.recommendReasons

    // 扫描完成后刷新推荐/分类行（两者都只查有界样本）
    LaunchedEffect(scan) { if (scan is ScanState.Done) vm.refreshHeader() }

    val scanState = scan
    val scrapeState = scrape
    val fillState = fill
    val blocked = (scanState as? ScanState.Failed)?.blocked == true

    val runningLabel: String? = when {
        scanState is ScanState.Running ->
            "已扫 ${scanState.directories} 个目录 · ${scanState.files} 个视频"
        scrapeState is ScrapeState.Running -> "刮削 ${scrapeState.done}/${scrapeState.total}"
        fillState is DetailFillState.Running -> "补齐 ${fillState.done}/${fillState.total}"
        else -> null
    }

    val errorNotice: String? = when {
        scanState is ScanState.Failed && !blocked -> scanState.message
        scrapeState is ScrapeState.Failed -> scrapeState.message
        fillState is DetailFillState.Failed -> fillState.message
        else -> null
    }
    val hintNotice: String? = when {
        scanState is ScanState.Done && scanState.truncated -> "达到扫描上限，结果可能不完整"
        scrapeState is ScrapeState.Done && scrapeState.failed > 0 ->
            "${scrapeState.matched} 条匹配上 · ${scrapeState.failed} 条没匹配上"
        fillState is DetailFillState.Done -> when {
            fillState.filled == 0 && fillState.failed == 0 -> null
            fillState.failed == 0 -> "已补齐 ${fillState.filled} 条影片信息"
            else -> "补齐 ${fillState.filled} 条 · ${fillState.failed} 条失败"
        }
        else -> null
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (runningLabel != null) {
                Spacer(Modifier.height(8.dp))
                RunningStrip(runningLabel)
                Spacer(Modifier.height(4.dp))
                HorizontalDivider()
            }

            val refreshing = cards.loadState.refresh is LoadState.Loading
            val empty = cards.itemCount == 0 && cards.loadState.refresh is LoadState.NotLoading

            when {
                blocked -> StateView(
                    kind = StateKind.ERROR,
                    title = scanState.message,
                    actionLabel = stringResource(R.string.library_relogin),
                    onAction = onRelogin,
                )

                empty -> WelcomeHero(
                    scanning = scanState is ScanState.Running,
                    onScan = vm::toggleScan,
                    onAddSource = onAddSource,
                )

                refreshing && cards.itemCount == 0 -> LibrarySkeleton()

                cards.loadState.refresh is LoadState.Error && cards.itemCount == 0 -> StateView(
                    kind = StateKind.ERROR,
                    title = stringResource(R.string.state_load_failed),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = { cards.retry() },
                )

                else -> HomeFeed(
                    cards = cards,
                    totalCount = totalCount,
                    recommended = recommended,
                    recommendReasons = recommendReasons,
                    genreSections = genreSections,
                    errorNotice = errorNotice,
                    hintNotice = hintNotice,
                    offline = !online,
                    onOpenDetail = onOpenDetail,
                    onShuffle = vm::reshuffle,
                    onLongPress = { actionCard = it },
                )
            }
        }

        actionCard?.let { card ->
            PosterActionsSheet(
                card = card,
                isFavorite = card.paths.any { it in favoritePaths },
                playlists = playlists,
                onDismiss = { actionCard = null },
                onToggleFavorite = {
                    val path = card.paths.firstOrNull()
                    if (path != null) scope.launch { vm.toggleFavorite(path) }
                },
                onAddToPlaylist = { id, path ->
                    if (path.isNotBlank()) {
                        scope.launch {
                            vm.addToPlaylist(id, path)
                            snackbar?.showSnackbar("已加入片单")
                        }
                    }
                },
                onCreateAndAdd = { name, path ->
                    if (name.isNotBlank() && path.isNotBlank()) {
                        scope.launch {
                            vm.createPlaylistAndAdd(name, path)
                            snackbar?.showSnackbar("已加入「$name」")
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun HomeFeed(
    cards: LazyPagingItems<WorkCard>,
    totalCount: Int,
    recommended: List<WorkCard>,
    recommendReasons: Map<String, String>,
    genreSections: List<GenreCardRow>,
    errorNotice: String?,
    hintNotice: String?,
    offline: Boolean,
    onOpenDetail: (List<String>) -> Unit,
    onShuffle: () -> Unit,
    onLongPress: (WorkCard) -> Unit,
) {
    val density = LocalAppDensity.current
    var expandedGenre by remember { mutableStateOf<String?>(null) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = density.rowHorizontal, vertical = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
            PageHeader(
                title = stringResource(R.string.library_title),
                subtitle = if (totalCount > 0) stringResource(R.string.library_count, totalCount) else null,
            )
        }

        if (offline) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "notice-offline") {
                InlineNotice(
                    text = stringResource(R.string.state_offline_notice),
                    tone = NoticeTone.WARN,
                )
            }
        }

        errorNotice?.let { text ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "notice-error") {
                InlineNotice(text = text, tone = NoticeTone.ERROR)
            }
        }
        hintNotice?.let { text ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "notice-hint") {
                InlineNotice(text = text, tone = NoticeTone.INFO)
            }
        }

        if (recommended.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "row-random") {
                val hero = recommended.firstOrNull { it.progressFraction > 0f }
                    ?: recommended.first()
                WorkBillboard(
                    card = hero,
                    reason = recommendReasons[hero.id].orEmpty(),
                    onOpen = { onOpenDetail(hero.paths) },
                    onShuffle = onShuffle,
                    onLongClick = { onLongPress(hero) },
                )
            }
        }
        genreSections.forEach { row ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "row-${row.genre}") {
                WorkSectionRow(
                    title = row.genre,
                    cards = row.cards,
                    count = row.cards.size,
                    expanded = expandedGenre == row.genre,
                    onToggleExpand = {
                        expandedGenre = if (expandedGenre == row.genre) null else row.genre
                    },
                    onOpenDetail = onOpenDetail,
                    onLongPress = onLongPress,
                )
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }, key = "row-all") { SectionHeader(stringResource(R.string.library_section_all)) }

        items(count = cards.itemCount, key = cards.itemKey { it.id }) { index ->
            val card = cards[index] ?: return@items
            WorkPosterCard(
                card = card,
                onClick = { onOpenDetail(card.paths) },
                onLongClick = { onLongPress(card) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val append = cards.loadState.append
        when (append) {
            is LoadState.Loading -> item(span = { GridItemSpan(maxLineSpan) }, key = "paging-loading") {
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(0.3f))
                }
            }
            is LoadState.Error, is LoadState.NotLoading -> {
                if (append is LoadState.Error) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "paging-retry") {
                        InlineNotice(
                            text = stringResource(R.string.state_load_failed),
                            tone = NoticeTone.ERROR,
                            actionLabel = stringResource(R.string.action_retry),
                            onAction = { cards.retry() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RunningStrip(label: String) {
    Column {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 14.dp, top = 3.dp, bottom = 1.dp),
        )
    }
}

@Composable
private fun WelcomeHero(
    scanning: Boolean,
    onScan: () -> Unit,
    onAddSource: () -> Unit,
) {
    EmptyState(
        icon = Icons.Filled.VideoLibrary,
        label = stringResource(R.string.library_empty),
        action = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = onScan,
                    enabled = !scanning,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (scanning) stringResource(R.string.library_scanning) else stringResource(R.string.library_scan))
                }
                Spacer(Modifier.height(Space.xs))
                TextButton(
                    onClick = onAddSource,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.tertiary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.library_add_source))
                }
            }
        },
    )
}
