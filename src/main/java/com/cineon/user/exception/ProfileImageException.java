package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class ProfileImageException extends BusinessException {
    public ProfileImageException() {
        super(ErrorCode.PROFILE_IMAGE_EXCEPTION);
    }
}
