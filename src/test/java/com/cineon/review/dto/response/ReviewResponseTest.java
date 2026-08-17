package com.cineon.review.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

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
}
