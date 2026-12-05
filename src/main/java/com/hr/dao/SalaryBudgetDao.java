package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.SalaryBudget;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/** 部门调薪预算 DAO，对应表 salary_budget。 */
public class SalaryBudgetDao {

    /** 预算行映射器。 */
    private static final RowMapper<SalaryBudget> MAPPER = rs -> {
        SalaryBudget b = new SalaryBudget();
        b.setId(rs.getInt("id"));
        b.setDeptId(rs.getInt("dept_id"));
        b.setCycleId(rs.getInt("cycle_id"));
        b.setTotalAmount(rs.getBigDecimal("total_amount"));
        b.setUsedAmount(rs.getBigDecimal("used_amount"));
        b.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return b;
    };

    /** 确保部门本周期预算存在：按部门在职月薪合计快照生成，已存在则保持原样。 */
    public int ensure(Connection c, int deptId, int cycleId, BigDecimal ratio) throws SQLException {
        return Jdbc.update(c,
                "INSERT INTO salary_budget (dept_id, cycle_id, total_amount, used_amount)"
                        + " SELECT ?, ?, ROUND(COALESCE(SUM(s.base_monthly), 0) * ?, 2), 0"
                        + "   FROM salary s JOIN v_employee_active e ON e.emp_no = s.emp_no"
                        + "  WHERE e.dept_id = ?"
                        + " ON DUPLICATE KEY UPDATE id = id",
                deptId, cycleId, ratio, deptId);
    }

    /** 查询部门某周期的预算。 */
    public Optional<SalaryBudget> find(Connection c, int deptId, int cycleId) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, dept_id, cycle_id, total_amount, used_amount, created_at"
                        + " FROM salary_budget WHERE dept_id = ? AND cycle_id = ?",
                MAPPER, deptId, cycleId);
    }

    /** 以行锁读取部门某周期的预算，供事务内更新使用。 */
    public Optional<SalaryBudget> lock(Connection c, int deptId, int cycleId) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, dept_id, cycle_id, total_amount, used_amount, created_at"
                        + " FROM salary_budget WHERE dept_id = ? AND cycle_id = ? FOR UPDATE",
                MAPPER, deptId, cycleId);
    }

    /** 在预算余额充足时累加已用金额，返回受影响行数。 */
    public int addUsed(Connection c, int id, BigDecimal delta) throws SQLException {
        return Jdbc.update(c,
                "UPDATE salary_budget SET used_amount = used_amount + ?"
                        + " WHERE id = ? AND used_amount + ? <= total_amount",
                delta, id, delta);
    }
}
