package fm.echo.server.module.album;

import fm.echo.server.common.R;
import fm.echo.server.module.app.entity.Track;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端曲目维护。路径前缀 /api/tracks 由管理端拦截器统一鉴权，
 * 与 App 端只读的 /api/app/albums/{id} 分开。
 */
@RestController
@RequestMapping("/api/tracks")
public class TrackAdminController {

    private final TrackAdminService service;

    public TrackAdminController(TrackAdminService service) {
        this.service = service;
    }

    public record SaveRequest(Long albumId, String title, Integer durationSec, String audioUrl,
                              String lyric, String sourceCredit, String license) {
    }

    @GetMapping
    public R<List<Track>> list(@RequestParam long albumId) {
        return R.ok(service.listByAlbum(albumId));
    }

    @PostMapping
    public R<Track> create(@RequestBody SaveRequest req) {
        return R.ok(service.create(toCmd(req)));
    }

    @PutMapping("/{id}")
    public R<Track> update(@PathVariable long id, @RequestBody SaveRequest req) {
        return R.ok(service.update(id, toCmd(req)));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable long id) {
        service.delete(id);
        return R.ok();
    }

    private TrackAdminService.SaveCommand toCmd(SaveRequest req) {
        return new TrackAdminService.SaveCommand(req.albumId(), req.title(), req.durationSec(),
                req.audioUrl(), req.lyric(), req.sourceCredit(), req.license());
    }
}
