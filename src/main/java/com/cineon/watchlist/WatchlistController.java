package com.cineon.watchlist;

import com.cineon.auth.CustomUserDetails;
import com.cineon.movie.dto.response.MovieCardResponse;
import com.cineon.response.ApiResponse;
import com.cineon.watchlist.dto.request.WatchlistCreateRequest;
import com.cineon.watchlist.dto.request.WatchlistUpdateRequest;
import com.cineon.watchlist.dto.response.WatchlistMovieListResponse;
import com.cineon.watchlist.dto.response.WatchlistListResponse;
import com.cineon.watchlist.dto.response.WatchlistResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users/me/watchlists")
@RequiredArgsConstructor
public class WatchlistController {
    private final WatchlistService watchlistService;

    @GetMapping
    public ApiResponse<WatchlistListResponse> getWatchlists(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ApiResponse.success(watchlistService.getWatchlists(userDetails.getUserId()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<WatchlistResponse> createWatchlist(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody WatchlistCreateRequest request
    ) {
        return ApiResponse.success(
                watchlistService.createWatchlist(userDetails.getUserId(), request.name())
        );
    }

    @PatchMapping("/{watchlistId}")
    public ApiResponse<WatchlistResponse> renameWatchlist(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long watchlistId,
            @Valid @RequestBody WatchlistUpdateRequest request
    ) {
        return ApiResponse.success(
                watchlistService.renameWatchlist(userDetails.getUserId(), watchlistId, request.name())
        );
    }

    @DeleteMapping("/{watchlistId}")
    public ApiResponse<Void> deleteWatchlist(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long watchlistId
    ) {
        watchlistService.deleteWatchlist(userDetails.getUserId(), watchlistId);
        return ApiResponse.success();
    }

    @GetMapping("/{watchlistId}/movies")
    public ApiResponse<WatchlistMovieListResponse> getMovies(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long watchlistId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "8") int limit
    ) {
        return ApiResponse.success(
                watchlistService.getMovies(userDetails.getUserId(), watchlistId, page, limit)
        );
    }

    @PostMapping("/{watchlistId}/movies/{tmdbMovieId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MovieCardResponse> addMovie(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long watchlistId,
            @PathVariable Long tmdbMovieId
    ) {
        return ApiResponse.success(
                watchlistService.addMovie(userDetails.getUserId(), watchlistId, tmdbMovieId)
        );
    }

    @DeleteMapping("/{watchlistId}/movies/{tmdbMovieId}")
    public ApiResponse<Void> removeMovie(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long watchlistId,
            @PathVariable Long tmdbMovieId
    ) {
        watchlistService.removeMovie(userDetails.getUserId(), watchlistId, tmdbMovieId);
        return ApiResponse.success();
    }
}
