package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class AuthPasswordMismatchException extends BusinessException {
    public AuthPasswordMismatchException() {
        super(ErrorCode.AUTH_PASSWORD_MISMATCH);
    }
}
