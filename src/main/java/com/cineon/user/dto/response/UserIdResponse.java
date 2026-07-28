package com.cineon.user.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;

@Getter
public class UserIdResponse {
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private final Long userId;

    public UserIdResponse(Long userId){
        this.userId = userId;
    }
}
