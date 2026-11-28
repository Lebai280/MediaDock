package com.lovelev.mediadock.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.R
import com.lovelev.mediadock.ui.common.EmptyState
import com.lovelev.mediadock.ui.common.IconAction
import com.lovelev.mediadock.ui.common.PageHeader
import com.lovelev.mediadock.ui.common.PageTopBar
import com.lovelev.mediadock.ui.common.PosterTile
import com.lovelev.mediadock.ui.common.SectionHeader
import com.lovelev.mediadock.ui.common.SettingsChoiceRow
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.SettingsRow
import com.lovelev.mediadock.ui.common.SettingsSection
import com.lovelev.mediadock.ui.common.SettingsSwitchRow
import com.lovelev.mediadock.ui.theme.MediaDockTheme
import com.lovelev.mediadock.ui.theme.Space

/**
 * 设计层预览：改组件样式时在这里一眼看全，不必装机。
 * 预览里不加载网络图（posterModel = null），占位样式才是组件自己的责任。
 */
@Preview(name = "组件汇总 · 浅色", showBackground = true, widthDp = 380)
@Composable
private fun GalleryLight() {
    MediaDockTheme(darkTheme = false) { PreviewBody() }
}

@Preview(name = "组件汇总 · 深色", showBackground = true, widthDp = 380)
@Composable
private fun GalleryDark() {
    MediaDockTheme(darkTheme = true) { PreviewBody() }
}

@Composable
private fun PreviewBody() {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            PageHeader(title = "媒体库", subtitle = "共 128 部")
            SectionHeader(
                title = "随机推荐",
                actionLabel = "换一批",
                onAction = {},
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterTile(
                    title = "一部没有封面、片名还挺长的影片",
                    posterModel = null,
                    onClick = {},
                    modifier = Modifier.width(104.dp),
                )
                PosterTile(
                    title = "有进度的剧集",
                    posterModel = null,
                    badge = "12 集",
                    progress = 0.55f,
                    onClick = {},
                    modifier = Modifier.width(104.dp),
                )
                PosterTile(
                    title = "电影",
                    posterModel = null,
                    progress = 0.9f,
                    onClick = {},
                    modifier = Modifier.width(104.dp),
                )
            }
            Spacer(Modifier.height(Space.sm))
            EmptyState(
                icon = Icons.Filled.VideoLibrary,
                label = "媒体库为空",
                action = { Button(onClick = {}) { androidx.compose.material3.Text("扫描媒体库") } },
            )

            PageTopBar(
                title = stringResource(R.string.settings_title),
                backLabel = stringResource(R.string.action_back),
                onBack = {},
            ) {
                IconAction(
                    icon = Icons.Filled.Add,
                    label = stringResource(R.string.action_add),
                    onClick = {},
                )
            }

            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                SettingsRow(
                    leading = Icons.Filled.Settings,
                    title = stringResource(R.string.settings_density),
                    subtitle = stringResource(R.string.settings_density_comfortable),
                    onClick = {},
                )
                SettingsDivider()
                SettingsChoiceRow(
                    label = stringResource(R.string.settings_accent),
                    options = listOf(
                        stringResource(R.string.settings_accent_lime),
                        stringResource(R.string.settings_accent_neutral),
                    ),
                    selectedIndex = 0,
                    onSelect = {},
                )
                SettingsDivider()
                SettingsSwitchRow(
                    label = stringResource(R.string.settings_scan_media_store),
                    checked = true,
                    onCheckedChange = {},
                )
            }
        }
    }
}
