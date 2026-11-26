package fm.echo.server.module.app;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import fm.echo.server.module.app.entity.AppAccount;
import fm.echo.server.module.app.mapper.AppAccountMapper;
import fm.echo.server.module.user.entity.AppUser;
import fm.echo.server.module.user.mapper.AppUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 给种子用户补一个可登录的账号，方便直接体验发乐评。
 * 只在国内开发环境有用，正式环境应删掉或改为后台开通。
 */
@Component
public class AppAccountInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AppAccountInitializer.class);

    private final AppAccountMapper accountMapper;
    private final AppUserMapper userMapper;
    private final AppAuthService authService;

    public AppAccountInitializer(AppAccountMapper accountMapper, AppUserMapper userMapper,
                                 AppAuthService authService) {
        this.accountMapper = accountMapper;
        this.userMapper = userMapper;
        this.authService = authService;
    }

    @Override
    public void run(String... args) {
        createIfAbsent(10001L, "demo", "123456");
        createIfAbsent(10002L, "musician", "123456");
    }

    private void createIfAbsent(long userId, String username, String rawPassword) {
        AppUser user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        Long exists = accountMapper.selectCount(
                Wrappers.<AppAccount>lambdaQuery().eq(AppAccount::getUsername, username));
        if (exists != null && exists > 0) {
            return;
        }
        AppAccount account = new AppAccount();
        account.setUserId(userId);
        account.setUsername(username);
        account.setPasswordHash(authService.encoder().encode(rawPassword));
        account.setCreatedAt(LocalDateTime.now());
        accountMapper.insert(account);
        log.info("已为种子用户 {} 创建体验账号 {} / {}", user.getNickname(), username, rawPassword);
    }
}
