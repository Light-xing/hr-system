package com.hr.web.mgr;

import com.hr.exception.BizException;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.RateCmd;
import com.hr.model.dto.RatingItem;
import com.hr.model.enums.CycleStatus;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Collections;

/**
 * /mgr/perf/calibrate：绩效周期管理、定档与强制分布校准（F2）。
 * GET 渲染校准页；POST 按隐藏字段 action 分派定档、周期流转、新建周期与奖金草稿生成。
 */
@WebServlet("/mgr/perf/calibrate")
public class CalibrateServlet extends BaseServlet {
    private static final String GRADE_PREFIX = "grade_";

    /** 读取周期与部门的筛选条件，渲染校准页（未指定周期时由服务层挑默认周期）。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer cycleId = Params.filterInt(req, "cycleId");
        Integer deptId = Params.filterInt(req, "deptId");
        req.setAttribute("cal", app().perf.calibration(cycleId, deptId, me(req)));
        render(req, resp, "mgr/calibrate");
    }

    /** 按隐藏字段 action 分派四种写操作，未知 action 统一报错。 */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        String action = Params.str(req, "action");
        if (action == null) {
            throw new BizException("未知操作");
        }
        switch (action) {
            case "rate" -> rate(req, resp, me);
            case "move" -> move(req, resp, me);
            case "newCycle" -> newCycle(req, resp, me);
            case "bonusDrafts" -> bonusDrafts(req, resp, me);
            default -> throw new BizException("未知操作");
        }
    }

    /** 批量保存定档：收集 grade_&lt;工号&gt; 参数，成功后回到当前周期与部门。 */
    private void rate(HttpServletRequest req, HttpServletResponse resp, LoginUser me) throws IOException {
        int cycleId = Params.requiredInt(req, "cycleId", "周期");
        RateCmd cmd = new RateCmd();
        cmd.setCycleId(cycleId);
        cmd.setScopeDeptId(Params.filterInt(req, "deptId"));
        for (String name : Collections.list(req.getParameterNames())) {
            if (!name.startsWith(GRADE_PREFIX)) {
                continue;
            }
            String grade = Params.str(req, name);
            if (grade == null) {
                continue;
            }
            try {
                cmd.getItems().add(new RatingItem(Integer.parseInt(name.substring(GRADE_PREFIX.length())), grade));
            } catch (NumberFormatException ignore) {
                // 不是 grade_<工号> 形式的参数，忽略
            }
        }
        cmd.setNote(Params.text(req, "note", "校准说明", 300));
        int n = app().perf.rate(cmd, me);
        success(req, "已保存 " + n + " 条定档");
        back(req, resp, cycleId);
    }

    /** 周期状态流转（开始校准或关闭周期），页面在有风险提示时带上确认标记 confirm=1。 */
    private void move(HttpServletRequest req, HttpServletResponse resp, LoginUser me) throws IOException {
        int cycleId = Params.requiredInt(req, "cycleId", "周期");
        CycleStatus to = Params.enumOf(req, "to", CycleStatus.class, "目标状态");
        boolean confirmed = Params.bool(req, "confirm");
        app().perf.moveCycle(cycleId, to, confirmed, me);
        success(req, "周期已切换为" + to.getLabel());
        back(req, resp, cycleId);
    }

    /** 新建周期，成功后回到默认周期，不带 cycleId。 */
    private void newCycle(HttpServletRequest req, HttpServletResponse resp, LoginUser me) throws IOException {
        String name = Params.requiredText(req, "name", "周期名称", 10);
        LocalDate start = Params.date(req, "startDate", "开始日期");
        LocalDate end = Params.date(req, "endDate", "结束日期");
        app().perf.createCycle(name, start, end, me);
        success(req, "已新建周期 " + name);
        redirect(req, resp, "/mgr/perf/calibrate");
    }

    /** 为已关闭周期生成奖金草稿；重复点击不会产生新记录。 */
    private void bonusDrafts(HttpServletRequest req, HttpServletResponse resp, LoginUser me) throws IOException {
        int cycleId = Params.requiredInt(req, "cycleId", "周期");
        int n = app().perf.generateBonusDrafts(cycleId, me);
        if (n > 0) {
            success(req, "已生成 " + n + " 条奖金草稿");
        } else {
            info(req, "没有新增草稿（已生成过）");
        }
        back(req, resp, cycleId);
    }

    /** 回到校准页，保留周期与部门筛选条件。 */
    private void back(HttpServletRequest req, HttpServletResponse resp, int cycleId) throws IOException {
        Integer deptId = Params.filterInt(req, "deptId");
        String path = "/mgr/perf/calibrate?cycleId=" + cycleId;
        if (deptId != null) {
            path += "&deptId=" + deptId;
        }
        redirect(req, resp, path);
    }
}
