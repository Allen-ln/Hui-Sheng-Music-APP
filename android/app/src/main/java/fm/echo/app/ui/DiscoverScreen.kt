package fm.echo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.R
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.AlbumListSpec
import fm.echo.app.data.Api
import fm.echo.app.data.HomeData
import fm.echo.app.data.ReviewItem
import fm.echo.app.data.playText
import kotlinx.coroutines.launch

@Composable
fun DiscoverScreen(
    onOpenAlbum: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onPlay: (AlbumCard) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenList: (AlbumListSpec) -> Unit
) {
    var home by remember { mutableStateOf<HomeData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        error = null
        runCatching { Api.home() }
            .onSuccess { home = it }
            .onFailure { error = it.message ?: "网络异常" }
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(Echo.Bg)) {
        // 顶栏放在滚动容器之外：搜索框固定在顶部，不随内容滚走
        TopBar(onOpenSearch)

        val data = home
        when {
            data == null && error == null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = Echo.Red, strokeWidth = 2.dp)
            }

            data == null -> ErrorState(error ?: "网络异常") { reload++ }

            else -> EchoRefreshBox(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    scope.launch { reload++ }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                    item { BannerCard(data.banners.firstOrNull(), onOpenAlbum) }
                    item { QuickEntries(onOpenList) }
                    item {
                        SectionHeader(
                            "推荐歌单",
                            "更多 ›",
                            modifier = Modifier.padding(horizontal = Echo.Gutter, vertical = 10.dp),
                            onClick = {
                                onOpenList(
                                    AlbumListSpec("推荐歌单", "按曲风挑一张慢慢听", "hot", "ALL", true)
                                )
                            }
                        )
                    }
                    item { AlbumGrid(data.playlists, onOpenAlbum) }
                    item {
                        SectionHeader(
                            "排行榜",
                            "更多 ›",
                            modifier = Modifier.padding(horizontal = Echo.Gutter, vertical = 10.dp),
                            onClick = {
                                onOpenList(AlbumListSpec("排行榜", "评分最高的专辑", "rating", "ALL"))
                            }
                        )
                    }
                    item { ChartList(data.charts, onOpenAlbum, onPlay) }
                    item {
                        SectionHeader(
                            "热门乐评",
                            "更多 ›",
                            modifier = Modifier.padding(horizontal = Echo.Gutter, vertical = 10.dp)
                        )
                    }
                    items(data.hotReviews) { ReviewCard(it, onOpenAlbum) }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TopBar(onOpenSearch: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Echo.Bg)
            .statusBarsPadding()
            .padding(horizontal = Echo.Gutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 品牌标记 + 字标，比纯文字更有辨识度
        Box(
            Modifier
                .size(27.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Echo.Red)
        ) {
            Image(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.width(7.dp))
        Text("回声", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Echo.TextPrimary)
        Spacer(Modifier.width(12.dp))
        Row(
            Modifier
                .weight(1f)
                .height(34.dp)
                .clip(RoundedCornerShape(50))
                .background(Echo.Card)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onOpenSearch() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = Echo.TextSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("搜索专辑、音乐人", fontSize = 12.sp, color = Echo.TextSecondary)
        }
    }
}

@Composable
private fun BannerCard(album: AlbumCard?, onOpenAlbum: (Long) -> Unit) {
    if (album == null) return
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Echo.Gutter, vertical = 4.dp)
            .height(168.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(gradientColors(album.coverGrad)))
            .clickable { onOpenAlbum(album.id) }
    ) {
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text("每日推荐", fontSize = 11.sp, color = Color(0xCCFFFFFF))
            Spacer(Modifier.height(4.dp))
            Text(
                album.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${album.artist} · ${album.trackCount} 首",
                fontSize = 12.sp,
                color = Color(0xE6FFFFFF)
            )
        }
        Row(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
            PlayCountBadge(album.playCount)
        }
    }
}

@Composable
private fun QuickEntries(onOpenList: (AlbumListSpec) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        QuickEntry("每日推荐", Icons.Rounded.DateRange, Color(0xFFEC4141)) {
            onOpenList(AlbumListSpec("每日推荐", "今天大家都在听", "hot", "ALL"))
        }
        QuickEntry("歌单", Icons.Rounded.QueueMusic, Color(0xFF4A90D9)) {
            onOpenList(AlbumListSpec("歌单", "按曲风挑一张慢慢听", "hot", "ALL", true))
        }
        QuickEntry("排行榜", Icons.Rounded.GraphicEq, Color(0xFFF5A623)) {
            onOpenList(AlbumListSpec("排行榜", "评分最高的专辑", "rating", "ALL"))
        }
        QuickEntry("电台", Icons.Rounded.Radio, Color(0xFF7B61D9)) {
            onOpenList(AlbumListSpec("私人电台", "每次刷新都换一批", "random", "ALL"))
        }
        QuickEntry("新碟", Icons.Rounded.FiberNew, Color(0xFF2FB57A)) {
            onOpenList(AlbumListSpec("新碟上架", "最近发行的专辑", "new", "ALL"))
        }
    }
}

@Composable
private fun QuickEntry(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 11.sp, color = Echo.TextPrimary)
    }
}

/**
 * 三列网格。用 chunked 手写而非 LazyVerticalGrid，避免与外层 LazyColumn 嵌套滚动冲突。
 *
 * 列间距必须用 Spacer 而不是给格子加 end padding：
 * padding 是在 weight 分配之后再吃掉的，三个格子等分宽度后，
 * 有 padding 的格子可视宽度会变小，最后一格显得比前两格宽。
 */
@Composable
private fun AlbumGrid(albums: List<AlbumCard>, onOpenAlbum: (Long) -> Unit) {
    Column(Modifier.padding(horizontal = Echo.Gutter)) {
        albums.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                row.forEachIndexed { i, album ->
                    if (i > 0) Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        AlbumTile(
                            album = album,
                            onClick = { onOpenAlbum(album.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                // 补齐空位，让最后一行的格子宽度与上面完全一致
                repeat(3 - row.size) {
                    Spacer(Modifier.width(10.dp))
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ChartList(
    charts: List<AlbumCard>,
    onOpenAlbum: (Long) -> Unit,
    onPlay: (AlbumCard) -> Unit
) {
    Column(Modifier.padding(horizontal = Echo.Gutter)) {
        charts.forEachIndexed { index, album ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(Echo.Radius))
                    .background(Echo.Card)
                    .clickable { onOpenAlbum(album.id) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${index + 1}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (index == 0) Echo.Red else Echo.TextSecondary,
                    modifier = Modifier.width(18.dp)
                )
                CoverBox(album.coverUrl, album.coverGrad, modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(album.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Echo.TextPrimary)
                    Text(
                        "${album.artist} · ${album.playCount.playText()}次播放",
                        fontSize = 11.sp,
                        color = Echo.TextSecondary
                    )
                }
                CircleIconButton(
                    icon = Icons.Rounded.PlayCircleOutline,
                    onClick = { onPlay(album) },
                    tint = Echo.Red,
                    size = 28.dp
                )
            }
        }
    }
}

@Composable
private fun ReviewCard(review: ReviewItem, onOpenAlbum: (Long) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Echo.Gutter, vertical = 6.dp)
            .clip(RoundedCornerShape(Echo.Radius))
            .background(Echo.Card)
            .clickable { onOpenAlbum(review.albumId) }
            .padding(12.dp)
    ) {
        GradBox(review.avatarGrad, modifier = Modifier.size(34.dp), corner = 17.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(review.userNickname, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Echo.TextPrimary)
                Spacer(Modifier.width(8.dp))
                Stars(review.rating.toDouble(), starSize = 10.dp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                review.content,
                fontSize = 13.sp,
                color = Echo.TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("《${review.albumTitle}》", fontSize = 11.sp, color = Echo.TextSecondary)
                Spacer(Modifier.weight(1f))
                Text(review.createdAt, fontSize = 10.sp, color = Echo.TextSecondary)
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("加载失败", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "$message\n请检查网络后重试",
            fontSize = 12.sp,
            color = Echo.TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "重试",
            fontSize = 13.sp,
            color = Echo.Red,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Echo.RedSoft)
                .clickable { onRetry() }
                .padding(horizontal = 20.dp, vertical = 8.dp)
        )
    }
}
