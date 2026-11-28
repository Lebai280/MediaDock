package com.lovelev.mediadock.ui.detail

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.lovelev.mediadock.R
import com.lovelev.mediadock.core.model.BadgeSupport
import com.lovelev.mediadock.ui.common.pressScale
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.theme.Overlay
import com.lovelev.mediadock.ui.theme.tabularNumbers
import com.lovelev.mediadock.core.model.MediaSpecBadges
import com.lovelev.mediadock.core.model.SpecBadge
import com.lovelev.mediadock.data.local.EpisodeMeta
import com.lovelev.mediadock.data.local.MediaItemEntity
import com.lovelev.mediadock.data.local.PlaybackProgress
import com.lovelev.mediadock.data.repo.PlayableVersion
import com.lovelev.mediadock.data.tmdb.CastMember
import com.lovelev.mediadock.core.model.TitleParser
import com.lovelev.mediadock.data.tmdb.TmdbClient
import com.lovelev.mediadock.ui.HeartButton
import com.lovelev.mediadock.ui.formatClock
import com.lovelev.mediadock.ui.formatDurationWords
import com.lovelev.mediadock.ui.formatSize
import java.util.Locale

/** 看完的判定与海报进度条一致：过了片尾就算看完。 */
private const val WATCHED_THRESHOLD = 0.92f

/**
 * **详情页是「海报 + 它自己的颜色延伸」的一整块面，不能看着割裂成两块。**
 *
 * 做法：
 *  - 顶部海报按原始比例（2:3）`ContentScale.Fit` **完整显示、不裁剪**，标题 / 元数据 /
 *    文件信息 / 继续播放 / 收藏压在它下半部；
 *  - 取**海报底部一条的平均色**当页面主色（见 `PosterTint`），大图下半部的压暗**渐变成这个色**
 *    而不是渐变成黑，图以下再用同一个色往下铺（略微渐暗，保证白字读得清）——
 *    于是海报和它下面的内容是同一个色调，视觉上连成一片。
 *  - 取不到色（没图 / 没网）时退回一块中性的深色渐变，不影响功能。
 *
 * 为什么用海报而不是横版背景图：横版 16:9 铺满竖屏要被放大约 4 倍、只剩中间一条，用户明确说
 * 「只能看到部分」；海报是竖版，按原比例铺宽度正好是一块高画面。（`Fit` 而非 `Crop`：万一只有
 * 横版图也完整显示，接得上。）
 *
 * 没做的两件事（参考图里有、这里刻意不放）：多资源切换的「资源」胶囊、片单 / 举报图标 ——
 * 都没有真实功能，不做点着没反应的假按钮。见 WORKLOG。
 */
@Composable
fun DetailScreen(
    vm: DetailViewModel,
    onPlay: (path: String, queue: List<String>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries by vm.entries.collectAsState()
    val progress by vm.progress.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val detail by vm.detail.collectAsState()
    val cast by vm.cast.collectAsState()
    val versions by vm.versions.collectAsState()
    val streamProbe by vm.streamProbe.collectAsState()

    if (entries.isEmpty()) {
        Box(
            modifier.fillMaxSize().background(NeutralPageTone),
            contentAlignment = Alignment.Center,
        ) {
            Text("暂无内容", style = MaterialTheme.typography.bodyMedium, color = OnBackdropFaint)
        }
        return
    }

    val sample = entries.first()
    val tick = rememberHapticTick()
    // 标题区入场：淡入 + 轻微上移，只在进入详情页时跑一次
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val headerAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(380),
        label = "detailHeaderAlpha",
    )
    val headerShift by animateDpAsState(
        targetValue = if (entered) 0.dp else 14.dp,
        animationSpec = tween(380),
        label = "detailHeaderShift",
    )
    // 队列：剧集用这几集；电影只播选中的版本（多源合并后 paths 可能是一组版本）
    val queue by vm.playQueue.collectAsState()
    val isSeries = entries.any { it.episode != null || it.season != null }

    // 「继续播放」的目标 = 最近看过的那一集；没看过就从第一集开始
    val resumable = entries
        .filter { (progress[it.path]?.positionMs ?: 0L) > 0L }
        .maxByOrNull { progress.getValue(it.path).updatedAt }
    val target = resumable ?: sample

    // 选中项放在 ViewModel 里，旋屏后不丢；失效的选择回退到默认目标。
    val chosenVersionPath = vm.chosenVersionPath?.takeIf { chosen ->
        entries.any { it.path == chosen }
    }
    val playPath = chosenVersionPath ?: target.path
    val playPosition = progress[playPath]?.positionMs ?: 0L
    val playQueue = if (isSeries) queue else listOf(playPath)

    fun seasonOf(e: MediaItemEntity): Int? = e.season ?: TitleParser.seasonOfPath(e.path)
    val seasons = entries.map { seasonOf(it) }.filterNotNull().distinct().sorted()
    val multiSeason = seasons.size >= 2
    // 没有季信息时也给一个「第 1 季」标签，这样也能点它展开全部
    val seasonTabs = seasons.ifEmpty { listOf(1) }
    val selectedSeason = vm.selectedSeason ?: seasonOf(target) ?: seasonTabs.first()
    // 默认横滑；再点一次当前季标签 → 展开成双列全量（用户要求结合两种）
    val showAllEpisodes = vm.showAllEpisodes
    val currentSeason = selectedSeason.takeIf { it in seasonTabs } ?: seasonTabs.first()
    val episodeMeta = vm.episodeMeta

    LaunchedEffect(sample.tmdbId, currentSeason, isSeries) {
        val tmdbId = sample.tmdbId
        if (isSeries && tmdbId != null) vm.loadSeason(tmdbId, currentSeason)
    }

    val titleLine = buildString {
        append(sample.parsedTitle.ifBlank { sample.name })
        // 与爆米花一致：剧集标题始终带季号（单季也显示「第 1 季」）
        if (isSeries) append(" 第 $currentSeason 季")
    }

    // 海报底部的主色（取不到就用中性深色），大图与它以下的背景都围绕它做
    val tone = (vm.heroTint?.readablePageTone()) ?: NeutralPageTone

    BoxWithConstraints(modifier.fillMaxSize().background(tone)) {
        val art = sample.heroArt()
        // 竖版海报按 2:3 铺满宽度（约 2/3 屏）——两侧不留缝，海报完整不裁剪；
        // 只有横版图时按 16:9 完整显示；横屏下高度封顶，避免大图超过一屏。
        val heroHeight = when {
            !sample.posterPath.isNullOrBlank() ->
                (maxWidth * 1.5f).coerceAtMost(maxHeight * 0.9f)
            art != null -> maxWidth * 9f / 16f
            else -> HERO_NO_ART_HEIGHT
        }
        val heroBottom = if (art != null) (heroHeight / maxHeight).coerceIn(0f, 1f) else 0f
        val scrollState = rememberScrollState()

        // 海报以下：同一个色往下铺，略微渐暗（内容区够暗，白字才读得清）
        PageBackground(tone, heroBottom)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(scrollState),
        ) {
            HeroArt(
                item = sample,
                tone = tone,
                height = heroHeight,
                scrollState = scrollState,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .graphicsLayer {
                        alpha = headerAlpha
                        translationY = headerShift.toPx()
                    },
            ) {
                // ---- 标题 + 元数据（爆米花式：图下、左对齐）----
                Text(
                    text = titleLine,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnBackdrop,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))

                val metaText = buildList {
                    detail?.releaseDate?.takeIf { it.isNotBlank() }?.let { add(it.replace('-', '/')) }
                        ?: sample.year?.let { add(it.toString()) }
                    if (isSeries) {
                        val total = detail?.totalEpisodes
                        add(
                            if (total != null && total > 0) {
                                "共 $total 集（库中 ${entries.size} 集）"
                            } else {
                                "共 ${entries.size} 集"
                            },
                        )
                    } else {
                        detail?.runtimeMinutes?.takeIf { it > 0 }?.let { add("${it}分钟") }
                            ?: progress[target.path]?.durationMs?.let { formatDurationWords(it) }
                                ?.takeIf { it.isNotEmpty() }?.let(::add)
                        formatSize(sample.sizeBytes).takeIf { it.isNotEmpty() }?.let(::add)
                    }
                }.joinToString("  ")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sample.rating?.let { RatingBadge(it) }
                    if (metaText.isNotBlank()) {
                        Text(metaText, style = MaterialTheme.typography.bodyMedium, color = OnBackdropDim)
                    }
                }
                (streamProbe as? DetailViewModel.StreamProbeUi.Ready)?.let { probe ->
                    val badges = MediaSpecBadges.badges(
                        video = probe.info.video.firstOrNull(),
                        audio = probe.info.audio,
                        displayHdr = probe.displayHdr,
                    )
                    if (badges.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        SpecBadgesRow(badges)
                    }
                }

                val genreText = detail?.genres?.takeIf { it.isNotBlank() }?.replace(",", "  ")
                if (genreText != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(genreText, style = MaterialTheme.typography.bodySmall, color = OnBackdropFaint)
                }

                Spacer(Modifier.height(18.dp))

                // ---- 主操作：播放胶囊 + 收藏圆钮 ----
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        onClick = {
                            tick()
                            onPlay(playPath, playQueue)
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (playPosition > 0L) "继续播放" else "播放",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HeartButton(
                                isFavorite = sample.path in favorites,
                                onToggle = { vm.toggleFavorite(sample.path) },
                                outlineTint = Color.White,
                            )
                        }
                    }
                }

                if (versions.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "版本",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnBackdropFaint,
                        )
                        versions.forEach { version ->
                            VersionChip(
                                text = versionLabel(version),
                                selected = playPath == version.path,
                            ) { vm.chooseVersion(version.path) }
                        }
                    }
                }


                if (isSeries) {
                    Spacer(Modifier.height(20.dp))
                    SeasonTabs(
                        seasons = seasonTabs,
                        selected = currentSeason,
                        onSelect = { picked ->
                            if (picked == currentSeason) {
                                vm.toggleShowAll()
                            } else {
                                vm.selectSeason(picked)
                            }
                        },
                    )
                    EpisodeGrid(
                        entries = entries,
                        season = currentSeason,
                        multiSeason = multiSeason,
                        expanded = showAllEpisodes,
                        metaByEpisode = episodeMeta,
                        progress = progress,
                        currentPath = resumable?.path,
                        onPlay = onPlay,
                        queue = queue,
                    )
                }

                sample.overview?.takeIf { it.isNotBlank() }?.let { OverviewSection(it) }

                vm.notice?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = NoticeTint,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    )
                }

                CastRow(cast)

                Spacer(Modifier.height(28.dp))
            }
        }

        // 返回 / 更多：钉在顶部（不随内容滚），随时够得着
        TopBar(
            item = sample,
            vm = vm,
            targetPath = playPath,
            targetDurationMs = progress[playPath]?.durationMs ?: progress[target.path]?.durationMs,
            watched = progress[playPath]?.let { p ->
                p.durationMs > 0L && p.positionMs >= p.durationMs * WATCHED_THRESHOLD
            } ?: false,
            paths = entries.map { it.path },
            isTv = isSeries,
            onBack = onBack,
        )
    }
}

/** 顶部大图：爆米花式横版横幅（16:9），完整铺满宽度。 */
private const val HERO_ASPECT = 16f / 9f

/** 没有海报/背景图时顶部留的高度。 */
private val HERO_NO_ART_HEIGHT = 200.dp

/** 简介收起时的行数。超出的靠「展开」看。 */
private const val OVERVIEW_COLLAPSED_LINES = 4

/**
 * 取不到海报色（没图 / 没网 / 解码失败）时的中性底色 —— 一块深色竖向渐变。
 * 用纯黑会让整页是一片死黑、看着像坏了。
 */
private val NeutralPageTone = Overlay.PageToneFallback

/** 页面底色亮度上限：白字压上去要读得清，同时还能看出是海报那个色。 */
private const val PAGE_TONE_LUMINANCE = 0.30f

private val OnBackdrop = Color.White
private val OnBackdropDim = Color.White.copy(alpha = 0.82f)
private val OnBackdropFaint = Color.White.copy(alpha = 0.60f)
private val NoticeTint = Overlay.Notice
private val HairLine = Color.White.copy(alpha = 0.14f)

/** 压在图上那几行白字的投影：亮底色上也读得清（配合大图下半部的压暗）。 */
private val HeroTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.60f),
    offset = Offset(0f, 1.5f),
    blurRadius = 8f,
)

/** 详情页用哪张图：**竖版海报优先**（按原比例完整显示）；没有海报才退回横版背景图。 */
internal fun MediaItemEntity.heroArt(): String? = posterPath ?: backdropPath

/**
 * 把海报底部那个平均色压成**能当页面底色**的色调：保留色相，把亮度压到
 * [PAGE_TONE_LUMINANCE] 以下 —— 白字压上去读得清，同时还能看出是海报那个颜色。
 * 只压暗、不提亮（本来就是深色的海报不会被提亮成灰）。
 */
private fun Color.readablePageTone(): Color {
    val luminance = 0.2126f * red + 0.7152f * green + 0.0722f * blue
    val factor = if (luminance <= PAGE_TONE_LUMINANCE) 1f else PAGE_TONE_LUMINANCE / luminance
    return Color(red * factor, green * factor, blue * factor, 1f)
}

/** 按比例调暗（保留色相），用来做「往下略微渐暗」。 */
private fun Color.mul(factor: Float): Color =
    Color(red * factor, green * factor, blue * factor, alpha)

/**
 * 海报以下的页面底色：从海报底边（[heroBottom]）开始是同一个色调，往下略微渐暗。
 * 图以上是透明的（那块被海报盖住）。这样图与下方同色，不会有分界线。
 */
@Composable
private fun BoxScope.PageBackground(tone: Color, heroBottom: Float) {
    val bottom = heroBottom.coerceIn(0f, 0.98f)
    val stops = buildList {
        if (bottom > 0.02f) add(0f to Color.Transparent)
        add(bottom to tone)
        add(bottom + (1f - bottom) * 0.30f to tone.mul(0.74f))
        add(1f to tone.mul(0.55f))
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(Brush.verticalGradient(*stops.toTypedArray())),
    )
}

/**
 * 顶部大图：**整张按原比例显示（不裁剪）**，标题等信息压在它的下半部。
 * 底边的压暗**渐变成页面主色 [tone]**（不是渐变成黑），这样大图和下面的背景同色、连成一片。
 */
@Composable
private fun HeroArt(
    item: MediaItemEntity,
    tone: Color,
    height: Dp? = null,
    scrollState: ScrollState? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val art = item.heroArt()
    // 一律 Fit：横版图铺进半屏高会按高度放大、只剩中间一条（用户反馈「被放大」）；
    // 竖版海报更要完整显示。两侧露出的页面底色与下方同色，接得上。
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(tone)
            .then(
                if (height != null) {
                    Modifier.height(height)
                } else if (art != null) {
                    Modifier.aspectRatio(HERO_ASPECT)
                } else {
                    Modifier.height(HERO_NO_ART_HEIGHT)
                },
            ),
    ) {
        if (art != null) {
            AsyncImage(
                model = TmdbClient.posterModel(art, width = 780),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        // 视差：图比内容慢一点；轻微放大给位移留余量（不露边）。
                        // scrollState 在绘制阶段读取，滚动时不触发整页重组。
                        translationY = (scrollState?.value ?: 0) * 0.08f
                        scaleX = 1.12f
                        scaleY = 1.12f
                    },
            )
            // 下半部压暗给白字回退；**颜色是页面主色不是黑** —— 压完正好和底下的背景同色
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.28f to Color.Transparent,
                            0.58f to tone.copy(alpha = 0.50f),
                            1.00f to tone.copy(alpha = 0.96f),
                        ),
                    ),
            )
        }
        if (content != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

/** 顶部固定的一条：返回 + 更多操作（修改信息 / 标记已看未看 / 重新刮削）。 */
@Composable
private fun BoxScope.TopBar(
    item: MediaItemEntity,
    vm: DetailViewModel,
    targetPath: String,
    targetDurationMs: Long?,
    watched: Boolean,
    paths: List<String>,
    isTv: Boolean,
    onBack: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var matching by remember { mutableStateOf(false) }
    var addingToList by remember { mutableStateOf(false) }
    val playlists by vm.playlists.collectAsState()

    Row(
        modifier = Modifier
            .align(Alignment.TopStart)
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(
            Icons.AutoMirrored.Filled.ArrowBack,
            stringResource(R.string.action_back),
            onBack,
        )
        Spacer(Modifier.weight(1f))
        Box {
            RoundIconButton(
                Icons.Filled.MoreVert,
                stringResource(R.string.action_more),
            ) { menuOpen = true }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.detail_edit_info)) },
                    onClick = { menuOpen = false; editing = true },
                )
                HorizontalDivider()
                // 「已看/未看」只留当前可用的那一个：同时列出必有一个是空操作
                if (watched) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.detail_mark_unwatched)) },
                        onClick = {
                            menuOpen = false
                            vm.setWatched(targetPath, 0L, watched = false)
                        },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.detail_mark_watched)) },
                        onClick = {
                            menuOpen = false
                            vm.setWatched(targetPath, targetDurationMs ?: 0L, watched = true)
                        },
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.detail_add_to_playlist)) },
                    onClick = { menuOpen = false; addingToList = true },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.detail_online_match)) },
                    onClick = { menuOpen = false; matching = true },
                )
            }
        }
    }

    if (editing) {
        var title by remember(item.path) { mutableStateOf(item.parsedTitle) }
        var yearText by remember(item.path) {
            mutableStateOf(item.year?.toString().orEmpty())
        }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("修改信息") },
            text = {
                Column {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("片名") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("年份") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    editing = false
                    vm.saveOverrideAndScrape(paths, title, yearText.toIntOrNull())
                }) { Text("保存并匹配") }
            },
            dismissButton = {
                TextButton(onClick = {
                    editing = false
                    vm.clearOverride(paths)
                }) { Text("清除") }
            },
        )
    }

    if (matching) {
        MatchDialog(
            vm = vm,
            item = item,
            paths = paths,
            isTv = isTv,
            onDismiss = { matching = false },
        )
    }

    if (addingToList) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingToList = false },
            title = { Text("加入片单") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("新建片单") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = {
                            vm.createPlaylistAndAdd(newName, targetPath)
                            addingToList = false
                        },
                        enabled = newName.isNotBlank(),
                    ) { Text("新建并加入") }
                    if (playlists.isNotEmpty()) {
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        playlists.forEach { playlist ->
                            TextButton(
                                onClick = {
                                    vm.addToPlaylist(playlist.id, targetPath)
                                    addingToList = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = playlist.name,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Start,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addingToList = false }) { Text("关闭") }
            },
        )
    }
}

/** 全屏「在线匹配」：列出所有 TMDB 候选，点一条应用到整部剧/整部片。 */
@Composable
private fun MatchDialog(
    vm: DetailViewModel,
    item: MediaItemEntity,
    paths: List<String>,
    isTv: Boolean,
    onDismiss: () -> Unit,
) {
    var query by remember(item.path) { mutableStateOf(item.parsedTitle) }
    var source by remember(item.path) { mutableStateOf(0) }
    val searching = if (source == 0) vm.matchBusy else vm.doubanBusy

    LaunchedEffect(Unit) {
        if (vm.matchCandidates.isEmpty()) {
            vm.searchMatches(query, item.year, isTv)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp)
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "在线匹配",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.height(32.dp),
                    ) {
                        Text(
                            text = "关闭",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("片名") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    val busy = searching
                    Button(
                        onClick = {
                            if (source == 0) {
                                vm.searchMatches(query, item.year, isTv)
                            } else {
                                vm.searchDouban(query)
                            }
                        },
                        enabled = query.isNotBlank() && !busy,
                    ) {
                        Text(if (busy) "搜索中" else "搜索")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = source == 0,
                        onClick = { source = 0 },
                        label = { Text("TMDB") },
                    )
                    FilterChip(
                        selected = source == 1,
                        onClick = { source = 1 },
                        label = { Text(stringResource(R.string.match_source_douban)) },
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (searching) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                vm.notice?.takeIf {
                    vm.matchCandidates.isEmpty() && vm.doubanCandidates.isEmpty()
                }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                if (source == 1 && vm.doubanEmpty && !searching) {
                    Text(
                        text = stringResource(R.string.match_douban_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    if (source == 1) {
                        items(vm.doubanCandidates, key = { it.id }) { subject ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.applyDouban(paths, subject)
                                        onDismiss()
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = subject.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    subject.year?.let {
                                        Text(
                                            text = it.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    } else {
                    items(vm.matchCandidates, key = { it.tmdbId }) { match ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.applyMatch(paths, match)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val matchPoster = match.posterPath
                            if (matchPoster != null) {
                                AsyncImage(
                                    model = TmdbClient.posterModel(matchPoster, width = 92),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(48.dp)
                                        .height(72.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = match.title.orEmpty(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = listOfNotNull(
                                        match.year?.toString(),
                                        match.rating?.let { String.format(Locale.US, "★%.1f", it) },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                match.overview?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                    }
                }
            }
        }
    }
}

/** 压在背景图上的圆形图标按钮：半透明深色圆底 + 白图标（图上放纯图标会看不见）。 */
@Composable
private fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * 简介。**只有真的超出 [OVERVIEW_COLLAPSED_LINES] 行才出现「展开」** —— 短简介不该白挂一个开关。
 * 展开时不再回写 [overflows]（那时 `hasVisualOverflow` 必然是 false，会把开关又藏起来）。
 */
@Composable
private fun OverviewSection(overview: String) {
    var expanded by remember(overview) { mutableStateOf(false) }
    var overflows by remember(overview) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp),
    ) {
        Text(
            text = overview,
            style = MaterialTheme.typography.bodyMedium,
            color = OnBackdropDim,
            maxLines = if (expanded) Int.MAX_VALUE else OVERVIEW_COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout -> if (!expanded) overflows = layout.hasVisualOverflow },
        )
        if (overflows || expanded) {
            // 深色背景上柠檬绿（primary）读得清，直接用品牌色
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(
                    text = if (expanded) "收起" else "展开",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** 版本标签：来源 · 体积。分辨率由真实 StreamInfo 徽标给出，不再从文件名猜。 */
private fun versionLabel(version: PlayableVersion): String {
    val size = formatSize(version.sizeBytes ?: 0L).takeIf { it.isNotBlank() }
    return listOfNotNull(version.sourceName, size)
        .joinToString(" · ")
        .ifBlank { version.name }
}

@Composable
private fun SpecBadgesRow(badges: List<SpecBadge>) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        badges.forEach { badge ->
            val color = when (badge.support) {
                BadgeSupport.SUPPORTED -> OnBackdrop
                BadgeSupport.UNSUPPORTED -> Overlay.DangerOnDark
                BadgeSupport.UNKNOWN -> OnBackdropDim
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.White.copy(alpha = 0.12f),
            ) {
                Text(
                    text = badge.text,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun VersionChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
        contentColor = if (selected) Overlay.OnLightFill else OnBackdrop,
        modifier = Modifier.height(28.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

/** 季标签：胶囊 chip，选中填强调色；点当前季仍表示「展开全部」。 */
@Composable
private fun SeasonTabs(seasons: List<Int>, selected: Int?, onSelect: (Int) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(seasons, key = { it }) { season ->
            val active = season == selected
            val tick = rememberHapticTick()
            Surface(
                onClick = {
                    tick()
                    onSelect(season)
                },
                shape = CircleShape,
                color = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.White.copy(alpha = 0.10f)
                },
                contentColor = if (active) MaterialTheme.colorScheme.onPrimary else OnBackdrop,
            ) {
                Text(
                    text = "第 $season 季",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** 双列分集卡片（剧照 + 时长 + 分集标题）。 */
@Composable
private fun EpisodeGrid(
    entries: List<MediaItemEntity>,
    season: Int,
    multiSeason: Boolean,
    expanded: Boolean,
    metaByEpisode: Map<Int, EpisodeMeta>,
    progress: Map<String, PlaybackProgress>,
    currentPath: String?,
    onPlay: (path: String, queue: List<String>) -> Unit,
    queue: List<String>,
) {
    val shown = if (multiSeason) {
        entries.filter { (it.season ?: TitleParser.seasonOfPath(it.path)) == season }
    } else {
        entries
    }.sortedBy { it.episode ?: 0 }

    if (!expanded) {
        // 默认：左右滑动的分集行（爆米花式）
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(shown, key = { it.path }) { episode ->
                EpisodeCard(
                    episode = episode,
                    meta = metaByEpisode[episode.episode],
                    progress = progress[episode.path],
                    isCurrent = episode.path == currentPath,
                    onClick = { onPlay(episode.path, queue) },
                    modifier = Modifier.width(150.dp),
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        shown.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { episode ->
                    EpisodeCard(
                        episode = episode,
                        meta = metaByEpisode[episode.episode],
                        progress = progress[episode.path],
                        isCurrent = episode.path == currentPath,
                        onClick = { onPlay(episode.path, queue) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EpisodeCard(
    episode: MediaItemEntity,
    meta: EpisodeMeta?,
    progress: PlaybackProgress?,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val tick = rememberHapticTick()
    val shape = RoundedCornerShape(12.dp)
    val number = episode.episode?.toString()?.padStart(2, '0')

    Column(
        modifier = modifier
            .pressScale(interaction)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = { tick(); onClick() },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.08f))
                .then(
                    if (isCurrent) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                    } else {
                        Modifier
                    },
                ),
        ) {
            meta?.stillPath?.let { still ->
                AsyncImage(
                    model = TmdbClient.stillUrl(still),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // 底部压暗，编号与时长才读得清
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.55f),
                        ),
                    ),
            )
            number?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            val metaRuntime = meta?.runtimeMinutes
            val durationLabel = when {
                metaRuntime != null && metaRuntime > 0 ->
                    formatClock(metaRuntime * 60_000L)
                progress != null && progress.durationMs > 0L -> formatClock(progress.durationMs)
                else -> null
            }
            durationLabel?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            val fraction = progress?.takeIf { it.durationMs > 0L }
                ?.let { (it.positionMs.toFloat() / it.durationMs).coerceIn(0f, 1f) }
            if (fraction != null && fraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(fraction)
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = meta?.name?.takeIf { it.isNotBlank() }
                ?: episode.name.substringBeforeLast('.'),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else OnBackdrop,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 评分徽标（爆米花用豆瓣；我们用 TMDB 分，保持同样的绿色块样式）。 */
@Composable
private fun RatingBadge(rating: Double) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Overlay.Success)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = String.format(Locale.US, "★%.1f", rating),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
    }
}

/** 演职人员：横滑的圆形头像 + 名字 + 角色。头像没有就用名字首字占位，不编图。 */
@Composable
private fun CastRow(cast: List<CastMember>) {
    if (cast.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Row(
            modifier = Modifier.padding(start = 20.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 15.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "演职人员",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = OnBackdrop,
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(cast) { member -> CastItem(member) }
        }
    }
}

@Composable
private fun CastItem(member: CastMember) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(76.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            val memberProfile = member.profilePath
            if (memberProfile != null) {
                AsyncImage(
                    model = TmdbClient.posterModel(memberProfile, width = 185),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = member.name.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnBackdropDim,
                )
            }
        }
        Text(
            text = member.name,
            style = MaterialTheme.typography.bodySmall,
            color = OnBackdrop,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        member.role?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = OnBackdropFaint,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
