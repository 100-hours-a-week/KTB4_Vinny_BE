package com.cineon.watchlist.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WatchlistUpdateRequest(
        @NotBlank
        @Size(max = 50)
        String name
) {}
