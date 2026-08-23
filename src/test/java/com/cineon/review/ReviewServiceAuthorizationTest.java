package com.cineon.review;

import com.cineon.enums.ReviewStatus;
import com.cineon.exception.ErrorCode;
import com.cineon.movie.MovieRepository;
import com.cineon.movie.MovieService;
import com.cineon.review.dto.request.ReviewRequest;
import com.cineon.review.exception.NotReviewOwnerException;
import com.cineon.review.like.ReviewLikeRepository;
import com.cineon.user.User;
import com.cineon.user.UserService;
import com.cineon.user.image.ProfileImageStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReviewServiceAuthorizationTest {

    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);
    private final MovieRepository movieRepository = mock(MovieRepository.class);
    private final MovieService movieService = mock(MovieService.class);
    private final UserService userService = mock(UserService.class);
    private final ProfileImageStorage profileImageStorage = mock(ProfileImageStorage.class);
    private final ReviewLikeRepository reviewLikeRepository = mock(ReviewLikeRepository.class);

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(
                reviewRepository,
                movieRepository,
                movieService,
                userService,
                profileImageStorage,
                reviewLikeRepository
        );
    }

    @Test
    void 다른_사용자의_리뷰는_수정할_수_없다() {
        Long ownerId = 1L;
        Long requesterId = 2L;
        Long reviewId = 10L;
        Review review = reviewOwnedBy(ownerId);
        when(reviewRepository.findByIdAndStatus(reviewId, ReviewStatus.ACTIVE))
                .thenReturn(Optional.of(review));

        assertForbidden(() -> reviewService.updateReview(
                requesterId,
                reviewId,
                new ReviewRequest("수정 내용", 5)
        ));

        verifyNoInteractions(profileImageStorage);
    }

    @Test
    void 다른_사용자의_리뷰는_삭제할_수_없다() {
        Long ownerId = 1L;
        Long requesterId = 2L;
        Long reviewId = 10L;
        Review review = reviewOwnedBy(ownerId);
        when(reviewRepository.findByIdAndStatus(reviewId, ReviewStatus.ACTIVE))
                .thenReturn(Optional.of(review));

        assertForbidden(() -> reviewService.deleteReview(requesterId, reviewId));
    }

    private Review reviewOwnedBy(Long ownerId) {
        User owner = mock(User.class);
        Review review = mock(Review.class);
        when(owner.getId()).thenReturn(ownerId);
        when(review.getUser()).thenReturn(owner);
        return review;
    }

    private void assertForbidden(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(NotReviewOwnerException.class, exception -> {
                    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_REVIEW_OWNER);
                    assertThat(exception.getErrorCode().getStatus().value()).isEqualTo(403);
                });
    }
}
