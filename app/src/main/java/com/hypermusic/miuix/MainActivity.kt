package com.hypermusic.miuix
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.Icons

import com.hypermusic.miuix.data.model.shareText

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hypermusic.miuix.data.api.NeteaseApi
import com.hypermusic.miuix.data.lyrics.LyricExclusionRules
import com.hypermusic.miuix.ui.components.PlaylistSheetLayout
import com.hypermusic.miuix.ui.components.PlayerBar
import com.hypermusic.miuix.ui.components.FloatingPlayerHorizontalInset
import com.hypermusic.miuix.ui.components.LocalWideNavigationStartInset
import com.hypermusic.miuix.ui.components.MainWideNavigation
import com.hypermusic.miuix.ui.pages.AboutPage
import com.hypermusic.miuix.ui.pages.AccountInfo
import com.hypermusic.miuix.ui.pages.AlbumPage
import com.hypermusic.miuix.ui.pages.AppIconPage
import com.hypermusic.miuix.ui.pages.ArtistPage
import com.hypermusic.miuix.ui.pages.CommentPage
import com.hypermusic.miuix.ui.pages.LoginPage
import com.hypermusic.miuix.ui.pages.LyriconAdapterPage
import com.hypermusic.miuix.ui.pages.LyricSettingsPage
import com.hypermusic.miuix.ui.pages.DeveloperOptionsPage
import com.hypermusic.miuix.ui.pages.UserAgreementPage
import com.hypermusic.miuix.ui.pages.LyricExclusionRulesPage
import com.hypermusic.miuix.ui.pages.LyricUpgradeManagePage
import com.hypermusic.miuix.ui.pages.ManageAccountsPage
import com.hypermusic.miuix.ui.pages.PlayPageSettingsPage
import com.hypermusic.miuix.ui.pages.PlayerPage
import com.hypermusic.miuix.ui.pages.PlaylistDetailPage
import com.hypermusic.miuix.ui.pages.PlaylistPage
import com.hypermusic.miuix.ui.pages.ProfilePage
import com.hypermusic.miuix.ui.pages.QrLoginPage
import com.hypermusic.miuix.ui.pages.RecommendPage
import com.hypermusic.miuix.ui.pages.SettingsPage
import com.hypermusic.miuix.ui.pages.SongSettingsPage
import com.hypermusic.miuix.ui.pages.ThemeSettingsPage
import com.hypermusic.miuix.ui.pages.TrackItem
import com.hypermusic.miuix.ui.pages.UpdateHistoryPage
import com.hypermusic.miuix.ui.components.BlurredBar
import com.hypermusic.miuix.ui.components.FloatingBottomBar
import com.hypermusic.miuix.ui.components.FloatingBottomBarItem
import com.hypermusic.miuix.ui.components.rememberBlurBackdrop
import com.hypermusic.miuix.ui.components.rememberContinuousBottomBackdrop
import com.hypermusic.miuix.ui.components.continuousBackdropSource
import com.hypermusic.miuix.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.backdrop.Backdrop as SoftGlassBackdrop
import top.yukonga.miuix.kmp.glass.backdrop.layerBackdrop as softGlassLayerBackdrop
import top.yukonga.miuix.kmp.glass.backdrop.rememberLayerBackdrop as rememberSoftGlassLayerBackdrop
import top.yukonga.miuix.kmp.material.LocalScaffoldBackgroundLayer
import top.yukonga.miuix.kmp.material.drawScaffoldBackground
import com.hypermusic.miuix.ui.components.PlayerBar
import com.hypermusic.miuix.ui.components.SwipeablePlayerSheet
import com.hypermusic.miuix.ui.navigation.Screen
import com.hypermusic.miuix.ui.theme.CloudMusicMiuixTheme
import com.hypermusic.miuix.ui.theme.AgreementSettings
import com.hypermusic.miuix.ui.theme.KeyboardShortcutSettings
import com.hypermusic.miuix.ui.theme.ThemeSettings
import com.hypermusic.miuix.ui.theme.AppIconSettings
import com.hypermusic.miuix.viewmodel.MusicPlayerViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import com.hypermusic.miuix.ui.components.DevelopmentVersionWarning
import com.hypermusic.miuix.ui.components.shouldShowDevelopmentWarning
import com.hypermusic.miuix.data.backup.HyperMusicBackup
import com.hypermusic.miuix.ui.pages.BackupPage

class MainActivity : ComponentActivity() {
    private var pendingDailyShortcut by mutableIntStateOf(0)
    private var pendingSharedSong by mutableStateOf<String?>(null)
    private var pendingBackup by mutableStateOf<Uri?>(null)
    private var platformBeforeOobe: com.hypermusic.miuix.data.api.MusicPlatform? = null

    private fun handleDailyShortcut(intent: Intent?) {
        if (intent?.action == "com.hypermusic.miuix.action.PLAY_DAILY") {
            pendingDailyShortcut++
            intent.action = null
        }
    }
    private fun handleCredentialIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW && intent.data?.scheme == "hypermusic") {
            intent.dataString?.let { value ->
                if (intent.data?.host == "sound") {
                    runCatching {
                        com.hypermusic.miuix.data.audio.SoundPresetLink.decode(value).let {
                            com.hypermusic.miuix.data.audio.AudioSettings.saveNew(it.name, it.effects)
                        }
                    }.onSuccess { android.widget.Toast.makeText(this, "音效已导入", android.widget.Toast.LENGTH_SHORT).show() }
                        .onFailure { android.widget.Toast.makeText(this, "音效二维码无效", android.widget.Toast.LENGTH_LONG).show() }
                } else com.hypermusic.miuix.ui.scan.CredentialImportController.submit(value)
            }
            intent.data = null
        }
    }

    private fun handleSharedSongIntent(intent: Intent?) {
        val text = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data?.takeIf { it.scheme in setOf("https", "http") }?.toString()
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            else -> null
        } ?: return
        pendingSharedSong = text.take(16_384)
        intent?.data = null
        intent?.removeExtra(Intent.EXTRA_TEXT)
    }

    private fun handleBackupIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            else -> null
        } ?: return false
        if (uri.scheme !in setOf("content", "file")) return false
        val extension = ".${HyperMusicBackup.EXTENSION}"
        val displayName = if (intent.type == HyperMusicBackup.MIME_TYPE || uri.lastPathSegment.orEmpty().endsWith(extension, true)) null
        else runCatching {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull()
        if (intent.type != HyperMusicBackup.MIME_TYPE && !uri.lastPathSegment.orEmpty().endsWith(extension, true) &&
            !displayName.orEmpty().endsWith(extension, true)) return false
        pendingBackup = uri
        intent.action = null
        return true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleCredentialIntent(intent)
        handleDailyShortcut(intent)
        if (!handleBackupIntent(intent)) handleSharedSongIntent(intent)
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingSharedSong = savedInstanceState?.getString("pending_shared_song")
        pendingBackup = savedInstanceState?.getParcelable("pending_backup", Uri::class.java)
        handleCredentialIntent(intent)
        handleDailyShortcut(intent)
        if (!handleBackupIntent(intent)) handleSharedSongIntent(intent)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        val warningPreferences = getSharedPreferences("development_version_warning", MODE_PRIVATE)
        val currentVersion = BuildConfig.VERSION_NAME
        setContent {
            var showBackupBeforeOnboarding by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
            val onboardingBackupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) pendingBackup = uri
            }
            LaunchedEffect(pendingBackup) {
                if (pendingBackup != null && !com.hypermusic.miuix.ui.theme.OnboardingSettings.completed) showBackupBeforeOnboarding = true
            }
            var showDevelopmentWarning by remember {
                mutableStateOf(shouldShowDevelopmentWarning(currentVersion, warningPreferences.getString("accepted_version", null)))
            }
            CloudMusicMiuixTheme {
                Scaffold { _ ->
                val backProgress by animateFloatAsState(com.hypermusic.miuix.ui.navigation.PredictiveBackVisual.progress, animationSpec = spring(dampingRatio = 0.9f, stiffness = 900f), label = "predictiveBack")
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val progress = backProgress
                    scaleX = 1f - 0.08f * progress
                    scaleY = 1f - 0.08f * progress
                    translationX = (if (com.hypermusic.miuix.ui.navigation.PredictiveBackVisual.edge == androidx.activity.BackEventCompat.EDGE_LEFT) 1 else -1) * size.width * 0.025f * progress
                }) {
                if (!com.hypermusic.miuix.ui.theme.OnboardingSettings.completed) {
                    if (showBackupBeforeOnboarding) {
                        BackupPage(
                            incoming = if (showDevelopmentWarning) null else pendingBackup,
                            onIncomingConsumed = { pendingBackup = null },
                            onBack = { pendingBackup = null; showBackupBeforeOnboarding = false },
                        )
                    } else com.hypermusic.miuix.ui.pages.OnboardingPage(
                        onImportBackup = { onboardingBackupPicker.launch(arrayOf("*/*")) },
                    )
                } else {
                    val windowSizeClass = calculateWindowSizeClass(this@MainActivity)
                    MainScreen(windowSizeClass, if (showDevelopmentWarning) 0 else pendingDailyShortcut,
                        onDailyShortcutConsumed = { pendingDailyShortcut = 0 },
                        sharedSong = if (showDevelopmentWarning) null else pendingSharedSong,
                        onSharedSongConsumed = { pendingSharedSong = null },
                        incomingBackup = if (showDevelopmentWarning) null else pendingBackup,
                        onBackupConsumed = { pendingBackup = null },
                        platformBeforeOobe = platformBeforeOobe,
                        onOobePlatformReconciled = { platformBeforeOobe = null },
                        onOpenOobe = {
                            platformBeforeOobe = com.hypermusic.miuix.data.api.PlatformManager.current
                            com.hypermusic.miuix.ui.theme.OnboardingSettings.restart()
                        })
                }
                if (showDevelopmentWarning) {
                    DevelopmentVersionWarning {
                        warningPreferences.edit().putString("accepted_version", currentVersion).apply()
                        showDevelopmentWarning = false
                    }
                } else {
                    com.hypermusic.miuix.ui.scan.CredentialImportHost()
                }
                }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("pending_shared_song", pendingSharedSong)
        outState.putParcelable("pending_backup", pendingBackup)
    }
}

@Composable
fun MainScreen(
    windowSizeClass: WindowSizeClass,
    dailyShortcutRequest: Int = 0,
    onDailyShortcutConsumed: () -> Unit = {},
    sharedSong: String? = null,
    onSharedSongConsumed: () -> Unit = {},
    incomingBackup: Uri? = null,
    onBackupConsumed: () -> Unit = {},
    platformBeforeOobe: com.hypermusic.miuix.data.api.MusicPlatform? = null,
    onOobePlatformReconciled: () -> Unit = {},
    onOpenOobe: () -> Unit = {},
    viewModel: MusicPlayerViewModel = viewModel()
) {
    val downloadContext = LocalContext.current
    LaunchedEffect(Unit) { com.hypermusic.miuix.data.download.Downloads.init(downloadContext) }
    LaunchedEffect(dailyShortcutRequest) {
        if (dailyShortcutRequest > 0) {
            viewModel.playDailyRecommendationShortcut()
            onDailyShortcutConsumed()
        }
    }
    val mainStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val additionalLibraryCaches = remember { mutableMapOf<com.hypermusic.miuix.data.api.MusicPlatform, com.hypermusic.miuix.ui.pages.AdditionalLibraryCache>() }
    var searchSession by remember { mutableStateOf(com.hypermusic.miuix.ui.pages.SearchSession()) }
    val searchListState = remember(searchSession) { androidx.compose.foundation.lazy.LazyListState() }
    var selectedTab by remember { mutableIntStateOf(ThemeSettings.defaultHomePageIndex) }
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Main) }
    var screenStack by remember { mutableStateOf<List<Screen>>(emptyList()) }
    var isLoggedIn by remember { mutableStateOf(NeteaseApi.isLoggedIn()) }
    var previousPlatform by remember { mutableStateOf(platformBeforeOobe ?: com.hypermusic.miuix.data.api.PlatformManager.current) }
    LaunchedEffect(com.hypermusic.miuix.data.api.PlatformManager.current) {
        val platform = com.hypermusic.miuix.data.api.PlatformManager.current
        if (currentScreen !is Screen.Search) viewModel.clearSearch()
        if (platform != previousPlatform) {
            if (platform == com.hypermusic.miuix.data.api.MusicPlatform.NETEASE) {
                viewModel.invalidateQqHome()
                viewModel.activateNetease()
            } else if (platform == com.hypermusic.miuix.data.api.MusicPlatform.QQ) viewModel.loadQqHome()
        }
        previousPlatform = platform
        onOobePlatformReconciled()
    }
    var profileVersion by remember { mutableIntStateOf(0) } // 用于触发UI刷新
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showPlayerPage by remember { mutableStateOf(false) }
    LaunchedEffect(sharedSong) {
        if (sharedSong == null) return@LaunchedEffect
        val previous = com.hypermusic.miuix.data.api.PlatformManager.current
        if (viewModel.playSharedSong(sharedSong)) {
            if (previous != com.hypermusic.miuix.data.api.PlatformManager.current) {
                screenStack = emptyList()
                currentScreen = Screen.Main
            }
            showPlaylistSheet = false
            showPlayerPage = true
        }
        onSharedSongConsumed()
    }
    com.hypermusic.miuix.ui.components.PlayerImmersiveMode(showPlayerPage && ThemeSettings.playerImmersiveMode)
    var returnToPlayerFromSound by remember { mutableStateOf(false) }
    var returnToPlayerFromVocalSeparation by remember { mutableStateOf(false) }
    var isNavigatingBack by remember { mutableStateOf(false) }
    val tabs = listOf("推荐", "收藏", "设置")
    val icons = listOf(ImageVector.vectorResource(R.drawable.ic_miuix_desktop), MiuixIcons.ListView, MiuixIcons.Settings)
    
    // 宽度阈值：>600dp 视为平板；500–600dp 为阔屏手机；<500dp 为普通手机
    val configuration = LocalConfiguration.current
    val isTabletWidth = configuration.screenWidthDp > 600
    val useFloatingBar = ThemeSettings.useSoftGlass
    val useSoftGlassBottomBar = ThemeSettings.useSoftGlassBottomBar
    val useLiquidBottomBar = useFloatingBar && !useSoftGlassBottomBar
    val floatingBarAlignment = ThemeSettings.floatingBarAlignmentIndex
    fun miniPlayerNext() {
        when {
            viewModel.isFMMode -> viewModel.fmPlayNext()
            viewModel.isIntelligenceMode -> viewModel.intelligencePlayNext()
            else -> viewModel.playNext()
        }
    }
    fun miniPlayerPrevious() {
        when {
            viewModel.isFMMode -> viewModel.fmPlayPrevious()
            viewModel.isIntelligenceMode -> viewModel.intelligencePlayPrevious()
            else -> viewModel.playPrevious()
        }
    }
    val floatingBarBias by animateFloatAsState(
        targetValue = when (floatingBarAlignment) { 0 -> -1f; 2 -> 1f; else -> 0f },
        animationSpec = tween(durationMillis = 280),
        label = "floatingBarAlignment"
    )
    val autoCollapseFloatingPlayer = ThemeSettings.autoCollapseFloatingPlayer
    val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val floatingNavigationBottomMargin = if (systemNavBarPadding > 0.dp) systemNavBarPadding else 20.dp
    val tabletPlayerBarWidth = if (useFloatingBar && isTabletWidth) Modifier.widthIn(max = 600.dp) else Modifier
    // 悬浮底栏上滑吸附状态（仅手机）
    var floatingBarAttached by remember { mutableStateOf(false) }
    val hasPlayingTrack = viewModel.playerState.currentTrack != null
    LaunchedEffect(useFloatingBar, currentScreen, hasPlayingTrack, isTabletWidth, autoCollapseFloatingPlayer) {
        if (!useFloatingBar || currentScreen !is Screen.Main || !hasPlayingTrack || isTabletWidth || !autoCollapseFloatingPlayer) {
            floatingBarAttached = false
        }
    }

    // 滑动页面时自动折叠/展开悬浮底栏（仅手机）
    val pageScrollThreshold = with(LocalDensity.current) { 48.dp.toPx() }
    val pageScrollConnection = remember(useFloatingBar, isTabletWidth, pageScrollThreshold, hasPlayingTrack, autoCollapseFloatingPlayer) {
        object : NestedScrollConnection {
            private var accumulated = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput || !useFloatingBar || isTabletWidth || !hasPlayingTrack || !autoCollapseFloatingPlayer) {
                    return Offset.Zero
                }
                // 手指上滑 = 页面向下滚动
                accumulated += consumed.y
                if (accumulated < -pageScrollThreshold) {
                    floatingBarAttached = true
                    accumulated = 0f
                } else if (accumulated > pageScrollThreshold) {
                    floatingBarAttached = false
                    accumulated = 0f
                }
                return Offset.Zero
            }
        }
    }

    // 迷你播放条圆角/封面样式过渡：开启悬浮底栏后所有页面保持悬浮样式
    val playerBarFloatingProgress by animateFloatAsState(
        targetValue = if (useFloatingBar) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "playerBarFloatingProgress"
    )

    // 底栏模糊 / 液态玻璃所需的背景层
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberBlurBackdrop(enableBlur && !useFloatingBar)
    val bottomBlurBackdrop = rememberContinuousBottomBackdrop(blurBackdrop)
    val surfaceColor = MiuixTheme.colorScheme.surface
    val background = LocalScaffoldBackgroundLayer.current
    val liquidBackdrop = rememberLayerBackdrop {
        drawScaffoldBackground(surfaceColor, background)
        drawContent()
    }
    val mainSoftGlassBackdrop = if (useSoftGlassBottomBar) rememberSoftGlassLayerBackdrop {
        drawScaffoldBackground(surfaceColor, background)
        drawContent()
    } else null
    val mainFloatingBackdropModifier = when {
        mainSoftGlassBackdrop != null -> Modifier.softGlassLayerBackdrop(mainSoftGlassBackdrop)
        useLiquidBottomBar && enableBlur -> Modifier.layerBackdrop(liquidBackdrop)
        else -> Modifier
    }
    // 二级页面为底部播放条使用自己的背景采样。
    val secondaryBackdrop = rememberLayerBackdrop {
        drawScaffoldBackground(surfaceColor, background)
        drawContent()
    }
    val secondaryFloatingLiquidBackdrop = if (useLiquidBottomBar && enableBlur) {
        secondaryBackdrop
    } else {
        null
    }
    val secondaryBlurBackdrop = rememberContinuousBottomBackdrop(if (!useFloatingBar && enableBlur) {
        secondaryBackdrop
    } else {
        null
    })
    val secondarySoftGlassBackdrop = if (useSoftGlassBottomBar) rememberSoftGlassLayerBackdrop {
        drawScaffoldBackground(surfaceColor, background)
        drawContent()
    } else null
    val secondaryLayerModifier = when {
        secondarySoftGlassBackdrop != null -> Modifier.softGlassLayerBackdrop(secondarySoftGlassBackdrop)
        enableBlur -> Modifier.continuousBackdropSource(secondaryBackdrop, secondaryBlurBackdrop)
        else -> Modifier
    }

    // 导航到新页面的函数
    fun navigateTo(screen: Screen) {
        isNavigatingBack = false
        screenStack = screenStack + currentScreen
        currentScreen = screen
    }

    LaunchedEffect(incomingBackup) {
        if (incomingBackup != null) {
            showPlayerPage = false
            showPlaylistSheet = false
            if (currentScreen != Screen.Backup) navigateTo(Screen.Backup)
        }
    }

    // 返回上一页的函数
    fun navigateBack(): Boolean {
        if (screenStack.isNotEmpty()) {
            isNavigatingBack = true
            currentScreen = screenStack.last()
            screenStack = screenStack.dropLast(1)
            return true
        }
        return false
    }

    val openSearch: () -> Unit = {
        viewModel.clearSearch()
        searchSession = com.hypermusic.miuix.ui.pages.SearchSession()
        navigateTo(Screen.Search)
    }

    // 设置用户信息变化监听器
    LaunchedEffect(Unit) {
        NeteaseApi.setOnProfileChangedListener {
            isLoggedIn = NeteaseApi.isLoggedIn()
            profileVersion++
            viewModel.refreshAccountState()
        }
    }

    // 收集ViewModel的toast消息
    val toastContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        for (msg in viewModel.toastMessage) {
            android.widget.Toast.makeText(toastContext, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    SharedTransitionLayout {
    val coverCorners = remember { com.hypermusic.miuix.ui.components.CoverCorners() }
    var trackForPlaylistPicker by remember { mutableStateOf<com.hypermusic.miuix.data.model.Track?>(null) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    val openPlaylistPicker: (com.hypermusic.miuix.data.model.Track) -> Unit = remember {
        { track ->
            trackForPlaylistPicker = track
            showPlaylistPicker = true
        }
    }
    val playerCoverDrag = remember { com.hypermusic.miuix.ui.components.PlayerCoverDragState() }
    val miniPlayerQueue = remember(viewModel) { viewModel::adjacentTrack }
    Box(modifier = Modifier
        .fillMaxSize()
        .clickable(enabled = false) {} // 确保点击事件正确传递
    ) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                if (isNavigatingBack) {
                    // 返回动画：当前页面从左侧滑出，上一个页面从左侧滑入
                    slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }
                } else {
                    // 前进动画：新页面从右侧滑入，当前页面向左滑出
                    slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
                }
            },
            label = "screen_transition"
        ) { screen ->
            androidx.compose.runtime.CompositionLocalProvider(
                com.hypermusic.miuix.ui.components.LocalCoverTransitionScope provides this@SharedTransitionLayout,
                com.hypermusic.miuix.ui.components.LocalCoverVisibilityScope provides this,
                com.hypermusic.miuix.ui.components.LocalCoverCorners provides coverCorners,
                com.hypermusic.miuix.ui.components.LocalMiniPlayerCoverVisible provides
                    if (screen == currentScreen) !showPlayerPage else null,
                com.hypermusic.miuix.ui.components.LocalPlayerCoverDrag provides playerCoverDrag,
                com.hypermusic.miuix.ui.components.LocalMiniPlayerAdjacentTrack provides miniPlayerQueue,
                com.hypermusic.miuix.ui.components.LocalOpenTrackPlaylistPicker provides openPlaylistPicker,
            ) {
            when (screen) {
                is Screen.Main -> {
                    mainStateHolder.SaveableStateProvider("main") {
                    if (isTabletWidth) {
                        val wideFloatingBottomMargin = maxOf(
                            floatingNavigationBottomMargin,
                            WindowInsets.systemBars.union(WindowInsets.displayCutout)
                                .asPaddingValues().calculateBottomPadding(),
                        )
                        MainWideNavigation(
                            labels = tabs + "搜索",
                            icons = icons + MiuixIcons.Basic.Search,
                            selectedIndex = selectedTab,
                            onSelect = { if (it == tabs.size) openSearch() else selectedTab = it },
                            dividerBeforeIndex = tabs.size,
                            expandedOnlyItemStart = tabs.size,
                            floatingBottomMargin = wideFloatingBottomMargin,
                        ) {
                            Scaffold(
                                bottomBar = {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(start = LocalWideNavigationStartInset.current),
                                        contentAlignment = androidx.compose.ui.BiasAlignment(floatingBarBias, 0f),
                                    ) {
                                        PlayerBar(
                                            playerState = viewModel.playerState,
                                            onTogglePlayPause = { viewModel.togglePlayPause() },
                                            onPlayerBarClick = { showPlayerPage = true },
                                            onSwipeUp = { showPlayerPage = true },
                                            onSwipeLeft = { miniPlayerNext() },
                                            onSwipeRight = { miniPlayerPrevious() },
                                            onPlaylistClick = { showPlaylistSheet = true },
                                            sharedTransitionScope = this@SharedTransitionLayout,
                                            animatedVisibilityScope = this@AnimatedContent,
                                            hasBottomBar = false,
                                            hidePlaylistButton = viewModel.isFMMode || viewModel.isIntelligenceMode,
                                            isFloatingStyle = useFloatingBar,
                                            liquidBackdrop = liquidBackdrop.takeIf { useLiquidBottomBar && enableBlur },
                                            softGlassBackdrop = mainSoftGlassBackdrop,
                                            liquidAlpha = ThemeSettings.liquidGlassAlpha,
                                            blurBackdrop = bottomBlurBackdrop,
                                            floatingProgress = playerBarFloatingProgress,
                                            floatingBottomMargin = wideFloatingBottomMargin,
                                            modifier = tabletPlayerBarWidth,
                                        )
                                    }
                                }
                            ) { padding ->
                                // 播放列表抽屉
                                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                                var shouldScrollToCurrent by remember { mutableStateOf(false) }
                                
                                // 处理定位到当前歌曲
                                LaunchedEffect(shouldScrollToCurrent) {
                                    if (shouldScrollToCurrent) {
                                        val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                            it.id == viewModel.playerState.currentTrack?.id 
                                        }
                                        if (currentIndex >= 0) {
                                            listState.animateScrollToItem(currentIndex)
                                        }
                                        shouldScrollToCurrent = false
                                    }
                                }
                                
                                // 打开抽屉时自动定位到正在播放的歌曲
                                LaunchedEffect(showPlaylistSheet) {
                                    if (showPlaylistSheet) {
                                        val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                            it.id == viewModel.playerState.currentTrack?.id 
                                        }
                                        if (currentIndex >= 0) {
                                            listState.scrollToItem(currentIndex)
                                        }
                                    }
                                }
                                
                                OverlayBottomSheet(
                                    show = showPlaylistSheet,
                                    title = "播放列表",
                                    insideMargin = DpSize(12.dp, 0.dp),
                                    startAction = null,
                                    endAction = {
                                        IconButton(
                                            onClick = { showPlaylistSheet = false }
                                        ) {
                                            Icon(
                                                imageVector = MiuixIcons.Close,
                                                contentDescription = "关闭",
                                                tint = MiuixTheme.colorScheme.onSurface
                                            )
                                        }
                                    },
                                    onDismissRequest = { showPlaylistSheet = false }
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (viewModel.currentPlaylist.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(200.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "暂无歌曲",
                                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                )
                                            }
                                        } else {
                                            LazyColumn(
                                                state = listState,
                                                modifier = Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(top = 8.dp, bottom = PlaylistSheetLayout.listBottomPadding)
                                            ) {
                                                items(viewModel.currentPlaylist) { track ->
                                                    Card(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 4.dp),
                                                        colors = CardDefaults.defaultColors(
                                                            color = com.hypermusic.miuix.ui.components.songRowBackground(track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source)
                                                        ),
                                                        pressFeedbackType = PressFeedbackType.Tilt,
                                                        showIndication = true,
                                                        onClick = {
                                                            viewModel.playTrack(track)
                                                            showPlaylistSheet = false
                                                        }
                                                    ) {
                                                        TrackItem(
                                                            track = track,
                                                            isPlaying = track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source,
                                                            onClick = {
                                                                viewModel.playTrack(track)
                                                                showPlaylistSheet = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        FloatingActionButton(
                                            onClick = { shouldScrollToCurrent = true },
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = PlaylistSheetLayout.fabBottomMargin)
                                        ) {
                                            Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = "定位到当前歌曲", tint = MiuixTheme.colorScheme.onPrimary)
                                        }
                                    }
                                }
                                com.hypermusic.miuix.ui.components.MainTabPager(
                                    selectedTab = selectedTab,
                                    onSelected = { selectedTab = it },
                                    modifier = Modifier
                                        .then(
                                            if (blurBackdrop != null) {
                                                Modifier.continuousBackdropSource(blurBackdrop, bottomBlurBackdrop)
                                            } else Modifier
                                        )
                                        .then(mainFloatingBackdropModifier),
                                ) { tab ->
                                    if (com.hypermusic.miuix.data.api.PlatformManager.current in setOf(com.hypermusic.miuix.data.api.MusicPlatform.BODIAN, com.hypermusic.miuix.data.api.MusicPlatform.KUGOU, com.hypermusic.miuix.data.api.MusicPlatform.QISHUI) && tab in 0..1) {
                                        com.hypermusic.miuix.ui.pages.AdditionalPlatformPage(com.hypermusic.miuix.data.api.PlatformManager.current, tab,
                                            recommendations = viewModel.additionalRecommendations, onLocalMusicClick = { navigateTo(Screen.LocalMusic) },
                                            onRadio = { id -> viewModel.enterAdditionalRadio(id) { showPlayerPage = true } },
                                            onLogin = { navigateTo(Screen.QrLogin) }, onSearch = openSearch, showSearchAction = false,
                                            onPlaylist = { id, cover, title -> viewModel.loadPlaylistDetail(id); navigateTo(Screen.PlaylistDetail(cover, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(id))) },
                                            onAlbum = { id, cover -> navigateTo(Screen.Album(id, initialCoverUrl = cover, sharedCoverKey = com.hypermusic.miuix.ui.components.albumCoverKey(id, false))) },
                                            cache = additionalLibraryCaches.getOrPut(com.hypermusic.miuix.data.api.PlatformManager.current) { com.hypermusic.miuix.ui.pages.AdditionalLibraryCache() })
                                    } else if (com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.QQ && (tab == 0 || tab == 1)) {
                                        com.hypermusic.miuix.ui.pages.QqMusicPage(tab, viewModel, onLocalMusicClick = { navigateTo(Screen.LocalMusic) },
                                            onPlaylistClick = { id, cover, title -> viewModel.loadPlaylistDetail(id); navigateTo(Screen.PlaylistDetail(cover, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(id))) },
                                            onLoginClick = { navigateTo(Screen.QrLogin) }, onAlbumClick = { id, cover -> navigateTo(Screen.Album(id, true, cover, com.hypermusic.miuix.ui.components.albumCoverKey(id, true))) }, onSearchClick = openSearch, showSearchAction = false,
                                            onTopChartClick = { chart ->
                                                viewModel.loadPlaylistDetail("qqtop:${chart.id}")
                                                navigateTo(Screen.PlaylistDetail(chart.cover, chart.title, isTopChart = true, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey("qqtop:${chart.id}")))
                                            },
                                            onFeatureClick = { detail ->
                                                viewModel.showQqHomeFeature(detail)
                                                navigateTo(Screen.PlaylistDetail(detail.info.coverImgUrl, detail.info.title))
                                            })
                                    } else when (tab) {
                                    0 -> RecommendPage(
                                        recommendState = viewModel.recommendState,
                                        onPlaylistClick = { playlistId, coverUrl, title ->
                                            viewModel.loadPlaylistDetail(playlistId)
                                            navigateTo(Screen.PlaylistDetail(coverUrl, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(playlistId)))
                                        },
                                        viewModel = viewModel,
                                        isLoggedIn = isLoggedIn,
                                        onSearchClick = openSearch,
                                        showSearchAction = false,
                                        isPlayerPageVisible = showPlayerPage || !com.hypermusic.miuix.ui.components.LocalMainTabActive.current,
                                        onOpenPlayerPage = { showPlayerPage = true },
                                        onIntelligenceMode = { songId, playlistId ->
                                            showPlayerPage = true
                                            viewModel.enterIntelligenceMode(songId, playlistId)
                                        },
                                        onArtistClick = { artistId -> navigateTo(Screen.Artist(artistId)) },
                                        onAlbumClick = { albumId -> navigateTo(Screen.Album(albumId)) },
                                        modifier = Modifier.padding(padding)
                                    )
                                1 -> PlaylistPage(onLocalMusicClick = { navigateTo(Screen.LocalMusic) },
                                    recommendState = viewModel.recommendState,
                                    onPlaylistClick = { playlistId, coverUrl, title ->
                                        viewModel.loadPlaylistDetail(playlistId)
                                        navigateTo(Screen.PlaylistDetail(coverUrl, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(playlistId)))
                                    },
                                    onSearchClick = openSearch,
                                    showSearchAction = false,
                                    onRefresh = { viewModel.loadUserPlaylists(force = true) },
                                    isLoggedIn = isLoggedIn,
                                    onNavigateToAlbum = { albumId, cover -> navigateTo(Screen.Album(albumId, false, cover, com.hypermusic.miuix.ui.components.albumCoverKey(albumId, false))) },
                                    onIntelligenceMode = { songId, playlistId ->
                                        showPlayerPage = true
                                        viewModel.enterIntelligenceMode(songId, playlistId)
                                    },
                                    modifier = Modifier.padding(padding)
                                )
                                2 -> SettingsPage(
                                    onExtraAccountChanged = { viewModel.checkIfCurrentTrackLiked() },
                                    onSearchClick = openSearch,
                                    showSearchAction = false,
                                    isLoggedIn = isLoggedIn,
                                    profileVersion = profileVersion,
                                    onLoginClick = {
                                        navigateTo(Screen.QrLogin)
                                    },
                                    onProfileClick = {
                                        navigateTo(Screen.Profile())
                                    },
                                    onThemeSettingsClick = {
                                        navigateTo(Screen.ThemeSettings)
                                    },
                                    onAppIconClick = {
                                        navigateTo(Screen.AppIcon)
                                    },
                                    onPlayPageSettingsClick = {
                                        navigateTo(Screen.PlayPageSettings)
                                    },
                                    onSongSettingsClick = {
                                        navigateTo(Screen.SongSettings)
                                    },
                                    onCacheSettingsClick = { navigateTo(Screen.CacheSettings) },
                                    onListeningHistoryClick = { navigateTo(Screen.ListeningHistory) },
                                    onDownloadSettingsClick = { navigateTo(Screen.DownloadSettings) },
                                    onBackupClick = { navigateTo(Screen.Backup) },
                                    onAboutClick = {
                                        navigateTo(Screen.About)
                                    },
                                    onLyricSettingsClick = {
                                        navigateTo(Screen.LyricSettings)
                                    },
                                    onManageAccountsClick = {
                                        navigateTo(Screen.ManageAccounts)
                                    },
                                    modifier = Modifier.padding(padding)
                                )
                                    }
                                }
                            }
                        }
                    } else {
                        Scaffold(
                            bottomBar = {
                                val playerBar: @Composable (Modifier, Boolean, Dp, Boolean, Boolean, Boolean) -> Unit =
                                    { barModifier, floating, bottomMargin, compact, swipeEnabled, layoutSwipe ->
                                        val swipeDownAction: () -> Unit = if (layoutSwipe) {
                                            { floatingBarAttached = true }
                                        } else {
                                            {}
                                        }
                                        val swipeLeftAction: () -> Unit = {
                                            miniPlayerNext()
                                        }
                                        val swipeRightAction: () -> Unit = {
                                            miniPlayerPrevious()
                                        }
                                        PlayerBar(
                                            playerState = viewModel.playerState,
                                            onTogglePlayPause = { viewModel.togglePlayPause() },
                                            onPlayerBarClick = { showPlayerPage = true },
                                            onSwipeUp = { showPlayerPage = true },
                                            onSwipeDown = swipeDownAction,
                                            onSwipeLeft = swipeLeftAction,
                                            onSwipeRight = swipeRightAction,
                                            onPlaylistClick = { showPlaylistSheet = true },
                                            sharedTransitionScope = this@SharedTransitionLayout,
                                            animatedVisibilityScope = this@AnimatedContent,
                                            hasBottomBar = !floating,
                                            isFloatingStyle = floating,
                                            hidePlaylistButton = viewModel.isFMMode || viewModel.isIntelligenceMode,
                                            blurBackdrop = if (!floating) bottomBlurBackdrop else null,
                                            liquidBackdrop = liquidBackdrop.takeIf { floating && useLiquidBottomBar && enableBlur },
                                            softGlassBackdrop = mainSoftGlassBackdrop.takeIf { floating },
                                            liquidAlpha = ThemeSettings.liquidGlassAlpha,
                                            floatingProgress = playerBarFloatingProgress,
                                            floatingBottomMargin = bottomMargin,
                                            compact = compact,
                                            enableSwipeUp = swipeEnabled,
                                            onExpandCollapsedBar = if (layoutSwipe && floatingBarAttached) {
                                                { floatingBarAttached = false }
                                            } else null,
                                            modifier = barModifier
                                        )
                                    }
                                if (useFloatingBar) {
                                    // 悬浮底栏
                                    // 手机：默认两行，滚动/下滑后折叠为一行并只保留封面
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = floatingNavigationBottomMargin)
                                    ) {
                                        val density = LocalDensity.current
                                        var navWidthPx by remember { mutableIntStateOf(0) }
                                        var navHeightPx by remember { mutableIntStateOf(0) }
                                        var playerHeightPx by remember { mutableIntStateOf(0) }
                                        val navWidth = if (navWidthPx > 0) with(density) { navWidthPx.toDp() } else 220.dp
                                        val softGlassHeight = GlassNavigationBarDefaults.Height.takeIf { useSoftGlassBottomBar }
                                        val navHeight = softGlassHeight
                                            ?: if (navHeightPx > 0) with(density) { navHeightPx.toDp() } else 64.dp
                                        val playerHeight = softGlassHeight
                                            ?: if (playerHeightPx > 0) with(density) { playerHeightPx.toDp() } else 66.dp
                                        val compactPlayerWidth = softGlassHeight?.plus(FloatingPlayerHorizontalInset * 2) ?: 88.dp
                                        val expandedHeight = playerHeight + 12.dp + navHeight
                                        val collapsedHeight = maxOf(playerHeight, navHeight)
                                        val collapsedGroupWidth = navWidth + compactPlayerWidth
                                        val alignedNavX = when (floatingBarAlignment) {
                                            0 -> 16.dp
                                            2 -> maxOf(16.dp, maxWidth - navWidth - 16.dp)
                                            else -> maxOf(16.dp, (maxWidth - navWidth) / 2f)
                                        }
                                        val collapsedGroupX = when (floatingBarAlignment) {
                                            0 -> 16.dp
                                            2 -> maxOf(16.dp, maxWidth - collapsedGroupWidth - 16.dp)
                                            else -> maxOf(16.dp, (maxWidth - collapsedGroupWidth) / 2f)
                                        }
                                        val collapsedPlayerX = collapsedGroupX + navWidth
                                        val containerHeight by animateDpAsState(
                                            targetValue = if (floatingBarAttached) collapsedHeight else expandedHeight,
                                            animationSpec = tween(durationMillis = 280),
                                            label = "bottomBarHeight"
                                        )
                                        val playerWidth by animateDpAsState(
                                            targetValue = if (floatingBarAttached) compactPlayerWidth else maxWidth,
                                            animationSpec = tween(durationMillis = 280),
                                            label = "playerWidth"
                                        )
                                        val playerX by animateDpAsState(
                                            targetValue = if (floatingBarAttached) collapsedPlayerX else 0.dp,
                                            animationSpec = tween(durationMillis = 280),
                                            label = "playerX"
                                        )
                                        val playerY by animateDpAsState(
                                            targetValue = if (floatingBarAttached) {
                                                maxOf(0.dp, (collapsedHeight - playerHeight) / 2f)
                                            } else 0.dp,
                                            animationSpec = tween(durationMillis = 280),
                                            label = "playerY"
                                        )
                                        val navX by animateDpAsState(
                                            targetValue = if (floatingBarAttached) collapsedGroupX else alignedNavX,
                                            animationSpec = tween(durationMillis = 280),
                                            label = "navX"
                                        )
                                        val navY by animateDpAsState(
                                            targetValue = if (floatingBarAttached) {
                                                maxOf(0.dp, (collapsedHeight - navHeight) / 2f)
                                            } else playerHeight + 12.dp,
                                            animationSpec = tween(durationMillis = 280),
                                            label = "navY"
                                        )
                                        val compactContent = playerWidth < maxWidth * 0.72f

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(containerHeight)
                                        ) {
                                            playerBar(
                                                Modifier
                                                    .offset(x = playerX, y = playerY)
                                                    .width(playerWidth)
                                                    .onSizeChanged { playerHeightPx = it.height }
                                                    .zIndex(1f),
                                                true,
                                                0.dp,
                                                compactContent,
                                                true,
                                                true
                                            )
                                            FloatingTabsBar(
                                                selectedIndex = selectedTab,
                                                onSelected = { selectedTab = it },
                                                backdrop = liquidBackdrop,
                                                softGlassBackdrop = mainSoftGlassBackdrop,
                                                isBlurEnabled = enableBlur,
                                                tabs = tabs,
                                                icons = icons,
                                                modifier = Modifier
                                                    .offset(x = navX, y = navY)
                                                    .onSizeChanged {
                                                        navWidthPx = it.width
                                                        navHeightPx = it.height
                                                    }
                                                    .pointerInput(Unit) {
                                                        detectTapGestures { }
                                                    }
                                            )
                                        }
                                    }
                                } else {
                                    Column {
                                        playerBar(Modifier, false, 12.dp, false, true, false)
                                        // 普通底栏（半透明模糊）
                                        BlurredBar(backdrop = bottomBlurBackdrop, isTopBar = false) {
                                            NavigationBar(
                                                modifier = Modifier.fillMaxWidth(),
                                                defaultWindowInsetsPadding = true,
                                                color = if (blurBackdrop != null) {
                                                    Color.Transparent
                                                } else {
                                                    MiuixTheme.colorScheme.surface
                                                }
                                            ) {
                                                tabs.forEachIndexed { index, tab ->
                                                    NavigationBarItem(
                                                        selected = selectedTab == index,
                                                        onClick = { selectedTab = index },
                                                        icon = icons[index],
                                                        label = tab
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        ) { padding ->
                            // 播放列表抽屉
                            val listState = rememberLazyListState()
                            var shouldScrollToCurrent by remember { mutableStateOf(false) }
                            
                            // 处理定位到当前歌曲
                            LaunchedEffect(shouldScrollToCurrent) {
                                if (shouldScrollToCurrent) {
                                    val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                        it.id == viewModel.playerState.currentTrack?.id 
                                    }
                                    if (currentIndex >= 0) {
                                        listState.animateScrollToItem(currentIndex)
                                    }
                                    shouldScrollToCurrent = false
                                }
                            }
                            
                            // 打开抽屉时自动定位到正在播放的歌曲
                            LaunchedEffect(showPlaylistSheet) {
                                if (showPlaylistSheet) {
                                    val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                        it.id == viewModel.playerState.currentTrack?.id 
                                    }
                                    if (currentIndex >= 0) {
                                        listState.scrollToItem(currentIndex)
                                    }
                                }
                            }
                            
                            OverlayBottomSheet(
                                show = showPlaylistSheet,
                                title = "播放列表",
                                insideMargin = DpSize(12.dp, 0.dp),
                                startAction = null,
                                endAction = {
                                    IconButton(
                                        onClick = { showPlaylistSheet = false }
                                    ) {
                                        Icon(
                                            imageVector = MiuixIcons.Close,
                                            contentDescription = "关闭",
                                            tint = MiuixTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                onDismissRequest = { showPlaylistSheet = false }
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (viewModel.currentPlaylist.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(200.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "暂无歌曲",
                                                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        }
                                    } else {
                                        LazyColumn(
                                            state = listState,
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(top = 8.dp, bottom = PlaylistSheetLayout.listBottomPadding)
                                        ) {
                                            items(viewModel.currentPlaylist) { track ->
                                                Card(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    colors = CardDefaults.defaultColors(
                                                        color = com.hypermusic.miuix.ui.components.songRowBackground(track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source)
                                                    ),
                                                    pressFeedbackType = PressFeedbackType.Tilt,
                                                    showIndication = true,
                                                    onClick = {
                                                        viewModel.playTrack(track)
                                                        showPlaylistSheet = false
                                                    }
                                                ) {
                                                    TrackItem(
                                                        track = track,
                                                        isPlaying = track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source,
                                                        onClick = {
                                                            viewModel.playTrack(track)
                                                            showPlaylistSheet = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    FloatingActionButton(
                                        onClick = { shouldScrollToCurrent = true },
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = PlaylistSheetLayout.fabBottomMargin)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = "定位到当前歌曲", tint = MiuixTheme.colorScheme.onPrimary)
                                    }
                                }
                            }
                            com.hypermusic.miuix.ui.components.MainTabPager(
                                selectedTab = selectedTab,
                                onSelected = { selectedTab = it },
                                modifier = Modifier
                                    .then(
                                        if (blurBackdrop != null) {
                                            Modifier.continuousBackdropSource(blurBackdrop, bottomBlurBackdrop)
                                        } else Modifier
                                    )
                                    .then(mainFloatingBackdropModifier)
                                    .nestedScroll(pageScrollConnection),
                            ) { tab ->
                                if (com.hypermusic.miuix.data.api.PlatformManager.current in setOf(com.hypermusic.miuix.data.api.MusicPlatform.BODIAN, com.hypermusic.miuix.data.api.MusicPlatform.KUGOU, com.hypermusic.miuix.data.api.MusicPlatform.QISHUI) && tab in 0..1) {
                                        com.hypermusic.miuix.ui.pages.AdditionalPlatformPage(com.hypermusic.miuix.data.api.PlatformManager.current, tab,
                                            recommendations = viewModel.additionalRecommendations, onLocalMusicClick = { navigateTo(Screen.LocalMusic) },
                                            onRadio = { id -> viewModel.enterAdditionalRadio(id) { showPlayerPage = true } },
                                            onLogin = { navigateTo(Screen.QrLogin) }, onSearch = openSearch, showSearchAction = true,
                                            onPlaylist = { id, cover, title -> viewModel.loadPlaylistDetail(id); navigateTo(Screen.PlaylistDetail(cover, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(id))) },
                                            onAlbum = { id, cover -> navigateTo(Screen.Album(id, initialCoverUrl = cover, sharedCoverKey = com.hypermusic.miuix.ui.components.albumCoverKey(id, false))) },
                                            cache = additionalLibraryCaches.getOrPut(com.hypermusic.miuix.data.api.PlatformManager.current) { com.hypermusic.miuix.ui.pages.AdditionalLibraryCache() })
                                    } else if (com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.QQ && (tab == 0 || tab == 1)) {
                                        com.hypermusic.miuix.ui.pages.QqMusicPage(tab, viewModel, onLocalMusicClick = { navigateTo(Screen.LocalMusic) },
                                            onPlaylistClick = { id, cover, title -> viewModel.loadPlaylistDetail(id); navigateTo(Screen.PlaylistDetail(cover, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(id))) },
                                            onLoginClick = { navigateTo(Screen.QrLogin) }, onAlbumClick = { id, cover -> navigateTo(Screen.Album(id, true, cover, com.hypermusic.miuix.ui.components.albumCoverKey(id, true))) }, onSearchClick = openSearch,
                                            onTopChartClick = { chart ->
                                                viewModel.loadPlaylistDetail("qqtop:${chart.id}")
                                                navigateTo(Screen.PlaylistDetail(chart.cover, chart.title, isTopChart = true, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey("qqtop:${chart.id}")))
                                            },
                                            onFeatureClick = { detail ->
                                                viewModel.showQqHomeFeature(detail)
                                                navigateTo(Screen.PlaylistDetail(detail.info.coverImgUrl, detail.info.title))
                                            })
                                    } else when (tab) {
                                    0 -> RecommendPage(
                                    recommendState = viewModel.recommendState,
                                    onPlaylistClick = { playlistId, coverUrl, title ->
                                        viewModel.loadPlaylistDetail(playlistId)
                                        navigateTo(Screen.PlaylistDetail(coverUrl, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(playlistId)))
                                    },
                                    viewModel = viewModel,
                                    isLoggedIn = isLoggedIn,
                                    onSearchClick = openSearch,
                                    isPlayerPageVisible = showPlayerPage || !com.hypermusic.miuix.ui.components.LocalMainTabActive.current,
                                    onOpenPlayerPage = { showPlayerPage = true },
                                    onIntelligenceMode = { songId, playlistId ->
                                        showPlayerPage = true
                                        viewModel.enterIntelligenceMode(songId, playlistId)
                                    },
                                    modifier = Modifier.padding(padding)
                                )
                                1 -> PlaylistPage(onLocalMusicClick = { navigateTo(Screen.LocalMusic) },
                                    recommendState = viewModel.recommendState,
                                    onPlaylistClick = { playlistId, coverUrl, title ->
                                        viewModel.loadPlaylistDetail(playlistId)
                                        navigateTo(Screen.PlaylistDetail(coverUrl, title, sharedCoverKey = com.hypermusic.miuix.ui.components.playlistCoverKey(playlistId)))
                                    },
                                    onSearchClick = openSearch,
                                    onRefresh = { viewModel.loadUserPlaylists(force = true) },
                                    isLoggedIn = isLoggedIn,
                                    onNavigateToAlbum = { albumId, cover -> navigateTo(Screen.Album(albumId, false, cover, com.hypermusic.miuix.ui.components.albumCoverKey(albumId, false))) },
                                    onIntelligenceMode = { songId, playlistId ->
                                        showPlayerPage = true
                                        viewModel.enterIntelligenceMode(songId, playlistId)
                                    },
                                    modifier = Modifier.padding(padding)
                                )
                                2 -> SettingsPage(
                                    onExtraAccountChanged = { viewModel.checkIfCurrentTrackLiked() },
                                    onSearchClick = openSearch,
                                    isLoggedIn = isLoggedIn,
                                    profileVersion = profileVersion,
                                    onLoginClick = {
                                        navigateTo(Screen.QrLogin)
                                    },
                                    onProfileClick = {
                                        navigateTo(Screen.Profile())
                                    },
                                    onThemeSettingsClick = {
                                        navigateTo(Screen.ThemeSettings)
                                    },
                                    onAppIconClick = {
                                        navigateTo(Screen.AppIcon)
                                    },
                                    onPlayPageSettingsClick = {
                                        navigateTo(Screen.PlayPageSettings)
                                    },
                                    onSongSettingsClick = {
                                        navigateTo(Screen.SongSettings)
                                    },
                                    onCacheSettingsClick = { navigateTo(Screen.CacheSettings) },
                                    onListeningHistoryClick = { navigateTo(Screen.ListeningHistory) },
                                    onDownloadSettingsClick = { navigateTo(Screen.DownloadSettings) },
                                    onBackupClick = { navigateTo(Screen.Backup) },
                                    onAboutClick = {
                                        navigateTo(Screen.About)
                                    },
                                    onLyricSettingsClick = {
                                        navigateTo(Screen.LyricSettings)
                                    },
                                    onManageAccountsClick = {
                                        navigateTo(Screen.ManageAccounts)
                                    },
                                    modifier = Modifier.padding(padding)
                                )
                                }
                            }
                        }
                    }
                    }
                }
                is Screen.Search, is Screen.LocalMusic, is Screen.ListeningHistory -> {
                    Scaffold(
                        bottomBar = {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = androidx.compose.ui.BiasAlignment(floatingBarBias, 0f)
                            ) {
                            PlayerBar(
                                playerState = viewModel.playerState,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onPlayerBarClick = { showPlayerPage = true },
                                onSwipeUp = { showPlayerPage = true },
                            onSwipeLeft = { miniPlayerNext() },
                            onSwipeRight = { miniPlayerPrevious() },
                                onPlaylistClick = { showPlaylistSheet = true },
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedContent,
                                hasBottomBar = false,
                                hidePlaylistButton = viewModel.isFMMode || viewModel.isIntelligenceMode,
                            isFloatingStyle = useFloatingBar,
                            liquidBackdrop = secondaryFloatingLiquidBackdrop,
                            softGlassBackdrop = secondarySoftGlassBackdrop,
                            liquidAlpha = ThemeSettings.liquidGlassAlpha,
                            blurBackdrop = secondaryBlurBackdrop,
                            floatingProgress = playerBarFloatingProgress,
                            floatingBottomMargin = floatingNavigationBottomMargin,
                            modifier = tabletPlayerBarWidth
                            )
                            }
                        }
                    ) { padding ->
                        // 播放列表抽屉
                        val listState = rememberLazyListState()
                        var shouldScrollToCurrent by remember { mutableStateOf(false) }

                        // 处理定位到当前歌曲
                        LaunchedEffect(shouldScrollToCurrent) {
                            if (shouldScrollToCurrent) {
                                val currentIndex = viewModel.currentPlaylist.indexOfFirst {
                                    it.id == viewModel.playerState.currentTrack?.id
                                }
                                if (currentIndex >= 0) {
                                    listState.animateScrollToItem(currentIndex)
                                }
                                shouldScrollToCurrent = false
                            }
                        }

                        // 打开抽屉时自动定位到正在播放的歌曲
                        LaunchedEffect(showPlaylistSheet) {
                            if (showPlaylistSheet) {
                                val currentIndex = viewModel.currentPlaylist.indexOfFirst {
                                    it.id == viewModel.playerState.currentTrack?.id
                                }
                                if (currentIndex >= 0) {
                                    listState.scrollToItem(currentIndex)
                                }
                            }
                        }

                        OverlayBottomSheet(
                            show = showPlaylistSheet,
                            title = "播放列表",
                            insideMargin = DpSize(12.dp, 0.dp),
                            startAction = null,
                            endAction = {
                                IconButton(
                                    onClick = { showPlaylistSheet = false }
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Close,
                                        contentDescription = "关闭",
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            onDismissRequest = { showPlaylistSheet = false }
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (viewModel.currentPlaylist.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "暂无歌曲",
                                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(top = 8.dp, bottom = PlaylistSheetLayout.listBottomPadding)
                                    ) {
                                        items(viewModel.currentPlaylist) { track ->
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                colors = CardDefaults.defaultColors(
                                                    color = com.hypermusic.miuix.ui.components.songRowBackground(track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source)
                                                ),
                                                pressFeedbackType = PressFeedbackType.Tilt,
                                                showIndication = true,
                                                onClick = {
                                                    viewModel.playTrack(track)
                                                    showPlaylistSheet = false
                                                }
                                            ) {
                                                TrackItem(
                                                    track = track,
                                                    isPlaying = track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source,
                                                    onClick = {
                                                        viewModel.playTrack(track)
                                                        showPlaylistSheet = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                FloatingActionButton(
                                    onClick = { shouldScrollToCurrent = true },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = PlaylistSheetLayout.fabBottomMargin)
                                ) {
                                    Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = "定位到当前歌曲", tint = MiuixTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        if (screen is Screen.ListeningHistory) com.hypermusic.miuix.ui.pages.ListeningHistoryPage(viewModel,
                            onBack = { if (!navigateBack()) currentScreen = Screen.Main },
                            onSettings = { navigateTo(Screen.ListeningHistorySettings) },
                            onComment = { track -> navigateTo(Screen.Comment(track.id, track.title)) },
                            onArtist = { navigateTo(Screen.Artist(it)) },
                            onAlbum = { navigateTo(Screen.Album(it, false)) },
                            modifier = Modifier.then(secondaryLayerModifier))
                        else if (screen is Screen.LocalMusic) com.hypermusic.miuix.ui.pages.LocalMusicPage(
                            viewModel = viewModel, onBack = { if (!navigateBack()) currentScreen = Screen.Main },
                            onArtist = { navigateTo(Screen.Artist(it)) },
                            onAlbum = { id, qq -> navigateTo(Screen.Album(id, qq)) },
                            onComment = { track -> navigateTo(Screen.Comment(track.id, track.title, track.platform.qqSongId.takeIf { track.source == "qqmusic" && it > 0 })) },
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            modifier = Modifier.then(secondaryLayerModifier)
                        ) else com.hypermusic.miuix.ui.pages.SearchPage(viewModel, session = searchSession, listState = searchListState, onBack = {
                            if (!navigateBack()) currentScreen = Screen.Main
                        }, onPlaylist = { id, cover, title ->
                            viewModel.loadPlaylistDetail(id)
                            navigateTo(Screen.PlaylistDetail(cover, title))
                        }, onArtist = { navigateTo(Screen.Artist(it)) },
                            onAlbum = { id, qq -> navigateTo(Screen.Album(id, qq)) },
                            onComment = { track -> navigateTo(Screen.Comment(track.id, track.title, track.platform.qqSongId.takeIf { track.source == "qqmusic" && it > 0 })) },
                            modifier = Modifier.then(secondaryLayerModifier))
                    }
                }
                is Screen.PlaylistDetail -> {
                    Scaffold(
                        bottomBar = {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = androidx.compose.ui.BiasAlignment(floatingBarBias, 0f)
                            ) {
                            PlayerBar(
                                playerState = viewModel.playerState,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onPlayerBarClick = { showPlayerPage = true },
                                onSwipeUp = { showPlayerPage = true },
                            onSwipeLeft = { miniPlayerNext() },
                            onSwipeRight = { miniPlayerPrevious() },
                                onPlaylistClick = { showPlaylistSheet = true },
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedContent,
                                hasBottomBar = false,
                                hidePlaylistButton = viewModel.isFMMode || viewModel.isIntelligenceMode,
                            isFloatingStyle = useFloatingBar,
                            liquidBackdrop = secondaryFloatingLiquidBackdrop,
                            softGlassBackdrop = secondarySoftGlassBackdrop,
                            liquidAlpha = ThemeSettings.liquidGlassAlpha,
                            blurBackdrop = secondaryBlurBackdrop,
                            floatingProgress = playerBarFloatingProgress,
                            floatingBottomMargin = floatingNavigationBottomMargin,
                            modifier = tabletPlayerBarWidth
                            )
                            }
                        }
                    ) { padding ->
                        // 播放列表抽屉
                        val listState = rememberLazyListState()
                        var shouldScrollToCurrent by remember { mutableStateOf(false) }
                        
                        // 处理定位到当前歌曲
                        LaunchedEffect(shouldScrollToCurrent) {
                            if (shouldScrollToCurrent) {
                                val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                    it.id == viewModel.playerState.currentTrack?.id 
                                }
                                if (currentIndex >= 0) {
                                    listState.animateScrollToItem(currentIndex)
                                }
                                shouldScrollToCurrent = false
                            }
                        }
                        
                        // 打开抽屉时自动定位到正在播放的歌曲
                        LaunchedEffect(showPlaylistSheet) {
                            if (showPlaylistSheet) {
                                val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                    it.id == viewModel.playerState.currentTrack?.id 
                                }
                                if (currentIndex >= 0) {
                                    listState.scrollToItem(currentIndex)
                                }
                            }
                        }
                        
                        OverlayBottomSheet(
                            show = showPlaylistSheet,
                            title = "播放列表",
                            insideMargin = DpSize(12.dp, 0.dp),
                            startAction = null,
                            endAction = {
                                IconButton(
                                    onClick = { showPlaylistSheet = false }
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Close,
                                        contentDescription = "关闭",
                                        tint = MiuixTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            onDismissRequest = { showPlaylistSheet = false }
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (viewModel.currentPlaylist.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "暂无歌曲",
                                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(top = 8.dp, bottom = PlaylistSheetLayout.listBottomPadding)
                                    ) {
                                        items(viewModel.currentPlaylist) { track ->
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                colors = CardDefaults.defaultColors(
                                                    color = com.hypermusic.miuix.ui.components.songRowBackground(track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source)
                                                ),
                                                pressFeedbackType = PressFeedbackType.Tilt,
                                                showIndication = true,
                                                onClick = {
                                                    viewModel.playTrack(track)
                                                    showPlaylistSheet = false
                                                }
                                            ) {
                                                TrackItem(
                                                    track = track,
                                                    isPlaying = track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source,
                                                    onClick = {
                                                        viewModel.playTrack(track)
                                                        showPlaylistSheet = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                FloatingActionButton(
                                    onClick = { shouldScrollToCurrent = true },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = PlaylistSheetLayout.fabBottomMargin)
                                ) {
                                    Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = "定位到当前歌曲", tint = MiuixTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        val context = LocalContext.current
                        val favoritePlatform = com.hypermusic.miuix.data.api.PlatformManager.current
                        val favoriteQqAccount = com.hypermusic.miuix.data.api.QqMusicApi.dataAccountId
                        val favoriteNeteaseAccount = com.hypermusic.miuix.data.api.NeteaseApi.getCurrentUserId()
                        LaunchedEffect(favoritePlatform, favoriteQqAccount, favoriteNeteaseAccount, viewModel.playlistDetailState.detail?.info?.id) {
                            if (favoritePlatform == com.hypermusic.miuix.data.api.MusicPlatform.QQ) viewModel.loadQqFavorites()
                            else if (favoritePlatform == com.hypermusic.miuix.data.api.MusicPlatform.NETEASE) viewModel.loadUserPlaylists()
                        }
                        PlaylistDetailPage(
                            playlistDetail = viewModel.playlistDetailState.detail,
                            isLoading = viewModel.playlistDetailState.isLoading,
                            error = viewModel.playlistDetailState.error,
                            currentTrack = viewModel.playerState.currentTrack,
                            initialCoverUrl = screen.coverUrl,
                            initialTitle = screen.title,
                            sharedCoverKey = screen.sharedCoverKey,
                            isTopChart = screen.isTopChart,
                            showFavoritePlaylist = viewModel.canFavoritePlaylist(viewModel.playlistDetailState.detail, screen.isTopChart),
                            favoritePlaylistCollected = viewModel.isPlaylistCollected(viewModel.playlistDetailState.detail),
                            favoritePlaylistInProgress = viewModel.playlistFavoriteInProgress,
                            onFavoritePlaylist = { viewModel.favoriteCurrentPlaylist() },
                            onShuffleClick = { tracks ->
                                viewModel.shufflePlaylist(tracks)
                            },
                            isCloudDisk = viewModel.playlistDetailState.detail?.info?.id == "cloud_disk",
                            isLoadingMore = viewModel.isCloudDiskLoadingMore,
                            onLoadMore = { viewModel.loadMoreCloudDiskSongs() },
                            onRefresh = { viewModel.refreshPlaylistDetail() },
                            onBackClick = {
                                viewModel.clearPlaylistDetail()
                                if (!navigateBack()) {
                                    currentScreen = Screen.Main
                                }
                            },
                            onTrackClick = { track ->
                                // 点击歌曲时替换播放列表
                                val tracks = viewModel.playlistDetailState.detail?.tracks
                                if (tracks != null) {
                                    viewModel.playTrackWithMode(track, tracks)
                                } else {
                                    viewModel.playTrack(track)
                                }
                            },
                            onPlayAllClick = { tracks ->
                                if (tracks.isNotEmpty()) {
                                    viewModel.playTrackWithMode(tracks.first(), tracks)
                                }
                            },
                            onShare = { track ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, track.shareText())
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "分享歌曲"))
                            },
                            onCheckTrackLiked = { track -> viewModel.trackLiked(track) },
                            onSetTrackLiked = { track, liked -> viewModel.setTrackLiked(track, liked) },
                            onPlayNext = viewModel::addToPlayNext,
                            onDownload = { track -> viewModel.downloadCurrentTrack(track) },
                            onDownloadCover = { selected -> viewModel.downloadCover(selected) },


                            onNavigateToArtist = { artistId ->
                                val prefix = when (com.hypermusic.miuix.data.api.PlatformManager.current) {
                                    com.hypermusic.miuix.data.api.MusicPlatform.BODIAN -> "bodianartist_"
                                    com.hypermusic.miuix.data.api.MusicPlatform.KUGOU -> "kugouartist_"
                                    com.hypermusic.miuix.data.api.MusicPlatform.QISHUI -> "qishuiartist_"
                                    else -> ""
                                }
                                navigateTo(Screen.Artist(if (prefix.isNotEmpty() && !artistId.startsWith(prefix)) prefix + artistId.removePrefix("neartist_") else artistId))
                            },
                            onNavigateToAlbum = { albumId ->
                                navigateTo(Screen.Album(albumId, com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.QQ))
                            },
                            onNavigateToComment = { songId, songTitle ->
                                if (com.hypermusic.miuix.data.api.PlatformManager.current in setOf(com.hypermusic.miuix.data.api.MusicPlatform.NETEASE, com.hypermusic.miuix.data.api.MusicPlatform.QQ)) navigateTo(Screen.Comment(songId, songTitle))
                                else android.widget.Toast.makeText(context, "该平台的评论正在接入", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            isBackHandlerEnabled = !showPlayerPage,
                            modifier = Modifier.then(secondaryLayerModifier)
                        )
                    }
                }
            is Screen.Login -> {
                LoginPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onLoginSuccess = { cookies ->
                        NeteaseApi.setCookie(cookies)
                        isLoggedIn = true
                        currentScreen = Screen.Main
                        screenStack = emptyList()
                        viewModel.loadRecommendPlaylists()
                    }
                )
            }
            is Screen.QrLogin -> {
                val loginPlatform = com.hypermusic.miuix.data.api.PlatformManager.current
                if (loginPlatform in setOf(com.hypermusic.miuix.data.api.MusicPlatform.BODIAN, com.hypermusic.miuix.data.api.MusicPlatform.KUGOU, com.hypermusic.miuix.data.api.MusicPlatform.QISHUI)) {
                    com.hypermusic.miuix.ui.pages.AdditionalPlatformLoginPage(loginPlatform,
                        onBack = { if (!navigateBack()) currentScreen = Screen.Main },
                        onSuccess = { profileVersion++; viewModel.checkIfCurrentTrackLiked(); currentScreen = Screen.Main; screenStack = emptyList() })
                } else if (loginPlatform == com.hypermusic.miuix.data.api.MusicPlatform.QQ) {
                    com.hypermusic.miuix.ui.pages.QqLoginPage(onBack = { if (!navigateBack()) currentScreen = Screen.Main },
                        onSuccess = { viewModel.checkIfCurrentTrackLiked(); currentScreen = Screen.Main; screenStack = emptyList() })
                } else QrLoginPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onLoginSuccess = { nickname ->
                        isLoggedIn = true
                        currentScreen = Screen.Main
                        screenStack = emptyList()
                        viewModel.loadRecommendPlaylists()
                        viewModel.loadUserPlaylists()
                        viewModel.loadUserInfo()
                        // 保存当前账号到账号列表
                        NeteaseApi.saveCurrentAccount()
                    },
                    context = androidx.compose.ui.platform.LocalContext.current
                )
            }
            is Screen.ThemeSettings -> {
                ThemeSettingsPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    }
                )
            }
            is Screen.AppIcon -> {
                AppIconPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    }
                )
            }
            is Screen.PlayPageSettings -> {
                PlayPageSettingsPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    }
                )
            }
            is Screen.DownloadSettings -> {
                com.hypermusic.miuix.ui.pages.DownloadSettingsPage(onBack = { if (!navigateBack()) currentScreen = Screen.Main })
            }
            is Screen.CacheSettings -> {
                com.hypermusic.miuix.ui.pages.CacheSettingsPage(onBack = { if (!navigateBack()) currentScreen = Screen.Main })
            }
            is Screen.ListeningHistorySettings -> {
                com.hypermusic.miuix.ui.pages.ListeningHistorySettingsPage(onBack = { if (!navigateBack()) currentScreen = Screen.Main })
            }
            is Screen.SongSettings -> {
                SongSettingsPage(
                    viewModel = viewModel,
                    onSoundEffectsClick = { returnToPlayerFromSound = false; navigateTo(Screen.SoundEffects) },
                    onVocalSeparationClick = { navigateTo(Screen.VocalSeparation) },
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    }
                )
            }
            is Screen.SoundEffects -> {
                com.hypermusic.miuix.ui.pages.SoundEffectsPage(onBack = {
                    if (!navigateBack()) currentScreen = Screen.Main
                    if (returnToPlayerFromSound) { returnToPlayerFromSound = false; showPlayerPage = true }
                })
            }
            is Screen.VocalSeparation -> {
                com.hypermusic.miuix.ui.pages.VocalSeparationPage(onBack = {
                    if (!navigateBack()) currentScreen = Screen.Main
                    if (returnToPlayerFromVocalSeparation) {
                        returnToPlayerFromVocalSeparation = false
                        showPlayerPage = true
                    }
                })
            }
            is Screen.Backup -> {
                BackupPage(incomingBackup, onBackupConsumed, onBack = {
                    if (!navigateBack()) currentScreen = Screen.Main
                })
            }
            is Screen.About -> {
                AboutPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onOpenSourceClick = {
                        // TODO: 实现开放源代码许可页面
                    },
                    onViewHistory = { navigateTo(Screen.UpdateHistory) },
                    onDeveloperOptionsClick = { navigateTo(Screen.DeveloperOptions) }
                )
            }
            is Screen.DeveloperOptions -> {
                DeveloperOptionsPage(
                    currentTrack = viewModel.playerState.currentTrack,
                    lyricState = viewModel.lyricState,
                    onOpenOobe = onOpenOobe,
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    }
                )
            }
            is Screen.UpdateHistory -> {
                UpdateHistoryPage(
                    viewModel = viewModel,
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    }
                )
            }
            is Screen.LyriconAdapter -> {
                LyriconAdapterPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    }
                )
            }
            is Screen.LyricSettings -> {
                LyricSettingsPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onWordByWordLyricsChanged = {
                        viewModel.resyncLyricsToLyricon()
                    },
                    onLyricSettingsChanged = {
                        viewModel.loadLyrics()
                    },
                    onManageLyricUpgradesClick = {
                        navigateTo(Screen.LyricUpgradeManage)
                    },
                    onExclusionRulesClick = {
                        navigateTo(Screen.LyricRules)
                    },
                    onLyriconAdapterClick = { navigateTo(Screen.LyriconAdapter) },
                )
            }
            is Screen.LyricUpgradeManage -> {
                LyricUpgradeManagePage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onEntryRemoved = { removedId ->
                        if (viewModel.playerState.currentTrack?.id == removedId) {
                            viewModel.loadLyrics()
                        }
                    }
                )
            }
            is Screen.LyricRules -> {
                LyricExclusionRulesPage(
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onRulesChanged = {
                        viewModel.loadLyrics()
                    }
                )
            }
            is Screen.ManageAccounts -> {
                if (com.hypermusic.miuix.data.api.PlatformManager.current in setOf(com.hypermusic.miuix.data.api.MusicPlatform.BODIAN, com.hypermusic.miuix.data.api.MusicPlatform.KUGOU, com.hypermusic.miuix.data.api.MusicPlatform.QISHUI)) {
                    com.hypermusic.miuix.ui.pages.AdditionalAccountsPage(com.hypermusic.miuix.data.api.PlatformManager.current,
                        onBack = { if (!navigateBack()) currentScreen = Screen.Main },
                        onLogin = { navigateTo(Screen.QrLogin) }, onChanged = { viewModel.checkIfCurrentTrackLiked() },
                        onProfile = { navigateTo(Screen.Profile(it)) })
                } else if (com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.QQ) {
                    val qq = com.hypermusic.miuix.data.api.QqMusicApi
                    val context = LocalContext.current
                    val accounts = qq.accounts
                    val routingRevision = com.hypermusic.miuix.data.api.SharedPlaybackAccounts.revision.intValue
                    val sharedPlayback = com.hypermusic.miuix.data.api.SharedPlaybackAccounts.options(context, "qqmusic")
                    val playbackSelection = com.hypermusic.miuix.data.api.SharedPlaybackAccounts.current(context, "qqmusic")
                    ManageAccountsPage(
                        accounts = accounts.map { AccountInfo(it.credential.musicId, it.name, it.avatarUrl,
                            if (it.credential.loginType == 1) "微信登录" else "QQ登录") },
                        onBackClick = { if (!navigateBack()) currentScreen = Screen.Main },
                        onAccountClick = { id ->
                            navigateTo(Screen.Profile(id))
                        },
                        onLoginNewAccount = { navigateTo(Screen.QrLogin) },
                        activeAccountId = qq.dataAccountId,
                        playbackAccountIndex = sharedPlayback.indexOfFirst { it.selection == playbackSelection }.coerceAtLeast(0),
                        dataAccountIndex = accounts.indexOfFirst { it.credential.musicId == qq.dataAccountId }.coerceAtLeast(0),
                        playbackOptions = sharedPlayback.map { it.label }, playbackInterop = true,
                        onAccountSettingsChanged = { profileVersion++; viewModel.checkIfCurrentTrackLiked() },
                        onPlaybackAccountChange = { index -> sharedPlayback.getOrNull(index)?.let {
                            runCatching { com.hypermusic.miuix.data.api.SharedPlaybackAccounts.select(context, "qqmusic", it.selection) }
                                .onFailure { error -> android.widget.Toast.makeText(context, error.message ?: "切换账号失败", android.widget.Toast.LENGTH_SHORT).show() }
                        } },
                        onDataAccountChange = { index ->
                            accounts.getOrNull(index)?.let {
                                qq.switchDataAccount(it.credential.musicId)
                                viewModel.checkIfCurrentTrackLiked()
                            }
                        }
                    )
                } else {
                ManageAccountsPage(
                    accounts = NeteaseApi.getAccounts().map { account ->
                        AccountInfo(
                            userId = account.userId,
                            nickname = account.nickname,
                            avatarUrl = account.avatarUrl
                        )
                    },
                    onAccountSettingsChanged = { profileVersion++ },
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onAccountClick = { userId ->
                        navigateTo(Screen.Profile(userId))
                    },
                    onLoginNewAccount = {
                        // 保存当前账号的Cookie
                        NeteaseApi.saveCurrentAccount()
                        // 登录新账号
                        navigateTo(Screen.QrLogin)
                    },
                    playbackAccountIndex = viewModel.playbackAccountIndex,
                    dataAccountIndex = viewModel.dataAccountIndex,
                    onPlaybackAccountChange = { index ->
                        viewModel.updatePlaybackAccountIndex(index)
                    },
                    onDataAccountChange = { index ->
                        viewModel.updateDataAccountIndex(index)
                    }
                )
                }
            }
            is Screen.Profile -> {
                if (com.hypermusic.miuix.data.api.PlatformManager.current in setOf(com.hypermusic.miuix.data.api.MusicPlatform.BODIAN,
                        com.hypermusic.miuix.data.api.MusicPlatform.KUGOU, com.hypermusic.miuix.data.api.MusicPlatform.QISHUI)) {
                    com.hypermusic.miuix.ui.pages.AdditionalProfilePage(
                        platform = com.hypermusic.miuix.data.api.PlatformManager.current, selectedAccountId = screen.accountId,
                        onBack = { if (!navigateBack()) currentScreen = Screen.Main },
                        onRemoved = { viewModel.checkIfCurrentTrackLiked(); if (!navigateBack()) currentScreen = Screen.Main })
                } else if (com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.QQ) {
                    com.hypermusic.miuix.ui.pages.QqProfilePage(
                        selectedAccountId = screen.accountId,
                        onBackClick = { if (!navigateBack()) currentScreen = Screen.Main },
                        onLogout = {
                            com.hypermusic.miuix.data.api.QqMusicApi.logout(screen.accountId)
                            viewModel.checkIfCurrentTrackLiked()
                            if (!navigateBack()) currentScreen = Screen.Main
                        }
                    )
                } else {
                ProfilePage(
                    selectedAccountId = screen.accountId,
                    onBackClick = {
                        if (!navigateBack()) {
                            currentScreen = Screen.Main
                        }
                    },
                    onLogout = {
                        val playbackAccountId = NeteaseApi.getAccounts().getOrNull(viewModel.playbackAccountIndex)?.userId
                        val stillLoggedIn = NeteaseApi.removeAccount(screen.accountId)
                        isLoggedIn = stillLoggedIn
                        if (stillLoggedIn) {
                            viewModel.updatePlaybackAccountIndex(NeteaseApi.getAccounts()
                                .indexOfFirst { it.userId == playbackAccountId }.coerceAtLeast(0))
                            viewModel.refreshAccountState()
                        }
                        currentScreen = Screen.Main
                    },
                    isLoggedIn = isLoggedIn,
                    profileVersion = profileVersion
                )
                }
            }
            is Screen.Artist -> {
                Scaffold(
                    bottomBar = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = androidx.compose.ui.BiasAlignment(floatingBarBias, 0f)
                        ) {
                        PlayerBar(
                            playerState = viewModel.playerState,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onPlayerBarClick = { showPlayerPage = true },
                            onSwipeUp = { showPlayerPage = true },
                            onSwipeLeft = { miniPlayerNext() },
                            onSwipeRight = { miniPlayerPrevious() },
                            onPlaylistClick = { showPlaylistSheet = true },
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            hasBottomBar = false,
                            hidePlaylistButton = viewModel.isFMMode || viewModel.isIntelligenceMode,
                            isFloatingStyle = useFloatingBar,
                            liquidBackdrop = secondaryFloatingLiquidBackdrop,
                            softGlassBackdrop = secondarySoftGlassBackdrop,
                            liquidAlpha = ThemeSettings.liquidGlassAlpha,
                            blurBackdrop = secondaryBlurBackdrop,
                            floatingProgress = playerBarFloatingProgress,
                            floatingBottomMargin = floatingNavigationBottomMargin,
                            modifier = tabletPlayerBarWidth
                        )
                        }
                    }
                ) { padding ->
                    val context = LocalContext.current
                    // 播放列表抽屉
                    val artistPlaylistListState = rememberLazyListState()
                    var artistShouldScrollToCurrent by remember { mutableStateOf(false) }
                    
                    LaunchedEffect(artistShouldScrollToCurrent) {
                        if (artistShouldScrollToCurrent) {
                            val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                it.id == viewModel.playerState.currentTrack?.id 
                            }
                            if (currentIndex >= 0) {
                                artistPlaylistListState.animateScrollToItem(currentIndex)
                            }
                            artistShouldScrollToCurrent = false
                        }
                    }
                    
                    LaunchedEffect(showPlaylistSheet) {
                        if (showPlaylistSheet) {
                            val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                it.id == viewModel.playerState.currentTrack?.id 
                            }
                            if (currentIndex >= 0) {
                                artistPlaylistListState.scrollToItem(currentIndex)
                            }
                        }
                    }
                    
                    OverlayBottomSheet(
                        show = showPlaylistSheet,
                        title = "播放列表",
                        insideMargin = DpSize(12.dp, 0.dp),
                        startAction = null,
                        endAction = {
                            IconButton(
                                onClick = { showPlaylistSheet = false }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Close,
                                    contentDescription = "关闭",
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        onDismissRequest = { showPlaylistSheet = false }
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (viewModel.currentPlaylist.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "暂无歌曲",
                                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = artistPlaylistListState,
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(top = 8.dp, bottom = PlaylistSheetLayout.listBottomPadding)
                                ) {
                                    items(viewModel.currentPlaylist) { track ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            colors = CardDefaults.defaultColors(
                                                color = com.hypermusic.miuix.ui.components.songRowBackground(track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source)
                                            ),
                                            pressFeedbackType = PressFeedbackType.Tilt,
                                            showIndication = true,
                                            onClick = {
                                                viewModel.playTrack(track)
                                                showPlaylistSheet = false
                                            }
                                        ) {
                                            TrackItem(
                                                track = track,
                                                isPlaying = track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source,
                                                onClick = {
                                                    viewModel.playTrack(track)
                                                    showPlaylistSheet = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            FloatingActionButton(
                                onClick = { artistShouldScrollToCurrent = true },
                                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = PlaylistSheetLayout.fabBottomMargin)
                            ) {
                                Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = "定位到当前歌曲", tint = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                    ArtistPage(
                        artistId = screen.artistId,
                        onBackClick = {
                            if (!navigateBack()) {
                                currentScreen = Screen.Main
                            }
                        },
                        onTrackClick = { track, tracks ->
                            viewModel.playTrackWithMode(track, tracks)
                        },
                        onAlbumClick = { albumId, cover ->
                            val qq = screen.artistId.startsWith("qqartist_")
                            navigateTo(Screen.Album(albumId, qq, cover, com.hypermusic.miuix.ui.components.albumCoverKey(albumId, qq)))
                        },
                        currentTrack = viewModel.playerState.currentTrack,
                        currentPlaylist = viewModel.currentPlaylist,
                        isCurrentTrackLiked = viewModel.isCurrentTrackLiked,
                        onShare = { track ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, track.shareText())
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "分享歌曲"))
                        },
                        onLikeTrack = { track ->
                            viewModel.addTrackToFavorites(track) { isLiked ->
                                val message = if (isLiked) "已收藏" else "已取消收藏"
                                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        onPlayNext = viewModel::addToPlayNext,
                        onDownload = { track -> viewModel.downloadCurrentTrack(track) },
                        onDownloadCover = { selected -> viewModel.downloadCover(selected) },


                        onNavigateToArtist = { artistId ->
                            val prefix = when { screen.artistId.startsWith("bodianartist_") -> "bodianartist_"; screen.artistId.startsWith("kugouartist_") -> "kugouartist_"; screen.artistId.startsWith("qishuiartist_") -> "qishuiartist_"; else -> "" }
                            navigateTo(Screen.Artist(if (prefix.isNotEmpty() && !artistId.startsWith(prefix)) prefix + artistId.removePrefix("neartist_") else artistId))
                        },
                        onNavigateToAlbum = { albumId ->
                            navigateTo(Screen.Album(albumId, screen.artistId.startsWith("qqartist_")))
                        },
                        onNavigateToComment = { track ->
                            if (track.source in setOf("netease", "qqmusic")) navigateTo(Screen.Comment(track.id, track.title, track.platform.qqSongId.takeIf { track.source == "qqmusic" }))
                            else android.widget.Toast.makeText(context, "该平台的评论正在接入", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onPlayTrack = { track ->
                            viewModel.playTrack(track)
                        },
                        isBackHandlerEnabled = !showPlayerPage,
                        modifier = Modifier.then(secondaryLayerModifier)
                    )
                }
            }
            is Screen.Album -> {
                Scaffold(
                    bottomBar = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = androidx.compose.ui.BiasAlignment(floatingBarBias, 0f)
                        ) {
                        PlayerBar(
                            playerState = viewModel.playerState,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onPlayerBarClick = { showPlayerPage = true },
                            onSwipeUp = { showPlayerPage = true },
                            onSwipeLeft = { miniPlayerNext() },
                            onSwipeRight = { miniPlayerPrevious() },
                            onPlaylistClick = { showPlaylistSheet = true },
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            hasBottomBar = false,
                            hidePlaylistButton = viewModel.isFMMode || viewModel.isIntelligenceMode,
                            isFloatingStyle = useFloatingBar,
                            liquidBackdrop = secondaryFloatingLiquidBackdrop,
                            softGlassBackdrop = secondarySoftGlassBackdrop,
                            liquidAlpha = ThemeSettings.liquidGlassAlpha,
                            blurBackdrop = secondaryBlurBackdrop,
                            floatingProgress = playerBarFloatingProgress,
                            floatingBottomMargin = floatingNavigationBottomMargin,
                            modifier = tabletPlayerBarWidth
                        )
                        }
                    }
                ) { padding ->
                    val context = LocalContext.current
                    // 播放列表抽屉
                    val albumPlaylistListState = rememberLazyListState()
                    var albumShouldScrollToCurrent by remember { mutableStateOf(false) }
                    
                    LaunchedEffect(albumShouldScrollToCurrent) {
                        if (albumShouldScrollToCurrent) {
                            val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                it.id == viewModel.playerState.currentTrack?.id 
                            }
                            if (currentIndex >= 0) {
                                albumPlaylistListState.animateScrollToItem(currentIndex)
                            }
                            albumShouldScrollToCurrent = false
                        }
                    }
                    
                    LaunchedEffect(showPlaylistSheet) {
                        if (showPlaylistSheet) {
                            val currentIndex = viewModel.currentPlaylist.indexOfFirst { 
                                it.id == viewModel.playerState.currentTrack?.id 
                            }
                            if (currentIndex >= 0) {
                                albumPlaylistListState.scrollToItem(currentIndex)
                            }
                        }
                    }
                    
                    OverlayBottomSheet(
                        show = showPlaylistSheet,
                        title = "播放列表",
                        insideMargin = DpSize(12.dp, 0.dp),
                        startAction = null,
                        endAction = {
                            IconButton(
                                onClick = { showPlaylistSheet = false }
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Close,
                                    contentDescription = "关闭",
                                    tint = MiuixTheme.colorScheme.onSurface
                                )
                            }
                        },
                        onDismissRequest = { showPlaylistSheet = false }
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (viewModel.currentPlaylist.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "暂无歌曲",
                                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = albumPlaylistListState,
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(top = 8.dp, bottom = PlaylistSheetLayout.listBottomPadding)
                                ) {
                                    items(viewModel.currentPlaylist) { track ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            colors = CardDefaults.defaultColors(
                                                color = com.hypermusic.miuix.ui.components.songRowBackground(track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source)
                                            ),
                                            pressFeedbackType = PressFeedbackType.Tilt,
                                            showIndication = true,
                                            onClick = {
                                                viewModel.playTrack(track)
                                                showPlaylistSheet = false
                                            }
                                        ) {
                                            TrackItem(
                                                track = track,
                                                isPlaying = track.id == viewModel.playerState.currentTrack?.id && track.source == viewModel.playerState.currentTrack?.source,
                                                onClick = {
                                                    viewModel.playTrack(track)
                                                    showPlaylistSheet = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            FloatingActionButton(
                                onClick = { albumShouldScrollToCurrent = true },
                                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = PlaylistSheetLayout.fabBottomMargin)
                            ) {
                                Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = "定位到当前歌曲", tint = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                    AlbumPage(
                        albumId = screen.albumId,
                        isQq = screen.qq,
                        initialCoverUrl = screen.initialCoverUrl,
                        sharedCoverKey = screen.sharedCoverKey,
                        onBackClick = {
                            if (!navigateBack()) {
                                currentScreen = Screen.Main
                            }
                        },
                        onTrackClick = { track, tracks ->
                            viewModel.playTrackWithMode(track, tracks, fromAlbum = true)
                        },
                        onPlayAllClick = { tracks ->
                            if (tracks.isNotEmpty()) {
                                viewModel.playTrackWithMode(tracks.first(), tracks, fromAlbum = true)
                            }
                        },
                        onShuffleClick = { tracks -> viewModel.shufflePlaylist(tracks, fromAlbum = true) },
                        onAlbumFavorited = {
                            when (com.hypermusic.miuix.data.api.PlatformManager.current) {
                                com.hypermusic.miuix.data.api.MusicPlatform.QQ -> viewModel.loadQqFavoriteAlbums(force = true)
                                com.hypermusic.miuix.data.api.MusicPlatform.NETEASE -> viewModel.loadUserAlbums()
                                else -> Unit
                            }
                        },
                        currentTrack = viewModel.playerState.currentTrack,
                        currentPlaylist = viewModel.currentPlaylist,
                        isCurrentTrackLiked = viewModel.isCurrentTrackLiked,
                        onShare = { track ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, track.shareText())
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "分享歌曲"))
                        },
                        onCheckTrackLiked = { viewModel.trackLiked(it) },
                        onSetTrackLiked = { track, liked -> viewModel.setTrackLiked(track, liked) },
                        onPlayNext = viewModel::addToPlayNext,
                        onDownload = { viewModel.downloadCurrentTrack(it) },
                        onDownloadCover = { selected -> viewModel.downloadCover(selected) },


                        onNavigateToArtist = { artistId ->
                            if (com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.BODIAN) navigateTo(Screen.Artist("bodianartist_${artistId.removePrefix("neartist_")}"))
                            else if (com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.KUGOU) navigateTo(Screen.Artist("kugouartist_${artistId.removePrefix("neartist_")}"))
                            else if (com.hypermusic.miuix.data.api.PlatformManager.current == com.hypermusic.miuix.data.api.MusicPlatform.QISHUI) navigateTo(Screen.Artist("qishuiartist_${artistId.removePrefix("neartist_")}"))
                            else if (com.hypermusic.miuix.data.api.PlatformManager.current in setOf(com.hypermusic.miuix.data.api.MusicPlatform.NETEASE, com.hypermusic.miuix.data.api.MusicPlatform.QQ)) navigateTo(Screen.Artist(artistId))
                            else android.widget.Toast.makeText(context, "该平台的歌手页正在接入", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onNavigateToComment = { track ->
                            if (track.source in setOf("netease", "qqmusic")) navigateTo(Screen.Comment(track.id, track.title, track.platform.qqSongId.takeIf { track.source == "qqmusic" && it > 0 }))
                            else android.widget.Toast.makeText(context, "该平台的评论正在接入", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onPlayTrack = { track ->
                            viewModel.playTrack(track)
                        },
                        isBackHandlerEnabled = !showPlayerPage,
                        modifier = Modifier.then(secondaryLayerModifier)
                    )
                }
            }
            is Screen.Comment -> {
                Scaffold(
                    bottomBar = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = androidx.compose.ui.BiasAlignment(floatingBarBias, 0f)
                        ) {
                        PlayerBar(
                            playerState = viewModel.playerState,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onPlayerBarClick = { showPlayerPage = true },
                            onSwipeUp = { showPlayerPage = true },
                            onSwipeLeft = { miniPlayerNext() },
                            onSwipeRight = { miniPlayerPrevious() },
                            onPlaylistClick = { showPlaylistSheet = true },
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            hasBottomBar = false,
                            hidePlaylistButton = viewModel.isFMMode || viewModel.isIntelligenceMode,
                            isFloatingStyle = useFloatingBar,
                            liquidBackdrop = secondaryFloatingLiquidBackdrop,
                            softGlassBackdrop = secondarySoftGlassBackdrop,
                            liquidAlpha = ThemeSettings.liquidGlassAlpha,
                            blurBackdrop = secondaryBlurBackdrop,
                            floatingProgress = playerBarFloatingProgress,
                            floatingBottomMargin = floatingNavigationBottomMargin,
                            modifier = tabletPlayerBarWidth
                        )
                        }
                    }
                ) { padding ->
                    val commentTrack = listOfNotNull(viewModel.playerState.currentTrack)
                        .plus(viewModel.playlistDetailState.detail?.tracks.orEmpty())
                        .firstOrNull { it.id == screen.songId }
                    if (screen.qqSongId != null || commentTrack?.source == "qqmusic") {
                        com.hypermusic.miuix.ui.pages.QqCommentPage(
                            screen.qqSongId ?: commentTrack?.platform?.qqSongId ?: 0L, screen.songTitle,
                            onBack = { if (!navigateBack()) currentScreen = Screen.Main },
                            modifier = secondaryLayerModifier,
                            isBackHandlerEnabled = !showPlayerPage
                        )
                    } else CommentPage(
                        songId = screen.songId,
                        songTitle = screen.songTitle,
                        onBackClick = {
                            if (!navigateBack()) {
                                currentScreen = Screen.Main
                            }
                        },
                        modifier = Modifier.then(secondaryLayerModifier)
                    )
                }
            }
            }
        }
        }

        // 播放器页面覆盖层 - 使用可滑动的底部弹出层
        var isPlayerDrawerOpen by remember { mutableStateOf(false) }
        SwipeablePlayerSheet(
            isVisible = showPlayerPage,
            coverDrag = playerCoverDrag,
            onDismiss = { showPlayerPage = false },
            enableSwipeToDismiss = !isPlayerDrawerOpen && trackForPlaylistPicker == null
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                com.hypermusic.miuix.ui.components.LocalCoverTransitionScope provides this@SharedTransitionLayout,
                com.hypermusic.miuix.ui.components.LocalCoverVisibilityScope provides this,
                com.hypermusic.miuix.ui.components.LocalCoverCorners provides coverCorners,
                com.hypermusic.miuix.ui.components.LocalPlayerCoverDrag provides playerCoverDrag,
                com.hypermusic.miuix.ui.components.LocalOpenTrackPlaylistPicker provides openPlaylistPicker,
                LocalScaffoldBackgroundLayer provides null,
            ) {
                val context = LocalContext.current
                PlayerPage(
                    viewModel = viewModel,
                    playerState = viewModel.playerState,
                    lyricState = viewModel.lyricState,
                    currentPlaylist = viewModel.currentPlaylist,
                    isCurrentTrackLiked = viewModel.isCurrentTrackLiked,
                    isFMMode = viewModel.isFMMode,
                    isIntelligenceMode = viewModel.isIntelligenceMode,
                    isVipAccount = viewModel.userVipType > 0,
                    onBackClick = { showPlayerPage = false },
                    onTogglePlayPause = { viewModel.togglePlayPause() },
                    onPrevious = {
                        when {
                            viewModel.isFMMode -> viewModel.fmPlayPrevious()
                            viewModel.isIntelligenceMode -> viewModel.intelligencePlayPrevious()
                            else -> viewModel.playPrevious()
                        }
                    },
                    onNext = {
                        when {
                            viewModel.isFMMode -> viewModel.fmPlayNext()
                            viewModel.isIntelligenceMode -> viewModel.intelligencePlayNext()
                            else -> viewModel.playNext()
                        }
                    },
                    onSeekTo = { position -> viewModel.seekTo(position) },
                    onDownload = { viewModel.downloadCurrentTrack() },
                    onDownloadCover = { viewModel.downloadCover(viewModel.playerState.currentTrack) },


                    onShare = {
                        val track = viewModel.playerState.currentTrack
                        if (track != null) {
                            val shareText = track.shareText()
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, null)
                            context.startActivity(shareIntent)
                        }
                    },
                    onPlayTrack = { track -> viewModel.playTrack(track) },
                    onLoadLyrics = { viewModel.loadLyrics() },
                    onNavigateToSoundEffects = {
                        returnToPlayerFromSound = true
                        showPlayerPage = false
                        navigateTo(Screen.SoundEffects)
                    },
                    onOpenSystemUI = {
                        when (com.hypermusic.miuix.ui.util.MediaOutputLauncher.open(context)) {
                            com.hypermusic.miuix.ui.util.MediaOutputLauncher.Result.BLUETOOTH_SETTINGS ->
                                android.widget.Toast.makeText(context, "系统未提供音频输出切换器，已打开蓝牙设置", android.widget.Toast.LENGTH_SHORT).show()
                            com.hypermusic.miuix.ui.util.MediaOutputLauncher.Result.UNAVAILABLE ->
                                android.widget.Toast.makeText(context, "此设备未提供可用的音频输出切换器", android.widget.Toast.LENGTH_SHORT).show()
                            else -> Unit
                        }
                    },
                    onLikeTrack = {
                        viewModel.likeCurrentTrack { isLiked ->
                            val message = if (isLiked) "已收藏" else "已取消收藏"
                            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDrawerStateChanged = { isOpen -> isPlayerDrawerOpen = isOpen },
                    onNavigateToVocalSeparation = {
                        returnToPlayerFromVocalSeparation = true
                        showPlayerPage = false
                        navigateTo(Screen.VocalSeparation)
                    },
                    onNavigateToArtist = { artistId ->
                        showPlayerPage = false
                        val prefix = when (viewModel.playerState.currentTrack?.source) {
                            "qqmusic" -> "qqartist_"; "bodian" -> "bodianartist_"; "kugou" -> "kugouartist_"; "qishui" -> "qishuiartist_"; else -> ""
                        }
                        val id = if (prefix.isNotEmpty() && !artistId.startsWith(prefix)) prefix + artistId.removePrefix("neartist_") else artistId
                        navigateTo(Screen.Artist(id))
                    },
                    onNavigateToAlbum = { albumId ->
                        showPlayerPage = false
                        navigateTo(Screen.Album(albumId, viewModel.playerState.currentTrack?.source == "qqmusic"))
                    },
                    onNavigateToComment = { songId, songTitle ->
                        showPlayerPage = false
                        navigateTo(Screen.Comment(songId, songTitle))
                    },
                    playMode = viewModel.playMode,
                    onSwitchPlayMode = { viewModel.switchPlayMode() }
                )
            }
        }
        com.hypermusic.miuix.ui.pages.PlayerCoverDragOverlay(playerCoverDrag)
        trackForPlaylistPicker?.let { track ->
            // Register this overlay when opened so it is layered above the existing More sheet.
            com.hypermusic.miuix.ui.pages.AddTrackToPlaylistSheet(
                show = showPlaylistPicker,
                track = track,
                onDismiss = { showPlaylistPicker = false },
                onDismissFinished = { if (!showPlaylistPicker) trackForPlaylistPicker = null },
                onSaved = viewModel::onTracksAddedToPlaylists,
            )
        }
        com.hypermusic.miuix.ui.pages.DownloadSheet()
    }
}
}

@Composable
private fun FloatingTabsBar(
    modifier: Modifier = Modifier,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    backdrop: Backdrop,
    softGlassBackdrop: SoftGlassBackdrop?,
    isBlurEnabled: Boolean,
    tabs: List<String>,
    icons: List<ImageVector>
) {
    if (softGlassBackdrop != null) {
        val items = remember(tabs, icons) { tabs.zip(icons) { label, icon -> GlassNavigationItem(icon, label) } }
        GlassNavigationBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelected,
            backdrop = softGlassBackdrop,
            modifier = modifier.width((76 * items.size + 8).dp),
            defaultWindowInsetsPadding = false,
        )
        return
    }
    FloatingBottomBar(
        modifier = modifier,
        selectedIndex = selectedIndex,
        onSelected = onSelected,
        backdrop = backdrop,
        tabsCount = tabs.size,
        isBlurEnabled = isBlurEnabled,
        glassAlpha = ThemeSettings.liquidGlassAlpha
    ) { activateTab ->
        tabs.forEachIndexed { index, tab ->
            FloatingBottomBarItem(
                selected = selectedIndex == index,
                onClick = { activateTab(index) },
                modifier = Modifier.defaultMinSize(minWidth = 76.dp)
            ) {
                Icon(
                    imageVector = icons[index],
                    contentDescription = tab
                )
                Text(
                    text = tab,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible
                )
            }
        }
    }
}
