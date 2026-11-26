package fm.echo.server.module.app;

import fm.echo.server.common.R;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** App 端登录注册，免鉴权 */
@RestController
@RequestMapping("/api/app/auth")
public class AppAuthController {

    private final AppAuthService authService;

    public AppAuthController(AppAuthService authService) {
        this.authService = authService;
    }

    public record RegisterRequest(@NotBlank(message = "请输入账号") String username,
                                  @NotBlank(message = "请输入密码") String password,
                                  @NotBlank(message = "请输入昵称") String nickname) {
    }

    public record LoginRequest(@NotBlank(message = "请输入账号") String username,
                               @NotBlank(message = "请输入密码") String password) {
    }

    @PostMapping("/register")
    public R<AppAuthService.LoginResult> register(@Valid @RequestBody RegisterRequest req) {
        return R.ok(authService.register(req.username(), req.password(), req.nickname()));
    }

    @PostMapping("/login")
    public R<AppAuthService.LoginResult> login(@Valid @RequestBody LoginRequest req) {
        return R.ok(authService.login(req.username(), req.password()));
    }
}
