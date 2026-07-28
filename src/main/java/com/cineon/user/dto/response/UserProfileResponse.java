package com.cineon.user.dto.response;

import com.cineon.user.User;
import lombok.Builder;

@Builder
public record UserProfileResponse (
        String nickname,
        String profileImageUrl

){
    public static UserProfileResponse from(User user) {

        return UserProfileResponse.builder()
                .nickname(user.getNickname())
                .profileImageUrl(user.getProfileImageUrl())
                .build();
    }
}
