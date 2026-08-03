package com.cineon.user.dto.response;

import com.cineon.enums.UserStatus;
import com.cineon.user.User;
import lombok.Builder;

@Builder
public record AuthorSummary (
    String nickname,
    String profileImage

){
    public static AuthorSummary from(User user, String profileImage) {
        if (user.getStatus() == UserStatus.DELETED) {
            return new AuthorSummary("탈퇴한 사용자", null);
        }

        return AuthorSummary.builder()
                .nickname(user.getNickname())
                .profileImage(profileImage)
                .build();
    }
}
