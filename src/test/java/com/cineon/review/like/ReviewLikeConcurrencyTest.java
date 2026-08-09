package com.cineon.review.like;

import com.cineon.enums.ReviewStatus;
import com.cineon.enums.UserStatus;
import com.cineon.movie.Movie;
import com.cineon.movie.MovieRepository;
import com.cineon.review.Review;
import com.cineon.review.ReviewRepository;
import com.cineon.user.User;
import com.cineon.user.UserRepository;
import com.cineon.user.UserRole;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:review-like-concurrency;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "logging.level.org.hibernate.SQL=OFF",
        "tmdb.access-token=test-token"
})
class ReviewLikeConcurrencyTest {

    @Autowired
    private ReviewLikeService reviewLikeService;

    @Autowired
    private ReviewLikeRepository reviewLikeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @RepeatedTest(10)
    void sameUserTogglesSameReviewTwiceConcurrently(RepetitionInfo repetitionInfo) throws Exception {
        int repetition = repetitionInfo.getCurrentRepetition();
        User user = userRepository.saveAndFlush(User.builder()
                .email("like-test-" + repetition + "@example.com")
                .password("password")
                .nickname("like-test-user-" + repetition)
                .status(UserStatus.ACTIVE)
                .role(UserRole.USER)
                .build());

        Movie movie = movieRepository.saveAndFlush(Movie.builder()
                .tmdbMovieId(969681L + repetition)
                .title("test movie")
                .build());

        Review review = reviewRepository.saveAndFlush(Review.builder()
                .content("test review")
                .rating(5)
                .status(ReviewStatus.ACTIVE)
                .user(user)
                .movie(movie)
                .build());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<ReviewLikeResponse>> results = List.of(
                    submitToggle(executor, ready, start, user.getId(), movie.getTmdbMovieId(), review.getId()),
                    submitToggle(executor, ready, start, user.getId(), movie.getTmdbMovieId(), review.getId())
            );

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<Boolean> likedResults = results.stream()
                    .map(result -> getWithinTimeout(result).liked())
                    .toList();

            assertThat(likedResults).containsExactlyInAnyOrder(true, false);
            assertThat(reviewLikeRepository.existsByUserIdAndReviewId(user.getId(), review.getId()))
                    .isFalse();
            assertThat(reviewLikeRepository.countByReviewId(review.getId())).isZero();
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Future<ReviewLikeResponse> submitToggle(
            ExecutorService executor,
            CountDownLatch ready,
            CountDownLatch start,
            Long userId,
            Long tmdbMovieId,
            Long reviewId
    ) {
        return executor.submit(() -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent toggle did not start in time");
            }
            return reviewLikeService.toggleLike(userId, tmdbMovieId, reviewId);
        });
    }

    private ReviewLikeResponse getWithinTimeout(Future<ReviewLikeResponse> result) {
        try {
            return result.get(5, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new AssertionError("Concurrent toggle did not complete successfully", exception);
        }
    }
}
