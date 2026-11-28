package com.lovelev.mediadock.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 不随主题变化的颜色：压在图片/视频上的文字、语义色、第三方品牌色。
 *
 * 这些值集中在这里的唯一原因是可审计——feature 代码里出现裸色值会被
 * `:app:designTokenCheck` 拦下。新增前先问：能不能用 `MaterialTheme.colorScheme`？
 */
internal object Overlay {
    /** 白色填充按钮上的深色文字（播放按钮）。 */
    val OnLightFill = Color(0xFF141414)

    /** 取不到海报主色时的页面底色：比纯黑轻，避免整页死黑。 */
    val PageToneFallback = Color(0xFF1B2126)

    /** 深色背景上的警示文字。 */
    val Notice = Color(0xFFFFB4AB)

    /** 深色背景上的危险/不支持标记。 */
    val DangerOnDark = Color(0xFFFF8A80)

    /** 收藏的红心：主流应用都用红色，不跟强调色走。 */
    val Like = Color(0xFFE0245E)

    /** 正向标记（如「已匹配」）。 */
    val Success = Color(0xFF2BB24C)
}
