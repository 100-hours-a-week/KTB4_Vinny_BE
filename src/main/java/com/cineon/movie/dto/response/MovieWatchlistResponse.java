package com.cineon.movie.dto.response;

import com.cineon.watchlist.Watchlist;

public record MovieWatchlistResponse(
        String watchlistId,
        String name
) {
    public static MovieWatchlistResponse from(Watchlist watchlist) {
        return new MovieWatchlistResponse(
                String.valueOf(watchlist.getId()),
                watchlist.getName()
        );
    }
}
