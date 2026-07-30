package com.cineon.movie.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class TmdbApiException extends BusinessException {
    public TmdbApiException(ErrorCode errorCode) {
        super(errorCode);
    }
}
