package fm.echo.app.ui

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import kotlinx.coroutines.launch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.AlbumDetail
import fm.echo.app.data.Api
import fm.echo.app.data.Session
import fm.echo.app.data.genreText
import fm.echo.app.data.playText
import fm.echo.app.player.PlaybackManager

@Composable
fun AlbumDetailScreen(
    albumId: Long,
    onBack: () -> Unit,
    onPlay: (AlbumCard) -> Unit,
    onPlayTrack: (AlbumCard, Long) -> Unit,
    onWriteReview: () -> Unit,
    onNeedLogin: () -> Unit = {}
) {
    var detail by remember(albumId) { mutableStateOf<AlbumDetail?>(null) }
    var error by remember(albumId) { mutableStateOf<String?>(null) }
    var reload by remember(albumId) { mutableStateOf(0) }
    var refreshing by remember(albumId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(albumId, reload) {
        error = null
        runCatching { Api.detail(albumId) }
            .onSuccess { detail = it }
            .onFailure { error = it.message ?: "网络异常" }
        refreshing = false
    }

    Box(Modifier.fillMaxSize().background(Echo.Bg)) {
        val d = detail
        when {
            d == null && error == null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = Echo.Red, strokeWidth = 2.dp)
            }

            d == null -> ErrorState(error ?: "网络异常") { reload++ }

            else -> EchoRefreshBox(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    scope.launch { reload++ }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Header(d.album, onBack, onPlay, onWriteReview, onNeedLogin)
                }
                item { TrackHeader(d.tracks.size) }
                itemsIndexed(d.tracks) { index, t ->
                    TrackRow(
                        index = index,
                        seq = t.seq,
                        title = t.title,
                        duration = t.duration,
                        playing = PlaybackManager.current?.id == t.id
                    ) { onPlayTrack(d.album, t.id) }
                }
                item { ReviewHeader(d.reviews.size, onWriteReview) }
                if (d.reviews.isEmpty()) {
                    item {
                        Text(
                            "还没有乐评，来写第一条",
                            fontSize = 12.sp,
                            color = Echo.TextSecondary,
                            modifier = Modifier.padding(horizontal = Echo.Gutter, vertical = 16.dp)
                        )
                    }
                }
                itemsIndexed(d.reviews) { _, r ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Echo.Gutter, vertical = 8.dp)
                    ) {
                        GradBox(r.avatarGrad, modifier = Modifier.size(32.dp), corner = 16.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    r.userNickname,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Echo.TextPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Stars(r.rating.toDouble(), starSize = 10.dp)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(r.content, fontSize = 13.sp, color = Echo.TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(r.createdAt, fontSize = 10.sp, color = Echo.TextSecondary)
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun Header(
    album: AlbumCard,
    onBack: () -> Unit,
    onPlay: (AlbumCard) -> Unit,
    onWriteReview: () -> Unit,
    onNeedLogin: () -> Unit
) {
    var favorited by remember(album.id) { mutableStateOf(false) }
    LaunchedEffect(album.id) {
        favorited = Api.isFavorite(album.id)
    }
    val scope = rememberCoroutineScope()

    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(gradientColors(album.coverGrad)))
    ) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { onBack() }
                )
                Spacer(Modifier.weight(1f))
            }

            Row(Modifier.padding(horizontal = Echo.Gutter, vertical = 8.dp)) {
                CoverBox(album.coverUrl, album.coverGrad, modifier = Modifier.size(112.dp), corner = 10.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        album.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        album.artist,
                        fontSize = 13.sp,
                        color = Color(0xE6FFFFFF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${genreText(album.genre)} · ${album.releaseDate} · ${album.trackCount} 首",
                        fontSize = 11.sp,
                        color = Color(0xCCFFFFFF)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Stars(album.avgRating, starSize = 11.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            String.format("%.1f", album.avgRating),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("${album.ratingCount} 人评", fontSize = 10.sp, color = Color(0xCCFFFFFF))
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = Echo.Gutter, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .clickable { onPlay(album) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Echo.Red, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("播放全部", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Echo.Red)
                }
                Spacer(Modifier.width(10.dp))
                CircleAction(
                    if (favorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDesc = if (favorited) "取消收藏" else "收藏",
                    tint = if (favorited) Color(0xFFFF7A7A) else Color.White
                ) {
                    if (!Session.loggedIn) {
                        onNeedLogin()
                    } else {
                        scope.launch {
                            runCatching { Api.toggleFavorite(album.id) }
                                .onSuccess { favorited = it }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                CircleAction(
                    Icons.Rounded.Edit,
                    contentDesc = "写乐评",
                    tint = Color.White,
                    onClick = onWriteReview
                )
            }

            Text(
                "${album.playCount.playText()} 次播放",
                fontSize = 10.sp,
                color = Color(0xCCFFFFFF),
                modifier = Modifier.padding(horizontal = Echo.Gutter).padding(bottom = 14.dp)
            )
        }
    }
}

/** 头部次要操作：圆形图标按钮，不占横向空间，避免和「播放全部」抢位置 */
@Composable
private fun CircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color(0x33FFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun TrackHeader(count: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Echo.Gutter, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("曲目", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
        Spacer(Modifier.width(6.dp))
        Text("$count", fontSize = 12.sp, color = Echo.TextSecondary)
    }
}

@Composable
private fun TrackRow(
    index: Int,
    seq: Int,
    title: String,
    duration: String,
    playing: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            // 点某一首直接播这一首，而不是只播第一首
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Echo.Gutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (playing) {
            Icon(
                Icons.Rounded.GraphicEq,
                contentDescription = "正在播放",
                tint = Echo.Red,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(8.dp))
        } else {
            Text(
                "${index + 1}",
                fontSize = 12.sp,
                color = if (index < 3) Echo.Red else Echo.TextSecondary,
                modifier = Modifier.width(22.dp)
            )
        }
        Text(
            title,
            fontSize = 14.sp,
            fontWeight = if (playing) FontWeight.Bold else FontWeight.Normal,
            color = if (playing) Echo.Red else Echo.TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(duration, fontSize = 11.sp, color = Echo.TextSecondary)
    }
}

@Composable
private fun ReviewHeader(count: Int, onWriteReview: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Echo.Gutter, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("乐评", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
        Spacer(Modifier.width(6.dp))
        Text("$count", fontSize = 12.sp, color = Echo.TextSecondary)
        Spacer(Modifier.weight(1f))
        Text(
            "写乐评 ›",
            fontSize = 12.sp,
            color = Echo.Red,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onWriteReview
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
