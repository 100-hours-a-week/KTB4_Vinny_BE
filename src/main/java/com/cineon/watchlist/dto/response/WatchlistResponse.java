package com.cineon.watchlist.dto.response;

import com.cineon.watchlist.Watchlist;

public record WatchlistResponse(
        String watchlistId,
        String name
) {
    public static WatchlistResponse from(Watchlist watchlist) {
        return new WatchlistResponse(
                String.valueOf(watchlist.getId()),
                watchlist.getName()
        );
    }
}
