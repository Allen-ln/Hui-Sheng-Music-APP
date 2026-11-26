package fm.echo.server.module.upload;

import fm.echo.server.common.R;
import fm.echo.server.security.AuthContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 管理端上传：专辑封面、曲目音频。落盘与校验交给 ImageStore / AudioStore，
 * App 端头像上传复用图片那一套规则。
 */
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private final ImageStore imageStore;
    private final AudioStore audioStore;

    public UploadController(ImageStore imageStore, AudioStore audioStore) {
        this.imageStore = imageStore;
        this.audioStore = audioStore;
    }

    @PostMapping("/image")
    public R<Map<String, Object>> image(@RequestParam("file") MultipartFile file) {
        AuthContext.require();
        String url = imageStore.save(file);
        return R.ok(Map.of(
                "url", url,
                "size", file.getSize(),
                "name", file.getOriginalFilename() == null ? "" : file.getOriginalFilename()
        ));
    }

    /** 曲目音频。返回的 url 直接写进 track.audio_url 即可被 App 播放 */
    @PostMapping("/audio")
    public R<Map<String, Object>> audio(@RequestParam("file") MultipartFile file) {
        AuthContext.require();
        String url = audioStore.save(file);
        return R.ok(Map.of(
                "url", url,
                "size", file.getSize(),
                "name", file.getOriginalFilename() == null ? "" : file.getOriginalFilename()
        ));
    }
}
