package com.lovelev.mediadock.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.formatClock
import com.lovelev.mediadock.ui.theme.Space
import com.lovelev.mediadock.ui.theme.tabularNumbers

/**
 * 迷你播放条：悬浮在底栏上方的圆角卡片。
 *
 * 与旧版的差别：
 *  - 不再占满整宽、贴底的一条带；卡片化后与新的扁平底栏区分开；
 *  - 左侧一个「正在播放」标识块，右侧保留播放/暂停与关闭；
 *  - 时间用等宽数位，进度 2dp 细线跟随。
 *
 * 没有在播的东西时整条不渲染（title 为 null 就早退）。
 */
@Composable
fun MiniPlayerBar(
    vm: NowPlayingViewModel,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = vm.title ?: return
    val interaction = remember { MutableInteractionSource() }
    val tick = rememberHapticTick()

    val rawFraction =
        if (vm.duration > 0L) (vm.position.toFloat() / vm.duration).coerceIn(0f, 1f) else 0f
    val fraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(500),
        label = "miniProgress",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.md),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(),
                    ) {
                        tick()
                        onOpen()
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(Modifier.width(Space.md))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val playingLabel = androidx.compose.ui.res.stringResource(
                        com.lovelev.mediadock.R.string.player_playing,
                    )
                    val pausedLabel = androidx.compose.ui.res.stringResource(
                        com.lovelev.mediadock.R.string.player_paused,
                    )
                    val subtitle = when {
                        vm.duration > 0L -> buildString {
                            append(formatClock(vm.position))
                            append(" / ")
                            append(formatClock(vm.duration))
                            if (!vm.playing) {
                                append(" · ")
                                append(pausedLabel)
                            }
                        }
                        vm.playing -> playingLabel
                        else -> pausedLabel
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = {
                        tick()
                        vm.togglePlay()
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = if (vm.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (vm.playing) "暂停" else "播放",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }

                IconButton(
                    onClick = {
                        tick()
                        vm.stop()
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "停止播放",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** 圆形进度环，播放页与迷你条共用。 */
@Composable
internal fun ProgressRing(fraction: Float, size: Int = 40) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.size(size.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}
