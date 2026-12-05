package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.MeritCell;
import com.hr.model.enums.Bucket;
import com.hr.model.enums.CrZone;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** 调薪矩阵 DAO，对应表 merit_matrix。 */
public class MeritMatrixDao {

    /** 矩阵单元行映射器。 */
    private static final RowMapper<MeritCell> MAPPER = rs -> {
        MeritCell cell = new MeritCell();
        cell.setBucket(Jdbc.enumOf(rs, "bucket", Bucket.class));
        cell.setCrZone(Jdbc.enumOf(rs, "cr_zone", CrZone.class));
        cell.setMinPct(rs.getBigDecimal("min_pct"));
        cell.setMaxPct(rs.getBigDecimal("max_pct"));
        return cell;
    };

    /** 查询全部矩阵单元。 */
    public List<MeritCell> findAll(Connection c) throws SQLException {
        return Jdbc.list(c,
                "SELECT bucket, cr_zone, min_pct, max_pct FROM merit_matrix",
                MAPPER);
    }
}
