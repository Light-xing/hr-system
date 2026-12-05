package com.hr.service;

import com.hr.dao.EmployeeDao;
import com.hr.dao.SpecialRewardDao;
import com.hr.dao.StockGrantDao;
import com.hr.dao.support.Db;
import com.hr.exception.BizException;
import com.hr.exception.ForbiddenException;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.CashRewardCmd;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.StockGrantCmd;
import com.hr.model.dto.view.RewardRow;
import com.hr.model.entity.Employee;
import com.hr.model.entity.SpecialReward;
import com.hr.model.entity.StockGrant;
import com.hr.model.enums.RewardStatus;
import com.hr.model.enums.RewardType;
import com.hr.util.Checks;
import com.hr.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 特别奖励（R6，含 F3 的股票授予）：领取人须在职且不是本人；金额 &gt; 0；理由必填。
 * 草稿只能单向变为 GRANTED 或 CANCELLED。
 */
public class RewardService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("10000000");
    private static final int HISTORY_LIMIT = 200;

    private final SpecialRewardDao rewards;
    private final StockGrantDao grants;
    private final EmployeeDao employees;
    private final ConfigService config;

    public RewardService(SpecialRewardDao rewards, StockGrantDao grants, EmployeeDao employees,
                         ConfigService config) {
        this.rewards = rewards;
        this.grants = grants;
        this.employees = employees;
        this.config = config;
    }

    public List<RewardRow> drafts(Integer cycleId) {
        return Db.read(c -> rewards.listDrafts(c, cycleId));
    }

    public List<RewardRow> history(Integer empNo) {
        return Db.read(c -> rewards.listHistory(c, empNo, HISTORY_LIMIT));
    }

    public int countDrafts() {
        return Db.read(rewards::countDrafts);
    }

    public BigDecimal stockPrice() {
        return config.stockPrice();
    }

    /** 确认草稿，可修改金额；suggested_amount 保留原建议额以便审计。 */
    public void confirmDraft(int id, BigDecimal amount, LoginUser mgr) {
        requireManager(mgr);
        Db.tx(c -> {
            SpecialReward r = rewards.lock(c, id).orElseThrow(() -> new NotFoundException("奖励不存在"));
            if (r.getStatus() != RewardStatus.DRAFT) {
                throw new BizException("该草稿已处理");
            }
            if (r.getEmpNo() == mgr.getEmpNo()) {
                throw new BizException("不能给自己发奖");
            }
            employees.lockActive(c, r.getEmpNo()).orElseThrow(() -> new BizException("员工已离职，草稿不能确认"));
            BigDecimal amt = Money.of(amount == null ? r.getAmount() : amount);
            checkAmount(amt);
            if (rewards.confirmDraft(c, id, amt, mgr.getEmpNo()) == 0) {
                throw new BizException("该草稿已处理");
            }
            return null;
        });
    }

    public void cancelDraft(int id, LoginUser mgr) {
        requireManager(mgr);
        Db.tx(c -> {
            if (rewards.cancel(c, id) == 0) {
                throw new BizException("该草稿已处理");
            }
            return null;
        });
    }

    /** 手工发放现金特别奖励。 */
    public void grantCash(CashRewardCmd cmd, LoginUser mgr) {
        requireManager(mgr);
        notSelf(cmd.getEmpNo(), mgr);
        BigDecimal amt = Money.of(cmd.getAmount());
        checkAmount(amt);
        String reason = Checks.required(cmd.getReason(), "奖励理由");
        Checks.maxLen(reason, 200, "奖励理由");
        Db.tx(c -> {
            employees.lockActive(c, cmd.getEmpNo()).orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            SpecialReward r = new SpecialReward();
            r.setEmpNo(cmd.getEmpNo());
            r.setType(RewardType.CASH);
            r.setAmount(amt);
            r.setStatus(RewardStatus.GRANTED);
            r.setReason(reason);
            r.setCreatedBy(mgr.getEmpNo());
            r.setGrantedBy(mgr.getEmpNo());
            r.setGrantedAt(LocalDateTime.now());
            rewards.insert(c, r);
            return null;
        });
    }

    /** 股票授予：同一事务里先写奖励（金额 = 股数 × 授予价），再写授予明细。 */
    public void grantStock(StockGrantCmd cmd, LoginUser mgr) {
        requireManager(mgr);
        notSelf(cmd.getEmpNo(), mgr);
        if (cmd.getShares() <= 0 || cmd.getShares() > 1_000_000) {
            throw new BizException("授予股数须在 1～1,000,000 之间");
        }
        BigDecimal price = Money.of(cmd.getPricePerShare() == null ? config.stockPrice() : cmd.getPricePerShare());
        if (price.signum() <= 0) {
            throw new BizException("授予价须大于 0");
        }
        LocalDate grantDate = cmd.getGrantDate() == null ? LocalDate.now() : cmd.getGrantDate();
        if (grantDate.isAfter(LocalDate.now())) {
            throw new BizException("授予日不能晚于今天");
        }
        BigDecimal amount = Money.mul(BigDecimal.valueOf(cmd.getShares()), price);
        checkAmount(amount);
        String reason = Checks.required(cmd.getReason(), "授予理由");
        Checks.maxLen(reason, 200, "授予理由");
        int vestYears = config.vestYears();
        Db.tx(c -> {
            Employee target = employees.lockActive(c, cmd.getEmpNo())
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            if (grantDate.isBefore(target.getHireDate())) {
                // 授予日早于入职日会让“已归属”股数凭空计入入职前的年份
                throw new BizException("授予日不能早于员工入职日期（" + target.getHireDate() + "）");
            }
            SpecialReward r = new SpecialReward();
            r.setEmpNo(cmd.getEmpNo());
            r.setType(RewardType.STOCK);
            r.setAmount(amount);
            r.setStatus(RewardStatus.GRANTED);
            r.setReason(reason);
            r.setCreatedBy(mgr.getEmpNo());
            r.setGrantedBy(mgr.getEmpNo());
            r.setGrantedAt(LocalDateTime.now());
            int rewardId = rewards.insert(c, r);
            StockGrant g = new StockGrant();
            g.setRewardId(rewardId);
            g.setGrantDate(grantDate);
            g.setShares(cmd.getShares());
            g.setPricePerShare(price);
            g.setVestYears(vestYears);
            grants.insert(c, g);
            return null;
        });
    }

    private static void checkAmount(BigDecimal amt) {
        if (amt.signum() <= 0) {
            throw new BizException("金额须大于 0");
        }
        if (amt.compareTo(MAX_AMOUNT) >= 0) {
            throw new BizException("金额过大");
        }
    }

    private static void notSelf(int empNo, LoginUser mgr) {
        if (empNo == mgr.getEmpNo()) {
            throw new BizException("不能给自己发奖");
        }
    }

    private static void requireManager(LoginUser u) {
        if (u == null || !u.isManager()) {
            throw new ForbiddenException();
        }
    }
}
