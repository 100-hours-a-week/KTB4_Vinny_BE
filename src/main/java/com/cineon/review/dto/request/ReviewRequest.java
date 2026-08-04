package com.cineon.review.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotBlank(message = "리뷰 내용을 입력해주세요.")
        @Size(max = 1000, message = "리뷰 내용은 1000자 이하여야 합니다.")
        String content,

        @NotNull(message = "평점을 입력해주세요.")
        @Min(value = 1, message = "평점은 1점 이상이어야 합니다.")
        @Max(value = 5, message = "평점은 5점 이하여야 합니다.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer rating
) {
}
