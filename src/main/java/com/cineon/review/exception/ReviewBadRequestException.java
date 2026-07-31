package com.cineon.review.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class ReviewBadRequestException extends BusinessException {
    public ReviewBadRequestException() {
        super(ErrorCode.REVIEW_BAD_REQUEST);
    }
}
