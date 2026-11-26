package fm.echo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.Api
import fm.echo.app.data.genreText
import fm.echo.app.data.playText

private val GENRES = listOf(
    "ALL" to "全部",
    "GUOFENG" to "国风",
    "POP" to "流行",
    "ROCK" to "摇滚",
    "FOLK" to "民谣",
    "JAZZ" to "爵士",
    "ELEC" to "电子"
)

@Composable
fun SearchScreen(onOpenAlbum: (Long) -> Unit) {
    var keyword by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("ALL") }
    var results by remember { mutableStateOf<List<AlbumCard>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(genre, tick) {
        loading = true
        runCatching { Api.albums(keyword = keyword, genre = genre) }
            .onSuccess { results = it; searched = true }
            .onFailure { results = emptyList() }
        loading = false
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(Echo.Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Echo.Gutter, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Echo.Card)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = Echo.TextSecondary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                // 撑满高度再垂直居中，光标才会落在输入框正中
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (keyword.isEmpty()) {
                        Text("搜索专辑、音乐人", fontSize = 13.sp, lineHeight = 18.sp, color = Echo.TextSecondary)
                    }
                    BasicTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, color = Echo.TextPrimary),
                        cursorBrush = SolidColor(Echo.Red),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { tick++ }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (keyword.isNotEmpty()) {
                Spacer(Modifier.width(10.dp))
                Text(
                    "搜索",
                    fontSize = 13.sp,
                    color = Echo.Red,
                    modifier = Modifier.clickable { tick++ }
                )
            }
        }

        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = Echo.Gutter, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GENRES) { (code, label) ->
                val active = code == genre
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) Echo.Red else Echo.Card)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { genre = code }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) Color.White else Color(0xFF6E6E78)
                    )
                }
            }
        }

        if (results.isEmpty() && !loading) {
            Column(Modifier.fillMaxWidth().padding(Echo.Gutter)) {
                Text(
                    if (searched && keyword.isNotBlank()) "没有找到「$keyword」" else "暂无内容",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Echo.TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (searched && keyword.isNotBlank()) "换个关键词，或点上面的「全部」看看所有专辑"
                    else "换个曲风分类试试",
                    fontSize = 12.sp,
                    color = Echo.TextSecondary
                )
            }
        } else {
            EchoRefreshBox(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    tick++
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = Echo.Gutter)) {
                    items(results) { album ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(Echo.Radius))
                                .background(Echo.Card)
                                .clickable { onOpenAlbum(album.id) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverBox(album.coverUrl, album.coverGrad, modifier = Modifier.size(50.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    album.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Echo.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${album.artist} · ${genreText(album.genre)} · ${album.trackCount} 首",
                                    fontSize = 11.sp,
                                    color = Echo.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                album.playCount.playText(),
                                fontSize = 10.sp,
                                color = Echo.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
