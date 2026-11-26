package fm.echo.server.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量 JWT（HS256）。载荷为自定义紧凑 JSON，仅本服务签发与校验，
 * 因此可用固定字段提取，无需引入 JSON 库。后续若需对接第三方，替换为 jjwt 即可。
 */
@Component
public class JwtUtil {

    private static final Base64.Encoder ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DEC = Base64.getUrlDecoder();
    private static final Pattern P_SUB = Pattern.compile("\"sub\":\"([^\"]*)\"");
    private static final Pattern P_USR = Pattern.compile("\"usr\":\"([^\"]*)\"");
    private static final Pattern P_NAME = Pattern.compile("\"name\":\"([^\"]*)\"");
    private static final Pattern P_ROLE = Pattern.compile("\"role\":\"([^\"]*)\"");
    private static final Pattern P_EXP = Pattern.compile("\"exp\":(\\d+)");

    private final byte[] key;
    private final long ttlSeconds;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire-hours}") long expireHours) {
        this.key = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = expireHours * 3600L;
    }

    public String issue(long id, String username, String name, String role) {
        long exp = System.currentTimeMillis() / 1000 + ttlSeconds;
        String payload = "{\"sub\":\"" + id + "\",\"usr\":\"" + esc(username) + "\",\"name\":\"" + esc(name)
                + "\",\"role\":\"" + esc(role) + "\",\"exp\":" + exp + "}";
        String body = ENC.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return body + "." + ENC.encodeToString(sign(body));
    }

    /**
     * 载荷是手拼的 JSON，字段里必须剔除引号与反斜杠：
     * 昵称由用户填写，若含 {"} 即可插入 role 等字段，造成提权。
     */
    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "").replace("\"", "").replace("\r", " ").replace("\n", " ");
    }

    /**
     * 校验签名与有效期，失败返回 null。
     */
    public AuthContext.Current verify(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        int dot = token.indexOf('.');
        if (dot <= 0 || dot == token.length() - 1) {
            return null;
        }
        String body = token.substring(0, dot);
        byte[] sig;
        try {
            sig = DEC.decode(token.substring(dot + 1));
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!MessageDigest.isEqual(sign(body), sig)) {
            return null;
        }

        String json;
        try {
            json = new String(DEC.decode(body), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return null;
        }
        long exp = number(P_EXP.matcher(json));
        if (exp <= System.currentTimeMillis() / 1000) {
            return null;
        }
        return new AuthContext.Current(
                number(P_SUB.matcher(json)),
                text(P_USR.matcher(json)),
                text(P_NAME.matcher(json)),
                text(P_ROLE.matcher(json)));
    }

    private static String text(Matcher m) {
        return m.find() ? m.group(1) : "";
    }

    private static long number(Matcher m) {
        return m.find() ? Long.parseLong(m.group(1)) : 0L;
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("JWT 签名失败", e);
        }
    }
}
