package fm.echo.server.module.app;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import fm.echo.server.common.BizException;
import fm.echo.server.module.app.entity.AppAccount;
import fm.echo.server.module.app.mapper.AppAccountMapper;
import fm.echo.server.module.user.entity.AppUser;
import fm.echo.server.module.user.mapper.AppUserMapper;
import fm.echo.server.security.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class AppAuthService {

    /** App token 的 role 标记。后台拦截器据此拒绝 App token 访问管理接口。 */
    public static final String ROLE_APP_USER = "APP_USER";

    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_]{4,20}$");

    private static final List<String> AVATAR_GRADS = List.of(
            "linear-gradient(135deg,#ec4141,#a78bfa)",
            "linear-gradient(135deg,#667eea,#764ba2)",
            "linear-gradient(135deg,#4facfe,#00f2fe)",
            "linear-gradient(135deg,#f093fb,#f5576c)",
            "linear-gradient(135deg,#fa709a,#fee140)",
            "linear-gradient(135deg,#30cfd0,#330867)");

    private final AppAccountMapper accountMapper;
    private final AppUserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AppAuthService(AppAccountMapper accountMapper, AppUserMapper userMapper, JwtUtil jwtUtil) {
        this.accountMapper = accountMapper;
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    public record Profile(long id, String username, String nickname, String avatarGrad,
                          String avatarUrl, String role, String status, int reviewCount) {
    }

    public record LoginResult(String token, Profile user) {
    }

    @Transactional
    public LoginResult register(String username, String rawPassword, String nickname) {
        String name = username == null ? "" : username.trim();
        if (!USERNAME.matcher(name).matches()) {
            throw new BizException(400, "账号需为 4-20 位字母、数字或下划线");
        }
        if (rawPassword == null || rawPassword.length() < 6 || rawPassword.length() > 32) {
            throw new BizException(400, "密码需为 6-32 位");
        }
        String nick = nickname == null ? "" : nickname.trim();
        if (nick.length() < 2 || nick.length() > 20) {
            throw new BizException(400, "昵称需为 2-20 个字符");
        }
        Long exists = accountMapper.selectCount(
                Wrappers.<AppAccount>lambdaQuery().eq(AppAccount::getUsername, name));
        if (exists != null && exists > 0) {
            throw new BizException(400, "该账号已被注册");
        }

        AppUser user = new AppUser();
        user.setNickname(nick);
        user.setAvatarGrad(AVATAR_GRADS.get(Math.floorMod(nick.hashCode(), AVATAR_GRADS.size())));
        user.setRole("USER");
        user.setStatus("NORMAL");
        user.setReviewCount(0);
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);

        AppAccount account = new AppAccount();
        account.setUserId(user.getId());
        account.setUsername(name);
        account.setPasswordHash(encoder.encode(rawPassword));
        account.setCreatedAt(LocalDateTime.now());
        accountMapper.insert(account);

        return new LoginResult(jwtUtil.issue(user.getId(), name, nick, ROLE_APP_USER), toProfile(account, user));
    }

    public LoginResult login(String username, String rawPassword) {
        String name = username == null ? "" : username.trim();
        AppAccount account = accountMapper.selectOne(
                Wrappers.<AppAccount>lambdaQuery().eq(AppAccount::getUsername, name));
        if (account == null || rawPassword == null
                || !encoder.matches(rawPassword, account.getPasswordHash())) {
            // 不区分「账号不存在」与「密码错误」，避免被枚举账号
            throw new BizException(401, "账号或密码错误");
        }
        AppUser user = userMapper.selectById(account.getUserId());
        if (user == null) {
            throw new BizException(401, "账号数据异常，请联系客服");
        }
        if ("BAN".equals(user.getStatus())) {
            throw new BizException(403, "该账号已被封禁");
        }

        account.setLastLoginAt(LocalDateTime.now());
        accountMapper.updateById(account);

        return new LoginResult(jwtUtil.issue(user.getId(), name, user.getNickname(), ROLE_APP_USER),
                toProfile(account, user));
    }

    public Profile profileOf(long userId) {
        AppUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        AppAccount account = accountMapper.selectOne(
                Wrappers.<AppAccount>lambdaQuery().eq(AppAccount::getUserId, userId));
        return toProfile(account, user);
    }

    private Profile toProfile(AppAccount account, AppUser user) {
        return new Profile(
                user.getId(),
                account == null ? "" : account.getUsername(),
                user.getNickname(),
                user.getAvatarGrad(),
                user.getAvatarUrl(),
                user.getRole(),
                user.getStatus(),
                user.getReviewCount() == null ? 0 : user.getReviewCount());
    }

    /** 更新头像地址，返回最新资料。 */
    @Transactional
    public Profile updateAvatar(long userId, String avatarUrl) {
        AppUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        user.setAvatarUrl(avatarUrl);
        userMapper.updateById(user);
        return profileOf(userId);
    }

    public BCryptPasswordEncoder encoder() {
        return encoder;
    }
}
