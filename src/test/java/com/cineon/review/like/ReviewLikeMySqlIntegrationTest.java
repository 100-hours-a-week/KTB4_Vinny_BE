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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "tmdb.access-token=test-token"
})
@Testcontainers(disabledWithoutDocker = true)
class ReviewLikeMySqlIntegrationTest {

    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4")
            .withDatabaseName("cineon_test")
            .withUsername("cineon")
            .withPassword("cineon");

    @DynamicPropertySource
    static void configureMySql(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
        registry.add(
                "spring.jpa.database-platform",
                () -> "org.hibernate.dialect.MySQLDialect"
        );
    }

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

    @Test
    void putAndDeleteAreIdempotentOnMySql() throws Exception {
        User user = userRepository.saveAndFlush(User.builder()
                .email("mysql-like-test@example.com")
                .password("password")
                .nickname("mysql-like-user")
                .status(UserStatus.ACTIVE)
                .role(UserRole.USER)
                .build());
        Movie movie = movieRepository.saveAndFlush(Movie.builder()
                .tmdbMovieId(989681L)
                .title("mysql like test movie")
                .build());
        Review review = reviewRepository.saveAndFlush(Review.builder()
                .content("mysql like test review")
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
                    submitLike(executor, ready, start, user, movie, review),
                    submitLike(executor, ready, start, user, movie, review)
            );

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(results.stream().map(this::getWithinTimeout).map(ReviewLikeResponse::liked))
                    .containsOnly(true);
            assertThat(reviewLikeRepository.countByReviewId(review.getId())).isEqualTo(1);

            ReviewLikeResponse firstUnlike = reviewLikeService.unlikeReview(
                    user.getId(),
                    movie.getTmdbMovieId(),
                    review.getId()
            );
            ReviewLikeResponse secondUnlike = reviewLikeService.unlikeReview(
                    user.getId(),
                    movie.getTmdbMovieId(),
                    review.getId()
            );

            assertThat(firstUnlike.liked()).isFalse();
            assertThat(secondUnlike.liked()).isFalse();
            assertThat(reviewLikeRepository.countByReviewId(review.getId())).isZero();
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Future<ReviewLikeResponse> submitLike(
            ExecutorService executor,
            CountDownLatch ready,
            CountDownLatch start,
            User user,
            Movie movie,
            Review review
    ) {
        return executor.submit(() -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent like did not start in time");
            }
            return reviewLikeService.likeReview(
                    user.getId(),
                    movie.getTmdbMovieId(),
                    review.getId()
            );
        });
    }

    private ReviewLikeResponse getWithinTimeout(Future<ReviewLikeResponse> result) {
        try {
            return result.get(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new AssertionError("Concurrent like did not complete successfully", exception);
        }
    }
}
