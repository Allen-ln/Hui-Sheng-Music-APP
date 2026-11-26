package fm.echo.server.module.album.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("album")
public class Album {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String artist;

    /** ROCK / POP / FOLK / ELEC / JAZZ / OTHER */
    private String genre;

    /** 原型阶段的渐变封面，未上传图片时用于兜底 */
    private String coverGrad;

    /** 自定义封面图，存相对路径 /uploads/yyyy/MM/xxx.jpg；ALWAYS 保证清空时能写回 NULL */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String coverUrl;

    private LocalDate releaseDate;

    private Integer trackCount;

    private Long playCount;

    private BigDecimal avgRating;

    private Integer ratingCount;

    /** ON 上架 / OFF 下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
