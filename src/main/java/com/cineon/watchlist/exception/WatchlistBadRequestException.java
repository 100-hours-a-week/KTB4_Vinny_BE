package com.cineon.watchlist.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class WatchlistBadRequestException extends BusinessException {
    public WatchlistBadRequestException() {
        super(ErrorCode.WATCHLIST_BAD_REQUEST);
    }
}
