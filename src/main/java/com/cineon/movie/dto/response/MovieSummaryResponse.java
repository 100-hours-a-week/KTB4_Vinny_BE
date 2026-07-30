package com.cineon.movie.dto.response;

import com.cineon.movie.tmdb.dto.TmdbMovieSummary;

public record MovieSummaryResponse(
        Long tmdbMovieId,
        String title,
        String originalTitle,
        String overview,
        double rating,
        String posterPath,
        String backdropPath,
        Integer releaseYear
) {
    public static MovieSummaryResponse from(TmdbMovieSummary movie) {
        return new MovieSummaryResponse(
                movie.id(),
                movie.title(),
                movie.originalTitle(),
                movie.overview(),
                Math.round(movie.voteAverage() * 5.0) / 10.0,
                movie.posterPath(),
                movie.backdropPath(),
                movie.releaseDate() == null ? null : movie.releaseDate().getYear()
        );
    }
}
