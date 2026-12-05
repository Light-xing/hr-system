package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.view.PayItemRow;
import com.hr.model.entity.Salary;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 当前薪酬 DAO，对应表 salary。 */
public class SalaryDao {

    /** 月薪与薪酬构成内部使用的全部列。 */
    private static final String COLS = "emp_no, base_monthly, months_per_year, allowance, version, updated_at";

    /** 薪酬行映射器。 */
    private static final RowMapper<Salary> MAPPER = rs -> {
        Salary s = new Salary();
        s.setEmpNo(rs.getInt("emp_no"));
        s.setBaseMonthly(rs.getBigDecimal("base_monthly"));
        s.setMonthsPerYear(rs.getBigDecimal("months_per_year"));
        s.setAllowance(rs.getBigDecimal("allowance"));
        s.setVersion(rs.getInt("version"));
        s.setUpdatedAt(Jdbc.dateTime(rs, "updated_at"));
        return s;
    };

    /** 薪酬构成列表行映射器（不含月薪）。 */
    private static final RowMapper<PayItemRow> ROW_MAPPER = rs -> {
        PayItemRow r = new PayItemRow();
        r.setEmpNo(rs.getInt("emp_no"));
        r.setName(rs.getString("name"));
        r.setDeptName(rs.getString("dept_name"));
        r.setPosition(rs.getString("position"));
        r.setLevelCode(rs.getString("level_code"));
        r.setAllowance(rs.getBigDecimal("allowance"));
        r.setMonthsPerYear(rs.getBigDecimal("months_per_year"));
        r.setVersion(rs.getInt("version"));
        r.setUpdatedAt(Jdbc.dateTime(rs, "updated_at"));
        return r;
    };

    /** 按工号查询薪酬。 */
    public Optional<Salary> find(Connection c, int empNo) throws SQLException {
        return Jdbc.one(c, "SELECT " + COLS + " FROM salary WHERE emp_no = ?", MAPPER, empNo);
    }

    /** 以行锁读取薪酬，供事务内更新使用。 */
    public Optional<Salary> lock(Connection c, int empNo) throws SQLException {
        return Jdbc.one(c, "SELECT " + COLS + " FROM salary WHERE emp_no = ? FOR UPDATE", MAPPER, empNo);
    }

    /** 新增薪酬记录，版本号从 0 开始。 */
    public void insert(Connection c, Salary s) throws SQLException {
        Jdbc.insert(c,
                "INSERT INTO salary (emp_no, base_monthly, months_per_year, allowance, version)"
                        + " VALUES (?, ?, ?, ?, 0)",
                s.getEmpNo(), s.getBaseMonthly(), s.getMonthsPerYear(), s.getAllowance());
    }

    /** 按版本号乐观锁更新月薪，返回受影响行数。 */
    public int updateBase(Connection c, int empNo, BigDecimal base, int expectedVersion) throws SQLException {
        return Jdbc.update(c,
                "UPDATE salary SET base_monthly = ?, version = version + 1"
                        + " WHERE emp_no = ? AND version = ?",
                base, empNo, expectedVersion);
    }

    /** 按版本号乐观锁更新补贴与 N 薪，返回受影响行数。 */
    public int updatePayItems(Connection c, int empNo, BigDecimal allowance, BigDecimal monthsPerYear,
                              int expectedVersion) throws SQLException {
        return Jdbc.update(c,
                "UPDATE salary SET allowance = ?, months_per_year = ?, version = version + 1"
                        + " WHERE emp_no = ? AND version = ?",
                allowance, monthsPerYear, empNo, expectedVersion);
    }

    /** 查询薪酬构成列表行（绝不返回 base_monthly），可按部门与关键字过滤。 */
    public List<PayItemRow> listPayItems(Connection c, Integer deptId, String keyword) throws SQLException {
        return Jdbc.list(c,
                "SELECT e.emp_no, e.name, d.name AS dept_name, e.position, e.level_code,"
                        + " s.allowance, s.months_per_year, s.version, s.updated_at"
                        + " FROM v_employee_active e JOIN salary s ON s.emp_no = e.emp_no"
                        + " JOIN department d ON d.id = e.dept_id"
                        + " WHERE (? IS NULL OR e.dept_id = ?)"
                        + " AND (? IS NULL OR e.name LIKE CONCAT('%', ?, '%') OR CAST(e.emp_no AS CHAR) = ?)"
                        + " ORDER BY e.dept_id, e.emp_no",
                ROW_MAPPER, deptId, deptId, keyword, Jdbc.likeLiteral(keyword), keyword);
    }

    /** 按工号集合批量查询薪酬，返回 emp_no → Salary。 */
    public Map<Integer, Salary> findByEmpNos(Connection c, List<Integer> empNos) throws SQLException {
        Map<Integer, Salary> out = new LinkedHashMap<>();
        if (empNos == null || empNos.isEmpty()) {
            return out;
        }
        List<Salary> rows = Jdbc.list(c,
                "SELECT " + COLS + " FROM salary WHERE emp_no IN ("
                        + Jdbc.marks(empNos.size()) + ") ORDER BY emp_no",
                MAPPER, Jdbc.args(empNos));
        for (Salary s : rows) {
            out.put(s.getEmpNo(), s);
        }
        return out;
    }
}
