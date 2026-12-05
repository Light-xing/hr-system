package com.hr.exception;

/** 业务提示：消息原样显示给用户。 */
public class BizException extends RuntimeException {
    public BizException(String message) {
        super(message);
    }
}
