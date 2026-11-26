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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.AlbumListSpec
import fm.echo.app.data.Api
import fm.echo.app.data.genreText
import kotlinx.coroutines.launch

private val GENRES = listOf("ALL", "GUOFENG", "POP", "ROCK", "FOLK", "JAZZ", "ELEC")

/**
 * 发现页各入口共用的专辑列表页。
 * 歌单 / 排行榜 / 新碟 / 电台的区别只在 [spec] 里的排序与默认曲风，
 * 免去为每个入口复制一份几乎相同的页面。
 */
@Composable
fun AlbumListScreen(
    spec: AlbumListSpec,
    onBack: () -> Unit,
    onOpenAlbum: (Long) -> Unit
) {
    var genre by remember(spec) { mutableStateOf(spec.genre) }
    var items by remember(spec) { mutableStateOf<List<AlbumCard>>(emptyList()) }
    var page by remember(spec) { mutableStateOf(0) }
    var total by remember(spec) { mutableStateOf(0) }
    var loading by remember(spec) { mutableStateOf(false) }
    var refreshing by remember(spec) { mutableStateOf(false) }
    var error by remember(spec) { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val pageSize = 18
    // 电台每次随机，翻页会重复，所以只加载一页
    val paged = spec.sort != "random"

    suspend fun load(reset: Boolean) {
        if (loading) return
        loading = true
        if (reset) error = null
        val next = if (reset) 1 else page + 1
        runCatching { Api.albumsPaged(genre = genre, page = next, size = pageSize, sort = spec.sort) }
            .onSuccess { (list, count) ->
                items = if (reset) list else items + list
                total = count
                page = next
            }
            .onFailure { if (items.isEmpty()) error = it.message ?: "网络异常" }
        loading = false
        refreshing = false
    }

    // 首次进入与切换曲风时都从第一页重来
    LaunchedEffect(genre, spec.sort) {
        items = emptyList()
        page = 0
        load(reset = true)
    }

    // 滚到接近底部就续一页，避免用户必须点「加载更多」
    LaunchedEffect(listState, genre, spec.sort) {
        if (!paged) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last ->
                val loaded = items.size
                if (loaded > 0 && last >= loaded - 4 && loaded < total && !loading) {
                    load(reset = false)
                }
            }
    }

    Column(Modifier.fillMaxSize().background(Echo.Bg)) {
        SimpleTopBar(spec.title, spec.subtitle, onBack)

        if (spec.showGenres) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Echo.Gutter, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 曲风只有 7 个，一屏放得下，不再用横向滚动
                GENRES.take(5).forEach { g ->
                    GenreChip(genreText(g), genre == g) { genre = g }
                }
            }
        }

        EchoRefreshBox(
            refreshing = refreshing,
            onRefresh = {
                refreshing = true
                scope.launch { load(reset = true) }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                items.isEmpty() && loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = Echo.Red, strokeWidth = 2.dp)
                }

                items.isEmpty() && error != null -> ErrorState(error!!) {
                    scope.launch { load(reset = true) }
                }

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = Echo.Gutter,
                        end = Echo.Gutter,
                        top = 6.dp,
                        bottom = 24.dp
                    )
                ) {
                    items.chunked(3).forEachIndexed { rowIdx, row ->
                        item(key = "row-$rowIdx") {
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
                                repeat(3 - row.size) {
                                    Spacer(Modifier.width(10.dp))
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (paged && items.size < total) {
                        item(key = "loading") {
                            Box(
                                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Echo.Red.copy(alpha = 0.7f),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else if (items.isNotEmpty()) {
                        item(key = "end") {
                            Text(
                                "— 到底了 —",
                                fontSize = 11.sp,
                                color = Echo.TextSecondary,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreChip(label: String, active: Boolean, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 12.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        color = if (active) androidx.compose.ui.graphics.Color.White else Echo.TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Echo.Red else Echo.Card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}
