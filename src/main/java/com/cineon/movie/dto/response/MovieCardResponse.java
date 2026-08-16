package com.cineon.movie.dto.response;

import com.cineon.movie.Movie;
import com.cineon.movie.tmdb.dto.TmdbMovieSummary;

public record MovieCardResponse(
        String tmdbMovieId,
        String title,
        String posterPath,
        double rating
) {
    public static MovieCardResponse from(TmdbMovieSummary movie) {
        return new MovieCardResponse(
                String.valueOf(movie.id()),
                movie.title(),
                movie.posterPath(),
                toFivePointRating(movie.voteAverage())
        );
    }

    public static MovieCardResponse from(Movie movie) {
        return new MovieCardResponse(
                String.valueOf(movie.getTmdbMovieId()),
                movie.getTitle(),
                movie.getPosterPath(),
                toFivePointRating(movie.getTmdbRating())
        );
    }

    private static double toFivePointRating(double rating) {
        return Math.round(rating * 5.0) / 10.0;
    }
}
