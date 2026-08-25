package com.cineon.watchlist.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class WatchlistNotFoundException extends BusinessException {
    public WatchlistNotFoundException() {
        super(ErrorCode.WATCHLIST_NOT_FOUND);
    }
}
