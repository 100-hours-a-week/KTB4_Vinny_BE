package com.cineon.review;

import com.cineon.enums.ReviewStatus;
import com.cineon.movie.Movie;
import com.cineon.movie.MovieRepository;
import com.cineon.movie.MovieService;
import com.cineon.review.dto.request.ReviewRequest;
import com.cineon.review.exception.*;
import com.cineon.review.like.ReviewLikeRepository;
import com.cineon.user.User;
import com.cineon.user.UserService;
import com.cineon.user.image.ProfileImageStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.cineon.support.TestFixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {
    @Mock ReviewRepository reviewRepository;
    @Mock MovieRepository movieRepository;
    @Mock MovieService movieService;
    @Mock UserService userService;
    @Mock ProfileImageStorage imageStorage;
    @Mock ReviewLikeRepository likeRepository;
    ReviewService service;
    User user;
    Movie movie;

    @BeforeEach void setUp() {
        service = new ReviewService(reviewRepository, movieRepository, movieService, userService, imageStorage, likeRepository);
        user = user(1);
        movie = movie(10, 100);
    }

    @Test @DisplayName("새 리뷰의 내용을 정규화해 저장하고 영화 리뷰 수를 증가시킨다")
    void createReview() {
        when(userService.findById(1L)).thenReturn(user);
        when(movieService.findOrCreate(100L)).thenReturn(movie);
        when(reviewRepository.findByUserIdAndMovieId(1L, 10L)).thenReturn(Optional.empty());

        service.createReview(1L, 100L, new ReviewRequest(" content ", 4));

        verify(reviewRepository).save(argThat(review -> review.getContent().equals("content") && review.getRating() == 4));
        assertThat(movie.getReviewCount()).isEqualTo(1);
    }

    @Test @DisplayName("삭제된 기존 리뷰는 새 내용으로 복구한다")
    void restoreReview() {
        Review review = review(1, user, movie);
        review.delete();
        when(userService.findById(1L)).thenReturn(user);
        when(movieService.findOrCreate(100L)).thenReturn(movie);
        when(reviewRepository.findByUserIdAndMovieId(1L, 10L)).thenReturn(Optional.of(review));

        service.createReview(1L, 100L, new ReviewRequest(" restored ", 5));

        assertThat(review.getStatus()).isEqualTo(ReviewStatus.ACTIVE);
        assertThat(review.getContent()).isEqualTo("restored");
        assertThat(movie.getReviewCount()).isEqualTo(1);
        verify(reviewRepository, never()).save(any());
    }

    @Test @DisplayName("활성 리뷰가 이미 있으면 중복 리뷰 예외가 발생한다")
    void duplicateReview() {
        when(userService.findById(1L)).thenReturn(user);
        when(movieService.findOrCreate(100L)).thenReturn(movie);
        when(reviewRepository.findByUserIdAndMovieId(1L, 10L)).thenReturn(Optional.of(review(1, user, movie)));
        assertThatThrownBy(() -> service.createReview(1L, 100L, new ReviewRequest("content", 4)))
                .isInstanceOf(DuplicateReviewException.class);
    }

    @Test @DisplayName("DB에 영화가 없으면 빈 리뷰 목록을 반환한다")
    void noMovieReviews() {
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.empty());
        var response = service.getReviews(100L, null);
        assertThat(response.totalReviews()).isZero();
        assertThat(response.reviews()).isEmpty();
    }

    @Test @DisplayName("로그인 사용자의 리뷰를 맨 앞에 놓고 좋아요 정보를 포함한다")
    void currentUserReviewFirst() {
        User other = user(2);
        Review mine = review(1, user, movie);
        Review theirs = review(2, other, movie);
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        when(reviewRepository.countByMovieIdAndStatus(10L, ReviewStatus.ACTIVE)).thenReturn(2L);
        when(reviewRepository.findByMovieIdAndStatusAndUserIdNotOrderByIdDesc(10L, ReviewStatus.ACTIVE, 1L))
                .thenReturn(List.of(theirs));
        when(reviewRepository.findByUserIdAndMovieIdAndStatus(1L, 10L, ReviewStatus.ACTIVE))
                .thenReturn(Optional.of(mine));
        when(likeRepository.findLikedReviewIds(1L, List.of(1L, 2L))).thenReturn(Set.of(2L));

        var response = service.getReviews(100L, 1L);

        assertThat(response.reviews()).extracting("reviewId").containsExactly(1L, 2L);
        assertThat(response.reviews().get(0).isOwner()).isTrue();
        assertThat(response.reviews().get(1).isLiked()).isTrue();
    }

    @Test @DisplayName("리뷰를 좋아요 수 내림차순, 동률이면 ID 내림차순으로 정렬한다")
    void sortByLikes() {
        Review first = review(1, user(2), movie);
        Review second = review(2, user(3), movie);
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        when(reviewRepository.findByMovieIdAndStatusOrderByIdDesc(10L, ReviewStatus.ACTIVE))
                .thenReturn(List.of(second, first));
        ReviewLikeRepository.LikeCount count1 = count(1L, 5L);
        ReviewLikeRepository.LikeCount count2 = count(2L, 2L);
        when(likeRepository.countLikesByReviewIds(any())).thenReturn(List.of(count1, count2));

        var response = service.getReviews(100L, null, "likes");
        assertThat(response.reviews()).extracting("reviewId").containsExactly(1L, 2L);
    }

    @Test @DisplayName("소유자는 리뷰를 수정하고 최신 좋아요 정보를 받는다")
    void updateReview() {
        Review review = review(1, user, movie);
        when(reviewRepository.findByIdAndStatus(1L, ReviewStatus.ACTIVE)).thenReturn(Optional.of(review));
        when(likeRepository.existsByUserIdAndReviewId(1L, 1L)).thenReturn(true);
        when(likeRepository.countByReviewId(1L)).thenReturn(3L);
        var response = service.updateReview(1L, 1L, new ReviewRequest(" changed ", 5));
        assertThat(response.content()).isEqualTo("changed");
        assertThat(response.likeCount()).isEqualTo(3);
        verify(reviewRepository).flush();
    }

    @Test @DisplayName("리뷰 삭제 시 좋아요를 정리하고 영화 리뷰 수를 감소시킨다")
    void deleteReview() {
        movie.increaseReviewCount();
        Review review = review(1, user, movie);
        when(reviewRepository.findByIdAndStatus(1L, ReviewStatus.ACTIVE)).thenReturn(Optional.of(review));
        service.deleteReview(1L, 1L);
        verify(likeRepository).deleteAllByReviewId(1L);
        assertThat(review.getStatus()).isEqualTo(ReviewStatus.DELETED);
        assertThat(movie.getReviewCount()).isZero();
    }

    @Test @DisplayName("잘못된 리뷰 ID, 없는 리뷰, 다른 소유자의 변경을 거절한다")
    void updateValidation() {
        assertThatThrownBy(() -> service.deleteReview(1L, 0L)).isInstanceOf(ReviewBadRequestException.class);
        assertThatThrownBy(() -> service.deleteReview(1L, null)).isInstanceOf(ReviewBadRequestException.class);
        when(reviewRepository.findByIdAndStatus(1L, ReviewStatus.ACTIVE)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.deleteReview(1L, 1L)).isInstanceOf(ReviewNotFoundException.class);
        Review otherReview = review(2, user(2), movie);
        when(reviewRepository.findByIdAndStatus(2L, ReviewStatus.ACTIVE)).thenReturn(Optional.of(otherReview));
        assertThatThrownBy(() -> service.deleteReview(1L, 2L)).isInstanceOf(NotReviewOwnerException.class);
    }

    @Test @DisplayName("비로그인 빈 리뷰 목록은 좋아요 관련 쿼리를 호출하지 않는다")
    void emptyAnonymousReviews() {
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        when(reviewRepository.findByMovieIdAndStatusOrderByIdDesc(10L, ReviewStatus.ACTIVE)).thenReturn(List.of());
        var response = service.getReviews(100L, null);
        assertThat(response.reviews()).isEmpty();
        verifyNoInteractions(likeRepository);
    }

    @Test @DisplayName("잘못된 영화 ID와 정렬값을 거절한다")
    void getReviewsValidation() {
        assertThatThrownBy(() -> service.getReviews(0L, null)).isInstanceOf(ReviewBadRequestException.class);
        assertThatThrownBy(() -> service.getReviews((Long) null, null)).isInstanceOf(ReviewBadRequestException.class);
        assertThatThrownBy(() -> service.getReviews(100L, null, "unknown"))
                .isInstanceOf(ReviewBadRequestException.class);
        verifyNoInteractions(movieRepository);
    }

    @Test @DisplayName("로그인 사용자의 빈 리뷰 목록은 좋아요 조회를 생략한다")
    void emptyAuthenticatedReviews() {
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        when(reviewRepository.findByMovieIdAndStatusAndUserIdNotOrderByIdDesc(
                10L, ReviewStatus.ACTIVE, 1L)).thenReturn(List.of());
        when(reviewRepository.findByUserIdAndMovieIdAndStatus(
                1L, 10L, ReviewStatus.ACTIVE)).thenReturn(Optional.empty());
        assertThat(service.getReviews(100L, 1L).reviews()).isEmpty();
        verifyNoInteractions(likeRepository);
    }

    @Test @DisplayName("좋아요 수가 같으면 최신 리뷰 ID가 먼저 온다")
    void likesTieBreakById() {
        Review first = review(1, user(2), movie);
        Review second = review(2, user(3), movie);
        when(movieRepository.findByTmdbMovieId(100L)).thenReturn(Optional.of(movie));
        when(reviewRepository.findByMovieIdAndStatusOrderByIdDesc(10L, ReviewStatus.ACTIVE))
                .thenReturn(List.of(first, second));
        when(likeRepository.countLikesByReviewIds(any())).thenReturn(List.of(count(1L, 2L), count(2L, 2L)));
        assertThat(service.getReviews(100L, null, "likes").reviews())
                .extracting("reviewId").containsExactly(2L, 1L);
    }

    private static ReviewLikeRepository.LikeCount count(Long reviewId, long likeCount) {
        return new ReviewLikeRepository.LikeCount() {
            public Long getReviewId() { return reviewId; }
            public long getLikeCount() { return likeCount; }
        };
    }
}
