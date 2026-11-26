package fm.echo.server.module.review;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fm.echo.server.common.BizException;
import fm.echo.server.common.PageResult;
import fm.echo.server.module.album.entity.Album;
import fm.echo.server.module.album.mapper.AlbumMapper;
import fm.echo.server.module.review.entity.Review;
import fm.echo.server.module.review.mapper.ReviewMapper;
import fm.echo.server.module.user.entity.AppUser;
import fm.echo.server.module.user.mapper.AppUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReviewMapper reviewMapper;
    private final AlbumMapper albumMapper;
    private final AppUserMapper appUserMapper;

    public ReviewService(ReviewMapper reviewMapper, AlbumMapper albumMapper, AppUserMapper appUserMapper) {
        this.reviewMapper = reviewMapper;
        this.albumMapper = albumMapper;
        this.appUserMapper = appUserMapper;
    }

    /**
     * 列表项。专辑名与用户昵称在此处补齐：两次批量查询替代逐行 JOIN，避免 N+1。
     */
    public record Item(long id, long albumId, String albumTitle, long userId, String userNickname,
                       String avatarGrad, int rating, String content, String status,
                       int reportCount, String createdAt) {
    }

    public PageResult<Item> page(String status, long page, long size) {
        LambdaQueryWrapper<Review> qw = Wrappers.<Review>lambdaQuery();
        if (StringUtils.hasText(status) && !"ALL".equals(status)) {
            qw.eq(Review::getStatus, status);
        }
        if ("PENDING".equals(status)) {
            qw.orderByDesc(Review::getReportCount).orderByAsc(Review::getCreatedAt);
        } else {
            qw.orderByDesc(Review::getCreatedAt);
        }

        IPage<Review> result = reviewMapper.selectPage(new Page<>(page, size), qw);
        List<Review> rows = result.getRecords();
        if (rows.isEmpty()) {
            return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), List.of());
        }

        Set<Long> albumIds = rows.stream().map(Review::getAlbumId).collect(Collectors.toSet());
        Set<Long> userIds = rows.stream().map(Review::getUserId).collect(Collectors.toSet());

        Map<Long, String> albumTitles = albumMapper.selectBatchIds(albumIds).stream()
                .collect(Collectors.toMap(Album::getId, Album::getTitle));
        Map<Long, AppUser> users = appUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(AppUser::getId, Function.identity()));

        List<Item> items = rows.stream().map(r -> {
            AppUser u = users.get(r.getUserId());
            return new Item(
                    r.getId(),
                    r.getAlbumId(),
                    albumTitles.getOrDefault(r.getAlbumId(), "已下架专辑"),
                    r.getUserId(),
                    u == null ? "已注销用户" : u.getNickname(),
                    u == null ? null : u.getAvatarGrad(),
                    r.getRating() == null ? 0 : r.getRating(),
                    r.getContent(),
                    r.getStatus(),
                    r.getReportCount() == null ? 0 : r.getReportCount(),
                    r.getCreatedAt() == null ? "" : r.getCreatedAt().format(FMT));
        }).toList();

        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), items);
    }

    public Review approve(long id, long auditorId) {
        Review review = require(id);
        if (!"PENDING".equals(review.getStatus())) {
            throw new BizException("该乐评已处理，请刷新列表");
        }
        review.setStatus("APPROVED");
        review.setAuditorId(auditorId);
        review.setAuditedAt(LocalDateTime.now());
        review.setRejectReason(null);
        reviewMapper.updateById(review);
        // 通过后专辑均分与评价数会变，必须同步，否则 App 端看到的评分永远不变
        applyApproval(review);
        return review;
    }

    public Review reject(long id, String reason, long auditorId) {
        if (!StringUtils.hasText(reason)) {
            throw new BizException("驳回必须填写理由");
        }
        Review review = require(id);
        if (!"PENDING".equals(review.getStatus())) {
            throw new BizException("该乐评已处理，请刷新列表");
        }
        review.setStatus("REJECTED");
        review.setRejectReason(reason.trim());
        review.setAuditorId(auditorId);
        review.setAuditedAt(LocalDateTime.now());
        reviewMapper.updateById(review);
        return review;
    }

    public long countPending() {
        Long count = reviewMapper.selectCount(
                Wrappers.<Review>lambdaQuery().eq(Review::getStatus, "PENDING"));
        return count == null ? 0 : count;
    }

    /** App 端「我的乐评」，带审核状态与驳回理由 */
    public record MineItem(long id, long albumId, String albumTitle, String coverGrad, String coverUrl,
                           int rating, String content, String status, String rejectReason, String createdAt) {
    }

    /**
     * C 端提交乐评：一律进待审队列，不对专辑评分产生任何影响，
     * 直到后台通过为止——否则用户可以靠反复提交刷高评分。
     */
    public Review createByUser(long userId, long albumId, int rating, String content) {
        Album album = albumMapper.selectById(albumId);
        if (album == null || !"ON".equals(album.getStatus())) {
            throw new BizException(400, "专辑不存在或已下架");
        }
        if (rating < 1 || rating > 5) {
            throw new BizException(400, "请选择 1-5 星评分");
        }
        String text = content == null ? "" : content.trim();
        if (text.length() < 10) {
            throw new BizException(400, "乐评至少写 10 个字");
        }
        if (text.length() > 1000) {
            throw new BizException(400, "乐评不能超过 1000 字");
        }
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        if ("BAN".equals(user.getStatus())) {
            throw new BizException(403, "账号已被封禁，无法发布内容");
        }

        // 同一用户对同一专辑只保留一条有效乐评，避免刷分与重复灌水
        Long dup = reviewMapper.selectCount(Wrappers.<Review>lambdaQuery()
                .eq(Review::getUserId, userId)
                .eq(Review::getAlbumId, albumId)
                .in(Review::getStatus, List.of("PENDING", "APPROVED")));
        if (dup != null && dup > 0) {
            throw new BizException(400, "你已经评价过这张专辑了");
        }

        Review review = new Review();
        review.setAlbumId(albumId);
        review.setUserId(userId);
        review.setRating(rating);
        review.setContent(text);
        review.setStatus("PENDING");
        review.setReportCount(0);
        review.setCreatedAt(LocalDateTime.now());
        reviewMapper.insert(review);

        user.setReviewCount((user.getReviewCount() == null ? 0 : user.getReviewCount()) + 1);
        appUserMapper.updateById(user);

        return review;
    }

    public PageResult<MineItem> pageByUser(long userId, long page, long size) {
        IPage<Review> result = reviewMapper.selectPage(new Page<>(page, size),
                Wrappers.<Review>lambdaQuery()
                        .eq(Review::getUserId, userId)
                        .orderByDesc(Review::getCreatedAt));

        List<Review> rows = result.getRecords();
        Map<Long, Album> albums = rows.isEmpty() ? Map.of()
                : albumMapper.selectBatchIds(rows.stream().map(Review::getAlbumId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Album::getId, Function.identity()));

        List<MineItem> items = rows.stream().map(r -> {
            Album a = albums.get(r.getAlbumId());
            return new MineItem(
                    r.getId(),
                    r.getAlbumId(),
                    a == null ? "已下架专辑" : a.getTitle(),
                    a == null ? null : a.getCoverGrad(),
                    a == null ? null : a.getCoverUrl(),
                    r.getRating() == null ? 0 : r.getRating(),
                    r.getContent(),
                    r.getStatus(),
                    r.getRejectReason(),
                    r.getCreatedAt() == null ? "" : r.getCreatedAt().format(FMT));
        }).toList();

        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), items);
    }

    /**
     * 审核通过后把这条评分并进专辑均分。
     * 用增量而不是全量重算：专辑上的 rating_count 代表历史累计评价数（种子数据就是从线上带的量级），
     * 全量重算会把它一下打回个位数，前端看起来像数据损坏。
     */
    private void applyApproval(Review review) {
        Album album = albumMapper.selectById(review.getAlbumId());
        if (album == null) {
            return;
        }
        int oldCount = album.getRatingCount() == null ? 0 : album.getRatingCount();
        double oldAvg = album.getAvgRating() == null ? 0d : album.getAvgRating().doubleValue();
        int rating = review.getRating() == null ? 0 : review.getRating();
        int newCount = oldCount + 1;
        double newAvg = newCount == 0 ? 0d : (oldAvg * oldCount + rating) / newCount;

        album.setAvgRating(BigDecimal.valueOf(newAvg).setScale(2, RoundingMode.HALF_UP));
        album.setRatingCount(newCount);
        album.setUpdatedAt(LocalDateTime.now());
        albumMapper.updateById(album);
    }

    private Review require(long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BizException(404, "乐评不存在");
        }
        return review;
    }
}
