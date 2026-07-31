package com.cineon.review.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class ReviewNotFoundException extends BusinessException {
    public ReviewNotFoundException() {
        super(ErrorCode.REVIEW_NOT_FOUND);
    }
}
