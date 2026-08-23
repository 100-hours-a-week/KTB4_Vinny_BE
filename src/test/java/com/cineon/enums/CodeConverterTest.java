package com.cineon.enums;

import com.cineon.review.ReviewSort;
import com.cineon.review.exception.ReviewBadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class CodeConverterTest {
    private final ReviewStatus.ConverterImpl converter = new ReviewStatus.ConverterImpl();

    @Test
    @DisplayName("코드 컨버터는 enum과 DB 코드를 상호 변환한다")
    void convert() {
        assertThat(converter.convertToDatabaseColumn(ReviewStatus.ACTIVE)).isEqualTo(1);
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(2)).isEqualTo(ReviewStatus.DELETED);
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThatThrownBy(() -> converter.convertToEntityAttribute(99))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("코드 타입은 코드로 enum을 찾고 알 수 없는 코드를 거절한다")
    void codeType() {
        assertThat(CodeType.ofCode(UserStatus.class, 1)).isEqualTo(UserStatus.ACTIVE);
        assertThatThrownBy(() -> CodeType.ofCode(UserStatus.class, 99))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("UserStatus", "99");
    }

    @Test
    @DisplayName("리뷰 정렬값은 대소문자와 공백을 무시하고 null은 최신순이다")
    void reviewSort() {
        assertThat(ReviewSort.from(null)).isEqualTo(ReviewSort.LATEST);
        assertThat(ReviewSort.from(" likes ")).isEqualTo(ReviewSort.LIKES);
        assertThatThrownBy(() -> ReviewSort.from("unknown"))
                .isInstanceOf(ReviewBadRequestException.class);
    }
}
