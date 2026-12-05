package com.hr.dao;

import com.hr.dao.support.Jdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 系统配置 DAO，对应表 sys_config。 */
public class SysConfigDao {

    /** 查询全部配置，返回按 cfg_key 排序的 cfg_key → cfg_value 映射。 */
    public Map<String, String> findAll(Connection c) throws SQLException {
        List<Map.Entry<String, String>> rows = Jdbc.list(c,
                "SELECT cfg_key, cfg_value FROM sys_config ORDER BY cfg_key",
                rs -> Map.entry(rs.getString("cfg_key"), rs.getString("cfg_value")));
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> row : rows) {
            out.put(row.getKey(), row.getValue());
        }
        return out;
    }
}
