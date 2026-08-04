package com.cineon.review.dto.response;

import com.cineon.review.Review;
import com.cineon.user.dto.response.AuthorSummary;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record ReviewResponse(
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        Long reviewId,
        String content,
        int rating,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime createdAt,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime updatedAt,
        boolean isOwner,
        boolean isUpdated,
        AuthorSummary author
) {
    public static ReviewResponse from(
            Review review,
            Long currentUserId,
            String profileImage
    ) {
        boolean owner = currentUserId != null
                && currentUserId.equals(review.getUser().getId());
        boolean updated = review.getCreatedAt() != null
                && review.getUpdatedAt() != null
                && review.getUpdatedAt().isAfter(review.getCreatedAt());

        return new ReviewResponse(
                review.getId(),
                review.getContent(),
                review.getRating(),
                review.getCreatedAt(),
                review.getUpdatedAt(),
                owner,
                updated,
                AuthorSummary.from(review.getUser(), profileImage)
        );
    }
}
