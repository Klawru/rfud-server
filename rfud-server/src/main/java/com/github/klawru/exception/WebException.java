package com.github.klawru.exception;

import org.springframework.http.HttpStatus;

public class WebException extends RuntimeException {
    private final int code;
    private final String status;
    private final String message;

    public WebException(HttpStatus status, String message) {
        super(message);
        this.status = status.getReasonPhrase();
        this.code = status.value();
        this.message = message;
    }

    public WebException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status.getReasonPhrase();
        this.code = status.value();
        this.message = message;
    }

    public WebException(int code, String status, String message) {
        super(message);
        this.code = code;
        this.status = status;
        this.message = message;
    }

    public WebException(int code, String status, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.status = status;
        this.message = message;
    }
}
