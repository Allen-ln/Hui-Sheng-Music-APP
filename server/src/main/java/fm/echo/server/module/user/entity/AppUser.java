package fm.echo.server.module.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("app_user")
public class AppUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String nickname;

    private String avatarGrad;

    /** 用户上传的头像相对路径（/uploads/yyyy/MM/xxx.jpg）。为空则回退到 avatarGrad 渐变 + 昵称首字。 */
    private String avatarUrl;

    /** USER / MUSICIAN */
    private String role;

    /** NORMAL / PENDING / BAN */
    private String status;

    private Integer reviewCount;

    private LocalDateTime createdAt;
}
