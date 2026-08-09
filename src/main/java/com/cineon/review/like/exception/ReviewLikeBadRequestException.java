package com.cineon.review.like.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class ReviewLikeBadRequestException extends BusinessException {

    public ReviewLikeBadRequestException() {
        super(ErrorCode.REVIEW_LIKE_BAD_REQUEST);
    }
}
