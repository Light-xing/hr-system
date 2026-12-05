package com.hr.exception;

/** 资源不存在（或对当前身份不可见），对应 HTTP 404。 */
public class NotFoundException extends RuntimeException {
    public NotFoundException() {
        super("资源不存在");
    }

    public NotFoundException(String message) {
        super(message);
    }
}
