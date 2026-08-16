package com.cineon.watchlist.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class WatchlistItemNotFoundException extends BusinessException {
    public WatchlistItemNotFoundException() {
        super(ErrorCode.WATCHLIST_ITEM_NOT_FOUND);
    }
}
