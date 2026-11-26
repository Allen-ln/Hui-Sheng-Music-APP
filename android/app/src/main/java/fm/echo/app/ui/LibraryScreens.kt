package fm.echo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.Api
import fm.echo.app.data.HistoryItem
import fm.echo.app.data.genreText
import fm.echo.app.player.PlaybackManager

@Composable
private fun LibraryBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            null,
            tint = Echo.TextPrimary,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { onBack() }
                .padding(7.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text,
            fontSize = 13.sp,
            color = Echo.TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Echo.Red, strokeWidth = 2.dp)
    }
}

/** 我的收藏 */
@Composable
fun FavoritesScreen(onBack: () -> Unit, onOpenAlbum: (Long) -> Unit) {
    var list by remember { mutableStateOf<List<AlbumCard>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        list = runCatching { Api.favorites() }.getOrDefault(emptyList())
        loading = false
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(Echo.Bg).statusBarsPadding()) {
        LibraryBar("我的收藏", onBack)
        EchoRefreshBox(
            refreshing = refreshing,
            onRefresh = {
                refreshing = true
                reload++
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                loading -> Loading()
                list.isEmpty() -> EmptyState("还没有收藏的专辑\n在专辑详情页点右下角的心形试试")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Echo.Gutter),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list.size) { i ->
                        val a = list[i]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Echo.Radius))
                                .background(Echo.Card)
                                .clickable { onOpenAlbum(a.id) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverBox(
                                url = a.coverUrl,
                                grad = a.coverGrad,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    a.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Echo.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "${a.artist} · ${genreText(a.genre)}",
                                    fontSize = 11.sp,
                                    color = Echo.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.Rounded.PlayArrow,
                                null,
                                tint = Echo.Red,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        PlaybackManager.open(a)
                                    }
                                    .padding(5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 最近播放 */
@Composable
fun HistoryScreen(onBack: () -> Unit, onOpenAlbum: (Long) -> Unit) {
    var list by remember { mutableStateOf<List<HistoryItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        list = runCatching { Api.history() }.getOrDefault(emptyList())
        loading = false
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(Echo.Bg).statusBarsPadding()) {
        LibraryBar("最近播放", onBack)
        EchoRefreshBox(
            refreshing = refreshing,
            onRefresh = {
                refreshing = true
                reload++
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                loading -> Loading()
                list.isEmpty() -> EmptyState("还没有播放记录\n去发现页找一张专辑听听")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Echo.Gutter),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list.size) { i ->
                        val h = list[i]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Echo.Radius))
                                .background(Echo.Card)
                                .clickable {
                                    // 直接回到上次听的那一首
                                    PlaybackManager.open(
                                        AlbumCard(
                                            id = h.albumId,
                                            title = h.albumTitle,
                                            artist = h.artist,
                                            genre = "",
                                            coverGrad = h.coverGrad,
                                            coverUrl = h.coverUrl,
                                            playCount = 0,
                                            avgRating = 0.0,
                                            ratingCount = 0,
                                            trackCount = 0,
                                            releaseDate = ""
                                        ),
                                        startTrackId = h.trackId
                                    )
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverBox(
                                url = h.coverUrl,
                                grad = h.coverGrad,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    h.trackTitle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Echo.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "${h.albumTitle} · ${h.artist}",
                                    fontSize = 11.sp,
                                    color = Echo.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(h.playedAt, fontSize = 10.sp, color = Echo.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
