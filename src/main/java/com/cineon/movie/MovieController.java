package com.cineon.movie;

import com.cineon.movie.dto.response.MovieDetailResponse;
import com.cineon.movie.dto.response.MovieListResponse;
import com.cineon.movie.exception.MovieBadRequestException;
import com.cineon.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/movies")
@RequiredArgsConstructor
public class MovieController {
    private final MovieService movieService;

    @GetMapping
    public ApiResponse<MovieListResponse> getMovies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Boolean featured
    ) {
        if (Boolean.TRUE.equals(featured)) {
            return ApiResponse.success(
                    movieService.getFeaturedMovies(limit),
                    "GET_FEATURED_MOVIES_SUCCESS"
            );
        }

        if (sort != null) {
            if (!"popular".equalsIgnoreCase(sort)) {
                throw new MovieBadRequestException();
            }
            return ApiResponse.success(
                    movieService.getPopularMovies(limit),
                    "GET_POPULAR_MOVIES_SUCCESS"
            );
        }

        return ApiResponse.success(
                movieService.getMovies(page, limit),
                "GET_INFINITE_SCROLL_MOVIES_SUCCESS"
        );
    }

    @GetMapping("/{tmdbMovieId}")
    public ApiResponse<MovieDetailResponse> getMovieDetail(
            @PathVariable Long tmdbMovieId
    ) {
        return ApiResponse.success(
                movieService.getMovieDetail(tmdbMovieId),
                "GET_MOVIE_DETAIL_SUCCESS"
        );
    }

    @GetMapping("/search")
    public ApiResponse<MovieListResponse> searchMovies(
            @RequestParam String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.success(
                movieService.searchMovies(query, page, limit),
                "SEARCH_MOVIES_SUCCESS"
        );
    }
}
