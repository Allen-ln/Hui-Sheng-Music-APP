package fm.echo.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.BuildConfig
import fm.echo.app.data.Api
import fm.echo.app.data.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

@Composable
fun MineScreen(
    onLogin: () -> Unit,
    onMyReviews: () -> Unit,
    onFavorites: () -> Unit = {},
    onHistory: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = Session.me

    var favCount by remember { mutableStateOf<Int?>(null) }
    var historyCount by remember { mutableStateOf<Int?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    // 服务器地址属于调试项，不再摆在界面上：连点版本号 6 次才出现，
    // 保留入口是为了换网络时不用重新打包（正式上线可整段删除）
    var versionTaps by remember { mutableStateOf(0) }
    var debugOpen by remember { mutableStateOf(false) }
    var debugUrl by remember { mutableStateOf(Api.baseUrl) }

    suspend fun loadCounts() {
        if (!Session.loggedIn) {
            favCount = null
            historyCount = null
            return
        }
        Api.refreshMe()
        favCount = runCatching { Api.favorites().size }.getOrNull()
        historyCount = runCatching { Api.history().size }.getOrNull()
        refreshing = false
    }

    LaunchedEffect(me?.id) { loadCounts() }

    // 相册选图 → 压到 512px 再上传，避免原图十几 MB 直接顶到服务端 5MB 上限
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploading = true
            val result = runCatching {
                val payload = withContext(Dispatchers.IO) { shrinkToJpeg(ctx, uri) }
                Api.uploadAvatar(payload, "avatar.jpg", "image/jpeg")
            }
            uploading = false
            Toast.makeText(
                ctx,
                if (result.isSuccess) "头像已更新" else (result.exceptionOrNull()?.message ?: "上传失败"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun pickAvatar() {
        if (me == null) {
            onLogin()
            return
        }
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    EchoRefreshBox(
        refreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch { loadCounts() }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Echo.Bg)
                .verticalScroll(rememberScrollState())
        ) {
            // 顶部资料区：渐变一直铺到状态栏，别让上面留一条灰白硬边
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            gradientColors(
                                me?.avatarGrad?.ifBlank { null }
                                    ?: "linear-gradient(135deg,#ec4141,#a78bfa)"
                            )
                        )
                    )
            ) {
                // 两枚半透明光斑，避免整块纯色太平
                Box(
                    Modifier
                        .size(180.dp)
                        .offset(x = 230.dp, y = (-74).dp)
                        .background(Brush.radialGradient(listOf(Color(0x3DFFFFFF), Color.Transparent)))
                )
                Box(
                    Modifier
                        .size(130.dp)
                        .offset(x = (-46).dp, y = 96.dp)
                        .background(Brush.radialGradient(listOf(Color(0x24FFFFFF), Color.Transparent)))
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = Echo.Gutter, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(
                        keyword = me?.nickname,
                        url = me?.avatarUrl,
                        grad = me?.avatarGrad,
                        uploading = uploading,
                        onClick = { pickAvatar() }
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { if (me == null) onLogin() }
                    ) {
                        Text(
                            me?.nickname ?: "回声听众",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (me != null) "@${me.username}" else "还没有登录 · 点击登录",
                            fontSize = 11.sp,
                            color = Color(0xCCFFFFFF)
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { if (me == null) onLogin() }
                    )
                }
            }

            // 三格统计都取真实数据（收藏数、乐评数、最近播放条数）
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(Echo.Gutter)
                    .clip(RoundedCornerShape(Echo.Radius))
                    .background(Echo.Card)
                    .padding(vertical = 14.dp)
            ) {
                StatCell(favCount?.toString() ?: "—", "收藏", Modifier.weight(1f))
                StatCell(if (me != null) "${me.reviewCount}" else "—", "乐评", Modifier.weight(1f))
                StatCell(historyCount?.toString() ?: "—", "最近播放", Modifier.weight(1f))
            }

            Column(
                Modifier
                    .padding(horizontal = Echo.Gutter)
                    .clip(RoundedCornerShape(Echo.Radius))
                    .background(Echo.Card)
            ) {
                MenuRow(Icons.Rounded.FavoriteBorder, "我的收藏", Color(0xFFEC4141)) {
                    if (me == null) onLogin() else onFavorites()
                }
                MenuRow(Icons.Rounded.Star, "我的乐评", Color(0xFFF5A623)) {
                    if (me == null) onLogin() else onMyReviews()
                }
                MenuRow(Icons.Rounded.History, "最近播放", Color(0xFF3B7BF5)) {
                    if (me == null) onLogin() else onHistory()
                }
            }

            if (me != null) {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .padding(horizontal = Echo.Gutter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Echo.Radius))
                        .background(Echo.Card)
                        .clickable { confirmLogout = true }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("退出登录", fontSize = 14.sp, color = Echo.Red)
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "回声音乐 v${BuildConfig.VERSION_NAME}",
                fontSize = 11.sp,
                color = Echo.TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        versionTaps++
                        if (versionTaps >= 6) {
                            versionTaps = 0
                            debugUrl = Api.baseUrl
                            debugOpen = true
                        }
                    }
                    .padding(bottom = 20.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("退出登录", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("退出后需要重新登录才能发乐评、收藏专辑。", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    Session.clear()
                    favCount = null
                    historyCount = null
                }) { Text("退出", color = Echo.Red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) {
                    Text("再想想", color = Echo.TextSecondary)
                }
            },
            containerColor = Echo.Card,
            shape = RoundedCornerShape(18.dp)
        )
    }

    if (debugOpen) {
        AlertDialog(
            onDismissRequest = { debugOpen = false },
            title = { Text("服务器地址", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "调试项。改完返回并下拉刷新即可生效。",
                        fontSize = 12.sp,
                        color = Echo.TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    BasicTextField(
                        value = debugUrl,
                        onValueChange = { debugUrl = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = Echo.TextPrimary
                        ),
                        cursorBrush = SolidColor(Echo.Red),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Echo.Bg)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    Api.saveBaseUrl(debugUrl)
                    debugOpen = false
                    Toast.makeText(ctx, "已保存", Toast.LENGTH_SHORT).show()
                }) { Text("保存", color = Echo.Red) }
            },
            dismissButton = {
                TextButton(onClick = { debugOpen = false }) {
                    Text("取消", color = Echo.TextSecondary)
                }
            },
            containerColor = Echo.Card,
            shape = RoundedCornerShape(18.dp)
        )
    }
}

/**
 * 头像。有上传图就显示图，否则回退到渐变 + 昵称首字。
 * 右下角给个相机角标，不然用户不知道这里能点。
 */
@Composable
private fun Avatar(
    keyword: String?,
    url: String?,
    grad: String?,
    uploading: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(58.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        val bitmap = rememberCover(url?.takeIf { it.isNotBlank() })
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            gradientColors(
                                grad?.ifBlank { null } ?: "linear-gradient(135deg,#ffffff,#f0f0f5)"
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    keyword?.take(1) ?: "",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }
        // 相机角标
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(19.dp)
                .clip(CircleShape)
                .background(Echo.Red)
                .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PhotoCamera,
                contentDescription = "更换头像",
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
        if (uploading) {
            Box(
                Modifier.fillMaxSize().background(Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** 读取相册图片并压成 512px 的 JPEG，返回可直接上传的字节。 */
private fun shrinkToJpeg(ctx: android.content.Context, uri: android.net.Uri): ByteArray {
    val resolver = ctx.contentResolver
    val bitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        // ImageDecoder 会自动应用 EXIF 方向，BitmapFactory 不会，头像容易躺倒
        runCatching {
            val src = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val scale = minOf(512f / w, 512f / h).coerceAtMost(1f)
                decoder.setTargetSize(
                    (w * scale).roundToInt().coerceAtLeast(1),
                    (h * scale).roundToInt().coerceAtLeast(1)
                )
            }
        }.getOrNull()
    } else {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }
    requireNotNull(bitmap) { "无法读取这张图片" }

    val out = ByteArrayOutputStream()
    var quality = 88
    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    while (out.size() > 900 * 1024 && quality > 40) {
        out.reset()
        quality -= 12
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    }
    bitmap.recycle()
    return out.toByteArray()
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = Echo.Gutter, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = Echo.TextPrimary)
        Spacer(Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            null,
            tint = Echo.Line,
            modifier = Modifier.size(20.dp)
        )
    }
}
