package com.cineon.watchlist.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class DuplicateWatchlistNameException extends BusinessException {
    public DuplicateWatchlistNameException() {
        super(ErrorCode.DUPLICATE_WATCHLIST_NAME);
    }
}
