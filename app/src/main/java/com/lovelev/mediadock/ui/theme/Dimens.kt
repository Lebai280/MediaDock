package com.lovelev.mediadock.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 间距与圆角刻度。
 *
 * 页面里只用这几档，避免 4/6/8/10/12/14 混着写——刻度一多，改版时就得逐处找。
 * 新组件一律走这里；旧页面随改随换。
 */
internal object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
}

internal object Radii {
    val poster = RoundedCornerShape(14.dp)
    val card = RoundedCornerShape(20.dp)
    val pill = RoundedCornerShape(50)
}

/** 动效时长（毫秒）。全应用只用这几档，避免每个页面各配一套节奏。 */
internal object Motion {
    const val fast = 120
    const val normal = 180
    const val slow = 240
    const val long = 320
}

/** 列表密度：只改行高与内边距，不改字号。 */
internal enum class AppDensity(val rowVertical: Dp, val rowHorizontal: Dp) {
    COMFORTABLE(14.dp, 16.dp),
    COMPACT(9.dp, 14.dp),
}

internal val LocalAppDensity = staticCompositionLocalOf { AppDensity.COMFORTABLE }

/** 密度切换入口；由 MainActivity 提供，设置页调用。 */
internal val LocalDensitySetter = staticCompositionLocalOf<((AppDensity) -> Unit)?> { null }
