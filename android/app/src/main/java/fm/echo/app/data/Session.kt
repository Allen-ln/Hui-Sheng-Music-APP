package fm.echo.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 登录态。token 与用户资料落在 SharedPreferences，重启 App 仍保持登录。
 * 用 Compose 的 mutableStateOf 持有，登录/退出后界面自动重组。
 */
object Session {

    private const val PREF = "echo_session"

    private var prefs: android.content.SharedPreferences? = null

    var token by mutableStateOf<String?>(null)
        private set

    var me by mutableStateOf<Me?>(null)
        private set

    val loggedIn: Boolean
        get() = token != null && me != null

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        prefs = p
        val savedToken = p.getString("token", null)
        val nickname = p.getString("nickname", null)
        if (savedToken != null && nickname != null) {
            token = savedToken
            me = Me(
                id = p.getLong("id", 0L),
                username = p.getString("username", "").orEmpty(),
                nickname = nickname,
                avatarGrad = p.getString("avatarGrad", "").orEmpty(),
                avatarUrl = p.getString("avatarUrl", "").orEmpty(),
                role = p.getString("role", "USER").orEmpty(),
                status = p.getString("status", "NORMAL").orEmpty(),
                reviewCount = p.getInt("reviewCount", 0)
            )
        }
    }

    fun save(newToken: String, user: Me) {
        token = newToken
        me = user
        prefs?.edit()
            ?.putString("token", newToken)
            ?.putLong("id", user.id)
            ?.putString("username", user.username)
            ?.putString("nickname", user.nickname)
            ?.putString("avatarGrad", user.avatarGrad)
            ?.putString("avatarUrl", user.avatarUrl)
            ?.putString("role", user.role)
            ?.putString("status", user.status)
            ?.putInt("reviewCount", user.reviewCount)
            ?.apply()
    }

    /** 资料有变化（如乐评数）时原地更新，不动 token */
    fun update(user: Me) {
        val t = token ?: return
        save(t, user)
    }

    fun clear() {
        token = null
        me = null
        prefs?.edit()?.clear()?.apply()
    }
}
