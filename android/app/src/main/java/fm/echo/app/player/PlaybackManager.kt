package fm.echo.app.player

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fm.echo.app.data.AlbumCard
import fm.echo.app.data.Api
import fm.echo.app.data.TrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 全局播放器。用系统 MediaPlayer 播放服务端 /uploads/audio 下的 MP3，
 * 不引第三方库，避免体积和兼容成本。
 *
 * 状态用 Compose 的 mutableStateOf 暴露，UI 直接观察即可，不需要额外的 Flow。
 */
object PlaybackManager {

    enum class Status { IDLE, LOADING, READY, ERROR }

    private var mp: MediaPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    var album by mutableStateOf<AlbumCard?>(null)
        private set
    var tracks by mutableStateOf<List<TrackItem>>(emptyList())
        private set
    var index by mutableStateOf(0)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var status by mutableStateOf(Status.IDLE)
        private set
    var errorMsg by mutableStateOf<String?>(null)
        private set
    var durationMs by mutableStateOf(0)
        private set
    /** 单曲循环；关闭时为列表循环 */
    var repeatOne by mutableStateOf(false)
        private set

    fun toggleRepeat() {
        repeatOne = !repeatOne
    }

    val current: TrackItem?
        get() = tracks.getOrNull(index)

    /** 打开一张专辑。同一张专辑已在播放则只做恢复播放，避免重新拉接口。 */
    fun open(a: AlbumCard, startTrackId: Long? = null, autoPlay: Boolean = true) {
        if (album?.id == a.id && tracks.isNotEmpty()) {
            if (startTrackId != null) {
                val i = tracks.indexOfFirst { it.id == startTrackId }
                if (i >= 0 && i != index) {
                    playAt(i)
                    return
                }
            }
            if (autoPlay) {
                if (mp == null) load(true) else start()
            }
            return
        }
        album = a
        index = 0
        tracks = emptyList()
        status = Status.LOADING
        errorMsg = null
        scope.launch {
            val detail = runCatching { Api.detail(a.id) }.getOrNull()
            if (detail == null) {
                status = Status.ERROR
                errorMsg = "专辑加载失败，请检查网络"
                return@launch
            }
            tracks = detail.tracks
            if (tracks.isEmpty()) {
                status = Status.ERROR
                errorMsg = "这张专辑还没有曲目"
                return@launch
            }
            if (startTrackId != null) {
                val i = tracks.indexOfFirst { it.id == startTrackId }
                if (i >= 0) index = i
            }
            load(autoPlay)
        }
    }

    fun playAt(i: Int) {
        if (i !in tracks.indices) return
        index = i
        load(true)
    }

    fun next() {
        if (tracks.isEmpty()) return
        playAt((index + 1) % tracks.size)
    }

    fun prev() {
        if (tracks.isEmpty()) return
        playAt((index - 1 + tracks.size) % tracks.size)
    }

    fun toggle() {
        when {
            isPlaying -> pause()
            mp != null -> start()
            tracks.isNotEmpty() -> load(true)
        }
    }

    fun start() {
        mp?.let {
            runCatching {
                it.start()
                isPlaying = true
            }
        }
    }

    fun pause() {
        mp?.let {
            runCatching {
                if (it.isPlaying) it.pause()
                isPlaying = false
            }
        }
    }

    fun seekTo(ms: Int) {
        mp?.let {
            runCatching { it.seekTo(ms.coerceIn(0, durationMs.coerceAtLeast(1))) }
        }
    }

    fun position(): Int = runCatching { mp?.currentPosition ?: 0 }.getOrDefault(0)

    private fun load(autoPlay: Boolean) {
        val t = current ?: return
        if (t.audioUrl.isBlank()) {
            status = Status.ERROR
            errorMsg = "这首暂时没有可播放的音频"
            return
        }
        releasePlayer()
        status = Status.LOADING
        errorMsg = null
        val url = Api.absolute(t.audioUrl)

        scope.launch {
            val p = withContext(Dispatchers.IO) {
                runCatching {
                    val m = MediaPlayer()
                    m.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    m.setDataSource(url)
                    m.prepare()
                    m
                }.getOrNull()
            }
            if (p == null) {
                status = Status.ERROR
                errorMsg = "音频加载失败（$url）"
                return@launch
            }
            p.setOnCompletionListener {
                if (repeatOne) {
                    runCatching {
                        it.seekTo(0)
                        it.start()
                    }
                } else {
                    next()
                }
            }
            p.setOnErrorListener { _, _, _ ->
                status = Status.ERROR
                errorMsg = "播放出错了，试试下一首"
                isPlaying = false
                true
            }
            mp = p
            durationMs = runCatching { p.duration }.getOrDefault(0).coerceAtLeast(0)
            status = Status.READY
            if (autoPlay) start()
            // 上报播放历史，失败无所谓
            runCatching { Api.recordPlay(t.id) }
        }
    }

    private fun releasePlayer() {
        isPlaying = false
        runCatching { mp?.release() }
        mp = null
    }

    /** Activity 销毁时调用，释放底层解码器 */
    fun release() {
        releasePlayer()
        status = Status.IDLE
    }
}
