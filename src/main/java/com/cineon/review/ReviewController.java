package com.cineon.review;

import com.cineon.auth.CustomUserDetails;
import com.cineon.response.ApiResponse;
import com.cineon.review.dto.request.ReviewRequest;
import com.cineon.review.dto.response.ReviewListResponse;
import com.cineon.review.dto.response.ReviewResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping("/movies/{tmdbMovieId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> createReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long tmdbMovieId,
            @Valid @RequestBody ReviewRequest request
    ) {
        reviewService.createReview(userDetails.getUserId(), tmdbMovieId, request);
        return ApiResponse.success(null, "CREATE_REVIEW_SUCCESS");
    }

    @GetMapping("/movies/{tmdbMovieId}/reviews")
    public ApiResponse<ReviewListResponse> getReviews(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long tmdbMovieId
    ) {
        Long currentUserId = userDetails == null ? null : userDetails.getUserId();
        return ApiResponse.success(
                reviewService.getReviews(tmdbMovieId, currentUserId),
                "GET_REVIEWS_SUCCESS"
        );
    }

    @PutMapping("/reviews/{reviewId}")
    public ApiResponse<ReviewResponse> updateReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewRequest request
    ) {
        return ApiResponse.success(
                reviewService.updateReview(userDetails.getUserId(), reviewId, request),
                "UPDATE_REVIEW_SUCCESS"
        );
    }

    @DeleteMapping("/reviews/{reviewId}")
    public ApiResponse<Void> deleteReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long reviewId
    ) {
        reviewService.deleteReview(userDetails.getUserId(), reviewId);
        return ApiResponse.success(null, "DELETE_REVIEW_SUCCESS");
    }
}
