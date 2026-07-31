package com.cineon.review.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class NotReviewOwnerException extends BusinessException {
    public NotReviewOwnerException() {
        super(ErrorCode.NOT_REVIEW_OWNER);
    }
}
