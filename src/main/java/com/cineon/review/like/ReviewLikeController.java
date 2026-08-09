package com.cineon.review.like;

import com.cineon.auth.CustomUserDetails;
import com.cineon.response.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/movies/{tmdbMovieId}/reviews/{reviewId}/likes")
public class ReviewLikeController {

    private final ReviewLikeService reviewLikeService;

    public ReviewLikeController(ReviewLikeService reviewLikeService) {
        this.reviewLikeService = reviewLikeService;
    }

    @PostMapping
    public ApiResponse<ReviewLikeResponse> reviewLike(
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @PathVariable Long tmdbMovieId,
            @PathVariable Long reviewId
            ) {
        Long userId = customUserDetails.getUserId();
        return ApiResponse.success(
                reviewLikeService.toggleLike(userId, tmdbMovieId, reviewId)
        );
    }
}
