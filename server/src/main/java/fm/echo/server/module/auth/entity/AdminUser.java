package fm.echo.server.module.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("admin_user")
public class AdminUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String name;

    /** SUPER_ADMIN / OPERATOR / AUDITOR */
    private String role;

    /** 1 启用 0 停用 */
    private Integer status;

    private LocalDateTime createdAt;
}
