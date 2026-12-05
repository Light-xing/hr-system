package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.SalaryChange;
import com.hr.model.enums.ChangeType;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 调薪记录 DAO，对应表 salary_change；只增不改。 */
public class SalaryChangeDao {

    /** 调薪记录列清单。 */
    private static final String COLS = "id, emp_no, change_type, cycle_id, old_base, new_base,"
            + " old_level, new_level, old_allowance, new_allowance, old_months, new_months,"
            + " raise_pct, reason, operator_emp_no, effective_date, created_at";

    /** 调薪记录行映射器。 */
    private static final RowMapper<SalaryChange> MAPPER = rs -> {
        SalaryChange sc = new SalaryChange();
        sc.setId(rs.getInt("id"));
        sc.setEmpNo(rs.getInt("emp_no"));
        sc.setChangeType(Jdbc.enumOf(rs, "change_type", ChangeType.class));
        sc.setCycleId(Jdbc.intOrNull(rs, "cycle_id"));
        sc.setOldBase(rs.getBigDecimal("old_base"));
        sc.setNewBase(rs.getBigDecimal("new_base"));
        sc.setOldLevel(rs.getString("old_level"));
        sc.setNewLevel(rs.getString("new_level"));
        sc.setOldAllowance(rs.getBigDecimal("old_allowance"));
        sc.setNewAllowance(rs.getBigDecimal("new_allowance"));
        sc.setOldMonths(rs.getBigDecimal("old_months"));
        sc.setNewMonths(rs.getBigDecimal("new_months"));
        sc.setRaisePct(rs.getBigDecimal("raise_pct"));
        sc.setReason(rs.getString("reason"));
        sc.setOperatorEmpNo(rs.getInt("operator_emp_no"));
        sc.setEffectiveDate(Jdbc.date(rs, "effective_date"));
        sc.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return sc;
    };

    /** 新增一条调薪记录，返回主键。 */
    public int insert(Connection c, SalaryChange sc) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO salary_change (emp_no, change_type, cycle_id, old_base, new_base,"
                        + " old_level, new_level, old_allowance, new_allowance, old_months, new_months,"
                        + " raise_pct, reason, operator_emp_no, effective_date)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                sc.getEmpNo(), sc.getChangeType(), sc.getCycleId(), sc.getOldBase(), sc.getNewBase(),
                sc.getOldLevel(), sc.getNewLevel(), sc.getOldAllowance(), sc.getNewAllowance(),
                sc.getOldMonths(), sc.getNewMonths(), sc.getRaisePct(), sc.getReason(),
                sc.getOperatorEmpNo(), sc.getEffectiveDate());
    }

    /** 查询某员工的全部调薪记录，按生效日期升序。 */
    public List<SalaryChange> listByEmp(Connection c, int empNo) throws SQLException {
        return Jdbc.list(c,
                "SELECT " + COLS + " FROM salary_change WHERE emp_no = ? ORDER BY effective_date, id",
                MAPPER, empNo);
    }

    /** 按工号集合批量查询调薪记录，按 emp_no 分组返回，只包含有记录的员工。 */
    public Map<Integer, List<SalaryChange>> listByEmps(Connection c, List<Integer> empNos)
            throws SQLException {
        Map<Integer, List<SalaryChange>> out = new LinkedHashMap<>();
        if (empNos == null || empNos.isEmpty()) {
            return out;
        }
        List<SalaryChange> rows = Jdbc.list(c,
                "SELECT " + COLS + " FROM salary_change WHERE emp_no IN ("
                        + Jdbc.marks(empNos.size()) + ") ORDER BY emp_no, effective_date, id",
                MAPPER, Jdbc.args(empNos));
        for (SalaryChange sc : rows) {
            out.computeIfAbsent(sc.getEmpNo(), k -> new ArrayList<>()).add(sc);
        }
        return out;
    }
}
