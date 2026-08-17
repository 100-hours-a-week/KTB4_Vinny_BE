package com.cineon.domain;

import com.cineon.enums.ReviewStatus;
import com.cineon.enums.UserStatus;
import com.cineon.movie.Movie;
import com.cineon.review.Review;
import com.cineon.user.User;
import com.cineon.watchlist.Watchlist;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.cineon.support.TestFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class DomainModelTest {
    @Test
    @DisplayName("영화 리뷰 수는 증가하고 0 아래로 감소하지 않는다")
    void movieReviewCount() {
        Movie movie = movie(1, 100);
        movie.increaseReviewCount();
        movie.decreaseReviewCount();
        movie.decreaseReviewCount();
        assertThat(movie.getReviewCount()).isZero();
    }

    @Test
    @DisplayName("리뷰는 삭제 후 새 내용으로 복구할 수 있다")
    void reviewDeleteAndRestore() {
        Review review = review(1, user(1), movie(1, 100));
        review.delete();
        assertThat(review.getStatus()).isEqualTo(ReviewStatus.DELETED);
        assertThat(review.getDeletedAt()).isNotNull();

        review.restore("restored", 5);
        assertThat(review.getStatus()).isEqualTo(ReviewStatus.ACTIVE);
        assertThat(review.getContent()).isEqualTo("restored");
        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getDeletedAt()).isNull();
    }

    @Test
    @DisplayName("사용자 탈퇴 시 식별 정보를 익명화하고 삭제 상태가 된다")
    void deleteUser() {
        User user = user(36);
        user.deleteUser();
        assertThat(user.getEmail()).isEqualTo("deleted+10@cineon.invalid");
        assertThat(user.getNickname()).isEqualTo("탈퇴_10");
        assertThat(user.getStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(user.getDeletedAt()).isNotNull();
    }

    @Test
    @DisplayName("사용자와 워치리스트의 변경 메서드가 값을 반영한다")
    void changeMethods() {
        User user = user(1);
        user.changePassword("new-password");
        user.changeNickname("new-name");
        user.changeProfileImage("image-key");
        user.updateLastLoginAt();
        Watchlist watchlist = watchlist(1, user, "old");
        watchlist.rename("new");

        assertThat(user.getPassword()).isEqualTo("new-password");
        assertThat(user.getNickname()).isEqualTo("new-name");
        assertThat(user.getProfileImage()).isEqualTo("image-key");
        assertThat(user.getLastLoginAt()).isNotNull();
        assertThat(watchlist.getName()).isEqualTo("new");
        user.deleteProfileImage();
        assertThat(user.getProfileImage()).isNull();
    }
}
