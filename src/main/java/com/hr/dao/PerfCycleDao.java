package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.PerfCycle;
import com.hr.model.enums.CycleStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** 绩效周期 DAO，对应表 perf_cycle。 */
public class PerfCycleDao {

    /** 绩效周期行映射器。 */
    private static final RowMapper<PerfCycle> MAPPER = rs -> {
        PerfCycle p = new PerfCycle();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setStartDate(Jdbc.date(rs, "start_date"));
        p.setEndDate(Jdbc.date(rs, "end_date"));
        p.setStatus(Jdbc.enumOf(rs, "status", CycleStatus.class));
        p.setClosedAt(Jdbc.dateTime(rs, "closed_at"));
        return p;
    };

    /** 查询全部绩效周期，按开始日期倒序。 */
    public List<PerfCycle> findAll(Connection c) throws SQLException {
        return Jdbc.list(c,
                "SELECT id, name, start_date, end_date, status, closed_at"
                        + " FROM perf_cycle ORDER BY start_date DESC",
                MAPPER);
    }

    /** 按主键查询绩效周期。 */
    public Optional<PerfCycle> findById(Connection c, int id) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, name, start_date, end_date, status, closed_at"
                        + " FROM perf_cycle WHERE id = ?",
                MAPPER, id);
    }

    /** 以行锁读取绩效周期，供事务内状态流转使用。 */
    public Optional<PerfCycle> lock(Connection c, int id) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, name, start_date, end_date, status, closed_at"
                        + " FROM perf_cycle WHERE id = ? FOR UPDATE",
                MAPPER, id);
    }

    /** 查询当前开放中的绩效周期，取开始日期最新的一条。 */
    public Optional<PerfCycle> findOpen(Connection c) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, name, start_date, end_date, status, closed_at"
                        + " FROM perf_cycle WHERE status = 'OPEN' ORDER BY start_date DESC LIMIT 1",
                MAPPER);
    }

    /** 查询最近一个已关闭的绩效周期。 */
    public Optional<PerfCycle> findLatestClosed(Connection c) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, name, start_date, end_date, status, closed_at"
                        + " FROM perf_cycle WHERE status = 'CLOSED' ORDER BY end_date DESC, id DESC LIMIT 1",
                MAPPER);
    }

    /** 查询最近 n 个已关闭的绩效周期，按结束日期倒序。 */
    public List<PerfCycle> recentClosed(Connection c, int n) throws SQLException {
        return Jdbc.list(c,
                "SELECT id, name, start_date, end_date, status, closed_at"
                        + " FROM perf_cycle WHERE status = 'CLOSED' ORDER BY end_date DESC LIMIT ?",
                MAPPER, n);
    }

    /** 按名称查询绩效周期。 */
    public Optional<PerfCycle> findByName(Connection c, String name) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, name, start_date, end_date, status, closed_at"
                        + " FROM perf_cycle WHERE name = ?",
                MAPPER, name);
    }

    /** 统计指定状态的绩效周期数量。 */
    public int countByStatus(Connection c, CycleStatus status) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM perf_cycle WHERE status = ?", status);
    }

    /** 新增绩效周期，返回自增主键。 */
    public int insert(Connection c, PerfCycle p) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO perf_cycle (name, start_date, end_date, status) VALUES (?, ?, ?, ?)",
                p.getName(), p.getStartDate(), p.getEndDate(), p.getStatus());
    }

    /** 在状态匹配时单向流转周期状态，流转为 CLOSED 时记录关闭时间；返回受影响行数。 */
    public int moveStatus(Connection c, int id, CycleStatus from, CycleStatus to) throws SQLException {
        return Jdbc.update(c,
                "UPDATE perf_cycle"
                        + " SET status = ?, closed_at = CASE WHEN ? = 'CLOSED' THEN NOW() ELSE closed_at END"
                        + " WHERE id = ? AND status = ?",
                to, to, id, from);
    }
}
