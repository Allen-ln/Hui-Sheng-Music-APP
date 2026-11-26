package fm.echo.app.data

import fm.echo.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 极简 HTTP 客户端。故意不引入 Retrofit/OkHttp：
 * 接口只有十来个，系统自带的 HttpURLConnection + JSONObject 足够，
 * 也避免了网络库与 Kotlin 版本之间的兼容问题。
 */
object Api {

    /**
     * 服务器地址。默认取构建时的 API_BASE_URL；
     * 调试时可「我的」页连点版本号 6 次修改，写入本地配置后长期生效。
     */
    var baseUrl: String = BuildConfig.API_BASE_URL
        private set

    private var pref: android.content.SharedPreferences? = null

    /** 在 Application/Activity 启动时调用一次，读取上次保存的服务器地址 */
    fun init(context: android.content.Context) {
        val p = context.applicationContext
            .getSharedPreferences("echo_config", android.content.Context.MODE_PRIVATE)
        pref = p
        p.getString("baseUrl", null)?.takeIf { it.isNotBlank() }?.let { baseUrl = it }
    }

    /** 保存服务器地址：写内存（立即生效）+ 写本地（下次启动仍用） */
    fun saveBaseUrl(url: String) {
        val v = url.trim().trimEnd('/')
        if (v.isBlank()) return
        baseUrl = v
        pref?.edit()?.putString("baseUrl", v)?.apply()
    }

    private const val TIMEOUT = 8000

    private fun exec(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        auth: Boolean = false,
        file: Triple<ByteArray, String, String>? = null
    ): JSONObject {
        val url = URL(baseUrl + path)
        val boundary = "----EchoForm${System.currentTimeMillis()}"
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = if (file == null) TIMEOUT else 15000
            readTimeout = if (file == null) TIMEOUT else 20000
            setRequestProperty("Accept", "application/json")
            if (file != null) {
                doOutput = true
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            } else if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            if (auth) {
                Session.token?.let { setRequestProperty("Authorization", "Bearer $it") }
            }
        }
        try {
            if (file != null) {
                val (bytes, name, mime) = file
                conn.outputStream.use { out ->
                    val w = out.bufferedWriter(Charsets.UTF_8)
                    w.write("--$boundary\r\n")
                    w.write("Content-Disposition: form-data; name=\"file\"; filename=\"$name\"\r\n")
                    w.write("Content-Type: $mime\r\n\r\n")
                    w.flush()
                    out.write(bytes)
                    out.flush()
                    w.write("\r\n--$boundary--\r\n")
                    w.flush()
                }
            } else if (body != null) {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            val root = runCatching { JSONObject(text) }.getOrElse {
                throw IllegalStateException(if (code in 200..299) "服务器返回格式异常" else "网络错误 HTTP $code")
            }
            val bizCode = root.optInt("code", -1)
            if (bizCode != 0) {
                // 后端把业务错误写在 message 里（如「乐评至少写 10 个字」），直接透出给用户
                throw IllegalStateException(root.optString("message", "请求失败"))
            }
            if (code !in 200..299) {
                throw IllegalStateException("网络错误 HTTP $code")
            }
            // 返回整个响应体，由 request()/requestArray() 按需取 data。
            // 这里若再取一次 data，会让 data 变成空对象且不报错，页面表现为「有壳没内容」。
            return root
        } finally {
            conn.disconnect()
        }
    }

    /** data 为对象时取对象 */
    private fun request(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        auth: Boolean = false,
        file: Triple<ByteArray, String, String>? = null
    ): JSONObject = exec(path, method, body, auth, file).optJSONObject("data") ?: JSONObject()

    /** data 为数组时取数组 */
    private fun requestArray(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        auth: Boolean = false
    ): JSONArray = exec(path, method, body, auth).optJSONArray("data") ?: JSONArray()

    private fun album(o: JSONObject) = AlbumCard(
        id = o.optLong("id"),
        title = o.optString("title"),
        artist = o.optString("artist"),
        genre = o.optString("genre"),
        coverGrad = o.optString("coverGrad"),
        coverUrl = o.optString("coverUrl"),
        playCount = o.optLong("playCount"),
        avgRating = o.optDouble("avgRating", 0.0),
        ratingCount = o.optInt("ratingCount"),
        trackCount = o.optInt("trackCount"),
        releaseDate = o.optString("releaseDate")
    )

    private fun review(o: JSONObject) = ReviewItem(
        id = o.optLong("id"),
        albumId = o.optLong("albumId"),
        albumTitle = o.optString("albumTitle"),
        userNickname = o.optString("userNickname"),
        avatarGrad = o.optString("avatarGrad"),
        rating = o.optInt("rating"),
        content = o.optString("content"),
        createdAt = o.optString("createdAt")
    )

    private fun me(o: JSONObject) = Me(
        id = o.optLong("id"),
        username = o.optString("username"),
        nickname = o.optString("nickname"),
        avatarGrad = o.optString("avatarGrad"),
        avatarUrl = o.optString("avatarUrl"),
        role = o.optString("role"),
        status = o.optString("status"),
        reviewCount = o.optInt("reviewCount")
    )

    private fun myReview(o: JSONObject) = MyReview(
        id = o.optLong("id"),
        albumId = o.optLong("albumId"),
        albumTitle = o.optString("albumTitle"),
        coverGrad = o.optString("coverGrad"),
        coverUrl = o.optString("coverUrl"),
        rating = o.optInt("rating"),
        content = o.optString("content"),
        status = o.optString("status"),
        rejectReason = o.optString("rejectReason"),
        createdAt = o.optString("createdAt")
    )

    private fun albums(arr: JSONArray?): List<AlbumCard> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { album(arr.getJSONObject(it)) }
    }

    private fun reviews(arr: JSONArray?): List<ReviewItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { review(arr.getJSONObject(it)) }
    }

    suspend fun home(): HomeData = withContext(Dispatchers.IO) {
        val d = request("/api/app/home")
        HomeData(
            banners = albums(d.optJSONArray("banners")),
            playlists = albums(d.optJSONArray("playlists")),
            charts = albums(d.optJSONArray("charts")),
            hotReviews = reviews(d.optJSONArray("hotReviews"))
        )
    }

    suspend fun albums(keyword: String = "", genre: String = "ALL", page: Int = 1, size: Int = 20): List<AlbumCard> =
        albumsPaged(keyword, genre, page, size, "hot").first

    /**
     * 分页版：同时拿到本页数据与总数，列表页靠总数判断是否还有下一页。
     * sort 与后端约定为 hot / rating / new / random。
     */
    suspend fun albumsPaged(
        keyword: String = "",
        genre: String = "ALL",
        page: Int = 1,
        size: Int = 20,
        sort: String = "hot"
    ): Pair<List<AlbumCard>, Int> = withContext(Dispatchers.IO) {
        val q = buildString {
            append("/api/app/albums?page=$page&size=$size&sort=")
            append(URLEncoder.encode(sort, "UTF-8"))
            append("&genre=").append(URLEncoder.encode(genre, "UTF-8"))
            if (keyword.isNotBlank()) {
                append("&keyword=").append(URLEncoder.encode(keyword, "UTF-8"))
            }
        }
        val d = request(q)
        albums(d.optJSONArray("records")) to d.optInt("total", 0)
    }

    suspend fun detail(id: Long): AlbumDetail = withContext(Dispatchers.IO) {
        val d = request("/api/app/albums/$id")
        val tracksArr = d.optJSONArray("tracks")
        val tracks = if (tracksArr == null) emptyList() else (0 until tracksArr.length()).map {
            val t = tracksArr.getJSONObject(it)
            TrackItem(
                id = t.optLong("id"),
                seq = t.optInt("seq"),
                title = t.optString("title"),
                duration = t.optString("duration"),
                durationSec = t.optInt("durationSec"),
                audioUrl = t.optString("audioUrl"),
                hasLyric = t.optBoolean("hasLyric", false)
            )
        }
        AlbumDetail(album(d.getJSONObject("album")), tracks, reviews(d.optJSONArray("reviews")))
    }

    /** 播放页需要：可播放地址 + LRC 歌词 + 署名 */
    suspend fun track(id: Long): TrackDetail = withContext(Dispatchers.IO) {
        val d = request("/api/app/tracks/$id")
        TrackDetail(
            id = d.optLong("id"),
            albumId = d.optLong("albumId"),
            seq = d.optInt("seq"),
            title = d.optString("title"),
            durationSec = d.optInt("durationSec"),
            audioUrl = d.optString("audioUrl"),
            lyric = d.optString("lyric"),
            sourceCredit = d.optString("sourceCredit"),
            license = d.optString("license"),
            albumTitle = d.optString("albumTitle"),
            artist = d.optString("artist"),
            coverGrad = d.optString("coverGrad"),
            coverUrl = d.optString("coverUrl")
        )
    }

    /** 把接口返回的相对音频路径拼成可直接播放的绝对地址 */
    fun absolute(path: String): String =
        if (path.startsWith("http")) path else baseUrl.trimEnd('/') + "/" + path.trimStart('/')

    // ---------- 账号与写操作 ----------

    suspend fun login(username: String, password: String): Me = withContext(Dispatchers.IO) {
        val d = request("/api/app/auth/login", "POST", JSONObject().apply {
            put("username", username)
            put("password", password)
        })
        val user = me(d.getJSONObject("user"))
        Session.save(d.optString("token"), user)
        user
    }

    suspend fun register(username: String, password: String, nickname: String): Me =
        withContext(Dispatchers.IO) {
            val d = request("/api/app/auth/register", "POST", JSONObject().apply {
                put("username", username)
                put("password", password)
                put("nickname", nickname)
            })
            val user = me(d.getJSONObject("user"))
            Session.save(d.optString("token"), user)
            user
        }

    /** 拉取最新资料（乐评数会随发布变化），失败不影响使用 */
    suspend fun refreshMe(): Me? = withContext(Dispatchers.IO) {
        if (Session.token == null) return@withContext null
        runCatching {
            val user = me(request("/api/app/secure/me", auth = true))
            Session.update(user)
            user
        }.getOrNull()
    }

    /**
     * 上传头像。multipart 手写，理由同 exec()：不为此引一个网络库。
     * 服务端只认文件头，所以这里必须把真实 mime 带上。
     */
    suspend fun uploadAvatar(bytes: ByteArray, fileName: String, mime: String): Me =
        withContext(Dispatchers.IO) {
            val d = request("/api/app/secure/avatar", "POST", auth = true, file = Triple(bytes, fileName, mime))
            val user = me(d)
            Session.update(user)
            user
        }

    /** 提交乐评，进入待审队列 */
    suspend fun createReview(albumId: Long, rating: Int, content: String): String =
        withContext(Dispatchers.IO) {
            val d = request("/api/app/secure/reviews", "POST", JSONObject().apply {
                put("albumId", albumId)
                put("rating", rating)
                put("content", content)
            }, auth = true)
            d.optString("message", "已提交")
        }

    suspend fun myReviews(): List<MyReview> = withContext(Dispatchers.IO) {
        val arr = request("/api/app/secure/reviews", auth = true).optJSONArray("records")
        if (arr == null) emptyList() else (0 until arr.length()).map { myReview(arr.getJSONObject(it)) }
    }

    /** 专辑是否已被自己评价过（待审或已通过） */
    suspend fun reviewedAlbumIds(): Set<Long> = withContext(Dispatchers.IO) {
        myReviews().filter { it.status == "PENDING" || it.status == "APPROVED" }
            .map { it.albumId }.toSet()
    }

    // ---------- 收藏与播放历史（需登录） ----------

    suspend fun favorites(): List<AlbumCard> = withContext(Dispatchers.IO) {
        if (Session.token == null) return@withContext emptyList()
        albums(requestArray("/api/app/secure/favorites", auth = true))
    }

    suspend fun toggleFavorite(albumId: Long): Boolean = withContext(Dispatchers.IO) {
        request("/api/app/secure/favorites/$albumId", "POST", JSONObject(), auth = true)
            .optBoolean("favorited")
    }

    suspend fun isFavorite(albumId: Long): Boolean = withContext(Dispatchers.IO) {
        if (Session.token == null) return@withContext false
        runCatching {
            request("/api/app/secure/favorites/$albumId", auth = true).optBoolean("favorited")
        }.getOrDefault(false)
    }

    /** 上报一次播放。失败不影响播放本身，所以吞掉异常。 */
    suspend fun recordPlay(trackId: Long) = withContext(Dispatchers.IO) {
        if (Session.token == null) return@withContext
        runCatching {
            request("/api/app/secure/history", "POST", JSONObject().put("trackId", trackId), auth = true)
        }
    }

    suspend fun history(): List<HistoryItem> = withContext(Dispatchers.IO) {
        if (Session.token == null) return@withContext emptyList()
        val arr = requestArray("/api/app/secure/history?limit=40", auth = true)
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            HistoryItem(
                trackId = o.optLong("trackId"),
                trackTitle = o.optString("trackTitle"),
                albumId = o.optLong("albumId"),
                albumTitle = o.optString("albumTitle"),
                artist = o.optString("artist"),
                coverGrad = o.optString("coverGrad"),
                coverUrl = o.optString("coverUrl"),
                playedAt = o.optString("playedAt")
            )
        }
    }
}
