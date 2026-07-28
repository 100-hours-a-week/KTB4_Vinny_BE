package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class UserNotFoundException extends BusinessException {
    public UserNotFoundException() {
        super(ErrorCode.USER_NOT_FOUND);
    }
}
