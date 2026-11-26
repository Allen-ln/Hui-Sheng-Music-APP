package fm.echo.server.module.album;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fm.echo.server.common.BizException;
import fm.echo.server.common.PageResult;
import fm.echo.server.module.album.entity.Album;
import fm.echo.server.module.album.mapper.AlbumMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class AlbumService {

    private final AlbumMapper albumMapper;

    public AlbumService(AlbumMapper albumMapper) {
        this.albumMapper = albumMapper;
    }

    public record SaveCommand(String title, String artist, String genre, String coverGrad,
                              String coverUrl, String releaseDate, Integer trackCount) {
    }

    public PageResult<Album> page(String keyword, String genre, String status, long page, long size) {
        LambdaQueryWrapper<Album> qw = Wrappers.<Album>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(Album::getTitle, kw).or().like(Album::getArtist, kw));
        }
        if (StringUtils.hasText(genre) && !"ALL".equals(genre)) {
            qw.eq(Album::getGenre, genre);
        }
        if (StringUtils.hasText(status) && !"ALL".equals(status)) {
            qw.eq(Album::getStatus, status);
        }
        qw.orderByDesc(Album::getId);

        IPage<Album> result = albumMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), result.getRecords());
    }

    public Album get(long id) {
        Album album = albumMapper.selectById(id);
        if (album == null) {
            throw new BizException(404, "专辑不存在");
        }
        return album;
    }

    public Album create(SaveCommand cmd) {
        Album album = new Album();
        apply(album, cmd);
        album.setPlayCount(0L);
        album.setAvgRating(BigDecimal.ZERO);
        album.setRatingCount(0);
        album.setStatus("ON");
        album.setCreatedAt(LocalDateTime.now());
        album.setUpdatedAt(LocalDateTime.now());
        albumMapper.insert(album);
        return album;
    }

    public Album update(long id, SaveCommand cmd) {
        Album album = get(id);
        apply(album, cmd);
        album.setUpdatedAt(LocalDateTime.now());
        albumMapper.updateById(album);
        return album;
    }

    public Album toggleStatus(long id) {
        Album album = get(id);
        album.setStatus("ON".equals(album.getStatus()) ? "OFF" : "ON");
        album.setUpdatedAt(LocalDateTime.now());
        albumMapper.updateById(album);
        return album;
    }

    public void delete(long id) {
        get(id);
        albumMapper.deleteById(id);
    }

    private void apply(Album album, SaveCommand cmd) {
        if (!StringUtils.hasText(cmd.title()) || !StringUtils.hasText(cmd.artist())) {
            throw new BizException("专辑名与音乐人不能为空");
        }
        album.setTitle(cmd.title().trim());
        album.setArtist(cmd.artist().trim());
        album.setGenre(StringUtils.hasText(cmd.genre()) ? cmd.genre() : "OTHER");
        album.setCoverGrad(StringUtils.hasText(cmd.coverGrad()) ? cmd.coverGrad() : null);
        // 前端清空输入框会传空串，统一归一为 null
        album.setCoverUrl(StringUtils.hasText(cmd.coverUrl()) ? cmd.coverUrl().trim() : null);
        album.setReleaseDate(StringUtils.hasText(cmd.releaseDate())
                ? java.time.LocalDate.parse(cmd.releaseDate()) : null);
        album.setTrackCount(cmd.trackCount() == null ? 0 : cmd.trackCount());
    }
}
