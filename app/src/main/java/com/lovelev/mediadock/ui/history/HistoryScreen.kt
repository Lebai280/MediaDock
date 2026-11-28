package com.lovelev.mediadock.ui.history

import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lovelev.mediadock.R
import com.lovelev.mediadock.data.local.MediaItemEntity
import com.lovelev.mediadock.data.local.PlaybackProgress
import com.lovelev.mediadock.data.tmdb.TmdbClient
import com.lovelev.mediadock.ui.common.EmptyState
import com.lovelev.mediadock.ui.common.PageTopBar
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.pressScale
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.formatClock
import com.lovelev.mediadock.ui.theme.LocalAppDensity
import com.lovelev.mediadock.ui.theme.Space

/**
 * 播放历史 —— 按「最近看过」倒序，带进度和「接着看」。
 *
 * 数据直接来自 `playback_progress`（它本来就有 `updatedAt`，是播放进度的副产物，
 * **不需要新建表**）。名字和海报从媒体库那份里查；查不到（从浏览页直接播、没进过库的）
 * 就退回文件名 —— 那种条目一样能点开接着看，因为进度就是按 path 记的。
 */
@Composable
fun HistoryScreen(
    vm: HistoryViewModel,
    onBack: () -> Unit,
    onPlay: (path: String, queue: List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by vm.ui.collectAsState()

    // 媒体库查不到的条目（历史比库老、或库里已经重扫过）要有个像样的标题。
    // `content://media/.../12345` 的最后一段是**数字 id**，直接拿来当标题就是一行乱码般的数字 ——
    // 所以这里一次性把它们的显示名从 ContentResolver 查出来（不在每行 composition 里查）。
    val context = androidx.compose.ui.platform.LocalContext.current
    var resolvedNames by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Map<String, String>>(emptyMap()) }
    androidx.compose.runtime.LaunchedEffect(ui.recent) {
        val missing = ui.recent.map { it.path }
            .filter { it.startsWith("content://") && it !in ui.byPath }
            .distinct()
        if (missing.isEmpty()) {
            resolvedNames = emptyMap()
            return@LaunchedEffect
        }
        resolvedNames = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            missing.mapNotNull { p ->
                val name = runCatching {
                    context.contentResolver.query(
                        android.net.Uri.parse(p),
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null, null, null,
                    )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                }.getOrNull()
                name?.let { p to it }
            }.toMap()
        }
    }

    val density = LocalAppDensity.current
    Column(modifier = modifier.fillMaxSize()) {
        PageTopBar(
            title = stringResource(R.string.history_title),
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        )

        if (ui.recent.isEmpty()) {
            EmptyState(Icons.Filled.DateRange, stringResource(R.string.history_empty))
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = density.rowHorizontal,
                vertical = Space.sm,
            ),
        ) {
            itemsIndexed(ui.recent, key = { _, entry -> entry.path }) { index, entry ->
                HistoryRow(
                    entry = entry,
                    item = ui.byPath[entry.path],
                    fallbackName = resolvedNames[entry.path],
                    onClick = {
                        onPlay(entry.path, vm.queueFor(entry.path))
                    },
                )
                if (index < ui.recent.lastIndex) SettingsDivider()
            }
        }
    }
}

@Composable
private fun HistoryRow(
    entry: PlaybackProgress,
    item: MediaItemEntity?,
    fallbackName: String?,
    onClick: () -> Unit,
) {
    val title = item?.parsedTitle?.takeIf { it.isNotBlank() }
        ?: fallbackName
        ?: entry.path.substringAfterLast('/')
    val fraction = if (entry.durationMs > 0) {
        (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }

    val density = LocalAppDensity.current
    val interaction = remember { MutableInteractionSource() }
    val tick = rememberHapticTick()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = { tick(); onClick() },
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = density.rowVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(item?.posterPath, title)

        Column(modifier = Modifier.weight(1f).padding(start = Space.md)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(formatClock(entry.positionMs))
                    if (entry.durationMs > 0) append(" / ${formatClock(entry.durationMs)}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (fraction > 0f) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                )
            }
        }
    }
}

/** 有海报用海报，没有就用片名首字当占位（和海报墙的做法一致，不编图）。 */
@Composable
private fun Poster(posterPath: String?, title: String) {
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 62.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (posterPath != null) {
            AsyncImage(
                model = TmdbClient.posterModel(posterPath, width = 92),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = title.take(1),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
