package com.rxbuddy.common.exception;

import lombok.Getter;

@Getter
public class FeatureNotAvailableException extends RuntimeException {

    private final String featureCode;

    public FeatureNotAvailableException(String featureCode) {
        super(String.format("Feature '%s' is not available in your current plan", featureCode));
        this.featureCode = featureCode;
    }
}
