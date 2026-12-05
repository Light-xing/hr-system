package com.hr.dao.support;

import java.sql.ResultSet;
import java.sql.SQLException;

/** 把结果集的当前行映射成对象。 */
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet rs) throws SQLException;
}
