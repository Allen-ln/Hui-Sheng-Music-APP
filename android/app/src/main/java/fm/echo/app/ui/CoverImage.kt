package fm.echo.app.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fm.echo.app.data.Api
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * 封面图加载。不引 Coil：当前只需要按 URL 取图并缓存，
 * 系统 BitmapFactory 加一个 LRU 足够，也少一个第三方依赖的版本风险。
 *
 * 后台上传的封面存的是相对路径（/uploads/yyyy/MM/xxx.png），
 * 这里拼上 Api.baseUrl 再请求；外链 http(s) 地址则原样使用。
 */
object CoverCache {

    private const val MAX_DECODE = 640

    /** 以 KB 为单位，约 24MB 上限 */
    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4 / 1024
    }

    fun cached(path: String): ImageBitmap? = cache.get(path)

    suspend fun load(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        cache.get(path)?.let { return@withContext it }
        runCatching {
            val full = if (path.startsWith("http")) path
            else Api.baseUrl.trimEnd('/') + "/" + path.trimStart('/')

            val conn = (URL(full).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 12000
                setRequestProperty("Accept", "image/*")
            }
            val bytes = try {
                conn.inputStream.use { it.readBytes() }
            } finally {
                conn.disconnect()
            }
            decodeSampled(bytes)
        }.getOrNull()?.also { cache.put(path, it) }
    }

    /** 先读尺寸再按 2 的幂降采样，避免大图直接进内存 */
    private fun decodeSampled(bytes: ByteArray): ImageBitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > MAX_DECODE || bounds.outHeight / sample > MAX_DECODE) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    }
}

/** 有 url 时加载网络图，失败或为空则退回渐变封面 */
@Composable
fun rememberCover(url: String?): ImageBitmap? {
    if (url.isNullOrBlank()) return null
    var bitmap by remember(url) { mutableStateOf(CoverCache.cached(url)) }
    LaunchedEffect(url) {
        if (bitmap == null) {
            bitmap = CoverCache.load(url)
        }
    }
    return bitmap
}

@Composable
fun CoverBox(
    url: String?,
    grad: String,
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val bitmap = rememberCover(url)
    if (bitmap == null) {
        GradBox(grad, modifier, corner, content)
        return
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(Echo.Line)
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        content()
    }
}
