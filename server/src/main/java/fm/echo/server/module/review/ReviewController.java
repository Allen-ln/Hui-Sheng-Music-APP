package fm.echo.server.module.review;

import fm.echo.server.common.PageResult;
import fm.echo.server.common.R;
import fm.echo.server.module.review.entity.Review;
import fm.echo.server.security.AuthContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    public record RejectRequest(String reason) {
    }

    @GetMapping
    public R<PageResult<ReviewService.Item>> page(@RequestParam(required = false) String status,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "20") long size) {
        return R.ok(reviewService.page(status, page, size));
    }

    @PostMapping("/{id}/approve")
    public R<Review> approve(@PathVariable long id) {
        return R.ok(reviewService.approve(id, AuthContext.require().id()));
    }

    @PostMapping("/{id}/reject")
    public R<Review> reject(@PathVariable long id, @RequestBody RejectRequest req) {
        return R.ok(reviewService.reject(id, req.reason(), AuthContext.require().id()));
    }
}
