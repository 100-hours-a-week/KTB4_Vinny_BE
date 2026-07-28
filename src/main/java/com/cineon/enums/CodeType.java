package com.cineon.enums;

import java.util.Arrays;

public interface CodeType {
    static <T extends Enum<T> & CodeType> T ofCode(Class<T> enumClass, int dbData) {
        return Arrays.stream(enumClass.getEnumConstants())
                .filter(e -> e.getCode() == dbData)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        enumClass.getSimpleName() + "에 잘못된 코드가 들어왔습니다: " + dbData));
    }

    int getCode();
}
