package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class LoginInputInvalidException extends BusinessException {
    public LoginInputInvalidException() {
        super(ErrorCode.LOGIN_INPUT_INVALID);
    }
}
