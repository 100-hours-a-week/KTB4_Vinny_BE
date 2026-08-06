package com.cineon.user.dto.request;

import com.cineon.user.validation.ValidNickname;
import com.cineon.user.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.multipart.MultipartFile;

public record UserCreateRequest (
    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$", message = "올바른 이메일 주소 형식을 입력해주세요.")
    String email,

    @ValidPassword
    String password,

    @NotBlank
    String passwordConfirm,

    @ValidNickname
    String nickname,

    MultipartFile profileImage
){ }
