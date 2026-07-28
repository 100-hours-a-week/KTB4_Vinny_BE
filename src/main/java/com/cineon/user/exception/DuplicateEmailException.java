package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class DuplicateEmailException extends BusinessException {
    public DuplicateEmailException() { super(ErrorCode.DUPLICATE_EMAIL);}
}
