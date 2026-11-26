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
 * 图片落盘。管理端上传封面与 App 端上传头像共用同一套校验与目录规则，
 * 避免两处各写一份魔数判断后渐渐走样。库里只存相对路径，换域名/迁 CDN 只改一处映射。
 */
@Component
public class ImageStore {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif", "bmp");

    private final Path root;
    private final long maxBytes;

    public ImageStore(@Value("${app.upload.dir:./uploads}") String dir,
                      @Value("${app.upload.max-bytes:5242880}") long maxBytes) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    /** 保存并返回可直接拼到 baseUrl 后面的相对路径，如 /uploads/2026/11/ab12.jpg */
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的图片");
        }
        if (file.getSize() > maxBytes) {
            throw new BizException(400, "图片不能超过 " + (maxBytes / 1024 / 1024) + " MB");
        }

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(400, "仅支持 jpg / png / webp / gif / bmp 格式");
        }

        // 按年月分目录，避免单目录文件过多
        String monthPath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path targetDir = root.resolve(monthPath);

        try {
            Files.createDirectories(targetDir);
            byte[] bytes = file.getBytes();
            if (!looksLikeImage(bytes)) {
                throw new BizException(400, "文件内容不是有效的图片");
            }
            Files.write(targetDir.resolve(name), bytes);
            return "/uploads/" + monthPath + "/" + name;
        } catch (BizException e) {
            throw e;
        } catch (IOException e) {
            throw new BizException(500, "保存图片失败：" + e.getMessage());
        }
    }

    /** 读文件头判断真实类型，避免改后缀名的任意文件被当图片存下 */
    private boolean looksLikeImage(byte[] head) {
        if (head.length < 4) {
            return false;
        }
        int b0 = head[0] & 0xFF, b1 = head[1] & 0xFF, b2 = head[2] & 0xFF, b3 = head[3] & 0xFF;
        if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) {          // JPEG
            return true;
        }
        if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) { // PNG
            return true;
        }
        if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46 && b3 == 0x38) { // GIF
            return true;
        }
        if (head.length >= 12 && b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46
                && (head[8] & 0xFF) == 0x57 && (head[9] & 0xFF) == 0x45) { // WEBP
            return true;
        }
        return b0 == 0x42 && b1 == 0x4D;                        // BMP
    }
}
