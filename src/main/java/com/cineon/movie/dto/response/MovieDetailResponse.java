package com.cineon.movie.dto.response;

import com.cineon.movie.tmdb.dto.TmdbMovieDetail;
import com.cineon.movie.tmdb.dto.TmdbGenre;

import java.time.LocalDate;
import java.util.List;

public record MovieDetailResponse(
        String tmdbMovieId,
        String title,
        String originalTitle,
        String overview,
        double rating,
        double cineonRating,
        List<String> genres,
        int runtime,
        String posterPath,
        String backdropPath,
        LocalDate releaseDate,
        int reviewCount,
        boolean watchlisted,
        List<MovieWatchlistResponse> watchlists
) {
    public static MovieDetailResponse from(
            TmdbMovieDetail movie,
            double cineonRating,
            int reviewCount,
            List<MovieWatchlistResponse> watchlists
    ) {
        List<String> genreNames = movie.genres() == null
                ? java.util.List.of()
                : movie.genres().stream().map(TmdbGenre::name).toList();

        return new MovieDetailResponse(
                String.valueOf(movie.id()),
                movie.title(),
                movie.originalTitle(),
                movie.overview(),
                Math.round(movie.voteAverage() * 5.0) / 10.0,
                cineonRating,
                genreNames,
                movie.runtime(),
                movie.posterPath(),
                movie.backdropPath(),
                movie.releaseDate(),
                reviewCount,
                !watchlists.isEmpty(),
                watchlists
        );
    }
}
