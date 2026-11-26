package fm.echo.server.module.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import fm.echo.server.module.auth.entity.AdminUser;
import fm.echo.server.module.auth.mapper.AdminUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 首次启动写入内置账号。密码在此处用 BCrypt 动态生成，避免在 SQL 里硬编码哈希。
 */
@Component
public class AdminAccountInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final AdminUserMapper mapper;
    private final AuthService authService;

    public AdminAccountInitializer(AdminUserMapper mapper, AuthService authService) {
        this.mapper = mapper;
        this.authService = authService;
    }

    @Override
    public void run(String... args) {
        createIfAbsent("admin", "admin123", "内容管理员", "SUPER_ADMIN");
        createIfAbsent("auditor", "audit123", "审核员", "AUDITOR");
    }

    private void createIfAbsent(String username, String rawPassword, String name, String role) {
        Long count = mapper.selectCount(Wrappers.<AdminUser>lambdaQuery().eq(AdminUser::getUsername, username));
        if (count != null && count > 0) {
            return;
        }
        AdminUser admin = new AdminUser();
        admin.setUsername(username);
        admin.setPassword(authService.encoder().encode(rawPassword));
        admin.setName(name);
        admin.setRole(role);
        admin.setStatus(1);
        admin.setCreatedAt(LocalDateTime.now());
        mapper.insert(admin);
        log.info("已创建内置账号 {} / {}（角色 {}），请尽快修改密码", username, rawPassword, role);
    }
}
