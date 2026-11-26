package fm.echo.server.module.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fm.echo.server.common.BizException;
import fm.echo.server.common.PageResult;
import fm.echo.server.module.user.entity.AppUser;
import fm.echo.server.module.user.mapper.AppUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Set;

@Service
public class AppUserService {

    private static final Set<String> ALLOWED_STATUS = Set.of("NORMAL", "PENDING", "BAN");

    private final AppUserMapper appUserMapper;

    public AppUserService(AppUserMapper appUserMapper) {
        this.appUserMapper = appUserMapper;
    }

    public PageResult<AppUser> page(String keyword, String role, String status, long page, long size) {
        LambdaQueryWrapper<AppUser> qw = Wrappers.<AppUser>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(AppUser::getNickname, kw).or().eq(AppUser::getId, parseId(kw)));
        }
        if (StringUtils.hasText(role) && !"ALL".equals(role)) {
            qw.eq(AppUser::getRole, role);
        }
        if (StringUtils.hasText(status) && !"ALL".equals(status)) {
            qw.eq(AppUser::getStatus, status);
        }
        qw.orderByDesc(AppUser::getId);

        IPage<AppUser> result = appUserMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords());
    }

    public AppUser changeStatus(long id, String status) {
        if (!ALLOWED_STATUS.contains(status)) {
            throw new BizException("不支持的状态：" + status);
        }
        AppUser user = appUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        user.setStatus(status);
        appUserMapper.updateById(user);
        return user;
    }

    public AppUser approveMusician(long id) {
        AppUser user = appUserMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        user.setRole("MUSICIAN");
        user.setStatus("NORMAL");
        appUserMapper.updateById(user);
        return user;
    }

    private long parseId(String keyword) {
        try {
            return Long.parseLong(keyword);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }
}
