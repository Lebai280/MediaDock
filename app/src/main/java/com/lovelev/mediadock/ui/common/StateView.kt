package com.lovelev.mediadock.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.ui.theme.Space

/**
 * 页面级状态：加载 / 空 / 错误 / 离线。
 *
 * 这四种状态以前散落在各页面里各写一遍，样式和出口都不一致。
 * 现在统一成一套：图标圆底 + 一句话 + 可选的下一步按钮。
 * 原则：每个状态都要有出口（重试 / 返回 / 去别处），不给死路。
 */
internal enum class StateKind { LOADING, EMPTY, ERROR, OFFLINE }

@Composable
internal fun StateView(
    kind: StateKind,
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val tint = when (kind) {
        StateKind.ERROR -> MaterialTheme.colorScheme.error
        StateKind.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val defaultIcon = when (kind) {
        StateKind.LOADING -> null
        StateKind.EMPTY -> Icons.Filled.Inbox
        StateKind.ERROR -> Icons.Filled.ErrorOutline
        StateKind.OFFLINE -> Icons.Filled.CloudOff
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 36.dp),
        ) {
            if (kind == StateKind.LOADING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(36.dp),
                    strokeWidth = 3.dp,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .background(tint.copy(alpha = 0.10f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon ?: defaultIcon!!,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            Spacer(Modifier.height(Space.lg))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (!detail.isNullOrBlank()) {
                Spacer(Modifier.height(Space.sm))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (action != null) {
                Spacer(Modifier.height(Space.xl))
                action()
            } else if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(Space.xl))
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
