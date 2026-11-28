package com.lovelev.mediadock.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.BuildConfig
import com.lovelev.mediadock.R
import com.lovelev.mediadock.data.log.AppLog
import com.lovelev.mediadock.data.prefs.AudioChannelCap
import com.lovelev.mediadock.data.prefs.RefreshMatchingMode
import com.lovelev.mediadock.data.prefs.SubtitleSize
import com.lovelev.mediadock.ui.common.PageTopBar
import com.lovelev.mediadock.ui.common.SettingsChoiceRow
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.SettingsNote
import com.lovelev.mediadock.ui.common.SettingsRow
import com.lovelev.mediadock.ui.common.SettingsSection
import com.lovelev.mediadock.ui.common.SettingsValueRow
import com.lovelev.mediadock.ui.formatSize
import com.lovelev.mediadock.ui.theme.AccentTheme
import com.lovelev.mediadock.ui.theme.AppDensity
import com.lovelev.mediadock.ui.theme.LocalAccentSetter
import com.lovelev.mediadock.ui.theme.LocalAccentTheme
import com.lovelev.mediadock.ui.theme.LocalAppDensity
import com.lovelev.mediadock.ui.theme.LocalDensitySetter
import com.lovelev.mediadock.ui.theme.Motion
import com.lovelev.mediadock.ui.theme.Radii
import com.lovelev.mediadock.ui.theme.Space
import com.lovelev.mediadock.ui.theme.ThemeMode

/**
 * 设置页。
 *
 * 位置分布按 Astryx：页面顶栏 → 若干分区（标题 + 行 + 分隔线），分区之间 28dp；
 * 每行只有一个点击目标，说明文字不占行。选择项用填充胶囊 + 勾，不再用「● 文字」。
 */
@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onBack: () -> Unit,
    onOpenSources: () -> Unit,
    onLoggedOut: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenCapabilities: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(Unit) {
        vm.load()
        vm.loadSubtitles()
        // 启动时静默查一次更新（失败不吭声，命中了才在「关于」那行留个标记）
        vm.checkUpdate(manual = false)
    }

    val context = LocalContext.current
    val density = LocalAppDensity.current
    val densitySetter = LocalDensitySetter.current
    val accent = LocalAccentTheme.current
    val accentSetter = LocalAccentSetter.current
    val itemCount by vm.itemCount.collectAsState()
    val sourceCount by vm.sourceCount.collectAsState()

    // 该步骤无法自动化验证：系统选择器不接受 adb 注入点击（WORKLOG 问题 56），需要用户手动操作。
    val pickLocalFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> uri?.let(vm::onLocalFolderPicked) }

    // 扫系统媒体库要的运行时权限（13+ / 12- 是两个不同的权限名，见 vm.mediaPermission）
    val askMediaPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) vm.scanMediaStore() else vm.noteMediaPermissionDenied() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.xxl),
    ) {
        PageTopBar(
            title = stringResource(R.string.settings_title),
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        )

        // ---- 外观 ----
        SettingsSection(stringResource(R.string.settings_section_appearance)) {
            ThemeModeRow(current = vm.themeMode, onPick = vm::pickThemeMode)
            SettingsDivider()
            SettingsChoiceRow(
                label = stringResource(R.string.settings_density),
                options = listOf(
                    stringResource(R.string.settings_density_comfortable),
                    stringResource(R.string.settings_density_compact),
                ),
                selectedIndex = if (density == AppDensity.COMFORTABLE) 0 else 1,
                onSelect = { index ->
                    densitySetter?.invoke(
                        if (index == 0) AppDensity.COMFORTABLE else AppDensity.COMPACT,
                    )
                },
            )
            SettingsDivider()
            SettingsChoiceRow(
                label = stringResource(R.string.settings_accent),
                options = listOf(
                    stringResource(R.string.settings_accent_lime),
                    stringResource(R.string.settings_accent_neutral),
                ),
                selectedIndex = if (accent == AccentTheme.LIME) 0 else 1,
                onSelect = { index ->
                    accentSetter?.invoke(
                        if (index == 0) AccentTheme.LIME else AccentTheme.NEUTRAL,
                    )
                },
            )
        }

        // ---- 播放 ----
        SettingsSection(stringResource(R.string.settings_section_playback)) {
            SettingsChoiceRow(
                label = stringResource(R.string.settings_refresh_matching),
                options = listOf(
                    stringResource(R.string.settings_option_auto),
                    stringResource(R.string.settings_option_off),
                ),
                selectedIndex = if (vm.refreshMatchingMode == RefreshMatchingMode.AUTO) 0 else 1,
                onSelect = { index ->
                    vm.pickRefreshMatching(
                        if (index == 0) RefreshMatchingMode.AUTO else RefreshMatchingMode.OFF,
                    )
                },
            )
            SettingsDivider()
            SettingsChoiceRow(
                label = stringResource(R.string.settings_audio_cap),
                options = listOf(
                    stringResource(R.string.settings_option_auto),
                    stringResource(R.string.settings_audio_surround),
                    stringResource(R.string.settings_audio_stereo),
                ),
                selectedIndex = vm.audioChannelCap.ordinal,
                onSelect = { index -> vm.pickAudioChannelCap(AudioChannelCap.entries[index]) },
            )
            SettingsNote(stringResource(R.string.settings_audio_cap_note))
        }

        // ---- 字幕 ----
        SettingsSection(stringResource(R.string.settings_section_subtitle)) {
            SettingsChoiceRow(
                label = stringResource(R.string.settings_subtitle_size),
                options = listOf(
                    stringResource(R.string.settings_subtitle_small),
                    stringResource(R.string.settings_subtitle_normal),
                    stringResource(R.string.settings_subtitle_large),
                    stringResource(R.string.settings_subtitle_huge),
                ),
                selectedIndex = vm.subtitleSize.ordinal,
                onSelect = { vm.pickSubtitleSize(SubtitleSize.entries[it]) },
            )
            SettingsNote(stringResource(R.string.settings_subtitle_note))
        }

        // ---- 数据源 ----
        SettingsSection(stringResource(R.string.settings_section_sources)) {
            SettingsRow(
                title = stringResource(R.string.settings_section_sources),
                onClick = onOpenSources,
                trailing = {
                    Text(
                        text = stringResource(R.string.settings_source_count, sourceCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            SettingsDivider()
            // 本地媒体。**推荐使用系统媒体库**：仅需一次权限授权，整库通过一次查询返回；
            // SAF 逐目录遍历较慢。「指定文件夹」用于系统媒体库无法覆盖的场景。
            SettingsRow(
                title = stringResource(R.string.settings_scan_media_store),
                onClick = {
                    if (vm.hasMediaPermission()) {
                        vm.scanMediaStore()
                    } else {
                        askMediaPermission.launch(vm.mediaPermission())
                    }
                },
                showChevron = false,
            )
            SettingsDivider()
            SettingsRow(
                title = if (vm.localFolderLabel.isBlank()) {
                    stringResource(R.string.settings_pick_folder)
                } else {
                    stringResource(R.string.settings_folder_label, vm.localFolderLabel)
                },
                onClick = {
                    if (vm.localFolderLabel.isBlank()) {
                        pickLocalFolder.launch(null)
                    } else {
                        vm.scanLocal()
                    }
                },
                showChevron = false,
            )
            vm.localHint?.let { hint -> SettingsNote(hint) }
            if (vm.localFolderLabel.isNotBlank()) {
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_remove_folder),
                    onClick = vm::removeLocal,
                    showChevron = false,
                    titleColor = MaterialTheme.colorScheme.error,
                )
            }
        }

        // ---- 刮削 ----
        val tmdbCanSave = vm.tmdbSecret.isNotBlank() && !vm.saved
        SettingsSection(
            title = stringResource(R.string.settings_section_scrape),
            actionLabel = if (tmdbCanSave) stringResource(R.string.action_save) else null,
            onAction = { if (tmdbCanSave) vm.save() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = density.rowHorizontal, vertical = Space.md),
            ) {
                OutlinedTextField(
                    value = vm.tmdbSecret,
                    onValueChange = vm::editTmdbSecret,
                    label = { Text(stringResource(R.string.settings_tmdb_token)) },
                    placeholder = { Text(stringResource(R.string.settings_tmdb_token_hint)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (vm.saved) {
                    Spacer(Modifier.height(Space.sm))
                    Text(
                        text = stringResource(R.string.action_saved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }

        // ---- 字幕源 ----
        val subtitleCanSave = vm.subtitleKey.isNotBlank() && vm.subtitleUser.isNotBlank() &&
            vm.subtitlePass.isNotBlank() && !vm.subtitleSaved
        SettingsSection(
            title = stringResource(R.string.settings_section_subtitle_source),
            actionLabel = if (subtitleCanSave) stringResource(R.string.action_save) else null,
            onAction = { if (subtitleCanSave) vm.saveSubtitles() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = density.rowHorizontal, vertical = Space.md),
                verticalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                OutlinedTextField(
                    value = vm.subtitleKey,
                    onValueChange = vm::editSubtitleKey,
                    label = { Text(stringResource(R.string.settings_subtitle_api_key)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = vm.subtitleUser,
                    onValueChange = vm::editSubtitleUser,
                    label = { Text(stringResource(R.string.settings_subtitle_user)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = vm.subtitlePass,
                    onValueChange = vm::editSubtitlePass,
                    label = { Text(stringResource(R.string.settings_subtitle_pass)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (vm.subtitleSaved) {
                    Text(
                        text = stringResource(R.string.action_saved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }

        // ---- 媒体库 ----
        SettingsSection(stringResource(R.string.settings_section_library)) {
            SettingsValueRow(
                label = stringResource(R.string.settings_item_count),
                value = itemCount.toString(),
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.settings_clear_library),
                onClick = { vm.requestConfirm(Confirmable.ClearLibrary) },
                showChevron = false,
                titleColor = MaterialTheme.colorScheme.error,
            )
        }

        // ---- 关于 ----
        SettingsSection(stringResource(R.string.settings_section_about)) {
            SettingsValueRow(
                label = stringResource(R.string.settings_version),
                value = BuildConfig.VERSION_NAME,
            )
            SettingsDivider()
            // 运行日志：出问题时让用户自己看、自己复制，不用连电脑
            SettingsRow(
                title = stringResource(R.string.settings_logs),
                onClick = onOpenLogs,
                trailing = {
                    Text(
                        text = formatSize(AppLog.fileSizeBytes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.settings_capabilities),
                onClick = onOpenCapabilities,
            )
            SettingsDivider()

            // 检查更新：命中新版本就展开成一条「下载新版本」；其余状态就一行字，点一下重新查
            when (val state = vm.update) {
                is UpdateUiState.Available -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = density.rowHorizontal, vertical = Space.md),
                ) {
                    Text(
                        text = stringResource(R.string.settings_update_available, state.manifest.versionName),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    state.manifest.notes?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(Space.md))
                    Button(
                        onClick = { openUrl(context, state.manifest.url) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.settings_download_update)) }
                }

                else -> SettingsValueRow(
                    label = stringResource(R.string.settings_check_update),
                    value = when (state) {
                        UpdateUiState.Checking -> stringResource(R.string.settings_checking)
                        UpdateUiState.UpToDate -> stringResource(R.string.settings_up_to_date)
                        is UpdateUiState.Failed -> state.message
                        else -> ""
                    },
                    valueIsError = state is UpdateUiState.Failed,
                    onClick = if (state is UpdateUiState.Checking) {
                        null
                    } else {
                        { vm.checkUpdate(manual = true) }
                    },
                )
            }

            SettingsDivider()

            // 用户的网站（站点品牌叫「星屿」）
            SettingsRow(
                title = SITE_LABEL,
                onClick = { openUrl(context, SITE_URL) },
                trailing = {
                    Text(
                        text = SITE_HOST,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )

            SettingsDivider()
            // 申请 TMDB key 时承诺过要在应用里显示署名，这里就是那一处 —— 不得删除
            Text(
                text = "This product uses the TMDB API but is not endorsed or certified by TMDB.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = density.rowHorizontal, vertical = Space.md),
            )
        }

        Spacer(Modifier.height(Space.xl))
    }

    vm.confirming?.let { action ->
        AlertDialog(
            onDismissRequest = vm::dismissConfirm,
            title = { Text(action.title) },
            text = { Text(action.detail) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.dismissConfirm()
                        when (action) {
                            Confirmable.ClearLibrary -> vm.clearLibrary()
                            Confirmable.Logout -> {
                                vm.logout()
                                onLoggedOut()
                            }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.settings_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissConfirm) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/**
 * 主题三态选择器 —— 三个并排的选项（手机 / 太阳 / 月亮），照 NagoMusic 的 设置→外观 那套。
 *
 * 图标是手画的三个矢量（`res/drawable/ic_theme_*.xml`）：Material 核心图标里没有太阳月亮，
 * 而为了三个图标引 `material-icons-extended` 会把包撑大二十多 MB，不值。
 */
@Composable
private fun ThemeModeRow(current: ThemeMode, onPick: (ThemeMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.md, vertical = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        ThemeMode.entries.forEach { mode ->
            val selected = mode == current
            val containerColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = tween(Motion.normal),
                label = "themeModeContainer",
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(Motion.normal),
                label = "themeModeContent",
            )
            Surface(
                onClick = { onPick(mode) },
                shape = Radii.poster,
                color = containerColor,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = Space.sm),
                ) {
                    Icon(
                        painter = painterResource(mode.iconRes()),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                    )
                }
            }
        }
    }
}

private fun ThemeMode.iconRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.drawable.ic_theme_system
    ThemeMode.LIGHT -> R.drawable.ic_theme_light
    ThemeMode.DARK -> R.drawable.ic_theme_dark
}

/** 把分享文本放进剪贴板（用平台 API，不得使用已废弃的 Compose 剪贴板包装）。 */
internal fun copyToClipboard(context: Context, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText("Mooring 数据源", text))
}

/** 用系统浏览器 / 下载器打开一个 http(s) 链接。 */
private fun openUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** 用户站点（发版信息也放这儿：`mediadock/version.json`）。 */
private const val SITE_URL = "https://lovelev.eu.cc"
private const val SITE_LABEL = "星屿 · 我的网站"
private const val SITE_HOST = "lovelev.eu.cc"
