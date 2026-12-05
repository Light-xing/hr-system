package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.GradeConfig;
import com.hr.model.enums.Bucket;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** 绩效等级配置 DAO，对应表 grade_config。 */
public class GradeConfigDao {

    /** 绩效等级行映射器。 */
    private static final RowMapper<GradeConfig> MAPPER = rs -> {
        GradeConfig g = new GradeConfig();
        g.setGrade(rs.getString("grade"));
        g.setBucket(Jdbc.enumOf(rs, "bucket", Bucket.class));
        g.setScore(rs.getInt("score"));
        g.setBonusCoef(rs.getBigDecimal("bonus_coef"));
        g.setLabel(rs.getString("label"));
        g.setSortOrder(rs.getInt("sort_order"));
        return g;
    };

    /** 查询全部绩效等级，按排序字段升序。 */
    public List<GradeConfig> findAll(Connection c) throws SQLException {
        return Jdbc.list(c,
                "SELECT grade, bucket, score, bonus_coef, label, sort_order"
                        + " FROM grade_config ORDER BY sort_order",
                MAPPER);
    }

    /** 按等级编码查询。 */
    public Optional<GradeConfig> find(Connection c, String grade) throws SQLException {
        return Jdbc.one(c,
                "SELECT grade, bucket, score, bonus_coef, label, sort_order"
                        + " FROM grade_config WHERE grade = ?",
                MAPPER, grade);
    }
}
