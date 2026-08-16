package com.cineon.movie.dto.response;

import java.util.List;

public record MovieListResponse<T>(
        List<T> movies,
        int page,
        Integer nextPage,
        boolean hasNext
) {
    public static <T> MovieListResponse<T> preview(List<T> movies) {
        return new MovieListResponse<>(movies, 1, null, false);
    }
}
