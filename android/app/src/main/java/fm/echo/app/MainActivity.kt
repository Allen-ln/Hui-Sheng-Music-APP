package fm.echo.app

import android.os.Bundle
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.AlbumListSpec
import fm.echo.app.data.Api
import fm.echo.app.data.Session
import fm.echo.app.player.PlaybackManager
import fm.echo.app.ui.AlbumDetailScreen
import fm.echo.app.ui.AlbumListScreen
import fm.echo.app.ui.AuthScreen
import fm.echo.app.ui.DiscoverScreen
import fm.echo.app.ui.Echo
import fm.echo.app.ui.FavoritesScreen
import fm.echo.app.ui.HistoryScreen
import fm.echo.app.ui.MineScreen
import fm.echo.app.ui.MiniPlayer
import fm.echo.app.ui.MyReviewsScreen
import fm.echo.app.ui.OnboardingScreen
import fm.echo.app.ui.PlayerScreen
import fm.echo.app.ui.SearchScreen
import fm.echo.app.ui.WriteReviewScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.init(this)
        Api.init(this)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Echo.Red,
                    background = Echo.Bg,
                    surface = Echo.Card
                )
            ) {
                AppRoot(window)
            }
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("发现", Icons.Rounded.Home),
    Tab("搜索", Icons.Rounded.Search),
    Tab("我的", Icons.Rounded.Person)
)

@Composable
private fun AppRoot(window: Window) {
    val ctx = LocalContext.current
    val config = remember { ctx.getSharedPreferences("echo_config", android.content.Context.MODE_PRIVATE) }
    var onboarded by remember { mutableStateOf(config.getBoolean("onboarded", false)) }

    if (!onboarded) {
        OnboardingScreen(onDone = {
            config.edit().putBoolean("onboarded", true).apply()
            onboarded = true
        })
        return
    }

    var tab by remember { mutableStateOf(0) }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var playerOpen by remember { mutableStateOf(false) }

    var authOpen by remember { mutableStateOf(false) }
    var writeAlbumId by remember { mutableStateOf<Long?>(null) }
    var myReviewsOpen by remember { mutableStateOf(false) }
    var favoritesOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    // 发现页「歌单/排行榜/电台/新碟」共用的列表页
    var listSpec by remember { mutableStateOf<AlbumListSpec?>(null) }
    // 未登录时点了需要登录的操作，登录成功后接着做
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var pendingAlbumId by remember { mutableStateOf<Long?>(null) }

    val view = LocalView.current
    SideEffect {
        // 覆盖层里这几页都是白底，需要深色状态栏图标
        val lightBgOverlay = authOpen || writeAlbumId != null || myReviewsOpen ||
            favoritesOpen || historyOpen || listSpec != null
        // 播放页、专辑详情封面、我的页是彩色或深色背景，用浅色图标
        val coloredTop = !lightBgOverlay && (playerOpen || tab == 2 || detailId != null)
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !coloredTop
    }

    fun openWriteReview(id: Long) {
        if (Session.loggedIn) {
            writeAlbumId = id
        } else {
            pendingAction = "write"
            pendingAlbumId = id
            authOpen = true
        }
    }

    fun openMyReviews() {
        if (Session.loggedIn) {
            myReviewsOpen = true
        } else {
            pendingAction = "reviews"
            authOpen = true
        }
    }

    // 进入「我的」时的资料刷新交给 MineScreen 自己做（那里要同时拉收藏/历史计数），
    // 这里不再重复请求一次 /me

    BackHandler(
        enabled = playerOpen || detailId != null || authOpen || writeAlbumId != null ||
            myReviewsOpen || favoritesOpen || historyOpen || listSpec != null
    ) {
        when {
            playerOpen -> playerOpen = false
            writeAlbumId != null -> writeAlbumId = null
            myReviewsOpen -> myReviewsOpen = false
            favoritesOpen -> favoritesOpen = false
            historyOpen -> historyOpen = false
            authOpen -> authOpen = false
            // 详情盖在列表页之上，先退详情再退列表
            detailId != null -> detailId = null
            else -> listSpec = null
        }
    }

    val hasOverlay = playerOpen || detailId != null || writeAlbumId != null ||
        myReviewsOpen || authOpen || favoritesOpen || historyOpen || listSpec != null

    Box(Modifier.fillMaxSize().background(Echo.Bg)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> DiscoverScreen(
                        onOpenAlbum = { detailId = it },
                        onOpenSearch = { tab = 1 },
                        onPlay = {
                            PlaybackManager.open(it)
                            playerOpen = true
                        },
                        onOpenPlayer = { if (PlaybackManager.album != null) playerOpen = true },
                        onOpenList = { listSpec = it }
                    )

                    1 -> SearchScreen(onOpenAlbum = { detailId = it })
                    else -> MineScreen(
                        onLogin = { authOpen = true },
                        onMyReviews = { openMyReviews() },
                        onFavorites = { favoritesOpen = true },
                        onHistory = { historyOpen = true }
                    )
                }
            }

            if (!hasOverlay) {
                MiniPlayer(
                    album = PlaybackManager.album,
                    isPlaying = PlaybackManager.isPlaying,
                    onToggle = { PlaybackManager.toggle() },
                    onOpen = { if (PlaybackManager.album != null) playerOpen = true }
                )
                BottomBar(tab) { tab = it }
            }
        }

        // 详情与播放页以覆盖层呈现，避免多级路由依赖
        // 列表页在下层：从列表点开专辑后详情盖在它上面，返回时回到列表
        listSpec?.let { spec ->
            if (!playerOpen && detailId == null) {
                AlbumListScreen(
                    spec = spec,
                    onBack = { listSpec = null },
                    onOpenAlbum = { detailId = it }
                )
            }
        }

        detailId?.let { id ->
            if (!playerOpen) {
                AlbumDetailScreen(
                    albumId = id,
                    onBack = { detailId = null },
                    onPlay = {
                        PlaybackManager.open(it)
                        playerOpen = true
                    },
                    onPlayTrack = { a, trackId ->
                        PlaybackManager.open(a, startTrackId = trackId)
                        playerOpen = true
                    },
                    onWriteReview = { openWriteReview(id) },
                    onNeedLogin = { authOpen = true }
                )
            }
        }

        writeAlbumId?.let { id ->
            if (!playerOpen) {
                WriteReviewScreen(
                    albumId = id,
                    onBack = { writeAlbumId = null },
                    onDone = { writeAlbumId = null }
                )
            }
        }

        if (myReviewsOpen && !playerOpen) {
            MyReviewsScreen(
                onBack = { myReviewsOpen = false },
                onOpenAlbum = {
                    myReviewsOpen = false
                    detailId = it
                }
            )
        }

        if (favoritesOpen && !playerOpen) {
            FavoritesScreen(
                onBack = { favoritesOpen = false },
                onOpenAlbum = {
                    favoritesOpen = false
                    detailId = it
                }
            )
        }

        if (historyOpen && !playerOpen) {
            HistoryScreen(
                onBack = { historyOpen = false },
                onOpenAlbum = {
                    historyOpen = false
                    detailId = it
                }
            )
        }

        if (authOpen) {
            AuthScreen(
                onBack = {
                    authOpen = false
                    pendingAction = null
                    pendingAlbumId = null
                },
                onSuccess = {
                    authOpen = false
                    when (pendingAction) {
                        "write" -> pendingAlbumId?.let { writeAlbumId = it }
                        "reviews" -> myReviewsOpen = true
                    }
                    pendingAction = null
                    pendingAlbumId = null
                }
            )
        }

        if (playerOpen) {
            PlaybackManager.album?.let { album ->
                PlayerScreen(
                    album = album,
                    onClose = { playerOpen = false }
                )
            }
        }
    }
}

@Composable
private fun BottomBar(current: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.background(Echo.Card)) {
        Box(Modifier.fillMaxWidth().height(0.6.dp).background(Echo.Line))
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TABS.forEachIndexed { index, item ->
                val active = index == current
                Column(
                    Modifier
                        .weight(1f)
                        // 去掉默认涟漪：底部栏点击时不该有灰色方块阴影
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        item.icon,
                        null,
                        tint = if (active) Echo.Red else Echo.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.label,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) Echo.Red else Echo.TextSecondary
                    )
                }
            }
        }
    }
}
