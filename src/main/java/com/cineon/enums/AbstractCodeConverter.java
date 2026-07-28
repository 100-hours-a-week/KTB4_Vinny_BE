package com.cineon.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;

@Converter
public abstract class AbstractCodeConverter<T extends Enum<T> & CodeType>
        implements AttributeConverter<T, Integer> {

    private final Class<T> clazz;

    protected AbstractCodeConverter(Class<T> clazz) {
        this.clazz = clazz;
    }

    @Override
    public Integer convertToDatabaseColumn(T attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public T convertToEntityAttribute(Integer dbData) {
        if (dbData == null) return null;
        return Arrays.stream(clazz.getEnumConstants())
                .filter(e -> e.getCode() == dbData)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("알 수 없는 DB 값: " + dbData));
    }
}
