package fm.echo.server.module.app;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import fm.echo.server.common.BizException;
import fm.echo.server.module.album.entity.Album;
import fm.echo.server.module.album.mapper.AlbumMapper;
import fm.echo.server.module.app.entity.Favorite;
import fm.echo.server.module.app.entity.PlayHistory;
import fm.echo.server.module.app.entity.Track;
import fm.echo.server.module.app.mapper.FavoriteMapper;
import fm.echo.server.module.app.mapper.PlayHistoryMapper;
import fm.echo.server.module.app.mapper.TrackMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 个人音乐库：收藏、播放历史。
 */
@Service
public class LibraryService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final FavoriteMapper favoriteMapper;
    private final PlayHistoryMapper historyMapper;
    private final AlbumMapper albumMapper;
    private final TrackMapper trackMapper;

    public LibraryService(FavoriteMapper favoriteMapper, PlayHistoryMapper historyMapper,
                          AlbumMapper albumMapper, TrackMapper trackMapper) {
        this.favoriteMapper = favoriteMapper;
        this.historyMapper = historyMapper;
        this.albumMapper = albumMapper;
        this.trackMapper = trackMapper;
    }

    /** 字段与 App 端 AlbumCard 保持一致，安卓可以直接复用同一个解析函数 */
    public record AlbumBrief(long id, String title, String artist, String genre, String coverGrad,
                             String coverUrl, long playCount, double avgRating, int ratingCount,
                             int trackCount, String releaseDate) {
    }

    public record HistoryItem(long trackId, String trackTitle, long albumId, String albumTitle,
                              String artist, String coverGrad, String coverUrl, String playedAt) {
    }

    @Transactional
    public boolean toggleFavorite(long userId, long albumId) {
        Album album = albumMapper.selectById(albumId);
        if (album == null) {
            throw new BizException("专辑不存在");
        }
        Favorite exist = favoriteMapper.selectOne(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getAlbumId, albumId));
        if (exist != null) {
            favoriteMapper.deleteById(exist.getId());
            return false;
        }
        Favorite f = new Favorite();
        f.setUserId(userId);
        f.setAlbumId(albumId);
        f.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(f);
        return true;
    }

    public boolean isFavorite(long userId, long albumId) {
        return favoriteMapper.selectCount(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getAlbumId, albumId)) > 0;
    }

    public List<AlbumBrief> favoriteAlbums(long userId) {
        List<Favorite> favs = favoriteMapper.selectList(Wrappers.<Favorite>lambdaQuery()
                .eq(Favorite::getUserId, userId)
                .orderByDesc(Favorite::getCreatedAt));
        if (favs.isEmpty()) {
            return List.of();
        }
        List<Long> ids = favs.stream().map(Favorite::getAlbumId).toList();
        Map<Long, Album> albums = albumMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Album::getId, Function.identity()));
        List<AlbumBrief> out = new ArrayList<>();
        for (Long id : ids) {
            Album a = albums.get(id);
            if (a != null) {
                out.add(toBrief(a));
            }
        }
        return out;
    }

    /** 记录一次播放。同一曲目重复播放只更新时间，避免历史被单曲刷满。 */
    @Transactional
    public void recordPlay(long userId, long trackId) {
        Track t = trackMapper.selectById(trackId);
        if (t == null) {
            throw new BizException("曲目不存在");
        }
        PlayHistory exist = historyMapper.selectOne(Wrappers.<PlayHistory>lambdaQuery()
                .eq(PlayHistory::getUserId, userId)
                .eq(PlayHistory::getTrackId, trackId));
        if (exist == null) {
            PlayHistory h = new PlayHistory();
            h.setUserId(userId);
            h.setTrackId(trackId);
            h.setAlbumId(t.getAlbumId());
            h.setPlayedAt(LocalDateTime.now());
            historyMapper.insert(h);
        } else {
            exist.setPlayedAt(LocalDateTime.now());
            historyMapper.updateById(exist);
        }
    }

    public List<HistoryItem> history(long userId, int limit) {
        List<PlayHistory> rows = historyMapper.selectList(Wrappers.<PlayHistory>lambdaQuery()
                .eq(PlayHistory::getUserId, userId)
                .orderByDesc(PlayHistory::getPlayedAt)
                .last("LIMIT " + Math.max(1, Math.min(limit, 100))));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, Track> tracks = trackMapper.selectBatchIds(
                        rows.stream().map(PlayHistory::getTrackId).toList()).stream()
                .collect(Collectors.toMap(Track::getId, Function.identity()));
        Map<Long, Album> albums = albumMapper.selectBatchIds(
                        rows.stream().map(PlayHistory::getAlbumId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Album::getId, Function.identity()));

        List<HistoryItem> out = new ArrayList<>();
        for (PlayHistory h : rows) {
            Track t = tracks.get(h.getTrackId());
            Album a = albums.get(h.getAlbumId());
            if (t == null || a == null) {
                continue;
            }
            out.add(new HistoryItem(
                    t.getId(),
                    t.getTitle(),
                    a.getId(),
                    a.getTitle(),
                    a.getArtist(),
                    a.getCoverGrad(),
                    a.getCoverUrl(),
                    h.getPlayedAt() == null ? "" : h.getPlayedAt().format(MINUTE)));
        }
        return out;
    }

    private AlbumBrief toBrief(Album a) {
        BigDecimal rating = a.getAvgRating();
        return new AlbumBrief(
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
                a.getReleaseDate() == null ? "" : a.getReleaseDate().format(DAY));
    }
}
