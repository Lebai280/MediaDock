package com.lovelev.mediadock.ui.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.lovelev.mediadock.ui.common.EmptyState
import com.lovelev.mediadock.R
import com.lovelev.mediadock.ui.common.IconAction
import com.lovelev.mediadock.ui.common.InlineNotice
import com.lovelev.mediadock.ui.common.LocalSnackbarHost
import com.lovelev.mediadock.ui.common.NoticeTone
import com.lovelev.mediadock.ui.common.PageTopBar
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.SettingsRow
import com.lovelev.mediadock.ui.common.pressScale
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.common.showUndo
import com.lovelev.mediadock.ui.theme.LocalAppDensity
import com.lovelev.mediadock.ui.theme.Space
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import com.lovelev.mediadock.data.tmdb.TmdbClient
import kotlinx.coroutines.launch
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/** 片单列表：新建、打开、删除。 */
@Composable
fun PlaylistsScreen(
    vm: PlaylistsViewModel,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    val state by vm.state.collectAsState()
    val playlists = state.playlists
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHost.current
    val undoLabel = stringResource(R.string.action_undo)
    val context = LocalContext.current
    val density = LocalAppDensity.current

    Column(modifier = Modifier.fillMaxSize()) {
        PageTopBar(
            title = stringResource(R.string.playlists_title),
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        ) {
            IconAction(
                icon = Icons.Filled.Add,
                label = stringResource(R.string.playlist_new),
                onClick = vm::startCreate,
            )
        }
        if (playlists.isEmpty()) {
            EmptyState(Icons.Filled.BookmarkBorder, stringResource(R.string.playlists_empty))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = density.rowHorizontal,
                    vertical = Space.sm,
                ),
            ) {
                itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { index, playlist ->
                    var menuOpen by remember { mutableStateOf(false) }
                    SettingsRow(
                        title = playlist.name,
                        onClick = { onOpen(playlist.id) },
                        showChevron = false,
                        trailing = {
                            Box {
                                IconAction(
                                    icon = Icons.Filled.MoreVert,
                                    label = stringResource(R.string.action_more),
                                    onClick = { menuOpen = true },
                                )
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.playlist_delete),
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            menuOpen = false
                                            // Meta 式：不做二次确认，直接删 + 给撤销
                                            scope.launch {
                                                val deleted = vm.deleteWithUndo(playlist.id) ?: return@launch
                                                val undo = snackbar?.showUndo(
                                                    context.getString(R.string.playlist_deleted, deleted.name),
                                                    undoLabel,
                                                ) ?: false
                                                if (undo) vm.restore(deleted)
                                            }
                                        },
                                    )
                                }
                            }
                        },
                    )
                    if (index < playlists.lastIndex) SettingsDivider()
                }
            }
        }
    }

    if (state.creating) {
        AlertDialog(
            onDismissRequest = vm::cancelCreate,
            title = { Text(stringResource(R.string.playlist_new)) },
            text = {
                OutlinedTextField(
                    value = state.draftName,
                    onValueChange = vm::updateDraft,
                    label = { Text(stringResource(R.string.playlist_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { vm.create()?.let(onOpen) }
                    },
                ) { Text(stringResource(R.string.action_create)) }
            },
            dismissButton = {
                TextButton(onClick = vm::cancelCreate) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/** 片单内容：条目列表，点击播放；剧集自动展开为整季分集。 */
@Composable
fun PlaylistDetailScreen(
    vm: PlaylistDetailViewModel,
    onBack: () -> Unit,
    onPlay: (path: String, queue: List<String>) -> Unit,
) {
    val state by vm.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbar = LocalSnackbarHost.current
    val undoLabel = stringResource(R.string.action_undo)

    fun play(path: String) {
        vm.clearHint()
        scope.launch {
            onPlay(path, vm.playQueue(path))
        }
    }

    val density = LocalAppDensity.current
    Column(modifier = Modifier.fillMaxSize()) {
        PageTopBar(
            title = state.title,
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        ) {
            TextButton(
                onClick = { state.sortedRows.firstOrNull()?.let { play(it.path) } },
                enabled = state.rows.isNotEmpty(),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(Space.xs))
                Text(stringResource(R.string.action_play))
            }
            Box {
                var menuOpen by remember { mutableStateOf(false) }
                IconAction(
                    icon = Icons.Filled.MoreVert,
                    label = stringResource(R.string.action_more),
                    onClick = { menuOpen = true },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    PlaylistSort.entries.forEach { option ->
                        val selected = option == state.sort
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                menuOpen = false
                                vm.setSort(option)
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.playlist_share)) },
                        enabled = state.rows.isNotEmpty(),
                        onClick = {
                            menuOpen = false
                            val text = vm.shareText()
                            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            manager.setPrimaryClip(ClipData.newPlainText("Mooring 片单", text))
                            vm.showHint(context.getString(R.string.playlist_share_done))
                        },
                    )
                }
            }
        }
        vm.hint?.let {
            InlineNotice(
                text = it,
                tone = NoticeTone.INFO,
                modifier = Modifier.padding(horizontal = density.rowHorizontal, vertical = Space.xs),
            )
        }
        if (state.rows.isEmpty()) {
            EmptyState(Icons.Filled.BookmarkBorder, stringResource(R.string.playlist_empty))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = density.rowHorizontal,
                    vertical = Space.sm,
                ),
            ) {
                itemsIndexed(state.sortedRows, key = { _, row -> row.path }) { index, row ->
                    val item = state.byPath[row.path]
                    var menuOpen by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { play(row.path) }
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(vertical = density.rowVertical),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val poster = item?.posterPath
                        if (poster != null) {
                            AsyncImage(
                                model = TmdbClient.posterModel(poster, width = 92),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(60.dp)
                                    .clip(MaterialTheme.shapes.extraSmall),
                            )
                            Spacer(Modifier.width(Space.md))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item?.parsedTitle?.takeIf { it.isNotBlank() }
                                    ?: row.path.substringAfterLast('/'),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            item?.let {
                                Text(
                                    text = listOfNotNull(it.year?.toString(), it.name)
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box {
                            IconAction(
                                icon = Icons.Filled.MoreVert,
                                label = stringResource(R.string.action_more),
                                onClick = { menuOpen = true },
                            )
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.playlist_remove),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            vm.remove(row.path)
                                            val undo = snackbar?.showUndo(
                                                context.getString(R.string.playlist_removed),
                                                undoLabel,
                                            ) ?: false
                                            if (undo) vm.add(row.path)
                                        }
                                    },
                                )
                            }
                        }
                    }
                    if (index < state.sortedRows.lastIndex) SettingsDivider()
                }
            }
        }
    }
}
