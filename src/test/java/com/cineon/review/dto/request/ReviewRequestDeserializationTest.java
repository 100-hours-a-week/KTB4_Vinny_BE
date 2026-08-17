package com.cineon.review.dto.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class ReviewRequestDeserializationTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test @DisplayName("정수 평점만 역직렬화한다")
    void strictInteger() throws Exception {
        ReviewRequest request = objectMapper.readValue("{\"content\":\"good\",\"rating\":4}", ReviewRequest.class);
        assertThat(request.rating()).isEqualTo(4);
        assertThatThrownBy(() -> objectMapper.readValue(
                "{\"content\":\"good\",\"rating\":4.5}", ReviewRequest.class))
                .isInstanceOf(com.fasterxml.jackson.databind.exc.MismatchedInputException.class);
    }
}
