package fm.echo.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.Api
import fm.echo.app.data.LyricLine
import fm.echo.app.data.LyricParser
import fm.echo.app.data.TrackDetail
import fm.echo.app.data.mmss
import fm.echo.app.player.PlaybackManager
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    album: AlbumCard,
    onClose: () -> Unit
) {
    val isPlaying = PlaybackManager.isPlaying
    val current = PlaybackManager.current

    var queueOpen by remember { mutableStateOf(false) }

    // 唱片自转角。用帧时间差积分，而不是「每帧固定加一点」：
    // 掉帧时按 16ms 累加会让转速变慢，暂停时要停在当前角度而不是归零。
    var rotation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    rotation = (rotation + 34f * dt) % 360f
                }
                last = now
            }
        }
    }

    // 播放进度轮询
    var position by remember { mutableStateOf(0) }
    var duration by remember { mutableStateOf(0) }
    LaunchedEffect(PlaybackManager.index) {
        while (true) {
            position = PlaybackManager.position()
            duration = PlaybackManager.durationMs
            delay(200)
        }
    }

    // 当前曲目详情（含 LRC 歌词）
    var detail by remember { mutableStateOf<TrackDetail?>(null) }
    LaunchedEffect(current?.id) {
        detail = null
        val id = current?.id ?: return@LaunchedEffect
        detail = runCatching { Api.track(id) }.getOrNull()
    }

    val colors = gradientColors(album.coverGrad)

    // 背景呼吸：两层光斑一明一暗交替，外加缓慢横向漂移
    val t = rememberInfiniteTransition(label = "bg")
    val glow by t.animateFloat(
        initialValue = 0.34f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val drift by t.animateFloat(
        initialValue = -0.06f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors[0], Color(0xFF14141A), Color(0xFF0B0B0F))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c1 = Offset(size.width * (0.20f + drift), size.height * 0.10f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(colors[0].copy(alpha = 0.62f * glow), Color.Transparent),
                    center = c1,
                    radius = size.width * 0.95f
                ),
                radius = size.width * 0.95f,
                center = c1
            )
            val c2 = Offset(size.width * (0.90f - drift), size.height * 0.46f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(colors[1].copy(alpha = 0.46f * (1.05f - glow)), Color.Transparent),
                    center = c2,
                    radius = size.width * 0.82f
                ),
                radius = size.width * 0.82f,
                center = c2
            )
        }

        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onClose() }
                )
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("正在播放", fontSize = 10.sp, color = Color(0x99FFFFFF))
                    Text(
                        detail?.albumTitle ?: album.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.weight(1f))
                // 右侧留出与左侧箭头等宽的占位，标题才会真正居中
                Spacer(Modifier.size(28.dp))
            }

            Spacer(Modifier.height(6.dp))

            RecordWithGlow(
                album = album,
                colors = colors,
                rotation = rotation,
                glow = glow,
                modifier = Modifier.fillMaxWidth().height(206.dp)
            )

            Spacer(Modifier.height(8.dp))

            Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            detail?.title ?: current?.title ?: album.title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            detail?.artist ?: album.artist,
                            fontSize = 12.sp,
                            color = Color(0xB3FFFFFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        if (PlaybackManager.tracks.isEmpty()) "" else
                            "${PlaybackManager.index + 1}/${PlaybackManager.tracks.size}",
                        fontSize = 11.sp,
                        color = Color(0x80FFFFFF)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 歌词区：有 LRC 就逐行滚动，没有就说明是纯音乐
            val lines: List<LyricLine> = remember(detail?.id, detail?.lyric) {
                LyricParser.parse(detail?.lyric)
            }
            val curIdx = LyricParser.indexAt(lines, position.toLong())
            val lyricState = rememberLazyListState()
            LaunchedEffect(curIdx, lines.size) {
                if (curIdx >= 0 && lines.isNotEmpty()) {
                    lyricState.animateScrollToItem(curIdx)
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .weight(1f, fill = false),
                contentAlignment = Alignment.Center
            ) {
                when {
                    PlaybackManager.status == PlaybackManager.Status.LOADING -> {
                        CircularProgressIndicator(color = Color(0x66FFFFFF), strokeWidth = 2.dp)
                    }

                    PlaybackManager.status == PlaybackManager.Status.ERROR -> {
                        Text(
                            PlaybackManager.errorMsg ?: "加载失败",
                            fontSize = 12.sp,
                            color = Color(0x99FF9F9F),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }

                    lines.isEmpty() -> {
                        val credit = detail?.sourceCredit.orEmpty()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("纯音乐", fontSize = 13.sp, color = Color(0x99FFFFFF))
                            if (credit.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("音频：$credit", fontSize = 10.sp, color = Color(0x4DFFFFFF))
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            state = lyricState,
                            modifier = Modifier.fillMaxWidth().height(148.dp),
                            contentPadding = PaddingValues(vertical = 62.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            items(lines.size) { i ->
                                val active = i == curIdx
                                val size by animateFloatAsState(
                                    if (active) 15f else 12f,
                                    label = "lyricSize"
                                )
                                Text(
                                    lines[i].text,
                                    fontSize = size.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) Color.White else Color(0x59FFFFFF),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { PlaybackManager.seekTo(lines[i].timeMs.toInt()) }
                                        .padding(vertical = 5.dp, horizontal = 24.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            val progress = if (duration > 0) {
                (position.toFloat() / duration).coerceIn(0f, 1f)
            } else {
                0f
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                EchoProgressBar(
                    progress = progress,
                    onSeek = { if (duration > 0) PlaybackManager.seekTo((it * duration).toInt()) }
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(position.toLong().mmss(), fontSize = 10.sp, color = Color(0x99FFFFFF))
                    Text(duration.toLong().mmss(), fontSize = 10.sp, color = Color(0x99FFFFFF))
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    if (PlaybackManager.repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = if (PlaybackManager.repeatOne) "单曲循环" else "列表循环",
                    tint = if (PlaybackManager.repeatOne) Color.White else Color(0x66FFFFFF),
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { PlaybackManager.toggleRepeat() }
                        .padding(4.dp)
                )
                Icon(
                    Icons.Rounded.SkipPrevious,
                    null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(34.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { PlaybackManager.prev() }
                )
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { PlaybackManager.toggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        null,
                        tint = Color(0xFF14141A),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Icon(
                    Icons.Rounded.SkipNext,
                    null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(34.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { PlaybackManager.next() }
                )
                Icon(
                    Icons.Rounded.QueueMusic,
                    contentDescription = "播放列表",
                    tint = Color.White,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { queueOpen = true }
                        .padding(4.dp)
                )
            }

            Spacer(Modifier.height(22.dp))
        }

        // ---- 播放队列面板 ----
        AnimatedVisibility(
            visible = queueOpen,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { queueOpen = false }
            )
        }

        AnimatedVisibility(
            visible = queueOpen,
            enter = slideInVertically(tween(240)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            QueueSheet(
                albumTitle = detail?.albumTitle ?: album.title,
                colors = colors,
                onSelect = { i ->
                    PlaybackManager.playAt(i)
                },
                onClose = { queueOpen = false }
            )
        }
    }
}

/**
 * 唱片 + 外圈光效。
 *
 * 之前「看不出在转」的原因是图形本身是中心对称的：纯圆盘、同心沟槽、圆形封面，
 * 转 360° 后和原图完全一致。这里补了三样非对称元素：
 * 1) 盘后一圈扫光（sweepGradient）反向慢转；
 * 2) 盘面一道随盘一起转的高光弧；
 * 3) 一层不随盘转的固定反光，制造「灯照在黑胶上」的质感。
 */
@Composable
private fun RecordWithGlow(
    album: AlbumCard,
    colors: List<Color>,
    rotation: Float,
    glow: Float,
    modifier: Modifier = Modifier
) {
    val t = rememberInfiniteTransition(label = "halo")
    val halo by t.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "halo"
    )

    Box(modifier, contentAlignment = Alignment.Center) {
        // 1) 盘后扫光：两圈不同方向，避免呆板
        Canvas(Modifier.size(206.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            rotate(halo) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.16f to colors[0].copy(alpha = 0.62f * glow),
                        0.34f to Color.Transparent,
                        0.60f to colors[1].copy(alpha = 0.50f * glow),
                        0.80f to Color.Transparent,
                        1.00f to Color.Transparent,
                        center = c
                    ),
                    radius = r,
                    center = c
                )
            }
            rotate(-halo * 0.6f) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.22f to Color.White.copy(alpha = 0.16f * glow),
                        0.46f to Color.Transparent,
                        0.72f to colors[0].copy(alpha = 0.28f * glow),
                        1.00f to Color.Transparent,
                        center = c
                    ),
                    radius = r * 0.94f,
                    center = c
                )
            }
        }

        // 2) 唱片本体，随播放旋转
        Box(
            Modifier
                .size(190.dp)
                .graphicsLayer { rotationZ = rotation }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF33333F), Color(0xFF12121A), Color(0xFF06060A))
                    )
                )
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.minDimension / 2
                // 同心沟槽
                listOf(0.96f, 0.90f, 0.84f, 0.78f, 0.72f).forEach { f ->
                    drawCircle(
                        color = Color(0x12FFFFFF),
                        radius = r * f,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                // 随盘转的高光弧，是「看得出在转」的关键
                drawArc(
                    color = Color(0x40FFFFFF),
                    startAngle = 0f,
                    sweepAngle = 46f,
                    useCenter = false,
                    topLeft = Offset(c.x - r * 0.93f, c.y - r * 0.93f),
                    size = Size(r * 1.86f, r * 1.86f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0x1FFFFFFF),
                    startAngle = 190f,
                    sweepAngle = 22f,
                    useCenter = false,
                    topLeft = Offset(c.x - r * 0.86f, c.y - r * 0.86f),
                    size = Size(r * 1.72f, r * 1.72f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            // 圆形封面（图片本身有方向，转起来最直观）
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(120.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color(0x22000000), CircleShape)
            ) {
                CoverBox(album.coverUrl, album.coverGrad, Modifier.fillMaxSize(), 60.dp)
            }
            // 轴心
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B0B0F))
                    .border(1.5.dp, Color(0x33FFFFFF), CircleShape)
            )
        }

        // 3) 固定反光：盖在盘上但不参与旋转，像顶灯打在唱片表面
        Box(
            Modifier
                .size(190.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        0f to Color(0x22FFFFFF),
                        0.42f to Color(0x00FFFFFF),
                        1f to Color(0x00000000),
                        start = Offset(30f, 0f),
                        end = Offset(150f, 190f)
                    )
                )
        )
        // 内圈细描边，把唱片从背景里「抠」出来
        Box(
            Modifier
                .size(190.dp)
                .clip(CircleShape)
                .border(1.dp, Color(0x1AFFFFFF), CircleShape)
        )
    }
}

/** 底部播放队列面板，替代原来的下拉菜单。 */
@Composable
private fun QueueSheet(
    albumTitle: String,
    colors: List<Color>,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit
) {
    val tracks = PlaybackManager.tracks
    Column(
        Modifier
            .fillMaxWidth()
            .height(430.dp)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(Color(0xFF191920))
            .navigationBarsPadding()
    ) {
        Box(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF))
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "播放列表",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    "$albumTitle · 共 ${tracks.size} 首",
                    fontSize = 11.sp,
                    color = Color(0x80FFFFFF)
                )
            }
            Text(
                "收起",
                fontSize = 12.sp,
                color = Color(0xB3FFFFFF),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onClose() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(tracks.size) { i ->
                val track = tracks[i]
                val playing = i == PlaybackManager.index
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(i) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 正在播放的那首用红色序号 + 声波图标，和网易云的列表一致
                    if (playing) {
                        Text(
                            "▶",
                            fontSize = 10.sp,
                            color = Echo.Red,
                            modifier = Modifier.width(26.dp)
                        )
                    } else {
                        Text(
                            "${i + 1}",
                            fontSize = 12.sp,
                            color = Color(0x66FFFFFF),
                            modifier = Modifier.width(26.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            fontSize = 14.sp,
                            fontWeight = if (playing) FontWeight.Bold else FontWeight.Normal,
                            color = if (playing) Echo.Red else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (playing) {
                            Text(
                                "正在播放",
                                fontSize = 10.sp,
                                color = Echo.Red.copy(alpha = 0.7f)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        track.duration,
                        fontSize = 11.sp,
                        color = Color(0x59FFFFFF)
                    )
                }
            }
        }
    }
}

/**
 * 自绘进度条：细轨道 + 小圆点，拖动时圆点放大。
 * 没用 Material3 的 Slider —— 它的 thumb 默认是竖条形，和音乐播放器的小圆点不符。
 */
@Composable
private fun EchoProgressBar(progress: Float, onSeek: (Float) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf(0f) }
    val shown = if (dragging) dragValue else progress

    Box(
        Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(Unit) {
                detectTapGestures { off ->
                    onSeek((off.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { off ->
                        dragging = true
                        dragValue = (off.x / size.width).coerceIn(0f, 1f)
                    },
                    onDrag = { change, _ ->
                        dragValue = (change.position.x / size.width).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeek(dragValue)
                        dragging = false
                    },
                    onDragCancel = { dragging = false }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2
            val trackH = 3.dp.toPx()
            val x = size.width * shown.coerceIn(0f, 1f)

            drawLine(
                color = Color(0x33FFFFFF),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = trackH,
                cap = StrokeCap.Round
            )
            if (x > 0f) {
                drawLine(
                    color = Color.White,
                    start = Offset(0f, cy),
                    end = Offset(x, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = Color.White,
                radius = (if (dragging) 7f else 5f).dp.toPx(),
                center = Offset(x, cy)
            )
        }
    }
}
