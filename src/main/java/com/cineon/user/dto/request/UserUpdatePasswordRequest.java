package com.cineon.user.dto.request;

import com.cineon.user.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record UserUpdatePasswordRequest (
    @ValidPassword
    String password,

    @NotBlank
    String passwordConfirm
){ }
