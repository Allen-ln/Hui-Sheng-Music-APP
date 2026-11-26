package fm.echo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.data.Api
import fm.echo.app.data.MyReview
import fm.echo.app.data.statusText

@Composable
fun MyReviewsScreen(onBack: () -> Unit, onOpenAlbum: (Long) -> Unit) {
    var rows by remember { mutableStateOf<List<MyReview>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        runCatching { Api.myReviews() }
            .onSuccess { rows = it }
            .onFailure { error = it.message ?: "加载失败" }
        refreshing = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Echo.Bg)
            .statusBarsPadding()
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
            Text("我的乐评", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Echo.TextPrimary)
        }

        val list = rows
        EchoRefreshBox(
            refreshing = refreshing,
            onRefresh = {
                refreshing = true
                error = null
                reload++
            },
            modifier = Modifier.fillMaxSize()
        ) {
        when {
            error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(error!!, fontSize = 13.sp, color = Echo.TextSecondary)
            }

            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Echo.Red, strokeWidth = 2.dp)
            }

            list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("还没有写过乐评", fontSize = 14.sp, color = Echo.TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "去专辑页写下第一条吧",
                        fontSize = 12.sp,
                        color = Echo.TextSecondary
                    )
                }
            }

            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list) { item ->
                    ReviewCard(item) { onOpenAlbum(item.albumId) }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
        }
    }
}

@Composable
private fun ReviewCard(item: MyReview, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Echo.Gutter, vertical = 6.dp)
            .clip(RoundedCornerShape(Echo.Radius))
            .background(Echo.Card)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverBox(item.coverUrl, item.coverGrad, modifier = Modifier.size(42.dp), corner = 7.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.albumTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Echo.TextPrimary
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(5) { i ->
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (item.rating >= i + 1) Echo.Gold else Echo.Line,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(item.createdAt, fontSize = 10.sp, color = Echo.TextSecondary)
                }
            }
            StatusChip(item.status)
        }

        Spacer(Modifier.height(10.dp))
        Text(item.content, fontSize = 13.sp, color = Echo.TextPrimary)

        if (item.status == "REJECTED" && item.rejectReason.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "未通过原因：${item.rejectReason}",
                fontSize = 11.sp,
                color = Echo.Red
            )
        }
    }
}

@Composable
private fun StatusChip(status: String) {
    val color = when (status) {
        "APPROVED" -> Echo.Red
        "PENDING" -> Echo.Gold
        else -> Echo.TextSecondary
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(statusText(status), fontSize = 10.sp, color = color)
    }
}
