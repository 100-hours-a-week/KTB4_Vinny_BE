package com.cineon.user.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;

public record UserWithdrawRequest (
    @NotNull
    @Max(6)
    int withdrawReasonType,

    String withdrawReasonDetail

){}
