package com.cineon.exception;

import com.cineon.movie.exception.MovieNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test @DisplayName("비즈니스 예외의 상태와 메시지를 응답한다")
    void businessException() {
        var response = handler.handleBusinessException(new MovieNotFoundException());
        assertThat(response.getStatusCode()).isEqualTo(ErrorCode.MOVIE_NOT_FOUND.getStatus());
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo(ErrorCode.MOVIE_NOT_FOUND.getMessage());
    }

    @Test @DisplayName("검증, 누락 파라미터, 잘못된 본문을 공통 오류로 변환한다")
    void frameworkExceptions() {
        assertThat(handler.handleValidationException().getStatusCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE.getStatus());
        assertThat(handler.handleValidationException().getBody().getMessage()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE.getMessage());
        assertThat(handler.handleMissingRequestParameter().getBody().getMessage()).isEqualTo(ErrorCode.MISSING_REQUEST_PARAMETER.getMessage());
        assertThat(handler.handleInvalidRequestBody().getBody().getMessage()).isEqualTo(ErrorCode.INVALID_REQUEST_BODY.getMessage());
    }
}
