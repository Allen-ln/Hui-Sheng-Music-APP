package fm.echo.server.module.app.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import fm.echo.server.module.app.entity.AppAccount;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AppAccountMapper extends BaseMapper<AppAccount> {
}
