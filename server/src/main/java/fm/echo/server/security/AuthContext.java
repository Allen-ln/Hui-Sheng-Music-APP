package fm.echo.server.security;

/**
 * 当前登录管理员，由 AuthInterceptor 写入 ThreadLocal，请求结束由拦截器清理。
 */
public final class AuthContext {

    public record Current(long id, String username, String name, String role) {
    }

    private static final ThreadLocal<Current> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(Current current) {
        HOLDER.set(current);
    }

    public static Current get() {
        return HOLDER.get();
    }

    public static Current require() {
        Current c = HOLDER.get();
        if (c == null) {
            throw new fm.echo.server.common.BizException(401, "未登录");
        }
        return c;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
