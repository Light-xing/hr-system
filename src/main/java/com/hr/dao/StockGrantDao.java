package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.entity.StockGrant;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 股票授予 DAO，对应表 stock_grant。 */
public class StockGrantDao {

    /** 股票授予行映射器。 */
    private static final RowMapper<StockGrant> MAPPER = rs -> {
        StockGrant g = new StockGrant();
        g.setId(rs.getInt("id"));
        g.setRewardId(rs.getInt("reward_id"));
        g.setGrantDate(Jdbc.date(rs, "grant_date"));
        g.setShares(rs.getInt("shares"));
        g.setPricePerShare(rs.getBigDecimal("price_per_share"));
        g.setVestYears(rs.getInt("vest_years"));
        return g;
    };

    /** 新增一条股票授予记录，返回自增主键。 */
    public int insert(Connection c, StockGrant g) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO stock_grant (reward_id, grant_date, shares, price_per_share, vest_years)"
                        + " VALUES (?, ?, ?, ?, ?)",
                g.getRewardId(), g.getGrantDate(), g.getShares(), g.getPricePerShare(),
                g.getVestYears());
    }

    /** 查询某员工全部已发放的股票授予，按授予日排序。 */
    public List<StockGrant> listByEmp(Connection c, int empNo) throws SQLException {
        return Jdbc.list(c,
                "SELECT g.id, g.reward_id, g.grant_date, g.shares, g.price_per_share, g.vest_years"
                        + " FROM stock_grant g"
                        + " JOIN special_reward r ON r.id = g.reward_id"
                        + " WHERE r.emp_no = ? AND r.status = 'GRANTED'"
                        + " ORDER BY g.grant_date, g.id",
                MAPPER, empNo);
    }

    /** 批量查询多个员工已发放的股票授予，按工号分组。 */
    public Map<Integer, List<StockGrant>> listByEmps(Connection c,
                                                     List<Integer> empNos) throws SQLException {
        Map<Integer, List<StockGrant>> out = new LinkedHashMap<>();
        if (empNos.isEmpty()) {
            return out;
        }
        List<Object[]> rows = Jdbc.list(c,
                "SELECT g.id, g.reward_id, g.grant_date, g.shares, g.price_per_share,"
                        + " g.vest_years, r.emp_no"
                        + " FROM stock_grant g"
                        + " JOIN special_reward r ON r.id = g.reward_id"
                        + " WHERE r.emp_no IN (" + Jdbc.marks(empNos.size()) + ")"
                        + " AND r.status = 'GRANTED'"
                        + " ORDER BY r.emp_no, g.grant_date, g.id",
                rs -> new Object[]{rs.getInt("emp_no"), MAPPER.map(rs)},
                Jdbc.args(empNos));
        for (Object[] pair : rows) {
            out.computeIfAbsent((Integer) pair[0], k -> new ArrayList<>())
                    .add((StockGrant) pair[1]);
        }
        return out;
    }
}
