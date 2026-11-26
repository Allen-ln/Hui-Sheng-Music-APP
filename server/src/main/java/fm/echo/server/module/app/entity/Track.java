package fm.echo.server.module.app.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 曲目。App 端专辑详情读取，管理端「专辑 → 曲目」维护（见 TrackAdminService）。
 */
@TableName("track")
public class Track {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long albumId;
    private Integer seq;
    private String title;
    private Integer durationSec;
    /** 可播放地址（相对路径，前端拼服务器前缀），空表示暂不可听 */
    private String audioUrl;
    /** LRC 歌词原文，空表示纯音乐 */
    private String lyric;
    /** 音频署名，CC BY 协议要求展示 */
    private String sourceCredit;
    private String license;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAlbumId() {
        return albumId;
    }

    public void setAlbumId(Long albumId) {
        this.albumId = albumId;
    }

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(Integer durationSec) {
        this.durationSec = durationSec;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getLyric() {
        return lyric;
    }

    public void setLyric(String lyric) {
        this.lyric = lyric;
    }

    public String getSourceCredit() {
        return sourceCredit;
    }

    public void setSourceCredit(String sourceCredit) {
        this.sourceCredit = sourceCredit;
    }

    public String getLicense() {
        return license;
    }

    public void setLicense(String license) {
        this.license = license;
    }
}
