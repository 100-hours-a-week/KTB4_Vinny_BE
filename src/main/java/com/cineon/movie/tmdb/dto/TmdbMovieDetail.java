package com.cineon.movie.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.util.List;

public record TmdbMovieDetail(
        Long id,
        String title,
        @JsonProperty("original_title") String originalTitle,
        String overview,
        @JsonProperty("poster_path") String posterPath,
        @JsonProperty("backdrop_path") String backdropPath,
        @JsonProperty("release_date") LocalDate releaseDate,
        @JsonProperty("vote_average") double voteAverage,
        int runtime,
        List<TmdbGenre> genres
) {
}
