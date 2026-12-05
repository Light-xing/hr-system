package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.view.RatingHistoryRow;
import com.hr.model.entity.PerfRating;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 绩效定档 DAO，对应表 perf_rating。 */
public class PerfRatingDao {

    /** 绩效定档行映射器。 */
    private static final RowMapper<PerfRating> MAPPER = rs -> {
        PerfRating r = new PerfRating();
        r.setId(rs.getInt("id"));
        r.setCycleId(rs.getInt("cycle_id"));
        r.setEmpNo(rs.getInt("emp_no"));
        r.setGrade(rs.getString("grade"));
        r.setCalibNote(rs.getString("calib_note"));
        r.setRatedBy(rs.getInt("rated_by"));
        r.setRatedAt(Jdbc.dateTime(rs, "rated_at"));
        return r;
    };

    /** 绩效历史行映射器。 */
    private static final RowMapper<RatingHistoryRow> HISTORY_MAPPER = rs -> {
        RatingHistoryRow r = new RatingHistoryRow();
        r.setCycleId(rs.getInt("cycle_id"));
        r.setCycleName(rs.getString("cycle_name"));
        r.setCycleEnd(Jdbc.date(rs, "cycle_end"));
        r.setGrade(rs.getString("grade"));
        r.setGradeLabel(rs.getString("grade_label"));
        r.setScore(rs.getInt("score"));
        r.setCalibNote(rs.getString("calib_note"));
        return r;
    };

    /** 查询某员工在某周期的定档记录。 */
    public Optional<PerfRating> find(Connection c, int cycleId, int empNo) throws SQLException {
        return Jdbc.one(c,
                "SELECT id, cycle_id, emp_no, grade, calib_note, rated_by, rated_at"
                        + " FROM perf_rating WHERE cycle_id = ? AND emp_no = ?",
                MAPPER, cycleId, empNo);
    }

    /** 查询某周期的全部定档记录，按工号排序。 */
    public List<PerfRating> listByCycle(Connection c, int cycleId) throws SQLException {
        return Jdbc.list(c,
                "SELECT id, cycle_id, emp_no, grade, calib_note, rated_by, rated_at"
                        + " FROM perf_rating WHERE cycle_id = ? ORDER BY emp_no",
                MAPPER, cycleId);
    }

    /** 新增或更新定档记录，返回受影响行数。 */
    public int upsert(Connection c, int cycleId, int empNo, String grade, String calibNote,
                      int ratedBy) throws SQLException {
        return Jdbc.update(c,
                "INSERT INTO perf_rating (cycle_id, emp_no, grade, calib_note, rated_by)"
                        + " VALUES (?, ?, ?, ?, ?) AS new"
                        + " ON DUPLICATE KEY UPDATE grade = new.grade,"
                        + " calib_note = new.calib_note, rated_by = new.rated_by, rated_at = NOW()",
                cycleId, empNo, grade, calibNote, ratedBy);
    }

    /** 查询某员工最近 n 个已关闭周期的评级历史。 */
    public List<RatingHistoryRow> recentClosed(Connection c, int empNo, int n) throws SQLException {
        return Jdbc.list(c,
                "SELECT pc.id AS cycle_id, pc.name AS cycle_name, pc.end_date AS cycle_end,"
                        + " r.grade, g.label AS grade_label, g.score, r.calib_note"
                        + " FROM perf_rating r"
                        + " JOIN perf_cycle pc ON pc.id = r.cycle_id"
                        + " JOIN grade_config g ON g.grade = r.grade"
                        + " WHERE r.emp_no = ? AND pc.status = 'CLOSED'"
                        + " ORDER BY pc.end_date DESC LIMIT ?",
                HISTORY_MAPPER, empNo, n);
    }

    /** 批量查询多个员工在多个周期的定档记录。 */
    public List<PerfRating> listByEmpsAndCycles(Connection c, List<Integer> empNos,
                                                List<Integer> cycleIds) throws SQLException {
        if (empNos.isEmpty() || cycleIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Object> params = new ArrayList<>(empNos);
        params.addAll(cycleIds);
        return Jdbc.list(c,
                "SELECT id, cycle_id, emp_no, grade, calib_note, rated_by, rated_at"
                        + " FROM perf_rating WHERE emp_no IN (" + Jdbc.marks(empNos.size()) + ")"
                        + " AND cycle_id IN (" + Jdbc.marks(cycleIds.size()) + ")",
                MAPPER, Jdbc.args(params));
    }
}
