package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.JobLevel;
import com.hr.model.enums.Track;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** 职级带宽 DAO，对应表 job_level。 */
public class JobLevelDao {

    /** 职级行映射器。 */
    private static final RowMapper<JobLevel> MAPPER = rs -> {
        JobLevel j = new JobLevel();
        j.setCode(rs.getString("code"));
        j.setTrack(Jdbc.enumOf(rs, "track", Track.class));
        j.setRankOrder(rs.getInt("rank_order"));
        j.setTitle(rs.getString("title"));
        j.setSalaryMin(rs.getBigDecimal("salary_min"));
        j.setSalaryMid(rs.getBigDecimal("salary_mid"));
        j.setSalaryMax(rs.getBigDecimal("salary_max"));
        return j;
    };

    /** 查询全部职级，按级别序、序列、编码排序。 */
    public List<JobLevel> findAll(Connection c) throws SQLException {
        return Jdbc.list(c,
                "SELECT code, track, rank_order, title, salary_min, salary_mid, salary_max"
                        + " FROM job_level ORDER BY rank_order, track, code",
                MAPPER);
    }

    /** 按职级编码查询。 */
    public Optional<JobLevel> find(Connection c, String code) throws SQLException {
        return Jdbc.one(c,
                "SELECT code, track, rank_order, title, salary_min, salary_mid, salary_max"
                        + " FROM job_level WHERE code = ?",
                MAPPER, code);
    }
}
