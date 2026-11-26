package fm.echo.server.module.upload;

import fm.echo.server.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 音频落盘。与 ImageStore 分开，因为校验规则（大小上限、文件头）完全不同：
 * 音频动辄十几 MB，用图片那套 5MB 限制会直接拒掉正常歌曲。
 * 同样只返回相对路径，库里的 audio_url 与运行环境解耦。
 */
@Component
public class AudioStore {

    private static final Set<String> ALLOWED_EXT =
            Set.of("mp3", "wav", "flac", "ogg", "m4a", "aac");

    private final Path root;
    private final long maxBytes;

    public AudioStore(@Value("${app.upload.dir:./uploads}") String dir,
                      @Value("${app.upload.audio-max-bytes:41943040}") long maxBytes) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    /** 保存并返回相对路径，如 /uploads/audio/2026/11/ab12.mp3 */
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的音频文件");
        }
        if (file.getSize() > maxBytes) {
            throw new BizException(400, "音频不能超过 " + (maxBytes / 1024 / 1024) + " MB");
        }

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(400, "仅支持 mp3 / wav / flac / ogg / m4a / aac 格式");
        }

        // 音频单独一个 audio 子目录，便于备份和整体替换
        String monthPath = "audio/" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path targetDir = root.resolve(monthPath);

        try {
            Files.createDirectories(targetDir);
            byte[] bytes = file.getBytes();
            if (!looksLikeAudio(bytes)) {
                throw new BizException(400, "文件内容不是有效的音频，请确认格式");
            }
            Files.write(targetDir.resolve(name), bytes);
            return "/uploads/" + monthPath + "/" + name;
        } catch (BizException e) {
            throw e;
        } catch (IOException e) {
            throw new BizException(500, "保存音频失败：" + e.getMessage());
        }
    }

    /** 读文件头判断真实容器格式，避免改后缀的任意文件被当音频存下 */
    private boolean looksLikeAudio(byte[] h) {
        if (h.length < 12) {
            return false;
        }
        // MP3：ID3v2 标签头，或裸帧同步 0xFFEx / 0xFFFx
        if (h[0] == 'I' && h[1] == 'D' && h[2] == '3') {
            return true;
        }
        int b0 = h[0] & 0xFF, b1 = h[1] & 0xFF;
        if (b0 == 0xFF && (b1 & 0xE0) == 0xE0) {
            return true;
        }
        // WAV：RIFF....WAVE
        if (h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'A' && h[10] == 'V' && h[11] == 'E') {
            return true;
        }
        // FLAC
        if (h[0] == 'f' && h[1] == 'L' && h[2] == 'a' && h[3] == 'C') {
            return true;
        }
        // OGG
        if (h[0] == 'O' && h[1] == 'g' && h[2] == 'g' && h[3] == 'S') {
            return true;
        }
        // M4A / MP4：偏移 4 处是 ftyp
        if (h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p') {
            return true;
        }
        return false;
    }

    // 时长不在这里猜：比特率未知的 mp3 换算误差很大，
    // 前端上传完用 <audio> 读真实 duration 再填进表单，比服务端估算可靠。
}
