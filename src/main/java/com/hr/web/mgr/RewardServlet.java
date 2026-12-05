package com.hr.web.mgr;

import com.hr.exception.BizException;
import com.hr.model.dto.CashRewardCmd;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.StockGrantCmd;
import com.hr.model.dto.view.EmployeeRow;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * /mgr/rewards：特别奖励中心（R6 F3），包含奖金草稿确认/作废、现金奖励、股票授予与发放记录。
 * 仅管理者可访问，由 AuthFilter 把关。
 */
@WebServlet("/mgr/rewards")
public class RewardServlet extends BaseServlet {

    /** 渲染奖励中心，并按来源周期、员工过滤草稿与记录。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        Integer cycleId = Params.filterInt(req, "cycleId");
        Integer empNo = Params.filterInt(req, "empNo");
        List<EmployeeRow> employees = app().profile.listActive(null, null).stream()
                .filter(row -> row.getEmpNo() != me.getEmpNo()).toList();
        req.setAttribute("drafts", app().rewards.drafts(cycleId));
        req.setAttribute("history", app().rewards.history(empNo));
        req.setAttribute("employees", employees);
        req.setAttribute("cycles", app().perf.cycles());
        req.setAttribute("stockPrice", app().rewards.stockPrice());
        req.setAttribute("selectedEmpNo", empNo);
        req.setAttribute("cycleId", cycleId);
        req.setAttribute("today", LocalDate.now());
        render(req, resp, "mgr/rewards");
    }

    /** 按隐藏字段 action 分派确认、作废、现金奖励和股票授予，成功后 PRG 回本页。 */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        String action = Params.str(req, "action");
        if (action == null) {
            throw new BizException("未知操作");
        }
        switch (action) {
            case "confirm" -> {
                int id = Params.requiredInt(req, "id", "编号");
                BigDecimal amount = Params.optionalDecimal(req, "amount", "金额");
                app().rewards.confirmDraft(id, amount, me);
                success(req, "已确认发放");
            }
            case "cancel" -> {
                int id = Params.requiredInt(req, "id", "编号");
                app().rewards.cancelDraft(id, me);
                success(req, "已作废");
            }
            case "cash" -> {
                CashRewardCmd cmd = new CashRewardCmd();
                cmd.setEmpNo(Params.requiredInt(req, "empNo", "员工"));
                cmd.setAmount(Params.decimal(req, "amount", "金额"));
                cmd.setReason(Params.requiredText(req, "reason", "奖励理由", 200));
                app().rewards.grantCash(cmd, me);
                success(req, "已发放特别奖励");
            }
            case "stock" -> {
                StockGrantCmd cmd = new StockGrantCmd();
                cmd.setEmpNo(Params.requiredInt(req, "empNo", "员工"));
                cmd.setShares(Params.requiredInt(req, "shares", "股数"));
                cmd.setPricePerShare(Params.optionalDecimal(req, "pricePerShare", "授予价"));
                cmd.setGrantDate(Params.optionalDate(req, "grantDate", "授予日"));
                cmd.setReason(Params.requiredText(req, "reason", "授予理由", 200));
                app().rewards.grantStock(cmd, me);
                success(req, "已授予股票");
            }
            default -> throw new BizException("未知操作");
        }
        Integer backEmpNo = Params.filterInt(req, "back_empNo");
        redirect(req, resp, "/mgr/rewards" + (backEmpNo == null ? "" : "?empNo=" + backEmpNo));
    }
}
