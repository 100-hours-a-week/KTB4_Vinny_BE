package com.cineon.watchlist.dto.response;

import com.cineon.movie.dto.response.MovieCardResponse;

import java.util.List;

public record WatchlistMovieListResponse(
        List<MovieCardResponse> movies,
        int page,
        Integer nextPage,
        boolean hasNext,
        long totalCount
) {}
