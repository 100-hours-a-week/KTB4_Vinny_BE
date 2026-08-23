package com.cineon.watchlist.dto.response;

import java.util.List;

public record WatchlistListResponse(
        List<WatchlistResponse> watchlists
) {}
