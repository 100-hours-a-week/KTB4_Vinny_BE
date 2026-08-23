package com.cineon.user.dto.response;

import com.cineon.enums.UserStatus;
import com.cineon.user.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorSummaryTest {
    @Test
    void 탈퇴한_사용자의_작성자정보를_익명화한다() {
        User user = User.builder()
                .email("deleted@test.com")
                .password("password")
                .nickname("기존닉네임")
                .profileImage("/images/profile.jpg")
                .status(UserStatus.DELETED)
                .build();

        AuthorSummary summary = AuthorSummary.from(
                user,
                "https://example.com/profile.jpg"
        );

        assertThat(summary.nickname()).isEqualTo("탈퇴한 사용자");
        assertThat(summary.profileImage()).isNull();
    }

    @Test
    void 활성_사용자의_작성자정보는_그대로_반환한다() {
        User user = User.builder()
                .email("active@test.com")
                .password("password")
                .nickname("활성사용자")
                .profileImage("/images/profile.jpg")
                .status(UserStatus.ACTIVE)
                .build();

        AuthorSummary summary = AuthorSummary.from(
                user,
                "https://example.com/profile.jpg"
        );

        assertThat(summary.nickname()).isEqualTo("활성사용자");
        assertThat(summary.profileImage())
                .isEqualTo("https://example.com/profile.jpg");
    }
}
