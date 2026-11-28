package com.lovelev.mediadock.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 空状态：淡图标 + 最短标签，不写解释性文案。
 * 有下一步动作时由调用方自己排按钮，这里只负责视觉锚点。
 *
 * 实现在 [StateView] 里统一；这里保留原签名，避免逐页改调用点。
 */
@Composable
internal fun EmptyState(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    StateView(
        kind = StateKind.EMPTY,
        title = label,
        icon = icon,
        modifier = modifier,
        action = action,
    )
}
