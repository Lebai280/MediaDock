package com.lovelev.mediadock.ui.search

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.lovelev.mediadock.R
import com.lovelev.mediadock.data.tmdb.TmdbClient
import com.lovelev.mediadock.ui.common.PosterTile
import com.lovelev.mediadock.ui.common.StateKind
import com.lovelev.mediadock.ui.common.StateView
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.theme.LocalAppDensity
import com.lovelev.mediadock.ui.theme.Space

/**
 * 搜索页：FTS4 + SQL 过滤/排序 + Paging 3。
 *
 * v2 结构：顶部大搜索框 + 一排类型胶囊 + 排序；题材/地区/年份收进「筛选」底部面板。
 * 结果与首页共用海报卡。搜索是不占底栏的临时模式。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    vm: SearchViewModel,
    onBack: () -> Unit,
    onOpenDetail: (paths: List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsState()
    val options = vm.options
    val results = vm.results.collectAsLazyPagingItems()
    val extraFilters = listOf(state.genre, state.region, state.year).count { it != "全部" }
    val hasFilters = state.type != "全部" || state.sort != "最新更新" || extraFilters > 0

    var focused by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val density = LocalAppDensity.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // ---- 顶部：返回 + 搜索框 ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Space.xs, end = density.rowHorizontal, top = Space.sm, bottom = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (focused) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 14.dp).size(20.dp),
                    )
                    BasicTextField(
                        value = state.query,
                        onValueChange = vm::editQuery,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused },
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (state.query.isEmpty()) {
                                    Text(
                                        text = "输入影片名称搜索",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = vm::clearQuery, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "清除",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // ---- 固定筛选区：类型 + 排序 + 更多筛选 ----
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = density.rowHorizontal),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            if (state.query.isBlank() && vm.recents.isNotEmpty() && !hasFilters) {
                RecentSearches(recents = vm.recents, onPick = vm::editQuery)
            }
            FilterRow(
                options = listOf("全部", "电视剧", "电影", "动漫", "综艺"),
                selected = state.type,
                onSelect = vm::setType,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterRow(
                    options = listOf("最新更新", "最新上映", "影片评分"),
                    selected = state.sort,
                    onSelect = vm::setSort,
                    modifier = Modifier.weight(1f),
                )
                val tick = rememberHapticTick()
                Surface(
                    onClick = {
                        tick()
                        sheetOpen = true
                    },
                    shape = CircleShape,
                    color = if (extraFilters > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (extraFilters > 0) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = if (extraFilters > 0) {
                                stringResource(R.string.search_filter_active, extraFilters)
                            } else {
                                stringResource(R.string.search_filter)
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(Space.md))

        val refreshing = results.loadState.refresh is LoadState.Loading
        val empty = results.itemCount == 0 && results.loadState.refresh is LoadState.NotLoading

        val skeletonTransition = rememberInfiniteTransition(label = "searchSkeleton")
        val skeletonAlpha by skeletonTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.75f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "searchSkeletonAlpha",
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = density.rowHorizontal,
                end = density.rowHorizontal,
                bottom = Space.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            when {
                empty -> item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    Box(Modifier.fillMaxWidth().height(320.dp)) {
                        StateView(
                            kind = StateKind.EMPTY,
                            title = stringResource(R.string.state_no_result),
                            actionLabel = if (hasFilters) {
                                stringResource(R.string.action_clear_filters)
                            } else {
                                null
                            },
                            onAction = if (hasFilters) vm::clearFilters else null,
                        )
                    }
                }

                refreshing && results.itemCount == 0 -> items(count = 9, key = { "skel-$it" }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = skeletonAlpha),
                                RoundedCornerShape(12.dp),
                            ),
                    )
                }

                results.loadState.refresh is LoadState.Error && results.itemCount == 0 ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "error") {
                        Box(Modifier.fillMaxWidth().height(320.dp)) {
                            StateView(
                                kind = StateKind.ERROR,
                                title = stringResource(R.string.state_load_failed),
                                actionLabel = stringResource(R.string.action_retry),
                                onAction = { results.retry() },
                            )
                        }
                    }

                else -> {
                    if (results.itemCount > 0) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "count") {
                            Text(
                                text = stringResource(R.string.search_result_count, results.itemCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(
                        count = results.itemCount,
                        key = results.itemKey { it.id },
                    ) { index ->
                        val card = results[index] ?: return@items
                        PosterTile(
                            title = card.title,
                            posterModel = card.posterPath?.let { TmdbClient.posterModel(it) },
                            placeholderModel = card.posterPath?.let {
                                TmdbClient.posterModel(it, width = 92)
                            },
                            badge = if (card.episodeCount > 1) {
                                stringResource(R.string.episode_count, card.episodeCount)
                            } else {
                                null
                            },
                            progress = card.progressFraction,
                            onClick = {
                                vm.rememberQuery(state.query)
                                onOpenDetail(card.paths)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (results.loadState.append is LoadState.Loading) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(0.3f))
                            }
                        }
                    }
                    if (results.loadState.append is LoadState.Error) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            TextButton(onClick = { results.retry() }) {
                                Text(stringResource(R.string.state_load_failed))
                            }
                        }
                    }
                }
            }
        }
    }

    if (sheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { sheetOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.xl)
                    .padding(bottom = Space.xxl),
                verticalArrangement = Arrangement.spacedBy(Space.md),
            ) {
                Text(stringResource(R.string.search_filter), style = MaterialTheme.typography.titleLarge)
                FilterRow(
                    label = "类型",
                    options = options.genres,
                    selected = state.genre,
                    onSelect = vm::setGenre,
                )
                FilterRow(
                    label = "地区",
                    options = options.regions,
                    selected = state.region,
                    onSelect = vm::setRegion,
                )
                FilterRow(
                    label = "年份",
                    options = options.years,
                    selected = state.year,
                    onSelect = vm::setYear,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = vm::clearFilters) {
                        Text(stringResource(R.string.action_clear_filters))
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { sheetOpen = false }) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentSearches(recents: List<String>, onPick: (String) -> Unit) {
    Column(modifier = Modifier.padding(top = Space.xs)) {
        Text(
            text = "最近搜索",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.sm))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            items(recents, key = { it }) { query ->
                Surface(
                    onClick = { onPick(query) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text(
                        text = query,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

/** 筛选：胶囊 chip，选中填强调色；用 FlowRow 换行，不做横向滚动。 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FilterRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 2.dp),
            )
        }
        options.forEach { option ->
            val active = option == selected
            val tick = rememberHapticTick()
            androidx.compose.material3.FilterChip(
                selected = active,
                onClick = {
                    if (!active) {
                        tick()
                        onSelect(option)
                    }
                },
                label = {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    )
                },
                shape = CircleShape,
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                border = null,
            )
        }
    }
}
