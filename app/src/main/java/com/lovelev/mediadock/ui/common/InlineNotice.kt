package com.lovelev.mediadock.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lovelev.mediadock.ui.theme.Space

/**
 * 行内提示条：放在内容上方，不打断操作。
 *
 * 三档语气：信息 / 警告 / 错误。可带一个动作（重试、重新登录），
 * 不允许只报错不给出口。
 */
internal enum class NoticeTone { INFO, WARN, ERROR }

@Composable
internal fun InlineNotice(
    text: String,
    modifier: Modifier = Modifier,
    tone: NoticeTone = NoticeTone.INFO,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val tint = when (tone) {
        NoticeTone.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
        NoticeTone.WARN -> MaterialTheme.colorScheme.tertiary
        NoticeTone.ERROR -> MaterialTheme.colorScheme.error
    }
    val icon = when (tone) {
        NoticeTone.INFO -> Icons.Filled.Info
        NoticeTone.WARN -> Icons.Filled.WarningAmber
        NoticeTone.ERROR -> Icons.Filled.WarningAmber
    }
    Surface(
        color = tint.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = Space.md, end = Space.xs, top = Space.sm, bottom = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = tint,
                modifier = Modifier.weight(1f),
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

/** 重试类提示的快捷写法：错误文案 + 「重试」。 */
@Composable
internal fun RetryNotice(
    text: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InlineNotice(
        text = text,
        tone = NoticeTone.ERROR,
        actionLabel = androidx.compose.ui.res.stringResource(com.lovelev.mediadock.R.string.action_retry),
        onAction = onRetry,
        modifier = modifier,
    )
}
