package com.hr.exception;

/** 越权访问，对应 HTTP 403。 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException() {
        super("无权操作");
    }

    public ForbiddenException(String message) {
        super(message);
    }
}
