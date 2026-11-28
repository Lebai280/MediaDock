package com.lovelev.mediadock.ui.theme

import androidx.compose.ui.text.TextStyle

/**
 * 等宽数位：片长、集数、评分这类会变的数字用 tnum，
 * 免得 `1:02:33` → `1:12:33` 时整行左右抖。
 */
internal fun TextStyle.tabularNumbers(): TextStyle =
    copy(fontFeatureSettings = "tnum")
