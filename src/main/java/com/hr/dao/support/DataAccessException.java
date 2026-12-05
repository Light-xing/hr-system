package com.hr.dao.support;

import java.sql.SQLException;

/** 包装 SQLException 的非受检异常。 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(SQLException cause) {
        super(cause.getMessage(), cause);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    /** MySQL 错误码；不是 SQLException 包装时返回 0。 */
    public int getErrorCode() {
        return getCause() instanceof SQLException se ? se.getErrorCode() : 0;
    }
}
