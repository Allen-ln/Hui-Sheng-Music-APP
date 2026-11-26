package fm.echo.server.module.user;

import fm.echo.server.common.PageResult;
import fm.echo.server.common.R;
import fm.echo.server.module.user.entity.AppUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class AppUserController {

    private final AppUserService appUserService;

    public AppUserController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    public record StatusRequest(String status) {
    }

    @GetMapping
    public R<PageResult<AppUser>> page(@RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String role,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "20") long size) {
        return R.ok(appUserService.page(keyword, role, status, page, size));
    }

    @PatchMapping("/{id}/status")
    public R<AppUser> changeStatus(@PathVariable long id, @RequestBody StatusRequest req) {
        return R.ok(appUserService.changeStatus(id, req.status()));
    }

    @PostMapping("/{id}/approve-musician")
    public R<AppUser> approveMusician(@PathVariable long id) {
        return R.ok(appUserService.approveMusician(id));
    }
}
