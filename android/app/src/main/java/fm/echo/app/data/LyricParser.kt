package fm.echo.app.data

/**
 * LRC 歌词解析。
 *
 * 支持格式：
 * [mm:ss.xx]文本
 * [mm:ss]文本
 * 一行多个时间标签（[00:12.00][01:20.00]副歌）
 * 小时位（[01:02:03.00]）暂不需要，遇到会按分钟位累加。
 */
object LyricParser {

    private val TAG = Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")

    fun parse(lrc: String?): List<LyricLine> {
        if (lrc.isNullOrBlank()) return emptyList()
        val out = ArrayList<LyricLine>()
        lrc.split('\n', '\r').forEach { raw ->
            val times = TAG.findAll(raw).map { m ->
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val frac = m.groupValues[3]
                val fracMs = when (frac.length) {
                    0 -> 0L
                    1 -> (frac.toLongOrNull() ?: 0L) * 100
                    2 -> (frac.toLongOrNull() ?: 0L) * 10
                    else -> (frac.take(3).toLongOrNull() ?: 0L)
                }
                min * 60_000 + sec * 1_000 + fracMs
            }.toList()

            val text = raw.replace(TAG, "").trim()
            if (text.isEmpty() || times.isEmpty()) return@forEach
            times.forEach { out.add(LyricLine(it, text)) }
        }
        out.sortBy { it.timeMs }
        return out
    }

    /** 当前播放位置对应的行号，找不到返回 -1 */
    fun indexAt(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.size - 1
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (lines[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }
}

/** 毫秒 -> m:ss */
fun Long.mmss(): String {
    val total = (this / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
