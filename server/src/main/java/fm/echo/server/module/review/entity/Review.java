package fm.echo.server.module.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("review")
public class Review {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long albumId;

    private Long userId;

    /** 1-5 星 */
    private Integer rating;

    private String content;

    /** PENDING / APPROVED / REJECTED */
    private String status;

    private Integer reportCount;

    private String rejectReason;

    private Long auditorId;

    private LocalDateTime auditedAt;

    private LocalDateTime createdAt;
}
