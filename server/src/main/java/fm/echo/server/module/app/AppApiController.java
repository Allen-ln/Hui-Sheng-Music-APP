package fm.echo.server.module.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fm.echo.server.common.BizException;
import fm.echo.server.common.PageResult;
import fm.echo.server.common.R;
import fm.echo.server.module.album.entity.Album;
import fm.echo.server.module.album.mapper.AlbumMapper;
import fm.echo.server.module.app.entity.Track;
import fm.echo.server.module.app.mapper.TrackMapper;
import fm.echo.server.module.review.entity.Review;
import fm.echo.server.module.review.mapper.ReviewMapper;
import fm.echo.server.module.user.entity.AppUser;
import fm.echo.server.module.user.mapper.AppUserMapper;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * App 端只读接口。免登录，只暴露已上架内容，避免移动端在启动阶段被鉴权拦住。
 * 写操作（评分、发乐评、收藏）属于 Phase C 后续，届时需要引入 App 用户 token。
 */
@RestController
@RequestMapping("/api/app")
public class AppApiController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final AlbumMapper albumMapper;
    private final ReviewMapper reviewMapper;
    private final AppUserMapper appUserMapper;
    private final TrackMapper trackMapper;

    public AppApiController(AlbumMapper albumMapper, ReviewMapper reviewMapper,
                            AppUserMapper appUserMapper, TrackMapper trackMapper) {
        this.albumMapper = albumMapper;
        this.reviewMapper = reviewMapper;
        this.appUserMapper = appUserMapper;
        this.trackMapper = trackMapper;
    }

    public record AlbumCard(long id, String title, String artist, String genre, String coverGrad,
                            String coverUrl, long playCount, double avgRating, int ratingCount,
                            int trackCount, String releaseDate) {
    }

    public record ReviewItem(long id, long albumId, String albumTitle, String userNickname,
                             String avatarGrad, int rating, String content, String createdAt) {
    }

    public record TrackItem(long id, int seq, String title, String duration, int durationSec,
                            String audioUrl, boolean hasLyric) {
    }

    /** 播放页所需的单曲详情：音频地址、LRC 歌词、署名信息 */
    public record TrackDetail(long id, long albumId, int seq, String title, int durationSec,
                              String audioUrl, String lyric, String sourceCredit, String license,
                              String albumTitle, String artist, String coverGrad, String coverUrl) {
    }

    public record AlbumDetail(AlbumCard album, List<TrackItem> tracks, List<ReviewItem> reviews) {
    }

    public record Home(List<AlbumCard> banners, List<AlbumCard> playlists,
                       List<AlbumCard> charts, List<ReviewItem> hotReviews) {
    }

    @GetMapping("/home")
    public R<Home> home() {
        List<Album> onSale = albumMapper.selectList(Wrappers.<Album>lambdaQuery()
                .eq(Album::getStatus, "ON")
                .orderByDesc(Album::getPlayCount));

        List<AlbumCard> cards = onSale.stream().map(this::toCard).toList();

        List<AlbumCard> banners = cards.stream().limit(3).toList();
        List<AlbumCard> playlists = cards.stream().skip(0).limit(6).toList();
        List<AlbumCard> charts = cards.stream()
                .sorted((a, b) -> Double.compare(b.avgRating(), a.avgRating()))
                .limit(3).toList();

        return R.ok(new Home(banners, playlists, charts, approvedReviews(1, 4).records()));
    }

    @GetMapping("/albums")
    public R<PageResult<AlbumCard>> albums(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String genre,
                                           @RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(defaultValue = "hot") String sort) {
        LambdaQueryWrapper<Album> qw = Wrappers.<Album>lambdaQuery().eq(Album::getStatus, "ON");
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(Album::getTitle, keyword).or().like(Album::getArtist, keyword));
        }
        if (StringUtils.hasText(genre) && !"ALL".equals(genre)) {
            qw.eq(Album::getGenre, genre);
        }
        // 排序口径决定「排行榜」「新碟」「歌单」三个入口的差异，
        // 不用各写一个接口，前端只换 sort 参数
        String order = sort == null ? "hot" : sort;
        switch (order) {
            case "rating" -> qw.orderByDesc(Album::getAvgRating).orderByDesc(Album::getRatingCount);
            case "new" -> qw.orderByDesc(Album::getReleaseDate);
            default -> qw.orderByDesc(Album::getPlayCount);
        }

        // 电台要每次刷新都换一批。ORDER BY RAND() 与分页插件的 count 语句会打架，
        // 所以这里在内存里打乱，代价是全表查出（专辑量很小，几十条）
        if ("random".equals(order)) {
            List<Album> all = albumMapper.selectList(qw);
            java.util.Collections.shuffle(all);
            int from = (int) Math.min(Math.max(page - 1, 0) * size, all.size());
            int to = (int) Math.min(from + size, all.size());
            List<AlbumCard> shuffled = all.subList(from, to).stream().map(this::toCard).toList();
            return R.ok(PageResult.of(all.size(), page, size, shuffled));
        }

        IPage<Album> result = albumMapper.selectPage(new Page<>(page, size), qw);
        List<AlbumCard> records = result.getRecords().stream().map(this::toCard).toList();
        return R.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), records));
    }

    @GetMapping("/albums/{id}")
    public R<AlbumDetail> detail(@PathVariable long id) {
        Album album = albumMapper.selectById(id);
        if (album == null || !"ON".equals(album.getStatus())) {
            throw new BizException("专辑不存在或已下架");
        }

        List<TrackItem> tracks = trackMapper.selectList(Wrappers.<Track>lambdaQuery()
                        .eq(Track::getAlbumId, id)
                        .orderByAsc(Track::getSeq))
                .stream()
                .map(t -> new TrackItem(
                        t.getId() == null ? 0 : t.getId(),
                        t.getSeq() == null ? 0 : t.getSeq(),
                        t.getTitle(),
                        formatDuration(t.getDurationSec()),
                        t.getDurationSec() == null ? 0 : t.getDurationSec(),
                        t.getAudioUrl(),
                        StringUtils.hasText(t.getLyric())))
                .toList();

        LambdaQueryWrapper<Review> rq = Wrappers.<Review>lambdaQuery()
                .eq(Review::getAlbumId, id)
                .eq(Review::getStatus, "APPROVED")
                .orderByDesc(Review::getCreatedAt);

        List<Review> reviews = reviewMapper.selectList(rq);
        return R.ok(new AlbumDetail(toCard(album), tracks, toReviewItems(reviews)));
    }

    /** 播放页：单曲音频地址 + LRC 歌词 + 署名 */
    @GetMapping("/tracks/{id}")
    public R<TrackDetail> track(@PathVariable long id) {
        Track t = trackMapper.selectById(id);
        if (t == null) {
            throw new BizException("曲目不存在");
        }
        Album album = albumMapper.selectById(t.getAlbumId());
        if (album == null || !"ON".equals(album.getStatus())) {
            throw new BizException("专辑不存在或已下架");
        }
        return R.ok(new TrackDetail(
                t.getId(),
                t.getAlbumId(),
                t.getSeq() == null ? 0 : t.getSeq(),
                t.getTitle(),
                t.getDurationSec() == null ? 0 : t.getDurationSec(),
                t.getAudioUrl(),
                t.getLyric(),
                t.getSourceCredit(),
                t.getLicense(),
                album.getTitle(),
                album.getArtist(),
                album.getCoverGrad(),
                album.getCoverUrl()));
    }

    @GetMapping("/reviews")
    public R<PageResult<ReviewItem>> reviews(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size) {
        return R.ok(approvedReviews(page, size));
    }

    private PageResult<ReviewItem> approvedReviews(long page, long size) {
        LambdaQueryWrapper<Review> qw = Wrappers.<Review>lambdaQuery()
                .eq(Review::getStatus, "APPROVED")
                .orderByDesc(Review::getCreatedAt);
        IPage<Review> result = reviewMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(),
                toReviewItems(result.getRecords()));
    }

    private List<ReviewItem> toReviewItems(List<Review> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<Long> albumIds = rows.stream().map(Review::getAlbumId).collect(Collectors.toSet());
        Set<Long> userIds = rows.stream().map(Review::getUserId).collect(Collectors.toSet());

        Map<Long, String> albumTitles = albumMapper.selectBatchIds(albumIds).stream()
                .collect(Collectors.toMap(Album::getId, Album::getTitle));
        Map<Long, AppUser> users = appUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(AppUser::getId, Function.identity()));

        return rows.stream().map(r -> {
            AppUser u = users.get(r.getUserId());
            return new ReviewItem(
                    r.getId(),
                    r.getAlbumId(),
                    albumTitles.getOrDefault(r.getAlbumId(), "未知专辑"),
                    u == null ? "已注销用户" : u.getNickname(),
                    u == null ? "linear-gradient(135deg,#ec4141,#a78bfa)" : u.getAvatarGrad(),
                    r.getRating() == null ? 0 : r.getRating(),
                    r.getContent(),
                    r.getCreatedAt() == null ? "" : r.getCreatedAt().format(FMT));
        }).toList();
    }

    private AlbumCard toCard(Album a) {
        BigDecimal rating = a.getAvgRating();
        return new AlbumCard(
                a.getId(),
                a.getTitle(),
                a.getArtist(),
                a.getGenre(),
                a.getCoverGrad(),
                a.getCoverUrl(),
                a.getPlayCount() == null ? 0 : a.getPlayCount(),
                rating == null ? 0d : rating.doubleValue(),
                a.getRatingCount() == null ? 0 : a.getRatingCount(),
                a.getTrackCount() == null ? 0 : a.getTrackCount(),
                a.getReleaseDate() == null ? "" : a.getReleaseDate().format(FMT));
    }

    private String formatDuration(Integer sec) {
        int s = sec == null ? 0 : sec;
        return String.format("%d:%02d", s / 60, s % 60);
    }
}
