package com.cineon.review.dto.response;

import java.util.List;

public record ReviewListResponse(
        long totalReviews,
        List<ReviewResponse> reviews
) {
}
