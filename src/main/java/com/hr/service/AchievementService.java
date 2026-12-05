package com.hr.service;

import com.hr.dao.AchievementDao;
import com.hr.dao.PerfCycleDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.view.PendingAchievementRow;
import com.hr.model.dto.view.ReviewResult;
import com.hr.model.entity.Achievement;
import com.hr.model.entity.PerfCycle;
import com.hr.model.enums.AchievementStatus;
import com.hr.util.Checks;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业绩（R3 R7）：内容只增不改；状态只能从 PENDING 单向变为 CONFIRMED / REJECTED；
 * HR 不能审核自己的业绩；周期关闭后不能再审核。
 */
public class AchievementService {
    private final AchievementDao achievements;
    private final PerfCycleDao cycles;

    public AchievementService(AchievementDao achievements, PerfCycleDao cycles) {
        this.achievements = achievements;
        this.cycles = cycles;
    }

    /** 追加业绩，归入当前 OPEN 周期。 */
    public void submit(int empNo, String title, String detail) {
        String t = Checks.required(title, "业绩标题");
        Checks.maxLen(t, 100, "业绩标题");
        String d = Checks.required(detail, "业绩内容");
        Checks.maxLen(d, 2000, "业绩内容");
        Db.tx(c -> {
            PerfCycle open = cycles.findOpen(c).orElseThrow(() -> new BizException("当前没有开放的绩效周期，暂不能追加业绩"));
            Achievement a = new Achievement();
            a.setEmpNo(empNo);
            a.setCycleId(open.getId());
            a.setTitle(t);
            a.setDetail(d);
            achievements.insert(c, a);
            return null;
        });
    }

    public List<Achievement> listMine(int empNo) {
        return Db.read(c -> achievements.listByEmp(c, empNo));
    }

    /** 周期 id → 名称，供页面显示。 */
    public Map<Integer, String> cycleNames() {
        return Db.read(c -> {
            Map<Integer, String> m = new LinkedHashMap<>();
            for (PerfCycle p : cycles.findAll(c)) {
                m.put(p.getId(), p.getName());
            }
            return m;
        });
    }

    public List<PerfCycle> cycles() {
        return Db.read(cycles::findAll);
    }

    public PerfCycle openCycle() {
        return Db.read(c -> cycles.findOpen(c).orElse(null));
    }

    public List<PendingAchievementRow> pendingQueue(LoginUser hr, Integer deptId, Integer cycleId) {
        requireHr(hr);
        return Db.read(c -> achievements.listPending(c, hr.getEmpNo(), deptId, cycleId));
    }

    /**
     * 批量确认或驳回：每条都是带条件的 UPDATE，不满足条件（已处理、本人、周期已关闭、员工已离职）的自然跳过。
     */
    public ReviewResult review(List<Integer> ids, boolean approve, String comment, LoginUser hr) {
        requireHr(hr);
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请至少勾选一条业绩");
        }
        String note = comment == null || comment.isBlank() ? null : comment.strip();
        if (!approve && note == null) {
            throw new BizException("驳回时必须填写理由");
        }
        Checks.maxLen(note, 200, "审核意见");
        AchievementStatus to = approve ? AchievementStatus.CONFIRMED : AchievementStatus.REJECTED;
        int ok = Db.tx(c -> {
            int n = 0;
            for (Integer id : ids) {
                n += achievements.review(c, id, to, hr.getEmpNo(), note);
            }
            return n;
        });
        return new ReviewResult(ok, ids.size() - ok);
    }

    public int countMinePending(int empNo) {
        return Db.read(c -> achievements.countPendingOfEmp(c, empNo));
    }

    public int countPendingForReviewer(LoginUser hr) {
        return Db.read(c -> achievements.countPendingForReviewer(c, hr.getEmpNo()));
    }

    private static void requireHr(LoginUser u) {
        if (u == null || !u.isHr()) {
            throw new ForbiddenException();
        }
    }
}
