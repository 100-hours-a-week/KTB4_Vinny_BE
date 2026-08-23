package com.cineon.review.dto.response;

import com.cineon.review.Review;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static com.cineon.support.TestFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class ReviewResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializesReviewIdAsString() throws Exception {
        ReviewResponse response = new ReviewResponse(
                9007199254740993L,
                "리뷰 내용",
                5,
                null,
                null,
                true,
                false,
                0,
                false,
                null
        );

        JsonNode json = objectMapper.valueToTree(response);

        assertThat(json.get("reviewId").isTextual()).isTrue();
        assertThat(json.get("reviewId").asText()).isEqualTo("9007199254740993");
    }

    @Test
    void 생성일만_있으면_수정되지_않은_리뷰다() {
        Review review = review(1, user(1), movie(1, 100));
        ReflectionTestUtils.setField(review, "createdAt", LocalDateTime.of(2026, 1, 1, 10, 0));
        assertThat(ReviewResponse.from(review, 1L, null, false, 0).isUpdated()).isFalse();
    }

    @Test
    void 수정일이_생성일보다_이후면_수정된_리뷰다() {
        Review review = review(1, user(1), movie(1, 100));
        ReflectionTestUtils.setField(review, "createdAt", LocalDateTime.of(2026, 1, 1, 10, 0));
        ReflectionTestUtils.setField(review, "updatedAt", LocalDateTime.of(2026, 1, 1, 11, 0));
        assertThat(ReviewResponse.from(review, 1L, null, false, 0).isUpdated()).isTrue();
    }

    @Test
    void 수정일이_생성일과_같으면_수정되지_않은_리뷰다() {
        Review review = review(1, user(1), movie(1, 100));
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        ReflectionTestUtils.setField(review, "createdAt", time);
        ReflectionTestUtils.setField(review, "updatedAt", time);
        assertThat(ReviewResponse.from(review, 2L, null, false, 0).isUpdated()).isFalse();
    }
}
