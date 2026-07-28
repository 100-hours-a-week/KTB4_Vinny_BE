package com.cineon.enums;

import jakarta.persistence.Converter;

public enum ReviewStatus implements CodeType {
    ACTIVE(1), DELETED(2), ADMIN_BLIND(3);

    private final int code;
    ReviewStatus(int code) { this.code = code; }

    @Override
    public int getCode() { return code; }

    @Converter(autoApply = true)
    public static class ConverterImpl extends AbstractCodeConverter<com.cineon.enums.ReviewStatus> {
        public ConverterImpl() { super(com.cineon.enums.ReviewStatus.class); }
    }
}
