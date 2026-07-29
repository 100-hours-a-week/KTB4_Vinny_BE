package com.cineon.user.dto.response;

import com.cineon.user.User;
import lombok.Builder;

@Builder
public record UserProfileResponse (
        String nickname,
        String profileImage

){
    public static UserProfileResponse from(User user) {

        return UserProfileResponse.builder()
                .nickname(user.getNickname())
                .profileImage(user.getProfileImage())
                .build();
    }
}
