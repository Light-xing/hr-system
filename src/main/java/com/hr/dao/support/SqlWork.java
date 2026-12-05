package com.hr.dao.support;

import java.sql.Connection;
import java.sql.SQLException;

/** 在给定连接上执行的一段数据库工作；事务边界由 {@link Db} 控制。 */
@FunctionalInterface
public interface SqlWork<T> {
    T run(Connection c) throws SQLException;
}
