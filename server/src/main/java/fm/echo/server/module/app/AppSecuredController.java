package fm.echo.server.module.app;

import fm.echo.server.common.PageResult;
import fm.echo.server.common.R;
import fm.echo.server.module.review.ReviewService;
import fm.echo.server.module.review.entity.Review;
import fm.echo.server.module.upload.ImageStore;
import fm.echo.server.security.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * App 端需要登录的接口。路径前缀 /api/app/secure 由 AppAuthInterceptor 统一校验 token，
 * 与免登录的只读接口（/api/app/**）在路径上明确分开。
 */
@RestController
@RequestMapping("/api/app/secure")
public class AppSecuredController {

    private final AppAuthService authService;
    private final ReviewService reviewService;
    private final LibraryService libraryService;
    private final ImageStore imageStore;

    public AppSecuredController(AppAuthService authService, ReviewService reviewService,
                                LibraryService libraryService, ImageStore imageStore) {
        this.authService = authService;
        this.reviewService = reviewService;
        this.libraryService = libraryService;
        this.imageStore = imageStore;
    }

    public record CreateReviewRequest(long albumId, int rating, String content) {
    }

    public record PlayRequest(long trackId) {
    }

    @GetMapping("/me")
    public R<AppAuthService.Profile> me() {
        return R.ok(authService.profileOf(AuthContext.require().id()));
    }

    /** 上传头像。App 端有自己的拦截器，不能走管理端的 /api/upload/image。 */
    @PostMapping("/avatar")
    public R<AppAuthService.Profile> avatar(@RequestParam("file") MultipartFile file) {
        long userId = AuthContext.require().id();
        String url = imageStore.save(file);
        return R.ok(authService.updateAvatar(userId, url));
    }

    @PostMapping("/reviews")
    public R<Map<String, Object>> createReview(@RequestBody CreateReviewRequest req) {
        long userId = AuthContext.require().id();
        Review review = reviewService.createByUser(userId, req.albumId(), req.rating(), req.content());
        return R.ok(Map.of(
                "id", review.getId(),
                "status", review.getStatus(),
                "message", "已提交，审核通过后会展示在专辑页"
        ));
    }

    @GetMapping("/reviews")
    public R<PageResult<ReviewService.MineItem>> myReviews(@RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "20") long size) {
        return R.ok(reviewService.pageByUser(AuthContext.require().id(), page, size));
    }

    // ---------- 收藏 ----------

    @PostMapping("/favorites/{albumId}")
    public R<Map<String, Object>> toggleFavorite(@PathVariable long albumId) {
        boolean favorited = libraryService.toggleFavorite(AuthContext.require().id(), albumId);
        return R.ok(Map.of("favorited", favorited, "message", favorited ? "已收藏" : "已取消收藏"));
    }

    @GetMapping("/favorites/{albumId}")
    public R<Map<String, Object>> favoriteState(@PathVariable long albumId) {
        return R.ok(Map.of("favorited",
                libraryService.isFavorite(AuthContext.require().id(), albumId)));
    }

    @GetMapping("/favorites")
    public R<List<LibraryService.AlbumBrief>> favorites() {
        return R.ok(libraryService.favoriteAlbums(AuthContext.require().id()));
    }

    // ---------- 播放历史 ----------

    @PostMapping("/history")
    public R<Map<String, Object>> recordPlay(@RequestBody PlayRequest req) {
        libraryService.recordPlay(AuthContext.require().id(), req.trackId());
        return R.ok(Map.of("ok", true));
    }

    @GetMapping("/history")
    public R<List<LibraryService.HistoryItem>> history(@RequestParam(defaultValue = "30") int limit) {
        return R.ok(libraryService.history(AuthContext.require().id(), limit));
    }
}
