package com.miszunXD.cityinfo.city.exception;

import lombok.Getter;

@Getter
public abstract class CityInfoException extends RuntimeException {

    private final ErrorCode errorCode;

    protected CityInfoException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}