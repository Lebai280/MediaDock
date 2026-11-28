package com.lovelev.mediadock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import com.lovelev.mediadock.ui.search.SearchScreen
import com.lovelev.mediadock.ui.search.SearchViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.collectAsState
import com.lovelev.mediadock.ui.AppViewModel
import com.lovelev.mediadock.ui.history.HistoryScreen
import com.lovelev.mediadock.ui.history.HistoryViewModel
import com.lovelev.mediadock.ui.mine.MineScreen
import com.lovelev.mediadock.ui.theme.resolveDark
import com.lovelev.mediadock.ui.theme.ThemeMode
import com.lovelev.mediadock.ui.browse.BrowserScreen
import com.lovelev.mediadock.ui.browse.BrowserViewModel
import com.lovelev.mediadock.ui.common.LocalSnackbarHost
import com.lovelev.mediadock.ui.common.rememberHapticTick
import com.lovelev.mediadock.ui.detail.DetailScreen
import com.lovelev.mediadock.ui.detail.DetailViewModel
import com.lovelev.mediadock.ui.favorites.FavoritesScreen
import com.lovelev.mediadock.ui.favorites.FavoritesViewModel
import com.lovelev.mediadock.ui.library.LibraryScreen
import com.lovelev.mediadock.ui.library.LibraryViewModel
import com.lovelev.mediadock.ui.nav.PlayerImmersive
import com.lovelev.mediadock.ui.nav.PlayerOrientation
import com.lovelev.mediadock.ui.nav.Routes
import com.lovelev.mediadock.ui.nav.SystemBarAppearance
import com.lovelev.mediadock.ui.nav.UiFactories
import com.lovelev.mediadock.ui.playlist.PlaylistDetailScreen
import com.lovelev.mediadock.ui.playlist.PlaylistDetailViewModel
import com.lovelev.mediadock.ui.playlist.PlaylistsScreen
import com.lovelev.mediadock.ui.playlist.PlaylistsViewModel
import com.lovelev.mediadock.ui.source.SourcesScreen
import com.lovelev.mediadock.ui.source.SourcesViewModel
import com.lovelev.mediadock.ui.player.MiniPlayerBar
import com.lovelev.mediadock.ui.player.NowPlayingViewModel
import com.lovelev.mediadock.ui.player.PlayerScreen
import com.lovelev.mediadock.ui.player.PlayerViewModel
import com.lovelev.mediadock.ui.settings.LogScreen
import com.lovelev.mediadock.ui.settings.CapabilitiesScreen
import com.lovelev.mediadock.ui.settings.CapabilitiesViewModel
import com.lovelev.mediadock.ui.settings.SettingsScreen
import com.lovelev.mediadock.ui.settings.SettingsViewModel
import com.lovelev.mediadock.ui.source.AddSourceScreen
import com.lovelev.mediadock.ui.source.SourceViewModel
import com.lovelev.mediadock.ui.theme.MediaDockTheme
import com.lovelev.mediadock.ui.theme.Motion

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = (application as MediaDockApp).container
        // 组装根：容器只在这里用，用于创建应用级 ViewModel 与页面工厂；
        // 下面的 composable 只拿 AppViewModel / UiFactories。
        val appVmFactory = AppViewModel.factory(container)
        val uiFactories = UiFactories(container)

        setContent {
            val appVm: AppViewModel = viewModel(factory = appVmFactory)

            // 主题三态：跟随系统 / 浅色 / 深色（设置 → 外观 里切）
            val storedMode by appVm.themeMode.collectAsState()
            val themeMode = ThemeMode.fromStored(storedMode)
            val accentPref by appVm.accent.collectAsState()
            val accentTheme = when (accentPref) {
                com.lovelev.mediadock.data.prefs.AccentChoice.NEUTRAL ->
                    com.lovelev.mediadock.ui.theme.AccentTheme.NEUTRAL
                else -> com.lovelev.mediadock.ui.theme.AccentTheme.LIME
            }

            MediaDockTheme(darkTheme = themeMode.resolveDark(), accent = accentTheme) {
                val navController = rememberNavController()

                val start = appVm.startRoute.collectAsState().value
                if (start != null) {
                    HomeScaffold(
                        navController = navController,
                        start = start,
                        appVm = appVm,
                        factories = uiFactories,
                        darkTheme = themeMode.resolveDark(),
                    )
                }
            }
        }
    }
}

/** 三个 Tab：媒体库在最左，启动也落在它上面。label 存资源 id，切换逻辑按 route 判断。 */
private data class HomeTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector? = null,
    val isSearch: Boolean = false,
)

private val TABS = listOf(
    HomeTab(Routes.LIBRARY, R.string.nav_library, Icons.Filled.Home),
    HomeTab(
        Routes.FAVORITES,
        R.string.nav_favorites,
        Icons.Filled.FavoriteBorder,
        Icons.Filled.Favorite,
    ),
    HomeTab(Routes.SEARCH, R.string.nav_search, Icons.Filled.Search, isSearch = true),
    HomeTab(Routes.MINE, R.string.nav_mine, Icons.Filled.Person),
)

/**
 * 底部四个 Tab：媒体库 / 收藏 / 浏览 / 设置。
 * 详情页和播放页不放 Tab —— 它们是压进去的页面，各自全屏。
 */
@Composable
private fun HomeScaffold(
    navController: NavHostController,
    start: String,
    appVm: AppViewModel,
    factories: UiFactories,
    darkTheme: Boolean,
) {
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val onTab = TABS.any { it.route == currentRoute && !it.isSearch }
    val tick = rememberHapticTick()

    val densityPref by appVm.listDensity.collectAsState()
    val appDensity = when (densityPref) {
        com.lovelev.mediadock.data.prefs.ListDensity.COMPACT -> com.lovelev.mediadock.ui.theme.AppDensity.COMPACT
        else -> com.lovelev.mediadock.ui.theme.AppDensity.COMFORTABLE
    }

    // 迷你播放条挂在外壳上（活动级），不会因为进出播放页被清掉。
    // 播放页自己不显示它 —— 那里整屏都在播，再挂一条是多余的。
    val nowPlaying: NowPlayingViewModel =
        viewModel(factory = factories.nowPlaying)
    val showMini = currentRoute != null &&
        currentRoute != Routes.PLAYER &&
        currentRoute != Routes.ADD_SOURCE

    // 播放页自动横屏、离开时还回系统（见 PlayerOrientation 里的注释，别挪回播放页里）
    PlayerOrientation(currentRoute)
    PlayerImmersive(currentRoute)
    // 详情页整页深色，系统栏图标必须是浅色；其余页面跟随 App 主题
    SystemBarAppearance(currentRoute, darkTheme)

    // 全局提示宿主：删除后可撤销、错误可重试。页面通过 LocalSnackbarHost 取用。
    val snackbarHostState = remember { SnackbarHostState() }

    CompositionLocalProvider(
        com.lovelev.mediadock.ui.theme.LocalAppDensity provides appDensity,
        com.lovelev.mediadock.ui.theme.LocalDensitySetter provides { next ->
            appVm.setListDensity(
                when (next) {
                    com.lovelev.mediadock.ui.theme.AppDensity.COMPACT ->
                        com.lovelev.mediadock.data.prefs.ListDensity.COMPACT
                    else -> com.lovelev.mediadock.data.prefs.ListDensity.COMFORTABLE
                },
            )
        },
        com.lovelev.mediadock.ui.theme.LocalAccentSetter provides { next ->
            appVm.setAccent(
                when (next) {
                    com.lovelev.mediadock.ui.theme.AccentTheme.NEUTRAL ->
                        com.lovelev.mediadock.data.prefs.AccentChoice.NEUTRAL
                    else -> com.lovelev.mediadock.data.prefs.AccentChoice.LIME
                },
            )
        },
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // 尺寸对齐 NagoMusic：底栏 56dp + 迷你条 52dp + 缝 6dp + 离底 6dp。
            // M3 的 NavigationBar 默认 80dp（内部是 defaultMinSize，所以外面给 .height 能压下来），
            // 80 在手机上明显偏高。
            Column(modifier = Modifier.navigationBarsPadding()) {
                AnimatedVisibility(
                    // 停止播放时标题变 null，也要走退出动画，而不是瞬间塌掉
                    visible = showMini && nowPlaying.title != null,
                    enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
                ) {
                    Column {
                        Spacer(Modifier.height(6.dp))
                        MiniPlayerBar(
                            vm = nowPlaying,
                            onOpen = {
                                // 进程被杀过的话 playbackSelection 是空的（它只在内存里）——
                                // 先从控制器把队列读回来，否则播放页会显示「没有选中要播放的文件」
                                nowPlaying.syncSelection()
                                navController.navigate(Routes.PLAYER)
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }
                if (onTab) {
                    // 扁平底栏：图标 + 小字，四个等宽目的地；强调色只给选中态。
                    Surface(color = MaterialTheme.colorScheme.background) {
                        Column {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TABS.forEach { tab ->
                                    TabItem(
                                        tab = tab,
                                        currentRoute = currentRoute,
                                        navController = navController,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { insets ->
        // 播放页不套 Scaffold 的内边距 —— 不然视频会被状态栏/导航栏夹出黑边（用户提过）。
        // 详情页也一样：它本身是深色整页（海报取色铺满），套内边距会在上下露出窗口底色，
        // 看起来就是两条白边（2026-10-17 用户反馈）。内边距改由详情页自己处理。
        val contentModifier =
            if (currentRoute == Routes.PLAYER || currentRoute == Routes.DETAIL) {
                Modifier
            } else {
                Modifier.padding(insets)
            }
        CompositionLocalProvider(LocalSnackbarHost provides snackbarHostState) {
            AppNavHost(
                navController = navController,
                startRoute = start,
                modifier = contentModifier,
                appVm = appVm,
                factories = factories,
            )
        }
    }
    }
}

/**
 * 拿文字当图标：这个 App 还没有图标体系，硬留一个空图标位反而把标签挤歪，
 * 选中态交给 Material3 自带的指示器。
 */
/**
 * 切到某个 Tab。和 Tab 栏里那个点击逻辑必须一致 —— 两处都直接 navigate 的话，
 * 回退栈会越堆越深（同一个 Tab 点十次就是十条记录）。
 */
private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TabItem(
    tab: HomeTab,
    currentRoute: String?,
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val selected = currentRoute == tab.route
    val label = androidx.compose.ui.res.stringResource(tab.labelRes)
    val tick = rememberHapticTick()
    val color = if (selected) {
        MaterialTheme.colorScheme.onBackground
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (tab.isSearch) {
                    tick()
                    navController.navigate(Routes.SEARCH)
                } else if (!selected) {
                    tick()
                    navController.switchTab(tab.route)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon ?: tab.icon else tab.icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    startRoute: String,
    modifier: Modifier,
    appVm: AppViewModel,
    factories: UiFactories,
) {
    // 401/429 之后唯一的出口（以及设置页的「退出登录」）：回数据源页重填密码。
    // 用 graph.id 弹整个图 —— 底部 Tab 切换会把根页面从回退栈里弹掉（saveState），
    // 所以不能指望 popUpTo(BROWSE) 能清干净。
    val relogin: () -> Unit = {
        appVm.relogin() // 仓库是应用作用域的，封锁不会自己消失，得显式解开
        navController.navigate(Routes.ADD_SOURCE) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    val openDetail: (List<String>) -> Unit = { paths ->
        appVm.selectDetail(paths)
        navController.navigate(Routes.DETAIL)
    }

    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = modifier,
        // 页面切换：淡入 + 一点点横向位移。幅度很小（1/20 屏宽），只为不硬切。
        enterTransition = {
            fadeIn(tween(Motion.normal)) + slideInHorizontally(tween(Motion.normal)) { it / 20 }
        },
        exitTransition = { fadeOut(tween(Motion.fast)) },
        // 返回只做淡入淡出：详情页内容重（大图 + 长列表），叠加横移动画时掉帧明显
        popEnterTransition = { fadeIn(tween(Motion.fast)) },
        popExitTransition = { fadeOut(tween(Motion.fast)) },
    ) {
        composable(Routes.ADD_SOURCE) {
            val vm: SourceViewModel = viewModel(factory = factories.sourceForm)
            AddSourceScreen(
                vm = vm,
                onConnected = {
                    val previous = navController.previousBackStackEntry?.destination?.route
                    if (previous == Routes.SOURCES || previous == Routes.EDIT_SOURCE) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Routes.LIBRARY) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable(Routes.SOURCES) {
            val vm: SourcesViewModel = viewModel(factory = factories.sources)
            SourcesScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.ADD_SOURCE) },
                onEdit = { id -> navController.navigate("edit_source/$id") },
            )
        }

        composable(Routes.EDIT_SOURCE) { entry ->
            val id = entry.arguments?.getString("id")
            if (id != null) {
                val vm: SourceViewModel = viewModel(factory = factories.sourceForm)
                LaunchedEffect(id) { vm.loadForEdit(id) }
                AddSourceScreen(vm = vm, onConnected = { navController.popBackStack() })
            }
        }

        composable(Routes.LIBRARY) {
            val vm: LibraryViewModel = viewModel(factory = factories.library)
            LibraryScreen(
                vm = vm,
                onOpenDetail = openDetail,
                onAddSource = { navController.navigate(Routes.ADD_SOURCE) },
                onRelogin = relogin,
            )
        }

        composable(Routes.FAVORITES) {
            val vm: FavoritesViewModel = viewModel(factory = factories.favorites)
            FavoritesScreen(vm = vm, onOpenDetail = openDetail)
        }

        composable(Routes.BROWSE) {
            val vm: BrowserViewModel = viewModel(factory = factories.browser)
            BrowserScreen(
                vm = vm,
                onPlay = { path, queue ->
                    appVm.selectPlayback(path, queue)
                    navController.navigate(Routes.PLAYER)
                },
                onRelogin = relogin,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(factory = factories.settings)
            SettingsScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenSources = { navController.navigate(Routes.SOURCES) },
                onLoggedOut = relogin,
                onOpenLogs = { navController.navigate(Routes.LOGS) },
                onOpenCapabilities = { navController.navigate(Routes.CAPABILITIES) },
            )
        }

        composable(Routes.LOGS) {
            LogScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.CAPABILITIES) {
            val vm: CapabilitiesViewModel = viewModel(factory = factories.capabilities)
            CapabilitiesScreen(vm = vm, onBack = { navController.popBackStack() })
        }

        if (BuildConfig.DEBUG) {
            composable(Routes.UI_GALLERY) {
                com.lovelev.mediadock.ui.preview.UiGalleryScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }

        composable(Routes.MINE) {
            val vm: LibraryViewModel = viewModel(factory = factories.library)
            MineScreen(
                vm = vm,
                onOpenFavorites = { navController.switchTab(Routes.FAVORITES) },
                onOpenHistory = { navController.navigate(Routes.HISTORY) },
                onOpenPlaylists = { navController.navigate(Routes.PLAYLISTS) },
                onOpenBrowse = { navController.navigate(Routes.BROWSE) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenLogs = { navController.navigate(Routes.LOGS) },
                onOpenGallery = { navController.navigate(Routes.UI_GALLERY) },
            )
        }

        composable(Routes.SEARCH) {
            val vm: SearchViewModel = viewModel(factory = factories.search)
            SearchScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenDetail = openDetail,
            )
        }

        composable(Routes.HISTORY) {
            val vm: HistoryViewModel = viewModel(factory = factories.history)
            HistoryScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onPlay = { path, queue ->
                    appVm.selectPlayback(path, queue)
                    navController.navigate(Routes.PLAYER)
                },
            )
        }

        composable(Routes.PLAYLISTS) {
            val vm: PlaylistsViewModel = viewModel(factory = factories.playlists)
            PlaylistsScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpen = { id -> navController.navigate("playlist/$id") },
            )
        }

        composable(Routes.PLAYLIST) { entry ->
            val id = entry.arguments?.getString("id")?.toLongOrNull()
            if (id != null) {
                val vm: PlaylistDetailViewModel =
                    viewModel(factory = factories.playlistDetail(id))
                PlaylistDetailScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onPlay = { path, queue ->
                        appVm.selectPlayback(path, queue)
                        navController.navigate(Routes.PLAYER)
                    },
                )
            }
        }

        composable(Routes.DETAIL) {
            val vm: DetailViewModel = viewModel(factory = factories.detail)
            DetailScreen(
                vm = vm,
                onPlay = { path, queue ->
                    appVm.selectPlayback(path, queue)
                    navController.navigate(Routes.PLAYER)
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.PLAYER) {
            val vm: PlayerViewModel = viewModel(factory = factories.player)
            PlayerScreen(vm)
        }
    }
}
