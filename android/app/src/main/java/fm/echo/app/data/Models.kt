package fm.echo.app.data

data class AlbumCard(
    val id: Long,
    val title: String,
    val artist: String,
    val genre: String,
    val coverGrad: String,
    val coverUrl: String,
    val playCount: Long,
    val avgRating: Double,
    val ratingCount: Int,
    val trackCount: Int,
    val releaseDate: String
)

data class ReviewItem(
    val id: Long,
    val albumId: Long,
    val albumTitle: String,
    val userNickname: String,
    val avatarGrad: String,
    val rating: Int,
    val content: String,
    val createdAt: String
)

data class TrackItem(
    val id: Long,
    val seq: Int,
    val title: String,
    val duration: String,
    val durationSec: Int,
    val audioUrl: String,
    val hasLyric: Boolean
)

/** 播放页单曲详情。lyric 为 LRC 原文，空串表示纯音乐。 */
data class TrackDetail(
    val id: Long,
    val albumId: Long,
    val seq: Int,
    val title: String,
    val durationSec: Int,
    val audioUrl: String,
    val lyric: String,
    val sourceCredit: String,
    val license: String,
    val albumTitle: String,
    val artist: String,
    val coverGrad: String,
    val coverUrl: String
)

/** 一行歌词，timeMs 为绝对毫秒 */
data class LyricLine(val timeMs: Long, val text: String)

/** 最近播放 */
data class HistoryItem(
    val trackId: Long,
    val trackTitle: String,
    val albumId: Long,
    val albumTitle: String,
    val artist: String,
    val coverGrad: String,
    val coverUrl: String,
    val playedAt: String
)

data class AlbumDetail(
    val album: AlbumCard,
    val tracks: List<TrackItem>,
    val reviews: List<ReviewItem>
)

/**
 * 发现页各入口共用一个列表页：只换标题、排序口径与默认曲风。
 * sort 与后端 /api/app/albums?sort= 对应：hot / rating / new / random。
 */
data class AlbumListSpec(
    val title: String,
    val subtitle: String,
    val sort: String = "hot",
    val genre: String = "ALL",
    val showGenres: Boolean = false
)

data class HomeData(
    val banners: List<AlbumCard>,
    val playlists: List<AlbumCard>,
    val charts: List<AlbumCard>,
    val hotReviews: List<ReviewItem>
)

/** 当前登录用户 */
data class Me(
    val id: Long,
    val username: String,
    val nickname: String,
    val avatarGrad: String,
    /** 用户上传的头像地址（相对路径）。为空时用 avatarGrad + 昵称首字兜底。 */
    val avatarUrl: String,
    val role: String,
    val status: String,
    val reviewCount: Int
)

/** 我的乐评，带审核状态 */
data class MyReview(
    val id: Long,
    val albumId: Long,
    val albumTitle: String,
    val coverGrad: String,
    val coverUrl: String,
    val rating: Int,
    val content: String,
    val status: String,
    val rejectReason: String,
    val createdAt: String
)

fun statusText(status: String): String = when (status) {
    "PENDING" -> "审核中"
    "APPROVED" -> "已通过"
    "REJECTED" -> "未通过"
    else -> status
}

/** 播放量格式化：≥10000 显示为「万」。 */
fun Long.playText(): String = when {
    this >= 100_000_000 -> String.format("%.1f亿", this / 100_000_000.0)
    this >= 10_000 -> String.format("%.1f万", this / 10_000.0)
    else -> toString()
}

fun genreText(genre: String): String = when (genre) {
    "POP" -> "流行"
    "ROCK" -> "摇滚"
    "FOLK" -> "民谣"
    "JAZZ" -> "爵士"
    "ELEC" -> "电子"
    "GUOFENG" -> "国风"
    "HIPHOP" -> "嘻哈"
    else -> genre
}
