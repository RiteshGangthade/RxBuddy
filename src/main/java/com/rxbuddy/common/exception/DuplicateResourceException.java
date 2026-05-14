package com.rxbuddy.common.exception;

import lombok.Getter;

@Getter
public class DuplicateResourceException extends RuntimeException {

    private final String fieldName;
    private final Object fieldValue;

    public DuplicateResourceException(String fieldName, Object fieldValue) {
        super(String.format("Resource already exists with %s: '%s'", fieldName, fieldValue));
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
    }
}
