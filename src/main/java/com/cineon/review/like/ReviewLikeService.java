package com.cineon.review.like;

import com.cineon.enums.ReviewStatus;
import com.cineon.review.Review;
import com.cineon.review.ReviewRepository;
import com.cineon.review.exception.ReviewNotFoundException;
import com.cineon.review.like.exception.ReviewLikeBadRequestException;
import com.cineon.review.like.exception.ReviewLikeConflictException;
import com.cineon.user.User;
import com.cineon.user.UserRepository;
import com.cineon.user.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewLikeService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewLikeRepository reviewLikeRepository;

    @Transactional
    public ReviewLikeResponse toggleLike(
            Long userId,
            Long tmdbMovieId,
            Long reviewId
    ) {
        validateIds(tmdbMovieId, reviewId);

        Review review = reviewRepository
                .findWithLockByIdAndMovieTmdbMovieIdAndStatus(
                        reviewId,
                        tmdbMovieId,
                        ReviewStatus.ACTIVE
                )
                .orElseThrow(ReviewNotFoundException::new);

        boolean liked;
        if (reviewLikeRepository.existsByUserIdAndReviewId(userId, reviewId)) {
            reviewLikeRepository.deleteByUserIdAndReviewId(userId, reviewId);
            liked = false;
        } else {
            User user = userRepository.findById(userId)
                    .orElseThrow(UserNotFoundException::new);
            try {
                reviewLikeRepository.saveAndFlush(new ReviewLike(user, review));
            } catch (DataIntegrityViolationException exception) {
                throw new ReviewLikeConflictException();
            }
            liked = true;
        }

        reviewLikeRepository.flush();
        long likeCount = reviewLikeRepository.countByReviewId(reviewId);
        return new ReviewLikeResponse(liked, likeCount);
    }

    private void validateIds(Long tmdbMovieId, Long reviewId) {
        if (tmdbMovieId == null || tmdbMovieId < 1 || reviewId == null || reviewId < 1) {
            throw new ReviewLikeBadRequestException();
        }
    }
}
