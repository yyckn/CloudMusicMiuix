package com.hypermusic.miuix.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.hypermusic.miuix.R

object ThemeSettings {
    // Existing color IDs 0..15 stay unchanged; the new option is inserted only in the menu.
    const val SOURCE_ACCENT_INDEX = 16
    private const val PREFS_NAME = "theme_settings"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_GAUSSIAN_BLUR = "gaussian_blur_enabled"
    private const val KEY_FLOATING_BAR_ALIGNMENT = "floating_bar_alignment"
    private const val KEY_AUTO_COLLAPSE_FLOATING_PLAYER = "auto_collapse_floating_player"
    private const val KEY_LIQUID_GLASS_EFFECT = "liquid_glass_effect"
    private const val KEY_DEFAULT_HOME_PAGE = "default_home_page"
    private const val KEY_CONTROL_STYLE = "control_style"
    private const val KEY_NAVIGATION_BAR_STYLE = "navigation_bar_style"
    private const val KEY_GLASS_RAIL_EXPANDED = "glass_rail_expanded"
    private const val KEY_BACKGROUND_PHOTO = "background_photo_enabled"
    private const val KEY_BACKGROUND_TRANSPARENCY = "background_transparency"
    private const val KEY_BACKGROUND_BLUR = "background_blur"
    private const val KEY_FOLLOW_MONET = "follow_monet"
    private const val KEY_LYRIC_FONT_SIZE = "lyric_font_size"
    private const val KEY_LYRIC_TRANSLATION_RATIO = "lyric_translation_ratio"
    private const val KEY_USE_ROUND_COVER = "use_round_cover"
    private const val KEY_COVER_ROTATION = "cover_rotation"
    private const val KEY_VINYL_SWIPE_ACTION = "vinyl_swipe_action"
    private const val KEY_SMALL_SCREEN_COVER_STYLE = "small_screen_cover_style"
    private const val KEY_LARGE_SCREEN_COVER_STYLE = "large_screen_cover_style"
    private const val DEFAULT_LARGE_SCREEN_COVER_STYLE = 0
    private const val KEY_LARGE_SCREEN_CAR_LAYOUT = "large_screen_car_layout"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    private const val KEY_PLAYER_IMMERSIVE_MODE = "player_immersive_mode"
    private const val KEY_WORD_BY_WORD_LYRICS = "word_by_word_lyrics"
    private const val KEY_SHOW_CAST_BUTTON = "show_cast_button"
    private const val KEY_SHOW_QUALITY = "show_quality"
    private const val KEY_PLAYER_COLOR_SCHEME = "player_color_scheme"
    private const val KEY_FADE_ENABLED = "fade_enabled"
    private const val KEY_LYRIC_SOURCE = "lyric_source_preference"
    private const val KEY_AUTO_UPGRADE_LYRICS = "auto_upgrade_lyrics"
    private const val KEY_SHOW_JAPANESE_ROMAJI = "show_japanese_romaji"

    // 0 = 浅色模式, 1 = 深色模式, 2 = 跟随系统
    var themeModeIndex by mutableIntStateOf(2)
        private set

    var gaussianBlurEnabled by mutableStateOf(true)
        private set

    // 悬浮导航栏对齐方向: 0=居左, 1=居中, 2=居右
    var floatingBarAlignmentIndex by mutableIntStateOf(1)
        private set
    var floatingBarAlignmentRevision by mutableIntStateOf(0)
        private set
    var autoCollapseFloatingPlayer by mutableStateOf(false)
        private set

    // 液态玻璃效果: 0=通透(0.4), 1=中等(0.6), 2=厚重(0.8)
    var liquidGlassEffectIndex by mutableIntStateOf(1)
        private set

    val liquidGlassAlpha: Float
        get() = when (liquidGlassEffectIndex) {
            1 -> 0.6f
            2 -> 0.8f
            else -> 0.4f
        }

    var accentIndex by mutableIntStateOf(0)
        private set
    var paletteStyleIndex by mutableIntStateOf(4)
        private set
    var colorSpecIndex by mutableIntStateOf(1)
        private set
    // 0=推荐，1=收藏；只在启动时选择默认页面。
    var defaultHomePageIndex by mutableIntStateOf(0)
        private set

    // 0=柔光玻璃，1=高斯模糊；默认使用柔光玻璃。
    var controlStyleIndex by mutableIntStateOf(0)
        private set
    val useSoftGlass: Boolean get() = controlStyleIndex == 0
    // 0=柔光玻璃，1=液态玻璃；只适用于底部导航栏和迷你播放条。
    var navigationBarStyleIndex by mutableIntStateOf(0)
        private set
    val useSoftGlassBottomBar: Boolean get() = useSoftGlass && navigationBarStyleIndex == 0
    var glassRailExpanded = true
        private set

    var backgroundPhotoEnabled by mutableStateOf(false)
        private set
    var backgroundPhotoRevision by mutableIntStateOf(0)
        private set
    var backgroundTransparency by mutableIntStateOf(DefaultBackgroundTransparency)
        private set
    var backgroundBlur by mutableIntStateOf(DefaultBackgroundBlur)
        private set

    var predictiveBackEnabled by mutableStateOf(true)
        private set
    var pageScale by mutableStateOf(1f)
        private set

    // 跟随系统莫奈取色
    var followMonet by mutableStateOf(true)
        private set

    var lyricFontSize by mutableIntStateOf(32)
        private set

    // 翻译歌词倍率 (0.5-1.0)，默认0.6
    var lyricTranslationRatio by mutableIntStateOf(60) // 存储为百分比，60表示0.6
        private set

    // 逐字歌词：有 YRC 时显示逐字扫光，并同步给词幕
    var wordByWordLyrics by mutableStateOf(true)
        private set

    // 歌词来源偏好: 0=智能选择, 1=优先网易云音乐, 2=优先QQ音乐, 3=优先酷狗音乐
    var lyricSourcePreferenceIndex by mutableIntStateOf(0)
        private set

    // 当前歌词非逐字时，尝试从其他平台获取逐字歌词覆盖
    var autoUpgradeLyrics by mutableStateOf(true)
        private set

    // 日语歌曲显示罗马音（由网易云提供）
    var showJapaneseRomaji by mutableStateOf(true)
        private set


    // 是否使用圆形封面
    var useRoundCover by mutableStateOf(false)
        private set

    // 封面旋转模式: 0=静止, 1=播放时旋转, 2=始终旋转
    var coverRotationIndex by mutableIntStateOf(0)
        private set

    // 0=切换歌曲，1=切换封面和歌词
    var vinylSwipeAction by mutableIntStateOf(1)
        private set

    // 封面样式（小屏布局）: 0=卡片, 1=全屏渐变
    var smallScreenCoverStyle by mutableIntStateOf(0)
        private set

    // 封面样式（大屏布局）: 0=卡片, 1=全屏渐变, 3=黑胶
    var largeScreenCoverStyle by mutableIntStateOf(DEFAULT_LARGE_SCREEN_COVER_STYLE)
        private set
    var largeScreenCarLayout by mutableStateOf(false)
        private set

    // 播放页保持屏幕常亮
    var keepScreenOn by mutableStateOf(true)
        private set
    var playerImmersiveMode by mutableStateOf(false)
        private set

    // 显示小米秒播快捷按钮（播放页投屏按钮）
    var showCastButton by mutableStateOf(true)
        private set

    // 显示当前歌曲音质
    var showQuality by mutableStateOf(true)
        private set

    // 播放页背景颜色: 0=跟随深浅色设置, 1=浅色流光, 2=深色流光
    var playerColorSchemeIndex by mutableIntStateOf(2)
        private set

    // 播放/暂停时音频渐入渐出
    var fadeEnabled by mutableStateOf(false)
        private set

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        themeModeIndex = prefs?.getInt(KEY_THEME_MODE, 2) ?: 2
        gaussianBlurEnabled = prefs?.getBoolean(KEY_GAUSSIAN_BLUR, true) ?: true
        floatingBarAlignmentIndex = prefs?.getInt(KEY_FLOATING_BAR_ALIGNMENT, 1) ?: 1
        autoCollapseFloatingPlayer = prefs?.getBoolean(KEY_AUTO_COLLAPSE_FLOATING_PLAYER, false) ?: false
        liquidGlassEffectIndex = prefs?.getInt(KEY_LIQUID_GLASS_EFFECT, 1) ?: 1
        followMonet = prefs?.getBoolean(KEY_FOLLOW_MONET, true) ?: true
        accentIndex = (prefs?.getInt("accent_index", 0) ?: 0).coerceIn(0, SOURCE_ACCENT_INDEX)
        paletteStyleIndex = (prefs?.getInt("palette_style_index", 4) ?: 4).coerceIn(0, 8)
        colorSpecIndex = (prefs?.getInt("color_spec_index", 1) ?: 1).coerceIn(0, 1)
        defaultHomePageIndex = (prefs?.getInt(KEY_DEFAULT_HOME_PAGE, 0) ?: 0).coerceIn(0, 1)
        controlStyleIndex = (prefs?.getInt(KEY_CONTROL_STYLE, 0) ?: 0).takeIf { it in 0..1 } ?: 0
        navigationBarStyleIndex = (prefs?.getInt(KEY_NAVIGATION_BAR_STYLE, 0) ?: 0).takeIf { it in 0..1 } ?: 0
        glassRailExpanded = prefs?.getBoolean(KEY_GLASS_RAIL_EXPANDED, true) ?: true
        backgroundPhotoEnabled = prefs?.getBoolean(KEY_BACKGROUND_PHOTO, false) ?: false
        backgroundTransparency = (prefs?.getInt(KEY_BACKGROUND_TRANSPARENCY, DefaultBackgroundTransparency)
            ?: DefaultBackgroundTransparency).coerceIn(0, 95)
        backgroundBlur = (prefs?.getInt(KEY_BACKGROUND_BLUR, DefaultBackgroundBlur)
            ?: DefaultBackgroundBlur).coerceIn(0, 100)
        predictiveBackEnabled = prefs?.getBoolean("predictive_back", true) ?: true
        pageScale = (prefs?.getFloat("page_scale", 1f) ?: 1f).coerceIn(0.8f, 1.1f)
        lyricFontSize = prefs?.getInt(KEY_LYRIC_FONT_SIZE, 32) ?: 32
        lyricTranslationRatio = prefs?.getInt(KEY_LYRIC_TRANSLATION_RATIO, 60) ?: 60
        useRoundCover = prefs?.getBoolean(KEY_USE_ROUND_COVER, false) ?: false
        coverRotationIndex = prefs?.getInt(KEY_COVER_ROTATION, 0) ?: 0
        vinylSwipeAction = (prefs?.getInt(KEY_VINYL_SWIPE_ACTION, 1) ?: 1).coerceIn(0, 1)
        smallScreenCoverStyle = prefs?.getInt(KEY_SMALL_SCREEN_COVER_STYLE, 0) ?: 0
        val savedLargeScreenStyle = prefs?.getInt(KEY_LARGE_SCREEN_COVER_STYLE, DEFAULT_LARGE_SCREEN_COVER_STYLE)
            ?: DEFAULT_LARGE_SCREEN_COVER_STYLE
        largeScreenCoverStyle = if (savedLargeScreenStyle == 2) 0 else savedLargeScreenStyle
        largeScreenCarLayout = prefs?.getBoolean(KEY_LARGE_SCREEN_CAR_LAYOUT, savedLargeScreenStyle == 2) ?: false
        if (savedLargeScreenStyle == 2) {
            prefs?.edit()?.putInt(KEY_LARGE_SCREEN_COVER_STYLE, largeScreenCoverStyle)
                ?.putBoolean(KEY_LARGE_SCREEN_CAR_LAYOUT, largeScreenCarLayout)?.apply()
        }
        keepScreenOn = prefs?.getBoolean(KEY_KEEP_SCREEN_ON, true) ?: true
        playerImmersiveMode = prefs?.getBoolean(KEY_PLAYER_IMMERSIVE_MODE, false) ?: false
        wordByWordLyrics = prefs?.getBoolean(KEY_WORD_BY_WORD_LYRICS, true) ?: true
        lyricSourcePreferenceIndex = prefs?.getInt(KEY_LYRIC_SOURCE, 0) ?: 0
        autoUpgradeLyrics = prefs?.getBoolean(KEY_AUTO_UPGRADE_LYRICS, true) ?: true
        showJapaneseRomaji = prefs?.getBoolean(KEY_SHOW_JAPANESE_ROMAJI, true) ?: true
        showCastButton = prefs?.getBoolean(KEY_SHOW_CAST_BUTTON, true) ?: true
        showQuality = prefs?.getBoolean(KEY_SHOW_QUALITY, true) ?: true
        playerColorSchemeIndex = prefs?.getInt(KEY_PLAYER_COLOR_SCHEME, 2) ?: 2
        fadeEnabled = prefs?.getBoolean(KEY_FADE_ENABLED, false) ?: false
    }

    fun updateAccentIndex(value: Int) { accentIndex = value.coerceIn(0, SOURCE_ACCENT_INDEX); prefs?.edit()?.putInt("accent_index", accentIndex)?.apply() }
    fun updatePaletteStyleIndex(value: Int) { paletteStyleIndex = value.coerceIn(0, 8); prefs?.edit()?.putInt("palette_style_index", paletteStyleIndex)?.apply() }
    fun updateColorSpecIndex(value: Int) { colorSpecIndex = value.coerceIn(0, 1); prefs?.edit()?.putInt("color_spec_index", colorSpecIndex)?.apply() }
    fun updateDefaultHomePage(index: Int) {
        defaultHomePageIndex = index.coerceIn(0, 1)
        prefs?.edit()?.putInt(KEY_DEFAULT_HOME_PAGE, defaultHomePageIndex)?.apply()
    }
    fun updateControlStyle(index: Int) {
        controlStyleIndex = index.coerceIn(0, 1)
        prefs?.edit()?.putInt(KEY_CONTROL_STYLE, controlStyleIndex)?.apply()
    }

    fun updateNavigationBarStyle(index: Int) {
        navigationBarStyleIndex = index.coerceIn(0, 1)
        prefs?.edit()?.putInt(KEY_NAVIGATION_BAR_STYLE, navigationBarStyleIndex)?.apply()
    }

    fun updateGlassRailExpanded(expanded: Boolean) {
        glassRailExpanded = expanded
        prefs?.edit()?.putBoolean(KEY_GLASS_RAIL_EXPANDED, expanded)?.apply()
    }
    fun updateBackgroundPhotoEnabled(enabled: Boolean) {
        backgroundPhotoEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_BACKGROUND_PHOTO, enabled)?.apply()
    }

    fun reloadBackgroundPhoto() {
        backgroundPhotoRevision++
    }

    fun updateBackgroundTransparency(value: Int) {
        if (value == backgroundTransparency) return
        backgroundTransparency = value.coerceIn(0, 95)
        prefs?.edit()?.putInt(KEY_BACKGROUND_TRANSPARENCY, backgroundTransparency)?.apply()
    }

    fun updateBackgroundBlur(value: Int) {
        if (value == backgroundBlur) return
        backgroundBlur = value.coerceIn(0, 100)
        prefs?.edit()?.putInt(KEY_BACKGROUND_BLUR, backgroundBlur)?.apply()
    }
    fun updatePredictiveBack(value: Boolean) { predictiveBackEnabled = value; prefs?.edit()?.putBoolean("predictive_back", value)?.apply() }
    fun updatePageScale(value: Float) { pageScale = value.coerceIn(0.8f, 1.1f); prefs?.edit()?.putFloat("page_scale", pageScale)?.apply() }

    fun updateThemeModeIndex(index: Int) {
        themeModeIndex = index
        prefs?.edit()?.putInt(KEY_THEME_MODE, index)?.apply()
    }

    fun updateGaussianBlur(value: Boolean) {
        gaussianBlurEnabled = value
        prefs?.edit()?.putBoolean(KEY_GAUSSIAN_BLUR, value)?.apply()
    }

    fun updateFloatingBarAlignment(index: Int) {
        floatingBarAlignmentIndex = index
        floatingBarAlignmentRevision++
        prefs?.edit()?.putInt(KEY_FLOATING_BAR_ALIGNMENT, index)?.apply()
    }

    fun updateAutoCollapseFloatingPlayer(value: Boolean) {
        autoCollapseFloatingPlayer = value
        prefs?.edit()?.putBoolean(KEY_AUTO_COLLAPSE_FLOATING_PLAYER, value)?.apply()
    }

    fun updateLiquidGlassEffectIndex(index: Int) {
        liquidGlassEffectIndex = index
        prefs?.edit()?.putInt(KEY_LIQUID_GLASS_EFFECT, index)?.apply()
    }

    fun updateFollowMonet(value: Boolean) {
        followMonet = value
        prefs?.edit()?.putBoolean(KEY_FOLLOW_MONET, value)?.apply()
    }

    fun updateLyricFontSize(size: Int) {
        lyricFontSize = size
        prefs?.edit()?.putInt(KEY_LYRIC_FONT_SIZE, size)?.apply()
    }

    fun updateLyricTranslationRatio(ratio: Int) {
        lyricTranslationRatio = ratio
        prefs?.edit()?.putInt(KEY_LYRIC_TRANSLATION_RATIO, ratio)?.apply()
    }

    fun updateUseRoundCover(value: Boolean) {
        useRoundCover = value
        prefs?.edit()?.putBoolean(KEY_USE_ROUND_COVER, value)?.apply()
    }

    fun updateCoverRotationIndex(index: Int) {
        coverRotationIndex = index
        prefs?.edit()?.putInt(KEY_COVER_ROTATION, index)?.apply()
    }

    fun updateVinylSwipeAction(index: Int) {
        vinylSwipeAction = index.coerceIn(0, 1)
        prefs?.edit()?.putInt(KEY_VINYL_SWIPE_ACTION, vinylSwipeAction)?.apply()
    }

    fun updateSmallScreenCoverStyle(index: Int) {
        smallScreenCoverStyle = index
        prefs?.edit()?.putInt(KEY_SMALL_SCREEN_COVER_STYLE, index)?.apply()
    }

    fun updateLargeScreenCoverStyle(index: Int) {
        largeScreenCoverStyle = index
        prefs?.edit()?.putInt(KEY_LARGE_SCREEN_COVER_STYLE, index)?.apply()
    }

    fun updateLargeScreenCarLayout(enabled: Boolean) {
        largeScreenCarLayout = enabled
        prefs?.edit()?.putBoolean(KEY_LARGE_SCREEN_CAR_LAYOUT, enabled)?.apply()
    }

    fun updateKeepScreenOn(value: Boolean) {
        keepScreenOn = value
        prefs?.edit()?.putBoolean(KEY_KEEP_SCREEN_ON, value)?.apply()
    }

    fun updatePlayerImmersiveMode(value: Boolean) {
        playerImmersiveMode = value
        prefs?.edit()?.putBoolean(KEY_PLAYER_IMMERSIVE_MODE, value)?.apply()
    }

    fun updateWordByWordLyrics(value: Boolean) {
        wordByWordLyrics = value
        prefs?.edit()?.putBoolean(KEY_WORD_BY_WORD_LYRICS, value)?.apply()
    }

    fun updateLyricSourcePreferenceIndex(index: Int) {
        lyricSourcePreferenceIndex = index
        prefs?.edit()?.putInt(KEY_LYRIC_SOURCE, index)?.apply()
    }

    fun updateAutoUpgradeLyrics(value: Boolean) {
        autoUpgradeLyrics = value
        prefs?.edit()?.putBoolean(KEY_AUTO_UPGRADE_LYRICS, value)?.apply()
    }

    fun updateShowJapaneseRomaji(value: Boolean) {
        showJapaneseRomaji = value
        prefs?.edit()?.putBoolean(KEY_SHOW_JAPANESE_ROMAJI, value)?.apply()
    }



    fun updateShowCastButton(value: Boolean) {
        showCastButton = value
        prefs?.edit()?.putBoolean(KEY_SHOW_CAST_BUTTON, value)?.apply()
    }

    fun updateShowQuality(value: Boolean) {
        showQuality = value
        prefs?.edit()?.putBoolean(KEY_SHOW_QUALITY, value)?.apply()
    }

    fun updatePlayerColorSchemeIndex(index: Int) {
        playerColorSchemeIndex = index
        prefs?.edit()?.putInt(KEY_PLAYER_COLOR_SCHEME, index)?.apply()
    }

    fun updateFadeEnabled(value: Boolean) {
        fadeEnabled = value
        prefs?.edit()?.putBoolean(KEY_FADE_ENABLED, value)?.apply()
    }
}

/** 播放页是否使用深色：0=跟随深浅色设置, 1=浅色流光, 2=深色流光 */
@Composable
fun rememberPlayerDark(): Boolean {
    return when (ThemeSettings.playerColorSchemeIndex) {
        1 -> false
        2 -> true
        else -> when (ThemeSettings.themeModeIndex) {
            0 -> false
            1 -> true
            else -> isSystemInDarkTheme()
        }
    }
}

private val SanFranciscoFontFamily: FontFamily by lazy {
    FontFamily(Font(R.font.sf_pro_display_bold, weight = FontWeight.Bold))
}

/**
 * Apple Music 歌词引擎使用的 San Francisco 字体（仅含英文/符号，中文等自动回退系统字体）。
 * 内置渲染引擎使用系统字体。
 */
val AppleMusicLyricsFontFamily: FontFamily
    get() = SanFranciscoFontFamily
