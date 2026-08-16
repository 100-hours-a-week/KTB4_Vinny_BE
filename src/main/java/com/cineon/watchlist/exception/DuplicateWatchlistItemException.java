package com.cineon.watchlist.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class DuplicateWatchlistItemException extends BusinessException {
    public DuplicateWatchlistItemException() {
        super(ErrorCode.DUPLICATE_WATCHLIST_ITEM);
    }
}
