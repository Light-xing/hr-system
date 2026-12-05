package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.ProfileForm;
import com.hr.model.dto.view.EmployeeRow;
import com.hr.model.entity.Employee;
import com.hr.model.enums.Education;
import com.hr.model.enums.EmpStatus;
import com.hr.model.enums.Gender;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 员工档案 DAO，对应表 employee 与视图 v_employee_active。 */
public class EmployeeDao {

    /** employee / v_employee_active 的全部 23 列，供各 SELECT 复用。 */
    private static final String COLS = "emp_no, name, gender, birth_date, native_place, education, school, major, "
            + "phone, email, address, emergency_contact, emergency_phone, self_intro, dept_id, `position`, "
            + "level_code, hire_date, status, info_locked, profile_submitted_at, created_at, updated_at";

    /** 员工行映射器，读表与读视图通用。 */
    private static final RowMapper<Employee> MAPPER = rs -> {
        Employee e = new Employee();
        e.setEmpNo(rs.getInt("emp_no"));
        e.setName(rs.getString("name"));
        e.setGender(Jdbc.enumOf(rs, "gender", Gender.class));
        e.setBirthDate(Jdbc.date(rs, "birth_date"));
        e.setNativePlace(rs.getString("native_place"));
        e.setEducation(Jdbc.enumOf(rs, "education", Education.class));
        e.setSchool(rs.getString("school"));
        e.setMajor(rs.getString("major"));
        e.setPhone(rs.getString("phone"));
        e.setEmail(rs.getString("email"));
        e.setAddress(rs.getString("address"));
        e.setEmergencyContact(rs.getString("emergency_contact"));
        e.setEmergencyPhone(rs.getString("emergency_phone"));
        e.setSelfIntro(rs.getString("self_intro"));
        e.setDeptId(rs.getInt("dept_id"));
        e.setPosition(rs.getString("position"));
        e.setLevelCode(rs.getString("level_code"));
        e.setHireDate(Jdbc.date(rs, "hire_date"));
        e.setStatus(Jdbc.enumOf(rs, "status", EmpStatus.class));
        e.setInfoLocked(Jdbc.bool(rs, "info_locked"));
        e.setProfileSubmittedAt(Jdbc.dateTime(rs, "profile_submitted_at"));
        e.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        e.setUpdatedAt(Jdbc.dateTime(rs, "updated_at"));
        return e;
    };

    /** 员工列表行映射器。 */
    private static final RowMapper<EmployeeRow> ROW_MAPPER = rs -> {
        EmployeeRow r = new EmployeeRow();
        r.setEmpNo(rs.getInt("emp_no"));
        r.setName(rs.getString("name"));
        r.setDeptId(rs.getInt("dept_id"));
        r.setDeptName(rs.getString("dept_name"));
        r.setPosition(rs.getString("position"));
        r.setLevelCode(rs.getString("level_code"));
        r.setHireDate(Jdbc.date(rs, "hire_date"));
        r.setInfoLocked(Jdbc.bool(rs, "info_locked"));
        return r;
    };

    /** 按工号查询员工，不论在职与否。 */
    public Optional<Employee> findByEmpNo(Connection c, int empNo) throws SQLException {
        return Jdbc.one(c,
                "SELECT " + COLS + " FROM employee WHERE emp_no = ?",
                MAPPER, empNo);
    }

    /** 按工号查询在职员工。 */
    public Optional<Employee> findActive(Connection c, int empNo) throws SQLException {
        return Jdbc.one(c,
                "SELECT " + COLS + " FROM v_employee_active WHERE emp_no = ?",
                MAPPER, empNo);
    }

    /** 以行锁读取在职员工，供事务内更新使用。 */
    public Optional<Employee> lockActive(Connection c, int empNo) throws SQLException {
        return Jdbc.one(c,
                "SELECT " + COLS + " FROM employee WHERE emp_no = ? AND status = 'ACTIVE' FOR UPDATE",
                MAPPER, empNo);
    }

    /** 查询在职员工实体，可按部门过滤。 */
    public List<Employee> listActiveEntities(Connection c, Integer deptId) throws SQLException {
        return Jdbc.list(c,
                "SELECT " + COLS + " FROM v_employee_active"
                        + " WHERE (? IS NULL OR dept_id = ?) ORDER BY dept_id, emp_no",
                MAPPER, deptId, deptId);
    }

    /** 按工号集合批量查询在职员工。 */
    public List<Employee> findActiveByEmpNos(Connection c, List<Integer> empNos) throws SQLException {
        if (empNos == null || empNos.isEmpty()) {
            return List.of();
        }
        return Jdbc.list(c,
                "SELECT " + COLS + " FROM v_employee_active WHERE emp_no IN ("
                        + Jdbc.marks(empNos.size()) + ") ORDER BY emp_no",
                MAPPER, Jdbc.args(empNos));
    }

    /** 查询在职员工列表行，可按部门与关键字（姓名/用户名/工号）过滤。 */
    public List<EmployeeRow> listActive(Connection c, Integer deptId, String keyword) throws SQLException {
        return Jdbc.list(c,
                "SELECT e.emp_no, e.name, e.dept_id, d.name AS dept_name, e.position, e.level_code,"
                        + " e.hire_date, e.info_locked"
                        + " FROM v_employee_active e JOIN department d ON d.id = e.dept_id"
                        + " WHERE (? IS NULL OR e.dept_id = ?)"
                        + " AND (? IS NULL OR e.name LIKE CONCAT('%', ?, '%') OR CAST(e.emp_no AS CHAR) = ?)"
                        + " ORDER BY e.dept_id, e.emp_no",
                ROW_MAPPER, deptId, deptId, keyword, Jdbc.likeLiteral(keyword), keyword);
    }

    /** 新增员工，返回生成的工号。 */
    public int insert(Connection c, Employee e) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO employee (name, dept_id, `position`, level_code, hire_date, status, info_locked)"
                        + " VALUES (?, ?, ?, ?, ?, 'ACTIVE', 0)",
                e.getName(), e.getDeptId(), e.getPosition(), e.getLevelCode(), e.getHireDate());
    }

    /** 首次提交档案：写入全部档案字段并锁定，返回受影响行数。 */
    public int updateAllAndLock(Connection c, int empNo, ProfileForm f) throws SQLException {
        return Jdbc.update(c,
                "UPDATE employee SET name = ?, gender = ?, birth_date = ?, native_place = ?, education = ?,"
                        + " school = ?, major = ?, phone = ?, email = ?, address = ?, emergency_contact = ?,"
                        + " emergency_phone = ?, self_intro = ?, info_locked = 1, profile_submitted_at = NOW()"
                        + " WHERE emp_no = ? AND info_locked = 0 AND status = 'ACTIVE'",
                f.getName(), f.getGender(), f.getBirthDate(), f.getNativePlace(), f.getEducation(),
                f.getSchool(), f.getMajor(), f.getPhone(), f.getEmail(), f.getAddress(),
                f.getEmergencyContact(), f.getEmergencyPhone(), f.getSelfIntro(), empNo);
    }

    /** 更新可维护字段（不含 7 个锁定列），返回受影响行数。 */
    public int updateMutable(Connection c, int empNo, ProfileForm f) throws SQLException {
        return Jdbc.update(c,
                "UPDATE employee SET phone = ?, email = ?, address = ?, emergency_contact = ?,"
                        + " emergency_phone = ?, self_intro = ?"
                        + " WHERE emp_no = ? AND status = 'ACTIVE'",
                f.getPhone(), f.getEmail(), f.getAddress(), f.getEmergencyContact(),
                f.getEmergencyPhone(), f.getSelfIntro(), empNo);
    }

    /** 更新员工当前职级，返回受影响行数。 */
    public int updateLevel(Connection c, int empNo, String levelCode) throws SQLException {
        return Jdbc.update(c,
                "UPDATE employee SET level_code = ? WHERE emp_no = ? AND status = 'ACTIVE'",
                levelCode, empNo);
    }

    /** 将员工标记为离职，返回受影响行数。 */
    public int markResigned(Connection c, int empNo) throws SQLException {
        return Jdbc.update(c,
                "UPDATE employee SET status = 'RESIGNED' WHERE emp_no = ? AND status = 'ACTIVE'",
                empNo);
    }

    /** 按工号集合查询姓名，不论在职与否，返回 emp_no → name。 */
    public Map<Integer, String> namesOf(Connection c, List<Integer> empNos) throws SQLException {
        if (empNos == null || empNos.isEmpty()) {
            return new LinkedHashMap<>();
        }
        List<Map.Entry<Integer, String>> rows = Jdbc.list(c,
                "SELECT emp_no, name FROM employee WHERE emp_no IN ("
                        + Jdbc.marks(empNos.size()) + ") ORDER BY emp_no",
                rs -> Map.entry(rs.getInt("emp_no"), rs.getString("name")),
                Jdbc.args(empNos));
        Map<Integer, String> out = new LinkedHashMap<>();
        for (Map.Entry<Integer, String> row : rows) {
            out.put(row.getKey(), row.getValue());
        }
        return out;
    }
}
