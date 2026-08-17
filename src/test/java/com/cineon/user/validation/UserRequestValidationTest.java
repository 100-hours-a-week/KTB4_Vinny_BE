package com.cineon.user.validation;

import com.cineon.user.dto.request.UserCreateRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserRequestValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test @DisplayName("유효한 회원가입 입력은 검증을 통과한다")
    void validRequest() {
        var request = new UserCreateRequest("user@example.com", "Password1!", "Password1!", "닉네임_1", null);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test @DisplayName("이메일, 비밀번호, 닉네임 형식을 검증한다")
    void invalidRequest() {
        var request = new UserCreateRequest("invalid", "weak", "weak", "!", null);
        assertThat(validator.validate(request)).extracting("propertyPath").map(Object::toString)
                .containsExactlyInAnyOrder("email", "password", "nickname");
    }
}
