package fm.echo.server.module.album;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import fm.echo.server.common.BizException;
import fm.echo.server.module.album.entity.Album;
import fm.echo.server.module.album.mapper.AlbumMapper;
import fm.echo.server.module.app.entity.Track;
import fm.echo.server.module.app.mapper.TrackMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 曲目维护。原来曲目只在 data.sql 里写死，加一首歌就得改 SQL 重新灌库；
 * 这里把「加歌」变成后台点鼠标，音频走 /api/upload/audio 上传。
 *
 * 两个必须自动维护的一致性点：
 * 1. seq 连续（删除中间某首后，后面的要往前补，否则详情页会出现 1、2、4）
 * 2. album.track_count 与实际曲目数一致（否则卡片显示「10 首」但只有 3 首）
 */
@Service
public class TrackAdminService {

    private final TrackMapper trackMapper;
    private final AlbumMapper albumMapper;

    public TrackAdminService(TrackMapper trackMapper, AlbumMapper albumMapper) {
        this.trackMapper = trackMapper;
        this.albumMapper = albumMapper;
    }

    public record SaveCommand(Long albumId, String title, Integer durationSec, String audioUrl,
                              String lyric, String sourceCredit, String license) {
    }

    public List<Track> listByAlbum(long albumId) {
        return trackMapper.selectList(Wrappers.<Track>lambdaQuery()
                .eq(Track::getAlbumId, albumId)
                .orderByAsc(Track::getSeq));
    }

    @Transactional
    public Track create(SaveCommand cmd) {
        Album album = requireAlbum(cmd.albumId());
        Track track = new Track();
        track.setAlbumId(album.getId());
        track.setTitle(requireTitle(cmd.title()));
        track.setDurationSec(cmd.durationSec() == null ? 0 : Math.max(0, cmd.durationSec()));
        track.setAudioUrl(blankToNull(cmd.audioUrl()));
        track.setLyric(blankToNull(cmd.lyric()));
        track.setSourceCredit(blankToNull(cmd.sourceCredit()));
        track.setLicense(blankToNull(cmd.license()));

        // seq 取当前最大值 +1，避免用户手填造成重复
        Track last = trackMapper.selectOne(Wrappers.<Track>lambdaQuery()
                .eq(Track::getAlbumId, album.getId())
                .orderByDesc(Track::getSeq)
                .last("LIMIT 1"));
        track.setSeq(last == null ? 1 : last.getSeq() + 1);

        trackMapper.insert(track);
        syncTrackCount(album.getId());
        return track;
    }

    @Transactional
    public Track update(long id, SaveCommand cmd) {
        Track track = requireTrack(id);
        track.setTitle(requireTitle(cmd.title()));
        if (cmd.durationSec() != null) {
            track.setDurationSec(Math.max(0, cmd.durationSec()));
        }
        // audioUrl 传空字符串表示「清除音频，保留曲目信息」，与 null 同义
        track.setAudioUrl(blankToNull(cmd.audioUrl()));
        track.setLyric(blankToNull(cmd.lyric()));
        track.setSourceCredit(blankToNull(cmd.sourceCredit()));
        track.setLicense(blankToNull(cmd.license()));

        trackMapper.updateById(track);
        syncTrackCount(track.getAlbumId());
        return track;
    }

    @Transactional
    public void delete(long id) {
        Track track = requireTrack(id);
        trackMapper.deleteById(id);
        reseq(track.getAlbumId(), track.getSeq());
        syncTrackCount(track.getAlbumId());
    }

    /** 删除后把后面的 seq 各减 1，保持 1..n 连续 */
    private void reseq(long albumId, int removedSeq) {
        trackMapper.update(null, Wrappers.<Track>lambdaUpdate()
                .eq(Track::getAlbumId, albumId)
                .gt(Track::getSeq, removedSeq)
                .setSql("seq = seq - 1"));
    }

    /** 曲目数回写专辑，App 卡片与后台列表都以它为准 */
    private void syncTrackCount(long albumId) {
        Long count = trackMapper.selectCount(Wrappers.<Track>lambdaQuery().eq(Track::getAlbumId, albumId));
        albumMapper.update(null, Wrappers.<Album>lambdaUpdate()
                .eq(Album::getId, albumId)
                .set(Album::getTrackCount, count == null ? 0 : count.intValue()));
    }

    private Album requireAlbum(Long albumId) {
        if (albumId == null) {
            throw new BizException(400, "缺少专辑 ID");
        }
        Album album = albumMapper.selectById(albumId);
        if (album == null) {
            throw new BizException(404, "专辑不存在");
        }
        return album;
    }

    private Track requireTrack(long id) {
        Track track = trackMapper.selectById(id);
        if (track == null) {
            throw new BizException(404, "曲目不存在");
        }
        return track;
    }

    private String requireTitle(String title) {
        String t = title == null ? "" : title.trim();
        if (!StringUtils.hasText(t)) {
            throw new BizException(400, "曲目名不能为空");
        }
        if (t.length() > 120) {
            throw new BizException(400, "曲目名最多 120 个字");
        }
        return t;
    }

    private String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
