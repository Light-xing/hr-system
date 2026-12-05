package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.view.UserRow;
import com.hr.model.entity.UserAccount;
import com.hr.model.enums.Role;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** 登录账号 DAO，对应表 user_account。 */
public class UserAccountDao {

    /** 账号行映射器。 */
    private static final RowMapper<UserAccount> MAPPER = rs -> {
        UserAccount a = new UserAccount();
        a.setId(rs.getInt("id"));
        a.setEmpNo(rs.getInt("emp_no"));
        a.setUsername(rs.getString("username"));
        a.setPasswordHash(rs.getString("password_hash"));
        a.setRole(Jdbc.enumOf(rs, "role", Role.class));
        a.setEnabled(Jdbc.bool(rs, "enabled"));
        a.setMustChangePwd(Jdbc.bool(rs, "must_change_pwd"));
        a.setLastLoginAt(Jdbc.dateTime(rs, "last_login_at"));
        a.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return a;
    };

    /** 用户账号列表行映射器。 */
    private static final RowMapper<UserRow> ROW_MAPPER = rs -> {
        UserRow r = new UserRow();
        r.setEmpNo(rs.getInt("emp_no"));
        r.setName(rs.getString("name"));
        r.setDeptName(rs.getString("dept_name"));
        r.setPosition(rs.getString("position"));
        r.setLevelCode(rs.getString("level_code"));
        r.setHireDate(Jdbc.date(rs, "hire_date"));
        r.setUsername(rs.getString("username"));
        r.setRole(Jdbc.enumOf(rs, "role", Role.class));
        r.setMustChangePwd(Jdbc.bool(rs, "must_change_pwd"));
        r.setLastLoginAt(Jdbc.dateTime(rs, "last_login_at"));
        return r;
    };

    /** 按登录名查询账号。 */
    public Optional<UserAccount> findByUsername(Connection c, String username) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, emp_no, username, password_hash, role, enabled, must_change_pwd,"
                        + " last_login_at, created_at FROM user_account WHERE username = ?",
                MAPPER, username);
    }

    /** 按主键查询账号。 */
    public Optional<UserAccount> findById(Connection c, int id) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, emp_no, username, password_hash, role, enabled, must_change_pwd,"
                        + " last_login_at, created_at FROM user_account WHERE id = ?",
                MAPPER, id);
    }

    /** 按工号查询账号。 */
    public Optional<UserAccount> findByEmpNo(Connection c, int empNo) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, emp_no, username, password_hash, role, enabled, must_change_pwd,"
                        + " last_login_at, created_at FROM user_account WHERE emp_no = ?",
                MAPPER, empNo);
    }

    /** 判断账号是否启用且对应员工仍在职。 */
    public boolean isActive(Connection c, int accountId) throws SQLException {
        return Jdbc.count(c,
                "SELECT COUNT(*) FROM user_account u JOIN employee e ON e.emp_no = u.emp_no"
                        + " WHERE u.id = ? AND u.enabled = 1 AND e.status = 'ACTIVE'",
                accountId) > 0;
    }

    /** 判断登录名是否已存在。 */
    public boolean existsUsername(Connection c, String username) throws SQLException {
        return Jdbc.count(c, "SELECT COUNT(*) FROM user_account WHERE username = ?", username) > 0;
    }

    /** 新增账号，返回账号主键。 */
    public int insert(Connection c, UserAccount a) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO user_account (emp_no, username, password_hash, role, enabled, must_change_pwd)"
                        + " VALUES (?, ?, ?, ?, ?, ?)",
                a.getEmpNo(), a.getUsername(), a.getPasswordHash(), a.getRole(),
                a.isEnabled(), a.isMustChangePwd());
    }

    /** 更新口令哈希与强制改密标记，返回受影响行数。 */
    public int updatePassword(Connection c, int id, String hash, boolean mustChange) throws SQLException {
        return Jdbc.update(c,
                "UPDATE user_account SET password_hash = ?, must_change_pwd = ? WHERE id = ?",
                hash, mustChange, id);
    }

    /** 记录本次登录时间，返回受影响行数。 */
    public int touchLogin(Connection c, int id) throws SQLException {
        return Jdbc.update(c, "UPDATE user_account SET last_login_at = NOW() WHERE id = ?", id);
    }

    /** 按工号停用账号，返回受影响行数。 */
    public int disableByEmpNo(Connection c, int empNo) throws SQLException {
        return Jdbc.update(c, "UPDATE user_account SET enabled = 0 WHERE emp_no = ?", empNo);
    }

    /** 查询在职员工账号列表行，可按部门与关键字（姓名/用户名/工号）过滤。 */
    public List<UserRow> listActive(Connection c, Integer deptId, String keyword) throws SQLException {
        return Jdbc.list(c,
                "SELECT e.emp_no, e.name, d.name AS dept_name, e.position, e.level_code, e.hire_date,"
                        + " u.username, u.role, u.must_change_pwd, u.last_login_at"
                        + " FROM v_employee_active e JOIN user_account u ON u.emp_no = e.emp_no"
                        + " JOIN department d ON d.id = e.dept_id"
                        + " WHERE (? IS NULL OR e.dept_id = ?)"
                        + " AND (? IS NULL OR e.name LIKE CONCAT('%', ?, '%')"
                        + " OR u.username LIKE CONCAT('%', ?, '%') OR CAST(e.emp_no AS CHAR) = ?)"
                        + " ORDER BY e.emp_no",
                ROW_MAPPER, deptId, deptId, keyword, Jdbc.likeLiteral(keyword), Jdbc.likeLiteral(keyword), keyword);
    }
}
