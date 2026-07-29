package com.cineon.user.dto.response;

import com.cineon.user.User;
import lombok.Builder;

@Builder
public record UserResponse (
    String email,
    String nickname,
    String profileImage
) {

    public static UserResponse from(User user) {

        return UserResponse.builder()
                .email(user.getEmail())
                .nickname(user.getNickname())
                .profileImage(user.getProfileImage())
                .build();
    }
}
