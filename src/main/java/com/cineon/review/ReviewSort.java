package com.cineon.review;

import com.cineon.review.exception.ReviewBadRequestException;

import java.util.Locale;

public enum ReviewSort {
    LATEST,
    LIKES;

    public static ReviewSort from(String value) {
        if (value == null) {
            return LATEST;
        }

        try {
            return ReviewSort.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ReviewBadRequestException();
        }
    }
}
