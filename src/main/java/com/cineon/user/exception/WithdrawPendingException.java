package com.cineon.user.exception;

import com.cineon.exception.BusinessException;
import com.cineon.exception.ErrorCode;

public class WithdrawPendingException extends BusinessException {
    public WithdrawPendingException() {
        super(ErrorCode.WITHDRAW_PENDING_EXCEPTION);
    }
}
