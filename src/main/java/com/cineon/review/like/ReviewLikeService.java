package com.cineon.review.like;

import com.cineon.enums.ReviewStatus;
import com.cineon.review.ReviewRepository;
import com.cineon.review.exception.ReviewNotFoundException;
import com.cineon.review.like.exception.ReviewLikeBadRequestException;
import com.cineon.user.UserRepository;
import com.cineon.user.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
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
    public ReviewLikeResponse likeReview(
            Long userId,
            Long tmdbMovieId,
            Long reviewId
    ) {
        validateLikeTarget(userId, tmdbMovieId, reviewId);
        reviewLikeRepository.insertIfAbsent(userId, reviewId);
        return createResponse(userId, reviewId);
    }

    @Transactional
    public ReviewLikeResponse unlikeReview(
            Long userId,
            Long tmdbMovieId,
            Long reviewId
    ) {
        validateLikeTarget(userId, tmdbMovieId, reviewId);
        reviewLikeRepository.deleteIfPresent(userId, reviewId);
        return createResponse(userId, reviewId);
    }

    private void validateLikeTarget(
            Long userId,
            Long tmdbMovieId,
            Long reviewId
    ) {
        validateIds(tmdbMovieId, reviewId);
        userRepository.findById(userId)
                .orElseThrow(UserNotFoundException::new);
        reviewRepository
                .findForLikeByIdAndMovieTmdbMovieIdAndStatus(
                        reviewId,
                        tmdbMovieId,
                        ReviewStatus.ACTIVE
                )
                .orElseThrow(ReviewNotFoundException::new);
    }

    private ReviewLikeResponse createResponse(
            Long userId,
            Long reviewId
    ) {
        boolean liked = reviewLikeRepository.existsByUserIdAndReviewId(userId, reviewId);
        long likeCount = reviewLikeRepository.countByReviewId(reviewId);

        return new ReviewLikeResponse(liked, likeCount);
    }

    private void validateIds(Long tmdbMovieId, Long reviewId) {
        if (tmdbMovieId == null || tmdbMovieId < 1 || reviewId == null || reviewId < 1) {
            throw new ReviewLikeBadRequestException();
        }
    }
}
