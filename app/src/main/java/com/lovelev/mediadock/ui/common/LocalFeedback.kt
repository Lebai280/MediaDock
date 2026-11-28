package com.lovelev.mediadock.ui.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.compositionLocalOf

/**
 * 全局提示宿主。由 MainActivity 的 Scaffold 提供；页面里拿它发「已删除 / 撤销 / 重试」。
 *
 * 为 null 表示当前不在宿主里（预览、独立调试页）——调用方静默跳过，不要崩。
 */
val LocalSnackbarHost = compositionLocalOf<SnackbarHostState?> { null }

/** 发一条可撤销的提示，返回用户是否点了「撤销」。 */
suspend fun SnackbarHostState.showUndo(
    message: String,
    actionLabel: String = "撤销",
): Boolean = showSnackbar(
    message = message,
    actionLabel = actionLabel,
    duration = SnackbarDuration.Short,
) == SnackbarResult.ActionPerformed
