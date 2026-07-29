package com.cineon.enums;

import jakarta.persistence.Converter;

public enum UserStatus implements CodeType {
    ACTIVE(1), WITHDRAW(2), SUSPENDED(3);

    private final int code;

    UserStatus(int code) { this.code = code; }

    @Override
    public int getCode() { return code; }

    @Converter(autoApply = true)
    public static class ConverterImpl extends AbstractCodeConverter<UserStatus> {
        public ConverterImpl() {
            super(UserStatus.class);
        }
    }
}
