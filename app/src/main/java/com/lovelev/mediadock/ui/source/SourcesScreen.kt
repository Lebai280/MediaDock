package com.lovelev.mediadock.ui.source

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Context.CLIPBOARD_SERVICE
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.R
import com.lovelev.mediadock.core.model.SourceType
import com.lovelev.mediadock.ui.common.IconAction
import com.lovelev.mediadock.ui.common.InlineNotice
import com.lovelev.mediadock.ui.common.NoticeTone
import com.lovelev.mediadock.ui.common.PageTopBar
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.SettingsRow
import com.lovelev.mediadock.ui.common.StateKind
import com.lovelev.mediadock.ui.common.StateView
import com.lovelev.mediadock.ui.theme.Space
import kotlinx.coroutines.launch

/**
 * 数据源管理：列出全部源。
 *
 * 行内只留两个明确目标：整行进入编辑、开关切换启用；分享/删除收进行尾溢出菜单，
 * 不再让删除图标常驻抢占点击。空态走 [StateView]，并给一个「添加数据源」出口。
 */
@Composable
fun SourcesScreen(
    vm: SourcesViewModel,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shareDone = stringResource(R.string.sources_share_done)

    Column(modifier = Modifier.fillMaxSize()) {
        PageTopBar(
            title = stringResource(R.string.sources_title),
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        ) {
            IconAction(
                icon = Icons.Filled.Add,
                label = stringResource(R.string.sources_add),
                onClick = onAdd,
            )
        }

        state.hint?.let {
            InlineNotice(
                text = it,
                tone = NoticeTone.INFO,
                modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.xs),
            )
        }

        if (state.sources.isEmpty()) {
            StateView(
                kind = StateKind.EMPTY,
                title = stringResource(R.string.sources_empty),
                actionLabel = stringResource(R.string.sources_add),
                onAction = onAdd,
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.sources, key = { it.id }) { source ->
                    SourceRow(
                        name = source.name,
                        subtitle = listOfNotNull(
                            typeLabel(source.type),
                            source.url.substringAfter("://").substringBefore('/'),
                            if (source.credentialOk) null else stringResource(R.string.sources_credential_broken),
                        ).joinToString(" · "),
                        enabled = source.enabled,
                        onToggle = { enabled -> vm.setEnabled(source.id, enabled) },
                        onEdit = { onEdit(source.id) },
                        onShare = if (source.type == SourceType.WEBDAV) {
                            {
                                scope.launch {
                                    vm.shareText(source)?.let { text ->
                                        copyToClipboard(context, text)
                                        vm.showHint(shareDone)
                                    }
                                }
                            }
                        } else {
                            null
                        },
                        onDelete = { vm.requestDelete(source) },
                    )
                    SettingsDivider()
                }
            }
        }
    }

    state.pendingDelete?.let { source ->
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text(stringResource(R.string.sources_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.sources_delete_body,
                        source.name,
                        state.impact ?: 0,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = vm::deleteConfirmed) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = vm::cancelDelete) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SourceRow(
    name: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onShare: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    SettingsRow(
        title = name,
        subtitle = subtitle,
        onClick = onEdit,
        showChevron = false,
        trailing = {
            Switch(checked = enabled, onCheckedChange = onToggle)
            Box {
                IconAction(
                    icon = Icons.Filled.MoreVert,
                    label = stringResource(R.string.action_more),
                    onClick = { menuOpen = true },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    onShare?.let { share ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_share)) },
                            onClick = {
                                menuOpen = false
                                share()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_edit)) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun typeLabel(type: SourceType): String = when (type) {
    SourceType.WEBDAV -> "WebDAV"
    SourceType.LOCAL -> stringResource(R.string.source_type_local)
    SourceType.SMB -> "SMB"
    SourceType.EMBY -> "Emby"
    SourceType.JELLYFIN -> "Jellyfin"
    SourceType.QUARK -> stringResource(R.string.source_quark)
}

/** 分享文本由 ViewModel 拼装，这里只负责写入剪贴板。 */
private fun copyToClipboard(context: Context, text: String) {
    val manager = context.getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText("Mooring 数据源", text))
}
