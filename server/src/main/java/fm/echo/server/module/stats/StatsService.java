package fm.echo.server.module.stats;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import fm.echo.server.module.album.entity.Album;
import fm.echo.server.module.album.mapper.AlbumMapper;
import fm.echo.server.module.app.entity.AppAccount;
import fm.echo.server.module.app.mapper.AppAccountMapper;
import fm.echo.server.module.review.entity.Review;
import fm.echo.server.module.review.mapper.ReviewMapper;
import fm.echo.server.module.user.entity.AppUser;
import fm.echo.server.module.user.mapper.AppUserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class StatsService {

    private final AlbumMapper albumMapper;
    private final ReviewMapper reviewMapper;
    private final AppUserMapper appUserMapper;
    private final AppAccountMapper appAccountMapper;

    public StatsService(AlbumMapper albumMapper, ReviewMapper reviewMapper,
                        AppUserMapper appUserMapper, AppAccountMapper appAccountMapper) {
        this.albumMapper = albumMapper;
        this.reviewMapper = reviewMapper;
        this.appUserMapper = appUserMapper;
        this.appAccountMapper = appAccountMapper;
    }

    public record GenreSlice(String genre, long count) {
    }

    /** 近 7 日趋势的一个点：活跃用户与当日乐评量 */
    public record TrendPoint(String date, String label, long dau, long reviews) {
    }

    /**
     * 全部指标均由库内数据实时计算。
     * 活跃用户口径：当日「登录过 App / 发表乐评 / 新注册」的去重用户数（三者并集）。
     */
    public record Overview(long albumTotal, long albumOnSale, long userTotal, long reviewTotal,
                           long pendingReviews, long albumOff,
                           long reviewToday, long reviewYesterday,
                           long albumWeekNew,
                           long dau, long prevDau,
                           double avgRating, double avgRatingWeek, double avgRatingPrevWeek,
                           List<GenreSlice> genres, List<Album> hotAlbums, List<TrendPoint> trend) {
    }

    public Overview overview() {
        LocalDate today = LocalDate.now();
        LocalDateTime weekStart = today.minusDays(6).atStartOfDay();       // 近 7 日（含今天）起点
        LocalDateTime prevWeekStart = today.minusDays(13).atStartOfDay();  // 再往前 7 日起点

        List<Album> albums = albumMapper.selectList(null);
        List<AppUser> users = appUserMapper.selectList(null);
        List<AppAccount> accounts = appAccountMapper.selectList(null);
        List<Review> recentReviews = reviewMapper.selectList(
                Wrappers.<Review>lambdaQuery().ge(Review::getCreatedAt, prevWeekStart));

        long albumTotal = albums.size();
        long albumOnSale = albums.stream().filter(a -> "ON".equals(a.getStatus())).count();
        long userTotal = users.size();
        long reviewTotal = count(reviewMapper.selectCount(null));
        long pending = count(reviewMapper.selectCount(
                Wrappers.<Review>lambdaQuery().eq(Review::getStatus, "PENDING")));
        long albumWeekNew = albums.stream()
                .filter(a -> a.getCreatedAt() != null && !a.getCreatedAt().isBefore(weekStart))
                .count();

        // 按自然日聚合：乐评数量 + 当日活跃用户集合
        Map<LocalDate, Long> reviewByDay = new HashMap<>();
        Map<LocalDate, Set<Long>> activeByDay = new HashMap<>();
        for (Review r : recentReviews) {
            if (r.getCreatedAt() == null || r.getUserId() == null) {
                continue;
            }
            LocalDate d = r.getCreatedAt().toLocalDate();
            reviewByDay.merge(d, 1L, Long::sum);
            activeByDay.computeIfAbsent(d, k -> new HashSet<>()).add(r.getUserId());
        }
        for (AppAccount a : accounts) {
            if (a.getLastLoginAt() != null && a.getUserId() != null) {
                activeByDay.computeIfAbsent(a.getLastLoginAt().toLocalDate(), k -> new HashSet<>())
                        .add(a.getUserId());
            }
        }
        for (AppUser u : users) {
            if (u.getCreatedAt() != null) {
                activeByDay.computeIfAbsent(u.getCreatedAt().toLocalDate(), k -> new HashSet<>())
                        .add(u.getId());
            }
        }

        List<TrendPoint> trend = new ArrayList<>(7);
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            trend.add(new TrendPoint(
                    d.toString(),
                    String.format("%02d-%02d", d.getMonthValue(), d.getDayOfMonth()),
                    activeByDay.getOrDefault(d, Collections.emptySet()).size(),
                    reviewByDay.getOrDefault(d, 0L)));
        }

        long reviewToday = reviewByDay.getOrDefault(today, 0L);
        long reviewYesterday = reviewByDay.getOrDefault(today.minusDays(1), 0L);
        long dau = activeByDay.getOrDefault(today, Collections.emptySet()).size();
        long prevDau = activeByDay.getOrDefault(today.minusDays(1), Collections.emptySet()).size();

        // 专辑平均分：全站 vs 近 7 日新增乐评 vs 上一个 7 日，用于口碑环比的解释
        double avgRating = avgOfAlbums(albums);
        double avgRatingWeek = avgOfReviews(recentReviews, weekStart, null);
        double avgRatingPrevWeek = avgOfReviews(recentReviews, prevWeekStart, weekStart);

        Map<String, Long> byGenre = new LinkedHashMap<>();
        for (Album a : albums) {
            byGenre.merge(a.getGenre() == null ? "OTHER" : a.getGenre(), 1L, Long::sum);
        }
        List<GenreSlice> genres = new ArrayList<>();
        byGenre.entrySet().stream()
                .sorted((x, y) -> Long.compare(y.getValue(), x.getValue()))
                .forEach(e -> genres.add(new GenreSlice(e.getKey(), e.getValue())));

        List<Album> hotAlbums = albums.stream()
                .sorted((x, y) -> Long.compare(nz(y.getPlayCount()), nz(x.getPlayCount())))
                .limit(5)
                .toList();

        return new Overview(albumTotal, albumOnSale, userTotal, reviewTotal, pending,
                albumTotal - albumOnSale, reviewToday, reviewYesterday, albumWeekNew,
                dau, prevDau, avgRating, avgRatingWeek, avgRatingPrevWeek,
                genres, hotAlbums, trend);
    }

    private static double avgOfAlbums(List<Album> albums) {
        if (albums.isEmpty()) {
            return 0;
        }
        BigDecimal sum = albums.stream()
                .map(a -> a.getAvgRating() == null ? BigDecimal.ZERO : a.getAvgRating())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(albums.size()), 2, RoundingMode.HALF_UP).doubleValue();
    }

    /** 只统计 APPROVED 乐评的均分，落在 [from, to) 区间；样本为空返回 0 */
    private static double avgOfReviews(List<Review> reviews, LocalDateTime from, LocalDateTime to) {
        long sum = 0;
        long n = 0;
        for (Review r : reviews) {
            if (r.getCreatedAt() == null || r.getRating() == null) {
                continue;
            }
            if (!"APPROVED".equals(r.getStatus())) {
                continue;
            }
            if (r.getCreatedAt().isBefore(from) || (to != null && !r.getCreatedAt().isBefore(to))) {
                continue;
            }
            sum += r.getRating();
            n++;
        }
        return n == 0 ? 0 : BigDecimal.valueOf(sum)
                .divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP).doubleValue();
    }

    private static long nz(Long v) {
        return v == null ? 0L : v;
    }

    private static long count(Long v) {
        return v == null ? 0L : v;
    }
}
