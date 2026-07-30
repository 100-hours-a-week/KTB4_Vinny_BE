package com.cineon.movie.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class MovieBadRequestException extends BusinessException {
    public MovieBadRequestException() {
        super(ErrorCode.MOVIE_BAD_REQUEST);
    }
}
