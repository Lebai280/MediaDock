package com.lovelev.mediadock.ui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.R
import com.lovelev.mediadock.data.prefs.ListDensity
import com.lovelev.mediadock.ui.common.EmptyState
import com.lovelev.mediadock.ui.common.IconAction
import com.lovelev.mediadock.ui.common.InlineNotice
import com.lovelev.mediadock.ui.common.NoticeTone
import com.lovelev.mediadock.ui.common.PageHeader
import com.lovelev.mediadock.ui.common.PageTopBar
import com.lovelev.mediadock.ui.common.PosterTile
import com.lovelev.mediadock.ui.common.SectionHeader
import com.lovelev.mediadock.ui.common.SettingsChoiceRow
import com.lovelev.mediadock.ui.common.SettingsDivider
import com.lovelev.mediadock.ui.common.SettingsRow
import com.lovelev.mediadock.ui.common.SettingsSection
import com.lovelev.mediadock.ui.common.SettingsSwitchRow
import com.lovelev.mediadock.ui.common.StateKind
import com.lovelev.mediadock.ui.common.StateView
import com.lovelev.mediadock.ui.theme.AppDensity
import com.lovelev.mediadock.ui.theme.LocalAppDensity
import com.lovelev.mediadock.ui.theme.LocalDensitySetter
import com.lovelev.mediadock.ui.theme.Space

/**
 * 组件画廊（debug 专用）：在真机上逐个看组件的各种状态。
 *
 * 与 `@Preview` 互补——预览看排版，这里看真实字体缩放、深色模式与触感。
 * 不在 release 里注册路由，也不放进用户能看到的入口。
 */
@Composable
fun UiGalleryScreen(onBack: () -> Unit) {
    val density = LocalAppDensity.current
    val setter = LocalDensitySetter.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            }
            Text("组件画廊", style = MaterialTheme.typography.titleLarge)
        }

        PageHeader(title = "页面大标题", subtitle = "副标题只写事实")

        SectionHeader(title = "小节标题", count = 12, actionLabel = "动作", onAction = {})

        Text("海报", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PosterTile(
                title = "无封面长标题占位，两行封顶",
                posterModel = null,
                onClick = {},
                modifier = Modifier.width(104.dp),
            )
            PosterTile(
                title = "带进度",
                posterModel = null,
                badge = "12 集",
                progress = 0.4f,
                onClick = {},
                modifier = Modifier.width(104.dp),
            )
        }

        Text("状态", style = MaterialTheme.typography.labelMedium)
        Box(Modifier.fillMaxWidth().height(240.dp)) {
            StateView(kind = StateKind.EMPTY, title = "空状态", actionLabel = "下一步", onAction = {})
        }
        Box(Modifier.fillMaxWidth().height(240.dp)) {
            StateView(kind = StateKind.ERROR, title = "加载失败", actionLabel = "重试", onAction = {})
        }
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            StateView(kind = StateKind.LOADING, title = "正在加载")
        }

        Text("提示条", style = MaterialTheme.typography.labelMedium)
        InlineNotice(text = "信息提示", tone = NoticeTone.INFO)
        InlineNotice(text = "扫描达到上限", tone = NoticeTone.WARN)
        InlineNotice(text = "连接失败", tone = NoticeTone.ERROR, actionLabel = "重试", onAction = {})

        Text("空状态（旧签名）", style = MaterialTheme.typography.labelMedium)
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            EmptyState(icon = Icons.Filled.VideoLibrary, label = "媒体库为空")
        }

        Text("列表密度", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Button(
                onClick = { setter?.invoke(AppDensity.COMFORTABLE) },
            ) { Text("舒适") }
            androidx.compose.material3.Button(
                onClick = { setter?.invoke(AppDensity.COMPACT) },
            ) { Text("紧凑") }
        }
        Text(
            text = "当前：${if (density == AppDensity.COMPACT) "紧凑" else "舒适"}（${ListDensity.entries.size} 档）",
            style = MaterialTheme.typography.bodySmall,
        )

        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.labelMedium)
        PageTopBar(
            title = stringResource(R.string.settings_title),
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        ) {
            IconAction(
                icon = Icons.Filled.Add,
                label = stringResource(R.string.action_add),
                onClick = {},
            )
        }
        var choice by remember { mutableStateOf(0) }
        var switchOn by remember { mutableStateOf(true) }
        SettingsSection(stringResource(R.string.settings_section_appearance)) {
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
                selectedIndex = choice,
                onSelect = { choice = it },
            )
            SettingsDivider()
            SettingsSwitchRow(
                label = stringResource(R.string.settings_scan_media_store),
                checked = switchOn,
                onCheckedChange = { switchOn = it },
            )
        }

        Box(Modifier.height(Space.xxl))
    }
}
