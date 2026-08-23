package com.cineon.movie;

import com.cineon.auth.CustomUserDetails;
import com.cineon.movie.dto.response.MovieCardResponse;
import com.cineon.movie.dto.response.MovieDetailResponse;
import com.cineon.movie.dto.response.MovieListResponse;
import com.cineon.movie.exception.MovieBadRequestException;
import com.cineon.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    public ApiResponse<? extends MovieListResponse<?>> getMovies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Boolean featured
    ) {
        if (Boolean.TRUE.equals(featured)) {
            return ApiResponse.success(
                    movieService.getFeaturedMovies(limit)
            );
        }

        if (sort != null) {
            if (!"popular".equalsIgnoreCase(sort)) {
                throw new MovieBadRequestException();
            }
            return ApiResponse.success(
                    movieService.getPopularMovies(limit)
            );
        }

        return ApiResponse.success(
                movieService.getMovies(page, limit)
        );
    }

    @GetMapping("/{tmdbMovieId}")
    public ApiResponse<MovieDetailResponse> getMovieDetail(
            @PathVariable Long tmdbMovieId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails == null ? null : userDetails.getUserId();
        return ApiResponse.success(
                movieService.getMovieDetail(tmdbMovieId, userId)
        );
    }

    @GetMapping("/search")
    public ApiResponse<MovieListResponse<MovieCardResponse>> searchMovies(
            @RequestParam String query,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.success(
                movieService.searchMovies(query, page, limit)
        );
    }
}
