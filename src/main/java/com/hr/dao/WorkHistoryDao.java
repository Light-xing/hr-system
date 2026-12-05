package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.WorkHistory;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** 工作经历 DAO，对应表 work_history；只增不改。 */
public class WorkHistoryDao {

    /** 工作经历行映射器。 */
    private static final RowMapper<WorkHistory> MAPPER = rs -> {
        WorkHistory h = new WorkHistory();
        h.setId(rs.getInt("id"));
        h.setEmpNo(rs.getInt("emp_no"));
        h.setCompany(rs.getString("company"));
        h.setPosition(rs.getString("position"));
        h.setStartDate(Jdbc.date(rs, "start_date"));
        h.setEndDate(Jdbc.date(rs, "end_date"));
        h.setDescription(rs.getString("description"));
        h.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return h;
    };

    /** 查询某员工的全部工作经历，按开始日期倒序。 */
    public List<WorkHistory> listByEmp(Connection c, int empNo) throws SQLException {
        return Jdbc.list(c,
                "SELECT id, emp_no, company, `position`, start_date, end_date, description, created_at"
                        + " FROM work_history WHERE emp_no = ? ORDER BY start_date DESC, id DESC",
                MAPPER, empNo);
    }

    /** 新增一条工作经历，返回主键。 */
    public int insert(Connection c, WorkHistory h) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO work_history (emp_no, company, `position`, start_date, end_date, description)"
                        + " VALUES (?, ?, ?, ?, ?, ?)",
                h.getEmpNo(), h.getCompany(), h.getPosition(), h.getStartDate(), h.getEndDate(),
                h.getDescription());
    }
}
