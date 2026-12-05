package com.hr.dao;

import com.hr.dao.support.Jdbc;
import com.hr.dao.support.RowMapper;
import com.hr.model.dto.view.PendingAchievementRow;
import com.hr.model.entity.Achievement;
import com.hr.model.enums.AchievementStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 绩效成果 DAO，对应表 achievement；内容只增不改，状态只能从 PENDING 单向流转。 */
public class AchievementDao {

    /** 绩效成果行映射器。 */
    private static final RowMapper<Achievement> MAPPER = rs -> {
        Achievement a = new Achievement();
        a.setId(rs.getInt("id"));
        a.setEmpNo(rs.getInt("emp_no"));
        a.setCycleId(rs.getInt("cycle_id"));
        a.setTitle(rs.getString("title"));
        a.setDetail(rs.getString("detail"));
        a.setStatus(Jdbc.enumOf(rs, "status", AchievementStatus.class));
        a.setReviewedBy(Jdbc.intOrNull(rs, "reviewed_by"));
        a.setReviewedAt(Jdbc.dateTime(rs, "reviewed_at"));
        a.setReviewComment(rs.getString("review_comment"));
        a.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return a;
    };

    /** 待确认业绩行映射器。 */
    private static final RowMapper<PendingAchievementRow> PENDING_MAPPER = rs -> {
        PendingAchievementRow r = new PendingAchievementRow();
        r.setId(rs.getInt("id"));
        r.setEmpNo(rs.getInt("emp_no"));
        r.setName(rs.getString("name"));
        r.setDeptName(rs.getString("dept_name"));
        r.setCycleName(rs.getString("cycle_name"));
        r.setTitle(rs.getString("title"));
        r.setDetail(rs.getString("detail"));
        r.setCreatedAt(Jdbc.dateTime(rs, "created_at"));
        return r;
    };

    /** 新增业绩（状态取默认值 PENDING），返回自增主键。 */
    public int insert(Connection c, Achievement a) throws SQLException {
        return (int) Jdbc.insert(c,
                "INSERT INTO achievement (emp_no, cycle_id, title, detail) VALUES (?, ?, ?, ?)",
                a.getEmpNo(), a.getCycleId(), a.getTitle(), a.getDetail());
    }

    /** 查询某员工提交的全部业绩，按创建时间倒序。 */
    public List<Achievement> listByEmp(Connection c, int empNo) throws SQLException {
        return Jdbc.list(c,
                "SELECT id, emp_no, cycle_id, title, detail, status, reviewed_by, reviewed_at,"
                        + " review_comment, created_at"
                        + " FROM achievement WHERE emp_no = ? ORDER BY created_at DESC, id DESC",
                MAPPER, empNo);
    }

    /** 查询待审核业绩列表：排除本人提交、周期已关闭的记录，可选按部门和周期筛选。 */
    public List<PendingAchievementRow> listPending(Connection c, int reviewerEmpNo, Integer deptId,
                                                   Integer cycleId) throws SQLException {
        return Jdbc.list(c,
                "SELECT a.id, a.emp_no, e.name, d.name AS dept_name, pc.name AS cycle_name,"
                        + " a.title, a.detail, a.created_at"
                        + " FROM achievement a"
                        + " JOIN v_employee_active e ON e.emp_no = a.emp_no"
                        + " JOIN department d ON d.id = e.dept_id"
                        + " JOIN perf_cycle pc ON pc.id = a.cycle_id"
                        + " WHERE a.status = 'PENDING' AND a.emp_no <> ? AND pc.status <> 'CLOSED'"
                        + " AND (? IS NULL OR e.dept_id = ?) AND (? IS NULL OR a.cycle_id = ?)"
                        + " ORDER BY a.created_at, a.id",
                PENDING_MAPPER, reviewerEmpNo, deptId, deptId, cycleId, cycleId);
    }

    /** 审核一条待确认业绩（确认或驳回），返回受影响行数。 */
    public int review(Connection c, int id, AchievementStatus status, int reviewerEmpNo,
                      String comment) throws SQLException {
        return Jdbc.update(c,
                "UPDATE achievement a"
                        + " JOIN perf_cycle pc ON pc.id = a.cycle_id"
                        + " JOIN employee e ON e.emp_no = a.emp_no"
                        + " SET a.status = ?, a.reviewed_by = ?, a.reviewed_at = NOW(),"
                        + " a.review_comment = ?"
                        + " WHERE a.id = ? AND a.status = 'PENDING' AND a.emp_no <> ?"
                        + " AND pc.status <> 'CLOSED' AND e.status = 'ACTIVE'",
                status, reviewerEmpNo, comment, id, reviewerEmpNo);
    }

    /** 统计某员工本人处于待确认状态的业绩条数。 */
    public int countPendingOfEmp(Connection c, int empNo) throws SQLException {
        return Jdbc.count(c,
                "SELECT COUNT(*) FROM achievement WHERE emp_no = ? AND status = 'PENDING'", empNo);
    }

    /** 统计审核人当前可审核的待确认业绩条数。 */
    public int countPendingForReviewer(Connection c, int reviewerEmpNo) throws SQLException {
        return Jdbc.count(c,
                "SELECT COUNT(*) FROM achievement a"
                        + " JOIN v_employee_active e ON e.emp_no = a.emp_no"
                        + " JOIN perf_cycle pc ON pc.id = a.cycle_id"
                        + " WHERE a.status = 'PENDING' AND a.emp_no <> ? AND pc.status <> 'CLOSED'",
                reviewerEmpNo);
    }

    /** 统计某周期内仍待确认、且员工在职的业绩条数（与 HR 待确认队列同一口径，不排除任何审核人）。 */
    public int countPendingInCycle(Connection c, int cycleId) throws SQLException {
        return Jdbc.count(c,
                "SELECT COUNT(*) FROM achievement a"
                        + " JOIN v_employee_active e ON e.emp_no = a.emp_no"
                        + " WHERE a.cycle_id = ? AND a.status = 'PENDING'",
                cycleId);
    }

    /** 统计某周期内各员工已确认业绩条数，键为工号。 */
    public Map<Integer, Integer> confirmedCountByEmp(Connection c, int cycleId) throws SQLException {
        List<int[]> rows = Jdbc.list(c,
                "SELECT emp_no, COUNT(*) AS cnt FROM achievement"
                        + " WHERE cycle_id = ? AND status = 'CONFIRMED' GROUP BY emp_no",
                rs -> new int[]{rs.getInt("emp_no"), rs.getInt("cnt")},
                cycleId);
        Map<Integer, Integer> out = new LinkedHashMap<>();
        for (int[] row : rows) {
            out.put(row[0], row[1]);
        }
        return out;
    }

    /** 查询某周期内全部已确认业绩，按工号和主键排序。 */
    public List<Achievement> listConfirmedByCycle(Connection c, int cycleId) throws SQLException {
        return Jdbc.list(c,
                "SELECT id, emp_no, cycle_id, title, detail, status, reviewed_by, reviewed_at,"
                        + " review_comment, created_at"
                        + " FROM achievement WHERE cycle_id = ? AND status = 'CONFIRMED'"
                        + " ORDER BY emp_no, id",
                MAPPER, cycleId);
    }

    /** 统计某员工在某周期内的已确认业绩条数。 */
    public int countConfirmed(Connection c, int empNo, int cycleId) throws SQLException {
        return Jdbc.count(c,
                "SELECT COUNT(*) FROM achievement"
                        + " WHERE emp_no = ? AND cycle_id = ? AND status = 'CONFIRMED'",
                empNo, cycleId);
    }

    /** 批量统计多个员工在多个周期内的已确认业绩条数，每行为 {工号, 周期, 条数}。 */
    public List<int[]> confirmedCounts(Connection c, List<Integer> empNos,
                                       List<Integer> cycleIds) throws SQLException {
        if (empNos.isEmpty() || cycleIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Object> params = new ArrayList<>(empNos);
        params.addAll(cycleIds);
        return Jdbc.list(c,
                "SELECT emp_no, cycle_id, COUNT(*) AS cnt FROM achievement"
                        + " WHERE status = 'CONFIRMED'"
                        + " AND emp_no IN (" + Jdbc.marks(empNos.size()) + ")"
                        + " AND cycle_id IN (" + Jdbc.marks(cycleIds.size()) + ")"
                        + " GROUP BY emp_no, cycle_id",
                rs -> new int[]{rs.getInt("emp_no"), rs.getInt("cycle_id"), rs.getInt("cnt")},
                Jdbc.args(params));
    }
}
