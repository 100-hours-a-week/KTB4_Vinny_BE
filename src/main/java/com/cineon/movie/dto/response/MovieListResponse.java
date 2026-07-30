package com.cineon.movie.dto.response;

import java.util.List;

public record MovieListResponse(
        List<MovieSummaryResponse> movies,
        int page,
        Integer nextPage,
        boolean hasNext
) {
    public static MovieListResponse preview(List<MovieSummaryResponse> movies) {
        return new MovieListResponse(movies, 1, null, false);
    }
}
