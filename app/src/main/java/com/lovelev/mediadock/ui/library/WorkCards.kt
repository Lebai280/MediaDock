package com.lovelev.mediadock.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lovelev.mediadock.core.data.WorkCard
import com.lovelev.mediadock.data.tmdb.TmdbClient
import com.lovelev.mediadock.ui.common.PosterTile
import com.lovelev.mediadock.ui.common.SectionHeader
import com.lovelev.mediadock.ui.common.pressScale
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.theme.Space

/** 分类行的一块（works 版本）。 */
data class GenreCardRow(val genre: String, val cards: List<WorkCard>)

/**
 * 首页主视觉（billboard）：一张 16:9 大图 + 片名 + 元信息 + 进度。
 *
 * 取代原来的「随机推荐」翻页器：翻页需要人操作才看到内容，
 * billboard 一次就给足信息，换一批交给标题右侧的动作。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkBillboard(
    card: WorkCard,
    reason: String,
    onOpen: () -> Unit,
    onShuffle: (() -> Unit)?,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val tick = rememberHapticTick()
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = androidx.compose.ui.res.stringResource(com.lovelev.mediadock.R.string.home_recommended),
            actionLabel = if (onShuffle != null) "换一批" else null,
            onAction = onShuffle,
        )
        Spacer(Modifier.height(Space.md))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .pressScale(interaction)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    onLongClick = onLongClick?.let { callback -> { tick(); callback() } },
                    onClick = { tick(); onOpen() },
                ),
        ) {
            val backdrop = card.backdropPath
            val art = backdrop ?: card.posterPath
            if (art != null) {
                AsyncImage(
                    model = TmdbClient.posterModel(art, width = 780),
                    contentDescription = null,
                    // 没有横版图时也裁切铺满：两边留黑条比裁掉上下更难看
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.size(56.dp),
                    )
                }
            }

            // 底部压暗，白字才读得清；颜色用纯黑而不是强调色，避免整页染色
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.45f),
                        1f to Color.Black.copy(alpha = 0.86f),
                    ),
                ),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = Space.lg, end = Space.lg, bottom = Space.md),
            ) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildList {
                    card.rating?.let { add(String.format(java.util.Locale.US, "★ %.1f", it)) }
                    card.year?.let { add(it.toString()) }
                    if (card.episodeCount > 1) add("共 ${card.episodeCount} 集")
                }
                if (meta.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = meta.joinToString("   "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                    )
                }
                if (reason.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            card.progressFraction.takeIf { it > 0f }?.let {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(it)
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkSectionRow(
    title: String,
    cards: List<WorkCard>,
    onOpenDetail: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    onLongPress: ((WorkCard) -> Unit)? = null,
    expanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
) {
    if (cards.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth().padding(bottom = Space.md)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onToggleExpand != null) {
                        Modifier.clickable(onClick = onToggleExpand)
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeader(title = title, count = count, modifier = Modifier.weight(1f))
            if (onToggleExpand != null) {
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Space.sm))
        if (expanded) {
            // 展开：整组铺成网格，一屏看全同一类型的片子
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                verticalArrangement = Arrangement.spacedBy(Space.md),
            ) {
                cards.forEach { card ->
                    WorkPosterCard(
                        card = card,
                        onClick = { onOpenDetail(card.paths) },
                        onLongClick = onLongPress?.let { callback -> { callback(card) } },
                        modifier = Modifier.width(SECTION_CARD_WIDTH),
                    )
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                items(cards, key = { it.id }) { card ->
                    WorkPosterCard(
                        card = card,
                        onClick = { onOpenDetail(card.paths) },
                        onLongClick = onLongPress?.let { callback -> { callback(card) } },
                        modifier = Modifier.width(SECTION_CARD_WIDTH),
                    )
                }
            }
        }
    }
}

/** 海报墙的一张（works 版本）。 */
@Composable
internal fun WorkPosterCard(
    card: WorkCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    PosterTile(
        title = card.title,
        posterModel = card.posterPath?.let { TmdbClient.posterModel(it) },
        placeholderModel = card.posterPath?.let { TmdbClient.posterModel(it, width = 92) },
        badge = if (card.episodeCount > 1) "${card.episodeCount} 集" else null,
        progress = card.progressFraction,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
    )
}
