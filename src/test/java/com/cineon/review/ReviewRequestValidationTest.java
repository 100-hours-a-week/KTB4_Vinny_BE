package com.cineon.review;

import com.cineon.review.dto.request.ReviewRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

class ReviewRequestValidationTest {
    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void 일점부터_오점까지의_정수평점을_허용한다() {
        ReviewRequest request = new ReviewRequest("리뷰", 4);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void 범위를_벗어난_평점은_거절한다() {
        ReviewRequest request = new ReviewRequest("리뷰", 6);

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void 소수점_평점은_JSON변환_단계에서_거절한다() {
        ObjectMapper objectMapper = new ObjectMapper();

        assertThatThrownBy(() -> objectMapper.readValue(
                "{\"content\":\"리뷰\",\"rating\":4.5}",
                ReviewRequest.class
        )).isInstanceOf(Exception.class);
    }

    @Test
    void 공백내용과_오백자를_초과한_내용은_거절한다() {
        ReviewRequest blank = new ReviewRequest("   ", 4);
        ReviewRequest tooLong = new ReviewRequest("가".repeat(1001), 4);

        assertThat(validator.validate(blank)).isNotEmpty();
        assertThat(validator.validate(tooLong)).isNotEmpty();
    }
}
