package com.lovelev.mediadock.data.prefs

import android.content.Context

enum class RefreshMatchingMode { AUTO, OFF }

enum class AudioChannelCap(val max: Int) {
    AUTO(Int.MAX_VALUE),
    SURROUND(6),
    STEREO(2),
}

enum class SubtitleSize(val scale: Float) {
    SMALL(0.8f),
    NORMAL(1f),
    LARGE(1.25f),
    HUGE(1.5f),
}

/** 列表密度：只影响行高与内边距，不影响字号。 */
enum class ListDensity { COMFORTABLE, COMPACT }

/** 播放画质档位。夸克 TV 接口按 resolution 参数返回对应码流。 */
enum class StreamQuality(val quarkResolution: String?) {
    AUTO(null),
    UHD4K("4k"),
    FHD1080("super"),
    HD720("high"),
    SD480("normal"),
}

/** 强调色主题。数据层只存选项，具体颜色由 ui/theme 决定。 */
enum class AccentChoice { LIME, NEUTRAL }

/**
 * 播放质量设置。用 SharedPreferences 是为了让 [PlaybackService] 能同步读取；
 * 设置变更在下一次播放/服务重建时生效。
 */
class PlaybackSettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("playback_settings", Context.MODE_PRIVATE)

    fun refreshMatching(): RefreshMatchingMode =
        parseRefreshMatching(prefs.getString(KEY_REFRESH, null))

    fun audioChannelCap(): AudioChannelCap =
        parseAudioChannelCap(prefs.getString(KEY_CHANNELS, null))

    fun setRefreshMatching(mode: RefreshMatchingMode) {
        prefs.edit().putString(KEY_REFRESH, mode.name).apply()
    }

    fun setAudioChannelCap(cap: AudioChannelCap) {
        prefs.edit().putString(KEY_CHANNELS, cap.name).apply()
    }

    fun subtitleSize(): SubtitleSize =
        parseSubtitleSize(prefs.getString(KEY_SUB_SIZE, null))

    fun setSubtitleSize(size: SubtitleSize) {
        prefs.edit().putString(KEY_SUB_SIZE, size.name).apply()
    }

    fun listDensity(): ListDensity =
        ListDensity.entries.firstOrNull { it.name == prefs.getString(KEY_DENSITY, null) }
            ?: ListDensity.COMFORTABLE

    fun setListDensity(density: ListDensity) {
        prefs.edit().putString(KEY_DENSITY, density.name).apply()
    }

    fun accentChoice(): AccentChoice =
        AccentChoice.entries.firstOrNull { it.name == prefs.getString(KEY_ACCENT, null) }
            ?: AccentChoice.LIME

    fun setAccentChoice(choice: AccentChoice) {
        prefs.edit().putString(KEY_ACCENT, choice.name).apply()
    }

    fun streamQuality(): StreamQuality =
        StreamQuality.entries.firstOrNull { it.name == prefs.getString(KEY_QUALITY, null) }
            ?: StreamQuality.AUTO

    fun setStreamQuality(quality: StreamQuality) {
        prefs.edit().putString(KEY_QUALITY, quality.name).apply()
    }

    /** 画面比例：0 适应 / 1 裁剪 / 2 拉伸，与 AspectRatioFrameLayout 的 RESIZE_MODE 顺序一致。 */
    fun aspectMode(): Int = prefs.getInt(KEY_ASPECT, 0).coerceIn(0, 2)

    fun setAspectMode(index: Int) {
        prefs.edit().putInt(KEY_ASPECT, index.coerceIn(0, 2)).apply()
    }

    private companion object {
        const val KEY_REFRESH = "refresh_matching"
        const val KEY_CHANNELS = "audio_channel_cap"
        const val KEY_SUB_SIZE = "subtitle_size"
        const val KEY_DENSITY = "list_density"
        const val KEY_ACCENT = "accent_choice"
        const val KEY_QUALITY = "stream_quality"
        const val KEY_ASPECT = "player_aspect"
    }
}

internal fun parseRefreshMatching(value: String?): RefreshMatchingMode =
    RefreshMatchingMode.entries.firstOrNull { it.name == value } ?: RefreshMatchingMode.AUTO

internal fun parseAudioChannelCap(value: String?): AudioChannelCap =
    AudioChannelCap.entries.firstOrNull { it.name == value } ?: AudioChannelCap.AUTO

internal fun parseSubtitleSize(value: String?): SubtitleSize =
    SubtitleSize.entries.firstOrNull { it.name == value } ?: SubtitleSize.NORMAL
