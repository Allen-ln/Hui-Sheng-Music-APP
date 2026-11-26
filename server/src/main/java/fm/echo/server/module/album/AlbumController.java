package fm.echo.server.module.album;

import fm.echo.server.common.PageResult;
import fm.echo.server.common.R;
import fm.echo.server.module.album.entity.Album;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/albums")
public class AlbumController {

    private final AlbumService albumService;

    public AlbumController(AlbumService albumService) {
        this.albumService = albumService;
    }

    public record SaveRequest(@NotBlank(message = "不能为空") String title,
                              @NotBlank(message = "不能为空") String artist,
                              String genre,
                              String coverGrad,
                              String coverUrl,
                              String releaseDate,
                              Integer trackCount) {
    }

    @GetMapping
    public R<PageResult<Album>> page(@RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) String genre,
                                     @RequestParam(required = false) String status,
                                     @RequestParam(defaultValue = "1") long page,
                                     @RequestParam(defaultValue = "20") long size) {
        return R.ok(albumService.page(keyword, genre, status, page, size));
    }

    @GetMapping("/{id}")
    public R<Album> get(@PathVariable long id) {
        return R.ok(albumService.get(id));
    }

    @PostMapping
    public R<Album> create(@Valid @RequestBody SaveRequest req) {
        return R.ok(albumService.create(toCmd(req)));
    }

    @PutMapping("/{id}")
    public R<Album> update(@PathVariable long id, @Valid @RequestBody SaveRequest req) {
        return R.ok(albumService.update(id, toCmd(req)));
    }

    @PatchMapping("/{id}/status")
    public R<Album> toggleStatus(@PathVariable long id) {
        return R.ok(albumService.toggleStatus(id));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable long id) {
        albumService.delete(id);
        return R.ok();
    }

    private AlbumService.SaveCommand toCmd(SaveRequest req) {
        return new AlbumService.SaveCommand(req.title(), req.artist(), req.genre(),
                req.coverGrad(), req.coverUrl(), req.releaseDate(), req.trackCount());
    }
}
