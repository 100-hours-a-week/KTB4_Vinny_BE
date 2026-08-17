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
import com.cineon.review.like.ReviewLikeRepository;
import com.cineon.user.User;
import com.cineon.user.UserService;
import com.cineon.user.image.ProfileImageStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final MovieRepository movieRepository;
    private final MovieService movieService;
    private final UserService userService;
    private final ProfileImageStorage profileImageStorage;
    private final ReviewLikeRepository reviewLikeRepository;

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
        return getReviews(tmdbMovieId, currentUserId, ReviewSort.LATEST);
    }

    public ReviewListResponse getReviews(
            Long tmdbMovieId,
            Long currentUserId,
            String sort
    ) {
        return getReviews(tmdbMovieId, currentUserId, ReviewSort.from(sort));
    }

    private ReviewListResponse getReviews(
            Long tmdbMovieId,
            Long currentUserId,
            ReviewSort sort
    ) {
        validateTmdbMovieId(tmdbMovieId);

        Optional<Movie> movieOptional = movieRepository.findByTmdbMovieId(tmdbMovieId);
        if (movieOptional.isEmpty()) {
            return new ReviewListResponse(0, List.of());
        }

        Movie movie = movieOptional.get();
        long totalReviews =
                reviewRepository.countByMovieIdAndStatus(movie.getId(), ReviewStatus.ACTIVE);
        List<Review> reviews = new ArrayList<>(findReviews(movie.getId(), currentUserId));
        List<Review> orderedReviews = new ArrayList<>(reviews.size() + 1);

        if (currentUserId != null) {
            reviewRepository.findByUserIdAndMovieIdAndStatus(
                    currentUserId,
                    movie.getId(),
                    ReviewStatus.ACTIVE
            ).ifPresent(orderedReviews::add);
        }

        orderedReviews.addAll(reviews);

        Map<Long, Long> likeCounts = findLikeCounts(orderedReviews);

        if (sort == ReviewSort.LIKES) {
            reviews.sort(
                    Comparator
                            .comparingLong(
                                    (Review review) -> likeCounts.getOrDefault(review.getId(), 0L)
                            )
                            .reversed()
                            .thenComparing(Review::getId, Comparator.reverseOrder())
            );

            orderedReviews.subList(
                    orderedReviews.size() - reviews.size(),
                    orderedReviews.size()
            ).clear();
            orderedReviews.addAll(reviews);
        }

        Set<Long> likedReviewIds = findLikedReviewIds(orderedReviews, currentUserId);
        List<ReviewResponse> responses = orderedReviews.stream()
                .map(review -> toReviewResponse(
                        review,
                        currentUserId,
                        likedReviewIds.contains(review.getId()),
                        likeCounts.getOrDefault(review.getId(), 0L)
                ))
                .toList();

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
        boolean liked = reviewLikeRepository.existsByUserIdAndReviewId(userId, reviewId);
        long likeCount = reviewLikeRepository.countByReviewId(reviewId);
        return toReviewResponse(review, userId, liked, likeCount);
    }

    @Transactional
    public void deleteReview(Long userId, Long reviewId) {
        Review review = findActiveReview(reviewId);
        validateOwner(review, userId);
        review.delete();
        reviewRepository.flush();
        reviewLikeRepository.deleteAllByReviewId(reviewId);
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

    private Set<Long> findLikedReviewIds(List<Review> reviews, Long currentUserId) {
        if (currentUserId == null || reviews.isEmpty()) {
            return Set.of();
        }

        List<Long> reviewIds = reviews.stream()
                .map(Review::getId)
                .toList();
        return reviewLikeRepository.findLikedReviewIds(currentUserId, reviewIds);
    }

    private Map<Long, Long> findLikeCounts(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return Map.of();
        }

        List<Long> reviewIds = reviews.stream()
                .map(Review::getId)
                .toList();
        Map<Long, Long> likeCounts = new HashMap<>();
        for (ReviewLikeRepository.LikeCount count
                : reviewLikeRepository.countLikesByReviewIds(reviewIds)) {
            likeCounts.put(count.getReviewId(), count.getLikeCount());
        }
        return likeCounts;
    }

    private ReviewResponse toReviewResponse(
            Review review,
            Long currentUserId,
            boolean liked,
            long likeCount
    ) {
        String profileImage = profileImageStorage.getUrl(
                review.getUser().getProfileImage()
        );
        return ReviewResponse.from(
                review,
                currentUserId,
                profileImage,
                liked,
                likeCount
        );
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
