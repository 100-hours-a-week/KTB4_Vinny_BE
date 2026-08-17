package com.cineon.support;

import com.cineon.enums.ReviewStatus;
import com.cineon.enums.UserStatus;
import com.cineon.movie.Movie;
import com.cineon.review.Review;
import com.cineon.user.User;
import com.cineon.user.UserRole;
import com.cineon.watchlist.Watchlist;
import org.springframework.test.util.ReflectionTestUtils;

public final class TestFixtures {
    private TestFixtures() {}

    public static User user(long id) {
        User user = User.builder()
                .email("user" + id + "@example.com")
                .password("encoded-password")
                .nickname("user" + id)
                .status(UserStatus.ACTIVE)
                .role(UserRole.USER)
                .build();
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static Movie movie(long id, long tmdbMovieId) {
        Movie movie = Movie.builder()
                .tmdbMovieId(tmdbMovieId)
                .title("movie" + id)
                .tmdbRating(8.2)
                .genres("Drama")
                .build();
        ReflectionTestUtils.setField(movie, "id", id);
        return movie;
    }

    public static Review review(long id, User user, Movie movie) {
        Review review = Review.builder()
                .content("content")
                .rating(4)
                .status(ReviewStatus.ACTIVE)
                .user(user)
                .movie(movie)
                .build();
        ReflectionTestUtils.setField(review, "id", id);
        return review;
    }

    public static Watchlist watchlist(long id, User user, String name) {
        Watchlist watchlist = new Watchlist(user, name);
        ReflectionTestUtils.setField(watchlist, "id", id);
        return watchlist;
    }
}
