package fm.echo.server.module.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import fm.echo.server.common.BizException;
import fm.echo.server.module.auth.entity.AdminUser;
import fm.echo.server.module.auth.mapper.AdminUserMapper;
import fm.echo.server.security.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AdminUserMapper adminUserMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(AdminUserMapper adminUserMapper, JwtUtil jwtUtil) {
        this.adminUserMapper = adminUserMapper;
        this.jwtUtil = jwtUtil;
    }

    public record LoginResult(String token, Profile user) {
    }

    public record Profile(long id, String username, String name, String role) {
    }

    public LoginResult login(String username, String rawPassword) {
        AdminUser admin = adminUserMapper.selectOne(
                Wrappers.<AdminUser>lambdaQuery().eq(AdminUser::getUsername, username));
        if (admin == null || !encoder.matches(rawPassword, admin.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if (admin.getStatus() == null || admin.getStatus() != 1) {
            throw new BizException(403, "账号已停用，请联系超级管理员");
        }
        String token = jwtUtil.issue(admin.getId(), admin.getUsername(), admin.getName(), admin.getRole());
        return new LoginResult(token, new Profile(admin.getId(), admin.getUsername(), admin.getName(), admin.getRole()));
    }

    public BCryptPasswordEncoder encoder() {
        return encoder;
    }
}
