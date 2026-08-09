package com.cineon.review.like.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class ReviewLikeConflictException extends BusinessException {

    public ReviewLikeConflictException() {
        super(ErrorCode.REVIEW_LIKE_CONFLICT);
    }
}
