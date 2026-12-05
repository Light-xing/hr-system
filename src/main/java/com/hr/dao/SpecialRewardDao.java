package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.view.RewardRow;
import com.hr.model.entity.SpecialReward;
import com.hr.model.enums.RewardStatus;
import com.hr.model.enums.RewardType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 特别奖励 DAO，对应表 special_reward。 */
public class SpecialRewardDao {

    /** 奖励列表行查询的公共 SELECT 与 JOIN 子句，后续拼接各自的 WHERE / ORDER BY。 */
    private static final String ROW_SELECT =
            "SELECT r.id, r.emp_no, e.name, d.name AS dept_name, r.type, r.amount,"
                    + " r.suggested_amount, r.status, pc.name AS source_cycle_name, r.reason,"
                    + " cb.name AS created_by_name, gb.name AS granted_by_name, r.granted_at,"
                    + " r.created_at, sg.shares, sg.price_per_share, sg.grant_date"
                    + " FROM special_reward r"
                    + " JOIN employee e ON e.emp_no = r.emp_no"
                    + " JOIN department d ON d.id = e.dept_id"
                    + " LEFT JOIN perf_cycle pc ON pc.id = r.source_cycle_id"
                    + " LEFT JOIN employee cb ON cb.emp_no = r.created_by"
                    + " LEFT JOIN employee gb ON gb.emp_no = r.granted_by"
                    + " LEFT JOIN stock_grant sg ON sg.reward_id = r.id";

    /** 特别奖励行事映射器。 */
    private static final RowMapper<SpecialReward> MAPPER = rs -> {
        SpecialReward r = new SpecialReward();
        r.setId(rs.getInt("id"));
        r.setEmpNo(rs.getInt("emp_no"));
        r.setType(Jdbc.enumOf(rs, "type", RewardType.class));
        r.setAmount(rs.getBigDecimal("amount"));
        r.setSuggestedAmount(rs.getBigDecimal("suggested_amount"));
        r.setStatus(Jdbc.enumOf(rs, "status", RewardStatus.class));
        r.setSourceCycleId(Jdbc.intOrNull(rs, "source_cycle_id"));
        r.setReason(rs.getString("reason"));
        r.setCreatedBy(rs.getInt("created_by"));
        r.setGrantedBy(Jdbc.intOrNull(rs, "granted_by"));
        r.setGrantedAt(Jdbc.dateTime(rs, "granted_at"));
        r.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return r;
    };

    /** 奖励列表行映射器。 */
    private static final RowMapper<RewardRow> ROW_MAPPER = rs -> {
        RewardRow r = new RewardRow();
        r.setId(rs.getInt("id"));
        r.setEmpNo(rs.getInt("emp_no"));
        r.setName(rs.getString("name"));
        r.setDeptName(rs.getString("dept_name"));
        r.setType(Jdbc.enumOf(rs, "type", RewardType.class));
        r.setAmount(rs.getBigDecimal("amount"));
        r.setSuggestedAmount(rs.getBigDecimal("suggested_amount"));
        r.setStatus(Jdbc.enumOf(rs, "status", RewardStatus.class));
        r.setSourceCycleName(rs.getString("source_cycle_name"));
        r.setReason(rs.getString("reason"));
        r.setCreatedByName(rs.getString("created_by_name"));
        r.setGrantedByName(rs.getString("granted_by_name"));
        r.setGrantedAt(Jdbc.dateTime(rs, "granted_at"));
        r.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        r.setShares(Jdbc.intOrNull(rs, "shares"));
        r.setPricePerShare(rs.getBigDecimal("price_per_share"));
        r.setGrantDate(Jdbc.date(rs, "grant_date"));
        return r;
    };

    /** 新增特别奖励，返回自增主键。 */
    public int insert(Connection c, SpecialReward r) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO special_reward (emp_no, type, amount, suggested_amount, status,"
                        + " source_cycle_id, reason, created_by, granted_by, granted_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                r.getEmpNo(), r.getType(), r.getAmount(), r.getSuggestedAmount(), r.getStatus(),
                r.getSourceCycleId(), r.getReason(), r.getCreatedBy(), r.getGrantedBy(),
                r.getGrantedAt());
    }

    /** 幂等生成绩效奖金草稿，重复时忽略；返回受影响行数（重复时为 0）。 */
    public int insertDraftIgnore(Connection c, int empNo, BigDecimal amount, int sourceCycleId,
                                 String reason, int createdBy) throws SQLException {
        return Jdbc.update(c,
                "INSERT IGNORE INTO special_reward (emp_no, type, amount, suggested_amount,"
                        + " status, source_cycle_id, reason, created_by)"
                        + " VALUES (?, 'BONUS', ?, ?, 'DRAFT', ?, ?, ?)",
                empNo, amount, amount, sourceCycleId, reason, createdBy);
    }

    /** 按主键查询特别奖励。 */
    public Optional<SpecialReward> findById(Connection c, int id) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, emp_no, type, amount, suggested_amount, status, source_cycle_id,"
                        + " reason, created_by, granted_by, granted_at, created_at"
                        + " FROM special_reward WHERE id = ?",
                MAPPER, id);
    }

    /** 以行锁读取特别奖励，供事务内发放或作废使用。 */
    public Optional<SpecialReward> lock(Connection c, int id) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, emp_no, type, amount, suggested_amount, status, source_cycle_id,"
                        + " reason, created_by, granted_by, granted_at, created_at"
                        + " FROM special_reward WHERE id = ? FOR UPDATE",
                MAPPER, id);
    }

    /** 查询奖励草稿列表，可按来源周期筛选，只含在职员工。 */
    public List<RewardRow> listDrafts(Connection c, Integer cycleId) throws SQLException {
        return Jdbc.list(c,
                ROW_SELECT
                        + " WHERE r.status = 'DRAFT' AND e.status = 'ACTIVE'"
                        + " AND (? IS NULL OR r.source_cycle_id = ?)"
                        + " ORDER BY d.id, r.emp_no",
                ROW_MAPPER, cycleId, cycleId);
    }

    /** 查询奖励发放历史，可按员工筛选，按发放时间倒序取前 limit 条。 */
    public List<RewardRow> listHistory(Connection c, Integer empNo, int limit) throws SQLException {
        return Jdbc.list(c,
                ROW_SELECT
                        + " WHERE r.status <> 'DRAFT' AND (? IS NULL OR r.emp_no = ?)"
                        + " ORDER BY COALESCE(r.granted_at, r.created_at) DESC, r.id DESC LIMIT ?",
                ROW_MAPPER, empNo, empNo, limit);
    }

    /** 查询某员工全部已发放的特别奖励，按发放时间排序。 */
    public List<SpecialReward> listGrantedByEmp(Connection c, int empNo) throws SQLException {
        return Jdbc.list(c,
                "SELECT id, emp_no, type, amount, suggested_amount, status, source_cycle_id,"
                        + " reason, created_by, granted_by, granted_at, created_at"
                        + " FROM special_reward WHERE emp_no = ? AND status = 'GRANTED'"
                        + " ORDER BY granted_at, id",
                MAPPER, empNo);
    }

    /** 批量查询多个员工已发放的特别奖励，按工号分组。 */
    public Map<Integer, List<SpecialReward>> listGrantedByEmps(Connection c,
                                                               List<Integer> empNos) throws SQLException {
        Map<Integer, List<SpecialReward>> out = new LinkedHashMap<>();
        if (empNos.isEmpty()) {
            return out;
        }
        List<SpecialReward> rows = Jdbc.list(c,
                "SELECT id, emp_no, type, amount, suggested_amount, status, source_cycle_id,"
                        + " reason, created_by, granted_by, granted_at, created_at"
                        + " FROM special_reward WHERE status = 'GRANTED'"
                        + " AND emp_no IN (" + Jdbc.marks(empNos.size()) + ")"
                        + " ORDER BY emp_no, granted_at",
                MAPPER, Jdbc.args(empNos));
        for (SpecialReward r : rows) {
            out.computeIfAbsent(r.getEmpNo(), k -> new ArrayList<>()).add(r);
        }
        return out;
    }

    /** 汇总某员工在指定日期区间内已发放的现金类奖励金额。 */
    public BigDecimal sumGrantedCashBetween(Connection c, int empNo, LocalDate fromInclusive,
                                            LocalDate toInclusive) throws SQLException {
        return Jdbc.decimal(c,
                "SELECT COALESCE(SUM(amount), 0) FROM special_reward"
                        + " WHERE emp_no = ? AND status = 'GRANTED'"
                        + " AND type IN ('CASH', 'BONUS') AND granted_at >= ? AND granted_at < ?",
                empNo, fromInclusive, toInclusive.plusDays(1));
    }

    /** 确认发放一条草稿奖励并写入实际金额，返回受影响行数。 */
    public int confirmDraft(Connection c, int id, BigDecimal amount, int grantedBy) throws SQLException {
        return Jdbc.update(c,
                "UPDATE special_reward SET amount = ?, status = 'GRANTED', granted_by = ?,"
                        + " granted_at = NOW() WHERE id = ? AND status = 'DRAFT'",
                amount, grantedBy, id);
    }

    /** 作废一条草稿奖励，返回受影响行数。 */
    public int cancel(Connection c, int id) throws SQLException {
        return Jdbc.update(c,
                "UPDATE special_reward SET status = 'CANCELLED' WHERE id = ? AND status = 'DRAFT'",
                id);
    }

    /** 作废某员工的全部草稿奖励，返回受影响行数。 */
    public int cancelDraftsOf(Connection c, int empNo) throws SQLException {
        return Jdbc.update(c,
                "UPDATE special_reward SET status = 'CANCELLED'"
                        + " WHERE emp_no = ? AND status = 'DRAFT'",
                empNo);
    }

    /** 统计在职员工的奖励草稿数量。 */
    public int countDrafts(Connection c) throws SQLException {
        return Jdbc.count(c,
                "SELECT COUNT(*) FROM special_reward r"
                        + " JOIN v_employee_active e ON e.emp_no = r.emp_no"
                        + " WHERE r.status = 'DRAFT'");
    }
}
