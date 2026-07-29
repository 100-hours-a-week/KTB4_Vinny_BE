package com.cineon.user.dto.response;

import com.cineon.user.User;
import lombok.Builder;

@Builder
public record AuthorSummary (
    String nickname,
    String profileImage

){
    public static AuthorSummary from(User user) {

        return AuthorSummary.builder()
                .nickname(user.getNickname())
                .profileImage(user.getProfileImage())
                .build();
    }
}
