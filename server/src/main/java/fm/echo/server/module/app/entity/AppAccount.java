package fm.echo.server.module.app.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** C 端登录凭证，与 app_user 一对一 */
@Data
@TableName("app_account")
public class AppAccount {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    private String passwordHash;

    private LocalDateTime lastLoginAt;

    private LocalDateTime createdAt;
}
