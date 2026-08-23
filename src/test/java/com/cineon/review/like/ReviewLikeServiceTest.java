package com.cineon.review.like;

import com.cineon.enums.ReviewStatus;
import com.cineon.review.Review;
import com.cineon.review.ReviewRepository;
import com.cineon.review.exception.ReviewNotFoundException;
import com.cineon.review.like.exception.ReviewLikeBadRequestException;
import com.cineon.user.User;
import com.cineon.user.UserRepository;
import com.cineon.user.exception.UserNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.cineon.support.TestFixtures.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewLikeServiceTest {
    @Mock UserRepository userRepository;
    @Mock ReviewRepository reviewRepository;
    @Mock ReviewLikeRepository reviewLikeRepository;
    ReviewLikeService service;
    User user;
    Review review;

    @BeforeEach
    void setUp() {
        service = new ReviewLikeService(userRepository, reviewRepository, reviewLikeRepository);
        user = user(1);
        review = review(10, user(2), movie(1, 100));
    }

    @Test
    @DisplayName("PUT 좋아요 요청은 좋아요가 없어도 생성하고 최신 상태를 반환한다")
    void likeReview() {
        givenValidTarget();
        when(reviewLikeRepository.existsByUserIdAndReviewId(1L, 10L)).thenReturn(true);
        when(reviewLikeRepository.countByReviewId(10L)).thenReturn(3L);

        ReviewLikeResponse response = service.likeReview(1L, 100L, 10L);

        verify(reviewLikeRepository).insertIfAbsent(1L, 10L);
        assertThat(response.liked()).isTrue();
        assertThat(response.likeCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("PUT 좋아요 요청은 이미 좋아요한 경우에도 멱등적으로 성공한다")
    void likeReviewIsIdempotent() {
        givenValidTarget();
        when(reviewLikeRepository.insertIfAbsent(1L, 10L)).thenReturn(0);
        when(reviewLikeRepository.existsByUserIdAndReviewId(1L, 10L)).thenReturn(true);
        when(reviewLikeRepository.countByReviewId(10L)).thenReturn(1L);

        ReviewLikeResponse response = service.likeReview(1L, 100L, 10L);

        assertThat(response).isEqualTo(new ReviewLikeResponse(true, 1));
        verify(reviewLikeRepository).insertIfAbsent(1L, 10L);
    }

    @Test
    @DisplayName("DELETE 좋아요 요청은 좋아요를 삭제하고 최신 상태를 반환한다")
    void unlikeReview() {
        givenValidTarget();
        when(reviewLikeRepository.existsByUserIdAndReviewId(1L, 10L)).thenReturn(false);
        when(reviewLikeRepository.countByReviewId(10L)).thenReturn(2L);

        ReviewLikeResponse response = service.unlikeReview(1L, 100L, 10L);

        verify(reviewLikeRepository).deleteIfPresent(1L, 10L);
        assertThat(response.liked()).isFalse();
        assertThat(response.likeCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("DELETE 좋아요 요청은 좋아요가 없어도 멱등적으로 성공한다")
    void unlikeReviewIsIdempotent() {
        givenValidTarget();
        when(reviewLikeRepository.deleteIfPresent(1L, 10L)).thenReturn(0);

        ReviewLikeResponse response = service.unlikeReview(1L, 100L, 10L);

        assertThat(response).isEqualTo(new ReviewLikeResponse(false, 0));
        verify(reviewLikeRepository).deleteIfPresent(1L, 10L);
    }

    @Test
    @DisplayName("PUT과 DELETE는 잘못된 영화 또는 리뷰 ID를 거절한다")
    void invalidIds() {
        assertThatThrownBy(() -> service.likeReview(1L, null, 10L))
                .isInstanceOf(ReviewLikeBadRequestException.class);
        assertThatThrownBy(() -> service.likeReview(1L, 0L, 10L))
                .isInstanceOf(ReviewLikeBadRequestException.class);
        assertThatThrownBy(() -> service.unlikeReview(1L, 100L, null))
                .isInstanceOf(ReviewLikeBadRequestException.class);
        assertThatThrownBy(() -> service.unlikeReview(1L, 100L, 0L))
                .isInstanceOf(ReviewLikeBadRequestException.class);
        verifyNoInteractions(userRepository, reviewRepository, reviewLikeRepository);
    }

    @Test
    @DisplayName("PUT과 DELETE는 존재하지 않는 사용자를 거절한다")
    void userNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.likeReview(1L, 100L, 10L))
                .isInstanceOf(UserNotFoundException.class);

        verifyNoInteractions(reviewRepository, reviewLikeRepository);
    }

    @Test
    @DisplayName("PUT과 DELETE는 영화에 속한 활성 리뷰가 아니면 거절한다")
    void reviewNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reviewRepository.findForLikeByIdAndMovieTmdbMovieIdAndStatus(
                10L, 100L, ReviewStatus.ACTIVE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.unlikeReview(1L, 100L, 10L))
                .isInstanceOf(ReviewNotFoundException.class);

        verifyNoInteractions(reviewLikeRepository);
    }

    private void givenValidTarget() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reviewRepository.findForLikeByIdAndMovieTmdbMovieIdAndStatus(
                10L, 100L, ReviewStatus.ACTIVE)).thenReturn(Optional.of(review));
    }
}
