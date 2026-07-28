package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class ProfileImageUrlException extends BusinessException {
    public ProfileImageUrlException() {
        super(ErrorCode.PROFILE_IMAGE_URL_EXCEPTION);
    }
}
