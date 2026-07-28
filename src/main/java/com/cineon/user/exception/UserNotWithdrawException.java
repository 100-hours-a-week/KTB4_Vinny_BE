package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class UserNotWithdrawException extends BusinessException {
    public UserNotWithdrawException() {
        super(ErrorCode.USER_NOT_WITHDRAW_STATUS);
    }
}
