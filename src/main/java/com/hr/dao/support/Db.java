package com.hr.dao.support;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;

/**
 * 数据库访问入口：只读查询走 {@link #read}，需要原子性的操作走 {@link #tx}。
 * DAO 方法只接收 Connection，不自行开启事务。
 */
public final class Db {
    private static volatile DataSource ds;

    private Db() {
    }

    public static void init(DataSource dataSource) {
        ds = dataSource;
    }

    /** 只读查询：自动提交模式，用完归还连接。 */
    public static <T> T read(SqlWork<T> work) {
        try (Connection c = ds.getConnection()) {
            return work.run(c);
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    /** 事务：全部成功才提交；出现任何异常先回滚，再原样抛出（BizException 等保持原类型）。 */
    public static <T> T tx(SqlWork<T> work) {
        try (Connection c = ds.getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(c, e);
                if (e instanceof RuntimeException re) {
                    throw re;
                }
                throw new DataAccessException((SQLException) e);
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(e);
        }
    }

    private static void rollbackQuietly(Connection c, Exception original) {
        try {
            c.rollback();
        } catch (SQLException re) {
            original.addSuppressed(re);
        }
    }
}
