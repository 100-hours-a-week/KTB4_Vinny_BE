package com.cineon.movie.dto.response;

import com.cineon.movie.tmdb.dto.TmdbMovieSummary;

public record FeaturedMovieResponse(
        String tmdbMovieId,
        String title,
        String originalTitle,
        String overview,
        String backdropPath,
        Integer releaseYear
) {
    public static FeaturedMovieResponse from(TmdbMovieSummary movie) {
        return new FeaturedMovieResponse(
                String.valueOf(movie.id()),
                movie.title(),
                movie.originalTitle(),
                movie.overview(),
                movie.backdropPath(),
                movie.releaseDate() == null ? null : movie.releaseDate().getYear()
        );
    }
}
