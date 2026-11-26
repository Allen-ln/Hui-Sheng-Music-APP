package fm.echo.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class OnboardPage(
    val title: String,
    val desc: String,
    val accent: List<Color>
)

private val PAGES = listOf(
    OnboardPage(
        "听见不一样的声音",
        "独立音乐人的作品，按曲风、按心情，\n一天一张专辑慢慢听",
        listOf(Color(0xFFEC4141), Color(0xFFB429F9))
    ),
    OnboardPage(
        "写下你的那一条乐评",
        "每张专辑都能打分、写感受，\n审核通过后展示给所有听众",
        listOf(Color(0xFFFF8A3D), Color(0xFFF5A623))
    ),
    OnboardPage(
        "把喜欢的留在这里",
        "收藏专辑、记录播放足迹，\n下次打开就能接着听",
        listOf(Color(0xFF3B7BF5), Color(0xFF22C1C3))
    )
)

/**
 * 首次安装后的引导页。只在没看过时出现，看完写本地标记，不再打扰。
 */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { PAGES.size })
    val scope = rememberCoroutineScope()
    val last = pagerState.currentPage == PAGES.size - 1

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFF6F6F9), Color(0xFFF0F0F5))
                )
            )
    ) {
        // 背景光晕，随当前页换色
        val accent = PAGES[pagerState.currentPage].accent
        Box(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(
                    Brush.radialGradient(
                        listOf(accent[0].copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(560f, 120f),
                        radius = 620f
                    )
                )
        )

        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    "跳过",
                    fontSize = 13.sp,
                    color = Echo.TextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onDone() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) { page ->
                PageContent(PAGES[page], page)
            }

            // 指示点
            Row(
                Modifier.fillMaxWidth().padding(bottom = 26.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PAGES.indices.forEach { i ->
                    val on = i == pagerState.currentPage
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (on) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (on) Echo.Red else Echo.TextSecondary.copy(alpha = 0.28f)
                            )
                    )
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp)
                    .padding(bottom = 26.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (last) listOf(Echo.Red, Color(0xFFC81E1E))
                            else listOf(Color(0xFF2B2B33), Color(0xFF15151A))
                        )
                    )
                    .clickable {
                        if (last) {
                            onDone()
                        } else {
                            // 夹住上界：连点两下时 currentPage 可能已经到最后一页，
                            // 越界会让 animateScrollToPage 直接抛异常
                            val target = (pagerState.currentPage + 1).coerceAtMost(PAGES.lastIndex)
                            scope.launch { pagerState.animateScrollToPage(target) }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (last) "开始听歌" else "下一步",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun PageContent(page: OnboardPage, index: Int) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
            when (index) {
                0 -> RecordArtwork(page.accent)
                1 -> ReviewArtwork(page.accent)
                else -> CollectionArtwork(page.accent)
            }
        }

        Spacer(Modifier.height(34.dp))
        Text(
            page.title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Echo.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.desc,
            fontSize = 13.sp,
            color = Echo.TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

/** 第 1 页：旋转的黑胶 + 扩散声波 */
@Composable
private fun RecordArtwork(accent: List<Color>) {
    val t = rememberInfiniteTransition(label = "onboard1")
    val spin by t.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spin"
    )
    val pulse by t.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "pulse"
    )

    Canvas(Modifier.size(240.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val base = size.minDimension / 2 - 14f

        // 外扩声波
        listOf(1.0f, 0.82f, 0.64f).forEachIndexed { i, f ->
            drawCircle(
                color = accent[0].copy(alpha = 0.10f + 0.06f * i),
                radius = base * f * pulse,
                center = c,
                style = Stroke(width = 3f)
            )
        }

        // 唱片本体
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFF2A2A33), Color(0xFF111116)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            radius = base * 0.5f,
            center = c
        )

        // 沟槽
        listOf(0.46f, 0.40f, 0.34f, 0.28f).forEach {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = base * it,
                center = c,
                style = Stroke(width = 2f)
            )
        }

        // 中心标签，随播放缓慢旋转
        drawCircle(
            brush = Brush.linearGradient(accent),
            radius = base * 0.20f,
            center = c
        )
        drawCircle(Color(0xFF111116), radius = base * 0.045f, center = c)

        // 一根高光弧，制造旋转感
        drawArc(
            color = Color.White.copy(alpha = 0.20f),
            startAngle = spin,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = Offset(c.x - base * 0.5f, c.y - base * 0.5f),
            size = androidx.compose.ui.geometry.Size(base, base),
            style = Stroke(width = 6f, cap = StrokeCap.Round)
        )
    }
}

/** 第 2 页：一张乐评卡片 */
@Composable
private fun ReviewArtwork(accent: List<Color>) {
    val t = rememberInfiniteTransition(label = "onboard2")
    val float by t.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "float"
    )

    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(196.dp)
                .rotate(-6f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
        )
        Column(
            Modifier
                .size(196.dp)
                .rotate(3f)
                // 用 offset 而不是 padding：float 会取到 -6f，
                // 而 padding 要求非负，负值会直接抛 IllegalArgumentException 把 App 崩掉
                .offset(y = float.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFDF6F0)))
                )
                .padding(18.dp)
        ) {
            Row {
                repeat(5) {
                    Icon(
                        Icons.Rounded.Star,
                        null,
                        tint = Color(0xFFF5A623),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            // 模拟两行正文
            listOf(0.92f, 0.78f, 0.86f, 0.5f).forEach {
                Box(
                    Modifier
                        .fillMaxWidth(it)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE9E9EF))
                )
                Spacer(Modifier.height(7.dp))
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(accent))
                )
                Spacer(Modifier.width(7.dp))
                Text("回声听众", fontSize = 10.sp, color = Echo.TextSecondary)
            }
        }
    }
}

/** 第 3 页：收藏的心 */
@Composable
private fun CollectionArtwork(accent: List<Color>) {
    val t = rememberInfiniteTransition(label = "onboard3")
    val beat by t.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "beat"
    )

    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(172.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(accent[0].copy(alpha = 0.22f), Color.Transparent)
                    )
                )
        )
        listOf(
            Triple(-58f, -46f, 0.55f),
            Triple(56f, 34f, 0.35f),
            Triple(-40f, 62f, 0.28f)
        ).forEach { (dx, dy, a) ->
            Box(
                Modifier
                    .size(26.dp)
                    .rotate(dx)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent[1].copy(alpha = a))
            )
        }
        Icon(
            Icons.Rounded.Favorite,
            null,
            tint = Color(0xFFEC4141),
            modifier = Modifier.size((96 * beat).dp)
        )
    }
}
