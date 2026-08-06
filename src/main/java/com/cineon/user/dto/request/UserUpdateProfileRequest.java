package com.cineon.user.dto.request;

import com.cineon.user.validation.ValidNickname;
import org.springframework.web.multipart.MultipartFile;

public record UserUpdateProfileRequest (
        @ValidNickname
        String nickname,

    MultipartFile profileImage
){}
