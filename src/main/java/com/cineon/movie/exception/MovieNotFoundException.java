package com.cineon.movie.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class MovieNotFoundException extends BusinessException {
    public MovieNotFoundException() {
        super(ErrorCode.MOVIE_NOT_FOUND);
    }
}
