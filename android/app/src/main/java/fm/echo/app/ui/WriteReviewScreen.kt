package fm.echo.app.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.Api
import kotlinx.coroutines.launch

@Composable
fun WriteReviewScreen(albumId: Long, onBack: () -> Unit, onDone: () -> Unit) {
    var album by remember(albumId) { mutableStateOf<AlbumCard?>(null) }
    var rating by remember(albumId) { mutableStateOf(0) }
    var content by remember(albumId) { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(albumId) {
        runCatching { Api.detail(albumId) }
            .onSuccess { album = it.album }
            .onFailure { error = it.message ?: "加载专辑失败" }
    }

    fun submit() {
        if (loading) return
        if (rating == 0) {
            error = "请先选择评分"
            return
        }
        if (content.trim().length < 10) {
            error = "乐评至少写 10 个字"
            return
        }
        error = null
        loading = true
        scope.launch {
            runCatching { Api.createReview(albumId, rating, content.trim()) }
                .onSuccess { submitted = true }
                .onFailure { error = it.message ?: "提交失败" }
            loading = false
        }
    }

    if (submitted) {
        SubmittedState(onDone)
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Echo.Bg)
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = Echo.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                "写乐评",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Echo.TextPrimary
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Echo.Gutter)
        ) {
            // 专辑信息
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(Echo.Radius))
                    .background(Echo.Card)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val a = album
                CoverBox(
                    a?.coverUrl, a?.coverGrad ?: "",
                    modifier = Modifier.size(52.dp),
                    corner = 8.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        a?.title ?: "加载中…",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Echo.TextPrimary
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        a?.artist ?: "",
                        fontSize = 12.sp,
                        color = Echo.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Text("给它打个分", fontSize = 13.sp, color = Echo.TextSecondary)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(5) { i ->
                    Icon(
                        imageVector = if (rating >= i + 1) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "${i + 1} 星",
                        tint = if (rating >= i + 1) Echo.Gold else Echo.Line,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { rating = i + 1; error = null }
                    )
                }
                Spacer(Modifier.weight(1f))
                if (rating > 0) {
                    Text(
                        ratingWord(rating),
                        fontSize = 13.sp,
                        color = Echo.Gold,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Text("说点什么", fontSize = 13.sp, color = Echo.TextSecondary)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp)
                    .clip(RoundedCornerShape(Echo.Radius))
                    .background(Echo.Card)
                    .padding(14.dp)
            ) {
                if (content.isEmpty()) {
                    Text(
                        "这张专辑给你的感觉…",
                        fontSize = 14.sp,
                        color = Echo.TextSecondary.copy(alpha = 0.7f)
                    )
                }
                BasicTextField(
                    value = content,
                    onValueChange = { if (it.length <= 1000) content = it },
                    textStyle = TextStyle(fontSize = 14.sp, color = Echo.TextPrimary),
                    cursorBrush = SolidColor(Echo.Red),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 122.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("提交后需审核，通过才会展示", fontSize = 11.sp, color = Echo.TextSecondary)
                Spacer(Modifier.weight(1f))
                Text("${content.length}/1000", fontSize = 11.sp, color = Echo.TextSecondary)
            }

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error!!, fontSize = 12.sp, color = Echo.Red)
            }

            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(if (loading) Echo.Red.copy(alpha = 0.6f) else Echo.Red)
                    .clickable { submit() },
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text("发布乐评", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun SubmittedState(onDone: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Echo.Bg)
            .statusBarsPadding()
            .padding(horizontal = Echo.Gutter),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(120.dp))
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(Echo.RedSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Star,
                contentDescription = null,
                tint = Echo.Red,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("已提交", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Echo.TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "审核通过后会出现在专辑页和你的乐评列表里",
            fontSize = 12.sp,
            color = Echo.TextSecondary
        )
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Echo.Card)
                .clickable { onDone() },
            contentAlignment = Alignment.Center
        ) {
            Text("完成", fontSize = 14.sp, color = Echo.TextPrimary)
        }
    }
}

private fun ratingWord(rating: Int): String = when (rating) {
    1 -> "很一般"
    2 -> "还行"
    3 -> "不错"
    4 -> "很好"
    else -> "神作"
}
