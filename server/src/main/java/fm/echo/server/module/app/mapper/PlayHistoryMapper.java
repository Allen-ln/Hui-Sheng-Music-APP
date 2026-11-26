package fm.echo.server.module.app.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import fm.echo.server.module.app.entity.PlayHistory;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlayHistoryMapper extends BaseMapper<PlayHistory> {
}
