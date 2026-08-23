package com.cineon.user;

import com.cineon.enums.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {
    @Test
    void 탈퇴하면_이메일과_닉네임을_고유한_값으로_익명화한다() {
        User user = User.builder()
                .email("user@example.com")
                .password("password")
                .nickname("영화좋아")
                .profileImage("/images/profile.jpg")
                .status(UserStatus.ACTIVE)
                .role(UserRole.USER)
                .build();
        ReflectionTestUtils.setField(user, "id", 15L);

        user.deleteUser();

        assertThat(user.getEmail()).isEqualTo("deleted+f@cineon.invalid");
        assertThat(user.getNickname()).isEqualTo("탈퇴_f");
        assertThat(user.getStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(user.getDeletedAt()).isNotNull();
    }

    @Test
    void 서로_다른_사용자는_서로_다른_익명값을_가진다() {
        User first = user(1L, "first@example.com", "첫번째");
        User second = user(Long.MAX_VALUE, "second@example.com", "두번째");

        first.deleteUser();
        second.deleteUser();

        assertThat(first.getEmail()).isNotEqualTo(second.getEmail());
        assertThat(first.getNickname()).isNotEqualTo(second.getNickname());
        assertThat(first.getNickname().length()).isLessThanOrEqualTo(20);
        assertThat(second.getNickname().length()).isLessThanOrEqualTo(20);
    }

    private User user(Long id, String email, String nickname) {
        User user = User.builder()
                .email(email)
                .password("password")
                .nickname(nickname)
                .status(UserStatus.ACTIVE)
                .role(UserRole.USER)
                .build();
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}