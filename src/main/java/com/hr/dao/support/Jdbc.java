package com.hr.dao.support;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** JDBC 小助手：只用 PreparedStatement，负责参数绑定和常用的结果读取。 */
public final class Jdbc {
    private Jdbc() {
    }

    public static <T> List<T> list(Connection c, String sql, RowMapper<T> m, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(m.map(rs));
                }
                return out;
            }
        }
    }

    public static <T> Optional<T> one(Connection c, String sql, RowMapper<T> m, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(m.map(rs)) : Optional.empty();
            }
        }
    }

    /** 读取第一行第一列的整数；没有结果时返回 0。 */
    public static int count(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** 读取第一行第一列的金额；没有结果或值为 NULL 时返回 0。 */
    public static BigDecimal decimal(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal v = rs.getBigDecimal(1);
                    return v == null ? BigDecimal.ZERO : v;
                }
                return BigDecimal.ZERO;
            }
        }
    }

    public static int update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, args);
            return ps.executeUpdate();
        }
    }

    /** 执行 INSERT，返回自增主键；表没有自增主键时返回受影响行数。 */
    public static long insert(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, args);
            int rows = ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : rows;
            }
        }
    }

    static void bind(PreparedStatement ps, Object... args) throws SQLException {
        if (args == null) {
            return;
        }
        for (int i = 0; i < args.length; i++) {
            Object a = args[i];
            int idx = i + 1;
            if (a == null) {
                ps.setNull(idx, Types.NULL);
            } else if (a instanceof Enum<?> e) {
                ps.setString(idx, e.name());
            } else if (a instanceof Boolean b) {
                ps.setInt(idx, b ? 1 : 0);
            } else if (a instanceof BigDecimal d) {
                ps.setBigDecimal(idx, d);
            } else {
                ps.setObject(idx, a);
            }
        }
    }

    /** 生成 IN 子句的占位符，例如 n=3 时返回 "?,?,?"。n 必须大于 0。 */
    public static String marks(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("IN 列表不能为空");
        }
        return String.join(",", Collections.nCopies(n, "?"));
    }

    /**
     * 转义 LIKE 通配符：把用户输入里的 \ % _ 当作普通字符（MySQL 默认转义符就是反斜杠）。
     * 不转义时搜索 "%" 或 "_" 会匹配全部人。null 原样返回。
     */
    public static String likeLiteral(String keyword) {
        if (keyword == null) {
            return null;
        }
        return keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** 把前置参数与 IN 列表参数按顺序拼成一个参数数组。 */
    public static Object[] args(Collection<?> inList, Object... head) {
        List<Object> all = new ArrayList<>(List.of(head));
        all.addAll(inList);
        return all.toArray();
    }

    // ---------- 结果读取 ----------

    public static LocalDate date(ResultSet rs, String col) throws SQLException {
        return rs.getObject(col, LocalDate.class);
    }

    public static LocalDateTime dateTime(ResultSet rs, String col) throws SQLException {
        return rs.getObject(col, LocalDateTime.class);
    }

    public static Integer intOrNull(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    public static <E extends Enum<E>> E enumOf(ResultSet rs, String col, Class<E> type) throws SQLException {
        String v = rs.getString(col);
        return v == null ? null : Enum.valueOf(type, v);
    }

    public static boolean bool(ResultSet rs, String col) throws SQLException {
        return rs.getInt(col) != 0;
    }
}
