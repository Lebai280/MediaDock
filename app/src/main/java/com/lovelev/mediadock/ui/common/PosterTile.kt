package com.lovelev.mediadock.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.interaction.MutableInteractionSource
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lovelev.mediadock.ui.theme.Space

/**
 * 海报卡：首页网格、分类横滑行、收藏页共用。
 *
 * 影院感的三条：无描边（层次靠底色差）、12dp 圆角、片名两行预留高度，
 * 让整行海报的基线永远对齐，滚动时不跳。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PosterTile(
    title: String,
    posterModel: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** 低清缩略图：先铺一层，全图淡入时不会留白。 */
    placeholderModel: Any? = null,
    badge: String? = null,
    progress: Float = 0f,
    showTitle: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val tick = rememberHapticTick()
    val shape = RoundedCornerShape(12.dp)
    val context = LocalPlatformContext.current
    val request = remember(posterModel) {
        posterModel?.let { ImageRequest.Builder(context).data(it).crossfade(true).build() }
    }
    val watched = if (progress > 0f) {
        androidx.compose.ui.res.stringResource(
            com.lovelev.mediadock.R.string.poster_watched_percent,
            (progress.coerceIn(0f, 1f) * 100).toInt(),
        )
    } else {
        null
    }

    Column(
        modifier = modifier
            .clip(shape)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(title)
                    badge?.let { append("，").append(it) }
                    watched?.let { append("，").append(it) }
                }
            }
            .pressScale(interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(),
                onLongClick = onLongClick?.let { callback -> { tick(); callback() } },
                onClick = { tick(); onClick() },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (posterModel != null) {
                if (placeholderModel != null) {
                    AsyncImage(
                        model = placeholderModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().padding(Space.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            badge?.let {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                ) {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }

        if (showTitle) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp),
            )
        }
    }
}
