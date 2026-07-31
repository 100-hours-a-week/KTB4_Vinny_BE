package com.cineon.review.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class DuplicateReviewException extends BusinessException {
    public DuplicateReviewException() {
        super(ErrorCode.DUPLICATE_REVIEW);
    }
}
