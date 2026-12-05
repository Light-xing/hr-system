package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.Department;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** 部门 DAO，对应表 department。 */
public class DepartmentDao {

    /** 部门行映射器。 */
    private static final RowMapper<Department> MAPPER = rs -> {
        Department d = new Department();
        d.setId(rs.getInt("id"));
        d.setName(rs.getString("name"));
        d.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return d;
    };

    /** 查询全部部门，按主键升序。 */
    public List<Department> findAll(Connection c) throws SQLException {
        return Jdbc.list(c, "SELECT id, name, created_at FROM department ORDER BY id", MAPPER);
    }

    /** 按主键查询部门。 */
    public Optional<Department> findById(Connection c, int id) throws SQLException {
        return Jdbc.one(c, "SELECT id, name, created_at FROM department WHERE id = ?", MAPPER, id);
    }
}
