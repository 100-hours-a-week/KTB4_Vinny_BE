package com.cineon.review;

import com.cineon.enums.ReviewStatus;
import com.cineon.movie.Movie;
import com.cineon.movie.MovieRepository;
import com.cineon.movie.MovieService;
import com.cineon.review.dto.request.ReviewRequest;
import com.cineon.review.dto.response.ReviewListResponse;
import com.cineon.review.dto.response.ReviewResponse;
import com.cineon.review.exception.DuplicateReviewException;
import com.cineon.review.exception.NotReviewOwnerException;
import com.cineon.review.exception.ReviewBadRequestException;
import com.cineon.review.exception.ReviewNotFoundException;
import com.cineon.user.User;
import com.cineon.user.UserService;
import com.cineon.user.image.ProfileImageStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final MovieRepository movieRepository;
    private final MovieService movieService;
    private final UserService userService;
    private final ProfileImageStorage profileImageStorage;

    @Transactional
    public void createReview(
            Long userId,
            Long tmdbMovieId,
            ReviewRequest request
    ) {
        User user = userService.findById(userId);
        Movie movie = movieService.findOrCreateForReview(tmdbMovieId);
        String content = request.content().trim();

        Optional<Review> existingReview =
                reviewRepository.findByUserIdAndMovieId(userId, movie.getId());

        if (existingReview.isPresent()) {
            Review review = existingReview.get();
            if (review.getStatus() != ReviewStatus.DELETED) {
                throw new DuplicateReviewException();
            }

            review.restore(content, request.rating());
            movie.increaseReviewCount();
            return;
        }

        Review review = Review.builder()
                .content(content)
                .rating(request.rating())
                .status(ReviewStatus.ACTIVE)
                .user(user)
                .movie(movie)
                .build();

        reviewRepository.save(review);
        movie.increaseReviewCount();
    }

    public ReviewListResponse getReviews(
            Long tmdbMovieId,
            Long currentUserId
    ) {
        validateTmdbMovieId(tmdbMovieId);

        Optional<Movie> movieOptional = movieRepository.findByTmdbMovieId(tmdbMovieId);
        if (movieOptional.isEmpty()) {
            return new ReviewListResponse(0, List.of());
        }

        Movie movie = movieOptional.get();
        long totalReviews =
                reviewRepository.countByMovieIdAndStatus(movie.getId(), ReviewStatus.ACTIVE);
        List<Review> reviews = findReviews(movie.getId(), currentUserId);
        List<ReviewResponse> responses = new ArrayList<>(reviews.size() + 1);

        if (currentUserId != null) {
            reviewRepository.findByUserIdAndMovieIdAndStatus(
                    currentUserId,
                    movie.getId(),
                    ReviewStatus.ACTIVE
            ).map(review -> toReviewResponse(review, currentUserId))
                    .ifPresent(responses::add);
        }

        reviews.stream()
                .map(review -> toReviewResponse(review, currentUserId))
                .forEach(responses::add);

        return new ReviewListResponse(totalReviews, responses);
    }

    @Transactional
    public ReviewResponse updateReview(
            Long userId,
            Long reviewId,
            ReviewRequest request
    ) {
        Review review = findActiveReview(reviewId);
        validateOwner(review, userId);
        review.update(request.content().trim(), request.rating());
        reviewRepository.flush();
        return toReviewResponse(review, userId);
    }

    @Transactional
    public void deleteReview(Long userId, Long reviewId) {
        Review review = findActiveReview(reviewId);
        validateOwner(review, userId);
        review.delete();
        review.getMovie().decreaseReviewCount();
    }

    private List<Review> findReviews(
            Long movieId,
            Long currentUserId
    ) {
        if (currentUserId == null) {
            return reviewRepository.findByMovieIdAndStatusOrderByIdDesc(
                    movieId,
                    ReviewStatus.ACTIVE
            );
        }

        return reviewRepository
                .findByMovieIdAndStatusAndUserIdNotOrderByIdDesc(
                        movieId,
                        ReviewStatus.ACTIVE,
                        currentUserId
                );
    }

    private Review findActiveReview(Long reviewId) {
        if (reviewId == null || reviewId < 1) {
            throw new ReviewBadRequestException();
        }
        return reviewRepository.findByIdAndStatus(reviewId, ReviewStatus.ACTIVE)
                .orElseThrow(ReviewNotFoundException::new);
    }

    private ReviewResponse toReviewResponse(Review review, Long currentUserId) {
        String profileImage = profileImageStorage.getUrl(
                review.getUser().getProfileImage()
        );
        return ReviewResponse.from(review, currentUserId, profileImage);
    }

    private void validateOwner(Review review, Long userId) {
        if (!review.getUser().getId().equals(userId)) {
            throw new NotReviewOwnerException();
        }
    }

    private void validateTmdbMovieId(Long tmdbMovieId) {
        if (tmdbMovieId == null || tmdbMovieId < 1) {
            throw new ReviewBadRequestException();
        }
    }
}
