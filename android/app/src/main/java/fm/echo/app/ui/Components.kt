package fm.echo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.playText
import fm.echo.app.player.PlaybackManager

/** 渐变封面。corner 半径与原型统一为 8dp。 */
@Composable
fun GradBox(
    grad: String,
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val colors = gradientColors(grad)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(colors)),
        content = content
    )
}

@Composable
fun PlayCountBadge(count: Long, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x66000000))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(10.dp)
        )
        Text(text = count.playText(), color = Color.White, fontSize = 10.sp)
    }
}

@Composable
fun SectionHeader(
    title: String,
    action: String = "",
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
        if (action.isNotBlank()) {
            Text(
                action,
                fontSize = 12.sp,
                color = Echo.TextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (onClick != null) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick
                        ) else Modifier
                    )
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}

/** 歌单/专辑格。一列三格，封面 1:1。 */
@Composable
fun AlbumTile(album: AlbumCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clickable { onClick() }) {
        Box {
            CoverBox(
                url = album.coverUrl,
                grad = album.coverGrad,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )
            PlayCountBadge(
                album.playCount,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            album.title,
            fontSize = 13.sp,
            color = Echo.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            album.artist,
            fontSize = 11.sp,
            color = Echo.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun Stars(rating: Double, starSize: Dp = 12.dp, count: Int = 5) {
    Row {
        repeat(count) { i ->
            val filled = rating >= i + 1
            Icon(
                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (filled) Echo.Gold else Echo.Line,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun StatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = Echo.TextSecondary)
    }
}

@Composable
fun MiniPlayer(
    album: AlbumCard?,
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    if (album == null) return
    Surface(color = Echo.Card, shadowElevation = 6.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onOpen() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoverBox(album.coverUrl, album.coverGrad, modifier = Modifier.size(38.dp), corner = 19.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                // 显示当前这一首，而不是专辑名——迷你条上更需要知道「在放哪首」
                Text(
                    PlaybackManager.current?.title ?: album.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Echo.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    album.artist,
                    fontSize = 11.sp,
                    color = Echo.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CircleIconButton(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayCircleOutline,
                onClick = onToggle,
                tint = Echo.Red,
                size = 30.dp
            )
            Spacer(Modifier.width(8.dp))
            CircleIconButton(
                icon = Icons.Rounded.SkipNext,
                onClick = { PlaybackManager.next() },
                tint = Echo.TextPrimary,
                size = 26.dp
            )
        }
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color,
    size: Dp = 28.dp
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable { onClick() }
    )
}

/**
 * 统一的下拉刷新容器：白色胶囊 + 品牌红圆环，和 App 的配色一致。
 * Material3 的默认指示器是紫灰色，放在这里会很突兀。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EchoRefreshBox(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        state = state,
        modifier = modifier,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = Echo.Card,
                color = Echo.Red
            )
        },
        content = content
    )
}

/** 列表页/空态统一的返回栏。 */
@Composable
fun SimpleTopBar(title: String, subtitle: String? = null, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                tint = Echo.TextPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(Modifier.padding(start = 4.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
            if (subtitle != null) {
                Text(subtitle, fontSize = 11.sp, color = Echo.TextSecondary)
            }
        }
    }
}
