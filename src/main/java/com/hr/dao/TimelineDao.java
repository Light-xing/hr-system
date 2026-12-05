package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.view.TimelineEvent;
import com.hr.model.enums.TimelineKind;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** 员工时间轴 DAO，跨多张表只读汇总事件。 */
public class TimelineDao {

    /** 时间轴事件行映射器。 */
    private static final RowMapper<TimelineEvent> MAPPER = rs ->
            new TimelineEvent(Jdbc.date(rs, "d"),
                    TimelineKind.valueOf(rs.getString("kind")),
                    rs.getString("title"),
                    rs.getString("detail"));

    /** 查询某员工的全部时间轴事件（工作经历、入职、调薪、晋升、绩效、奖励），按日期倒序。 */
    public List<TimelineEvent> events(Connection c, int empNo) throws SQLException {
        return Jdbc.list(c,
                "SELECT start_date AS d, 'WORK' AS kind,"
                        + " CONCAT(company, ' · ', `position`) AS title, description AS detail"
                        + " FROM work_history WHERE emp_no = ?"
                        + " UNION ALL"
                        + " SELECT hire_date, 'HIRE', '加入公司', NULL"
                        + " FROM employee WHERE emp_no = ?"
                        + " UNION ALL"
                        + " SELECT effective_date,"
                        + "        IF(change_type = 'PROMOTION', 'PROMOTION', 'RAISE'),"
                        + "        IF(change_type = 'PROMOTION', CONCAT('晋升 ', old_level, ' → ', new_level),"
                        + "                                      CONCAT('调薪 +', ROUND(raise_pct * 100, 1), '%')),"
                        + "        reason"
                        + " FROM salary_change WHERE emp_no = ? AND change_type IN ('ADJUST', 'PROMOTION')"
                        + " UNION ALL"
                        + " SELECT pc.end_date, 'RATING', CONCAT(pc.name, ' 绩效 ', r.grade), NULL"
                        + " FROM perf_rating r JOIN perf_cycle pc ON pc.id = r.cycle_id"
                        + " WHERE r.emp_no = ? AND pc.status = 'CLOSED'"
                        + " UNION ALL"
                        + " SELECT DATE(granted_at), 'REWARD',"
                        + "        CASE type WHEN 'CASH' THEN '特别奖励' WHEN 'BONUS' THEN '绩效奖金'"
                        + " ELSE '股票授予' END,"
                        + "        reason"
                        + " FROM special_reward WHERE emp_no = ? AND status = 'GRANTED'"
                        + " ORDER BY d DESC",
                MAPPER, empNo, empNo, empNo, empNo, empNo);
    }
}
