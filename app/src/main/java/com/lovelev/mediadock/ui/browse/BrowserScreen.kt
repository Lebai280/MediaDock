package com.lovelev.mediadock.ui.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.R
import com.lovelev.mediadock.core.model.MediaTypes
import com.lovelev.mediadock.data.webdav.WebDavEntry
import com.lovelev.mediadock.ui.common.IconAction
import com.lovelev.mediadock.ui.common.PageTopBar
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.SettingsRow
import com.lovelev.mediadock.ui.common.StateKind
import com.lovelev.mediadock.ui.common.StateView
import com.lovelev.mediadock.ui.formatSize
import com.lovelev.mediadock.ui.theme.LocalAppDensity
import com.lovelev.mediadock.ui.theme.Space

/** 目录浏览：面包屑导航 + 条目列表；目录进下一级，视频直接播。 */
@Composable
fun BrowserScreen(
    vm: BrowserViewModel,
    onPlay: (path: String, queue: List<String>) -> Unit,
    onRelogin: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 至少不在根目录时，系统返回键用于回上一级；顶栏返回同语义
    BackHandler(enabled = vm.canGoUp) { vm.goUp() }

    val density = LocalAppDensity.current
    Column(modifier.fillMaxSize()) {
        PageTopBar(
            title = stringResource(R.string.browse_title),
            backLabel = stringResource(R.string.action_back),
            onBack = { if (vm.canGoUp) vm.goUp() else onBack() },
        ) {
            IconAction(
                icon = Icons.Filled.Refresh,
                label = stringResource(R.string.browse_refresh),
                onClick = vm::refresh,
                enabled = vm.state is BrowseState.Ready,
            )
        }
        HorizontalDivider()

        when (val s = vm.state) {
            is BrowseState.Loading -> StateView(
                kind = StateKind.LOADING,
                title = stringResource(R.string.state_loading),
            )

            is BrowseState.Ready ->
                if (s.entries.isEmpty()) {
                    StateView(
                        kind = StateKind.EMPTY,
                        title = stringResource(R.string.browse_empty),
                        actionLabel = if (vm.canGoUp) stringResource(R.string.browse_back_up) else null,
                        onAction = if (vm.canGoUp) vm::goUp else null,
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Header(vm)
                        HorizontalDivider()
                        EntryList(s.entries, onOpen = vm::open, onPlay = onPlay, qualify = vm::qualify)
                    }
                }

            is BrowseState.Failed -> StateView(
                kind = StateKind.ERROR,
                title = stringResource(R.string.state_load_failed),
                detail = s.message,
                actionLabel = stringResource(R.string.action_retry),
                onAction = vm::retry,
            )

            is BrowseState.Blocked -> StateView(
                kind = StateKind.ERROR,
                title = stringResource(R.string.library_relogin),
                detail = s.message,
                actionLabel = stringResource(R.string.library_relogin),
                onAction = onRelogin,
            )
        }
    }
}

/** 面包屑 + 源选择。媒体库走底部 Tab，不在这里。 */
@Composable
private fun Header(vm: BrowserViewModel) {
    val density = LocalAppDensity.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = density.rowHorizontal, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (vm.sources.size > 1) {
                var expanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { expanded = true }) {
                        Text(
                            text = stringResource(R.string.browse_source_label, vm.rootLabel),
                            maxLines = 1,
                        )
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        vm.sources.forEach { source ->
                            val selected = source.id == vm.selectedSourceId
                            DropdownMenuItem(
                                text = { Text(source.name) },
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
                                    expanded = false
                                    vm.selectSource(source.id)
                                },
                            )
                        }
                    }
                }
            }
            val crumbs = vm.crumbs()
            crumbs.forEachIndexed { i, c ->
                if (i > 0) {
                    Text(
                        text = "/",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Space.xs),
                    )
                }
                val current = i == crumbs.lastIndex
                Text(
                    text = c.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (current) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    modifier = Modifier
                        .clickable(enabled = !current) { vm.open(c.path) }
                        .padding(vertical = Space.sm, horizontal = Space.xs),
                )
            }
        }
    }
}

@Composable
private fun EntryList(
    entries: List<WebDavEntry>,
    onOpen: (String) -> Unit,
    onPlay: (path: String, queue: List<String>) -> Unit,
    qualify: (String) -> String,
) {
    // 同目录的视频就是播放队列 —— 有了它才有「自动播放下一集」；路径按源限定
    val videos = entries
        .filter { !it.isDirectory && MediaTypes.isVideoFile(it.name) }
        .map { qualify(it.path) }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        itemsIndexed(entries, key = { _, entry -> entry.path }) { index, entry ->
            SettingsRow(
                title = entry.name,
                onClick = {
                    if (entry.isDirectory) {
                        onOpen(entry.path)
                    } else {
                        onPlay(qualify(entry.path), videos)
                    }
                },
                showChevron = entry.isDirectory,
                trailing = {
                    if (!entry.isDirectory) {
                        val size = formatSize(entry.size)
                        if (size.isNotEmpty()) {
                            Text(
                                text = size,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
            if (index < entries.lastIndex) SettingsDivider()
        }
    }
}
