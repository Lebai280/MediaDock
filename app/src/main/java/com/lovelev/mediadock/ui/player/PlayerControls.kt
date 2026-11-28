package com.lovelev.mediadock.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import com.lovelev.mediadock.R
import com.lovelev.mediadock.data.log.AppLog
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.formatClock
import com.lovelev.mediadock.ui.theme.tabularNumbers
import java.util.Locale

/**
 * 自绘控件。
 *
 * 布局照主流播放器：**顶部** 返回 / 标题 / 右上角「⋯」菜单（字幕、详细信息、截图）；
 * **中间** 大播放键；**底部** 细进度条 + 左右时间，**右下角** 倍速。
 */
@Composable
internal fun PlayerControls(
    controller: MediaController,
    tracks: Tracks?,
    title: String,
    path: String,
    position: Long,
    duration: Long,
    playing: Boolean,
    quality: com.lovelev.mediadock.data.prefs.StreamQuality,
    onQuality: (com.lovelev.mediadock.data.prefs.StreamQuality) -> Unit,
    qualitySupported: Boolean,
    qualityFallback: Boolean,
    resizeIndex: Int,
    onResizeSelect: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onInfo: () -> Unit,
    onDiagnostics: () -> Unit,
    onEnterPip: () -> Unit,
    onScreenshot: () -> Unit,
    onLoadLocalSubtitle: () -> Unit,
    onSearchSubtitles: () -> Unit,
    onBack: () -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }
    var menuPage by remember { mutableStateOf(MenuPage.ROOT) }
    var speedExpanded by remember { mutableStateOf(false) }
    var speed by remember(controller) { mutableStateOf(controller.playbackParameters.speed) }

    val resizeLabels = listOf(
        stringResource(R.string.resize_fit),
        stringResource(R.string.resize_zoom),
        stringResource(R.string.resize_fill),
    )

    val textGroups = remember(tracks) {
        tracks?.groups?.filter { it.type == C.TRACK_TYPE_TEXT }.orEmpty()
    }
    val subtitlesOn = tracks?.groups?.any { it.type == C.TRACK_TYPE_TEXT && it.isSelected } == true

    // 音轨。用户的片子里有「国粤日三音轨」这种，不给他入口就只能听播放器自己挑的那条。
    val audioGroups = remember(tracks) {
        tracks?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO }.orEmpty()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // ---- 顶/底各一条渐变压暗 ----
        // 控件文字是白色的，压在**亮画面**上会直接消失（实测放到「秒速五厘米」的白底标题卡时，
        // 返回箭头和标题完全看不见）。这两条只压在顶栏和底栏范围内，画面中间不受影响。
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(96.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(124.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.70f)),
                    ),
                ),
        )

        // ---- 顶部：返回 / 标题 / ⋯ ----
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.32f)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = Color.White,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )

            Box {
                IconButton(
                    onClick = {
                        menuPage = MenuPage.ROOT
                        moreExpanded = true
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.32f)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = stringResource(R.string.action_more),
                        tint = Color.White,
                    )
                }
                // 更多：单个菜单按页切换（画面 / 字幕与音轨 / 工具），不再叠多个 Popup
                DropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.widthIn(min = 220.dp, max = 280.dp),
                ) {
                    when (menuPage) {
                        MenuPage.ROOT -> {
                            MenuGroupLabel(stringResource(R.string.player_menu_group_picture))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (qualitySupported) {
                                            stringResource(R.string.player_quality) + "：" + qualityLabel(quality)
                                        } else {
                                            stringResource(R.string.player_quality_unsupported)
                                        },
                                    )
                                },
                                enabled = qualitySupported,
                                leadingIcon = {
                                    Icon(Icons.Filled.Tune, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { menuPage = MenuPage.QUALITY },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.player_aspect) + "：" +
                                            resizeLabels[resizeIndex],
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.CropFree, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { menuPage = MenuPage.RESIZE },
                            )
                            HorizontalDivider()
                            MenuGroupLabel(stringResource(R.string.player_menu_group_tracks))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (subtitlesOn) {
                                            stringResource(R.string.player_subtitle_on)
                                        } else {
                                            stringResource(R.string.settings_section_subtitle)
                                        },
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Subtitles, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { menuPage = MenuPage.SUBTITLE },
                            )
                            if (audioGroups.size > 1) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.player_audio)) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Audiotrack, null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    onClick = { menuPage = MenuPage.AUDIO },
                                )
                            }
                            HorizontalDivider()
                            MenuGroupLabel(stringResource(R.string.player_menu_group_tools))
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.player_pip)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.PictureInPicture,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { moreExpanded = false; onEnterPip() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.player_info)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { moreExpanded = false; onInfo() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.player_diagnostics)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Monitor, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { moreExpanded = false; onDiagnostics() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.player_screenshot)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = { moreExpanded = false; onScreenshot() },
                            )
                        }

                        MenuPage.QUALITY -> {
                            MenuBackItem(stringResource(R.string.player_quality)) {
                                menuPage = MenuPage.ROOT
                            }
                            if (qualityFallback) {
                                Text(
                                    text = stringResource(R.string.player_quality_fallback),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                            com.lovelev.mediadock.data.prefs.StreamQuality.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(qualityLabel(option)) },
                                    leadingIcon = CheckIcon(option == quality, reserved = true),
                                    onClick = {
                                        onQuality(option)
                                        moreExpanded = false
                                    },
                                )
                            }
                        }

                        MenuPage.RESIZE -> {
                            MenuBackItem(stringResource(R.string.player_aspect)) {
                                menuPage = MenuPage.ROOT
                            }
                            resizeLabels.forEachIndexed { index, label ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    leadingIcon = CheckIcon(index == resizeIndex, reserved = true),
                                    onClick = {
                                        onResizeSelect(index)
                                        moreExpanded = false
                                    },
                                )
                            }
                        }

                        MenuPage.AUDIO -> {
                            MenuBackItem(stringResource(R.string.player_audio)) {
                                menuPage = MenuPage.ROOT
                            }
                            audioGroups.forEachIndexed { index, group ->
                                val supported = group.isSupported
                                val base = audioTrackLabel(group.getTrackFormat(0), index)
                                val label = if (supported) {
                                    base
                                } else {
                                    stringResource(R.string.player_track_no_decoder, base)
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            color = if (supported) {
                                                Color.Unspecified
                                            } else {
                                                MaterialTheme.colorScheme.error
                                            },
                                        )
                                    },
                                    leadingIcon = CheckIcon(group.isSelected, reserved = true),
                                    onClick = {
                                        AppLog.d("player", "audio -> $label (supported=$supported)")
                                        controller.trackSelectionParameters = controller.trackSelectionParameters
                                            .buildUpon()
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                                            .build()
                                        moreExpanded = false
                                    },
                                )
                            }
                        }

                        MenuPage.SUBTITLE -> {
                            MenuBackItem(stringResource(R.string.settings_section_subtitle)) {
                                menuPage = MenuPage.ROOT
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.player_subtitle_off)) },
                                leadingIcon = CheckIcon(!subtitlesOn, reserved = true),
                                onClick = {
                                    AppLog.d("player", "subtitle -> off")
                                    controller.trackSelectionParameters = controller.trackSelectionParameters
                                        .buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                                    moreExpanded = false
                                },
                            )
                            textGroups.forEach { group ->
                                val format = group.getTrackFormat(0)
                                val label = format.label
                                    ?: format.language?.let { Locale.forLanguageTag(it).displayLanguage }
                                    ?: stringResource(R.string.player_subtitle_track)
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    leadingIcon = CheckIcon(group.isSelected, reserved = true),
                                    onClick = {
                                        AppLog.d("player", "subtitle -> $label")
                                        controller.trackSelectionParameters = controller.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                                            .build()
                                        moreExpanded = false
                                    },
                                )
                            }
                            if (textGroups.isNotEmpty()) HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.player_subtitle_local)) },
                                onClick = { moreExpanded = false; onLoadLocalSubtitle() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.player_subtitle_search)) },
                                onClick = { moreExpanded = false; onSearchSubtitles() },
                            )
                        }
                    }
                }
            }
        }

        // ---- 底部：进度条 + YouTube 式控件排 ----
        // 播放/暂停、上一集、下一集成一组放在左下角，时间紧跟其后（用户指定仿 YouTube）；
        // 画面中央不再放大播放键 —— 点画面本身就能显隐控件。
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        ) {
            ThinSeekBar(
                position = position,
                duration = duration,
                onSeek = onSeek,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = {
                        AppLog.d("player", "play/pause tapped (isPlaying=${controller.isPlaying})")
                        if (controller.isPlaying) controller.pause() else controller.play()
                    },
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) {
                                stringResource(R.string.player_pause)
                            } else {
                                stringResource(R.string.action_play)
                            },
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))

                val hasPrev = controller.hasPreviousMediaItem()
                BarIconButton(
                    onClick = {
                        AppLog.d("player", "previous tapped")
                        controller.seekToPreviousMediaItem()
                    },
                    enabled = hasPrev,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_skip_previous),
                        contentDescription = stringResource(R.string.player_previous),
                        tint = Color.White.copy(alpha = if (hasPrev) 1f else 0.3f),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))

                val hasNext = controller.hasNextMediaItem()
                BarIconButton(
                    onClick = {
                        AppLog.d("player", "next tapped")
                        controller.seekToNextMediaItem()
                    },
                    enabled = hasNext,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_skip_next),
                        contentDescription = stringResource(R.string.player_next),
                        tint = Color.White.copy(alpha = if (hasNext) 1f else 0.3f),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))

                // 时长还没读出来（刚起播那一两秒）显示 --:-- ，不得显示 00:00，避免误判为空片
                Text(
                    text = "${formatClock(position)} / " +
                        if (duration > 0L) formatClock(duration) else "--:--",
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                )
                Spacer(Modifier.weight(1f))

                Box {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.35f)) {
                        TextButton(
                            onClick = {
                                AppLog.d("player", "speed tapped")
                                speedExpanded = true
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp),
                        ) {
                            Text(
                                text = speedLabel(speed),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            )
                        }
                    }
                    DropdownMenu(expanded = speedExpanded, onDismissRequest = { speedExpanded = false }) {
                        SPEEDS.forEach { value ->
                            DropdownMenuItem(
                                text = { Text(speedLabel(value)) },
                                leadingIcon = CheckIcon(value == speed),
                                onClick = {
                                    AppLog.d("player", "speed -> $value")
                                    controller.setPlaybackSpeed(value)
                                    speed = value
                                    speedExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** YouTube 风格的半透明圆形底按钮。 */
@Composable
private fun BarIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "barIconScale",
    )
    val tick = rememberHapticTick()
    IconButton(
        onClick = {
            if (enabled) tick()
            onClick()
        },
        enabled = enabled,
        interactionSource = interaction,
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f)),
    ) {
        content()
    }
}

@Composable
private fun MenuBackItem(label: String, onBack: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        onClick = onBack,
    )
    HorizontalDivider()
}

/** 「更多」菜单的当前页；子页在原菜单内切换，避免叠 Popup 导致点开即关。 */
private enum class MenuPage { ROOT, QUALITY, RESIZE, AUDIO, SUBTITLE }

@Composable
private fun MenuGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** 选中态统一用勾选图标；[reserved] 时未选中也留同宽占位，避免文字左右跳。 */
private fun CheckIcon(selected: Boolean, reserved: Boolean = false): (@Composable () -> Unit)? = when {
    selected -> {
        {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
    reserved -> {
        { Spacer(Modifier.size(24.dp)) }
    }
    else -> null
}

@Composable
private fun qualityLabel(quality: com.lovelev.mediadock.data.prefs.StreamQuality): String =
    when (quality) {
        com.lovelev.mediadock.data.prefs.StreamQuality.AUTO ->
            androidx.compose.ui.res.stringResource(com.lovelev.mediadock.R.string.quality_auto)
        com.lovelev.mediadock.data.prefs.StreamQuality.UHD4K ->
            androidx.compose.ui.res.stringResource(com.lovelev.mediadock.R.string.quality_4k)
        com.lovelev.mediadock.data.prefs.StreamQuality.FHD1080 ->
            androidx.compose.ui.res.stringResource(com.lovelev.mediadock.R.string.quality_1080)
        com.lovelev.mediadock.data.prefs.StreamQuality.HD720 ->
            androidx.compose.ui.res.stringResource(com.lovelev.mediadock.R.string.quality_720)
        com.lovelev.mediadock.data.prefs.StreamQuality.SD480 ->
            androidx.compose.ui.res.stringResource(com.lovelev.mediadock.R.string.quality_480)
    }
