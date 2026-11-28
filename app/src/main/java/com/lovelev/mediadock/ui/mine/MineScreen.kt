package com.lovelev.mediadock.ui.mine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lovelev.mediadock.R
import com.lovelev.mediadock.data.repo.DetailFillState
import com.lovelev.mediadock.data.repo.ScanState
import com.lovelev.mediadock.data.repo.ScrapeState
import com.lovelev.mediadock.ui.common.PageHeader
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.SettingsRow
import com.lovelev.mediadock.ui.common.SettingsSection
import com.lovelev.mediadock.ui.library.LibraryViewModel
import com.lovelev.mediadock.ui.theme.Space

/**
 * 「我的」页：资源库 / 媒体库 / 应用三组。
 *
 * 分组用共享的 [SettingsSection]（标题 + 行 + 分隔线），不再每组包一张描边卡片；
 * 导航行带 chevron，扫描/刮削/补齐这类动作行不带——免得看成「还有下一页」。
 */
@Composable
fun MineScreen(
    vm: LibraryViewModel,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenBrowse: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenGallery: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scan by vm.scan.collectAsState()
    val scrape by vm.scrape.collectAsState()
    val fill by vm.fill.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.xxl),
    ) {
        PageHeader(title = stringResource(R.string.mine_title))

        SettingsSection(stringResource(R.string.mine_section_library)) {
            SettingsRow(
                leading = Icons.Filled.Favorite,
                title = stringResource(R.string.mine_favorites),
                onClick = onOpenFavorites,
            )
            SettingsDivider()
            SettingsRow(
                leading = Icons.Filled.DateRange,
                title = stringResource(R.string.mine_history),
                onClick = onOpenHistory,
            )
            SettingsDivider()
            SettingsRow(
                leading = Icons.Filled.Bookmark,
                title = stringResource(R.string.mine_playlists),
                onClick = onOpenPlaylists,
            )
            SettingsDivider()
            SettingsRow(
                leading = Icons.AutoMirrored.Filled.List,
                title = stringResource(R.string.mine_browse),
                onClick = onOpenBrowse,
            )
        }

        SettingsSection(stringResource(R.string.mine_section_media)) {
            SettingsRow(
                leading = Icons.Filled.Refresh,
                title = if (scan is ScanState.Running) {
                    stringResource(R.string.mine_cancel_scan)
                } else {
                    stringResource(R.string.mine_scan)
                },
                subtitle = when (val s = scan) {
                    is ScanState.Running -> "已扫 ${s.directories} 个目录 · ${s.files} 个视频"
                    is ScanState.Done -> "共 ${s.files} 个视频" + if (s.truncated) "（达到上限）" else ""
                    is ScanState.Failed -> s.message
                    ScanState.Idle -> null
                },
                onClick = vm::toggleScan,
                showChevron = false,
            )
            SettingsDivider()
            SettingsRow(
                leading = Icons.Filled.Star,
                title = if (scrape is ScrapeState.Running) {
                    stringResource(R.string.mine_cancel_scrape)
                } else {
                    stringResource(R.string.mine_scrape)
                },
                subtitle = when (val s = scrape) {
                    is ScrapeState.Running -> "${s.done}/${s.total}"
                    is ScrapeState.Done -> "匹配 ${s.matched} 条 · ${s.failed} 条没匹配上"
                    is ScrapeState.Failed -> s.message
                    ScrapeState.Idle -> null
                },
                onClick = vm::toggleScrape,
                showChevron = false,
            )
            SettingsDivider()
            SettingsRow(
                leading = Icons.Filled.Build,
                title = if (fill is DetailFillState.Running) {
                    "取消补齐（${(fill as DetailFillState.Running).done}/${(fill as DetailFillState.Running).total}）"
                } else {
                    stringResource(R.string.mine_fill_details)
                },
                subtitle = when (val s = fill) {
                    is DetailFillState.Running -> "正在拉类型、国家、演职人员"
                    is DetailFillState.Done -> "本次补齐 ${s.filled} 条" + if (s.failed > 0) " · ${s.failed} 条失败" else ""
                    is DetailFillState.Failed -> s.message
                    DetailFillState.Idle -> null
                },
                onClick = vm::toggleFillDetails,
                showChevron = false,
            )
        }

        SettingsSection(stringResource(R.string.mine_section_app)) {
            SettingsRow(
                leading = Icons.Filled.Settings,
                title = stringResource(R.string.mine_settings),
                onClick = onOpenSettings,
            )
            SettingsDivider()
            SettingsRow(
                leading = Icons.Filled.Info,
                title = stringResource(R.string.mine_logs),
                onClick = onOpenLogs,
            )
            if (com.lovelev.mediadock.BuildConfig.DEBUG) {
                SettingsDivider()
                SettingsRow(
                    leading = Icons.Filled.Build,
                    title = stringResource(R.string.mine_gallery),
                    onClick = onOpenGallery,
                )
            }
        }

        Spacer(Modifier.height(Space.xl))
    }
}
