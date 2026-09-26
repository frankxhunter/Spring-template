package com.xtemplatex.exceptions;

public class GoogleUnauthorizedException extends RuntimeException {
    public GoogleUnauthorizedException(String msg) {
        super(msg);
    }
}
