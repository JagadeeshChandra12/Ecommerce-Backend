package com.jc.productapi.exception;

public class ExternalProductApiException extends RuntimeException {

    public ExternalProductApiException(String message) {
        super(message);
    }

    public ExternalProductApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
