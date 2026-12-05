package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.view.ResignedRow;
import com.hr.model.entity.Resignation;
import com.hr.model.enums.Rehire;
import com.hr.model.enums.ResignType;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 离职记录 DAO，对应表 resignation；全系统唯一可以列出离职员工的 DAO。 */
public class ResignationDao {

    /** 离职记录行映射器。 */
    private static final RowMapper<Resignation> MAPPER = rs -> {
        Resignation r = new Resignation();
        r.setId(rs.getInt("id"));
        r.setEmpNo(rs.getInt("emp_no"));
        r.setType(Jdbc.enumOf(rs, "type", ResignType.class));
        r.setLastDay(Jdbc.date(rs, "last_day"));
        r.setReason(rs.getString("reason"));
        r.setRehire(Jdbc.enumOf(rs, "rehire", Rehire.class));
        r.setServiceN(rs.getBigDecimal("service_n"));
        r.setAvgMonthly(rs.getBigDecimal("avg_monthly"));
        r.setBaseUsed(rs.getBigDecimal("base_used"));
        r.setCapped(Jdbc.bool(rs, "capped"));
        r.setMultiplier(rs.getInt("multiplier"));
        r.setNoticePay(rs.getBigDecimal("notice_pay"));
        r.setCompensation(rs.getBigDecimal("compensation"));
        r.setHandledBy(rs.getInt("handled_by"));
        r.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return r;
    };

    /** 离职员工列表行映射器，同时生成离职证明编号。 */
    private static final RowMapper<ResignedRow> ROW_MAPPER = rs -> {
        ResignedRow r = new ResignedRow();
        r.setId(rs.getInt("id"));
        r.setEmpNo(rs.getInt("emp_no"));
        r.setName(rs.getString("name"));
        r.setDeptName(rs.getString("dept_name"));
        r.setPosition(rs.getString("position"));
        r.setHireDate(Jdbc.date(rs, "hire_date"));
        r.setLastDay(Jdbc.date(rs, "last_day"));
        r.setType(Jdbc.enumOf(rs, "type", ResignType.class));
        r.setRehire(Jdbc.enumOf(rs, "rehire", Rehire.class));
        r.setCompensation(rs.getBigDecimal("compensation"));
        r.setHandledByName(rs.getString("handled_by_name"));
        LocalDateTime createdAt = Jdbc.dateTime(rs, "created_at");
        r.setCreatedAt(createdAt);
        r.setCertNo(String.format("LZ-%d-%04d", createdAt.getYear(), r.getId()));
        return r;
    };

    /** 新增一条离职记录，返回自增主键。 */
    public int insert(Connection c, Resignation r) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO resignation (emp_no, type, last_day, reason, rehire, service_n,"
                        + " avg_monthly, base_used, capped, multiplier, notice_pay, compensation,"
                        + " handled_by)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                r.getEmpNo(), r.getType(), r.getLastDay(), r.getReason(), r.getRehire(),
                r.getServiceN(), r.getAvgMonthly(), r.getBaseUsed(), r.isCapped(),
                r.getMultiplier(), r.getNoticePay(), r.getCompensation(), r.getHandledBy());
    }

    /** 按主键查询离职记录。 */
    public Optional<Resignation> findById(Connection c, int id) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, emp_no, type, last_day, reason, rehire, service_n, avg_monthly,"
                        + " base_used, capped, multiplier, notice_pay, compensation, handled_by,"
                        + " created_at"
                        + " FROM resignation WHERE id = ?",
                MAPPER, id);
    }

    /** 按工号查询离职记录。 */
    public Optional<Resignation> findByEmpNo(Connection c, int empNo) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, emp_no, type, last_day, reason, rehire, service_n, avg_monthly,"
                        + " base_used, capped, multiplier, notice_pay, compensation, handled_by,"
                        + " created_at"
                        + " FROM resignation WHERE emp_no = ?",
                MAPPER, empNo);
    }

    /** 查询离职员工列表，可按离职类型和回聘意见筛选，按办理时间倒序。 */
    public List<ResignedRow> list(Connection c, ResignType type, Rehire rehire) throws SQLException {
        return Jdbc.list(c,
                "SELECT r.id, r.emp_no, e.name, d.name AS dept_name, e.position, e.hire_date,"
                        + " r.last_day, r.type, r.rehire, r.compensation,"
                        + " h.name AS handled_by_name, r.created_at"
                        + " FROM resignation r"
                        + " JOIN employee e ON e.emp_no = r.emp_no"
                        + " JOIN department d ON d.id = e.dept_id"
                        + " LEFT JOIN employee h ON h.emp_no = r.handled_by"
                        + " WHERE (? IS NULL OR r.type = ?) AND (? IS NULL OR r.rehire = ?)"
                        + " ORDER BY r.created_at DESC, r.id DESC",
                ROW_MAPPER, type, type, rehire, rehire);
    }
}
