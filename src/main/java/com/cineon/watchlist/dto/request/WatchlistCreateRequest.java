package com.cineon.watchlist.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WatchlistCreateRequest(
        @NotBlank
        @Size(max = 50)
        String name
) {}
