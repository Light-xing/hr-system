package com.hr.service.rule;

import com.hr.model.dto.view.VestingEvent;
import com.hr.model.entity.StockGrant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 股票归属：每笔授予在第 1～N 个周年日各归属 1/N（向下取整，余数并入最后一期）；
 * 周年日为 2 月 29 日时顺延到 2 月 28 日（LocalDate.plusYears 的默认行为）；离职后未归属部分作废。
 */
public final class VestingCalculator {
    public static final String VESTED = "VESTED";
    public static final String PENDING = "PENDING";
    public static final String FORFEITED = "FORFEITED";

    private VestingCalculator() {
    }

    /**
     * @param today   用于判断是否已归属
     * @param lastDay 最后工作日；在职员工传 null
     */
    public static List<VestingEvent> schedule(StockGrant g, LocalDate today, LocalDate lastDay) {
        int years = g.getVestYears() <= 0 ? 4 : g.getVestYears();
        int per = g.getShares() / years;
        int remainder = g.getShares() - per * years;
        List<VestingEvent> out = new ArrayList<>();
        for (int i = 1; i <= years; i++) {
            LocalDate d = g.getGrantDate().plusYears(i);
            int shares = per + (i == years ? remainder : 0);
            String status;
            if (lastDay != null && d.isAfter(lastDay)) {
                status = FORFEITED;
            } else if (!d.isAfter(today)) {
                status = VESTED;
            } else {
                status = PENDING;
            }
            out.add(new VestingEvent(g.getId(), g.getGrantDate(), i, d, shares, status, null));
        }
        return out;
    }

    /** 某一年内归属（含当年尚未到期、但不会作废）的股数。 */
    public static int vestedSharesIn(StockGrant g, int year, LocalDate lastDay) {
        int sum = 0;
        for (VestingEvent e : schedule(g, LocalDate.MAX, lastDay)) {
            if (e.getVestDate().getYear() == year && !FORFEITED.equals(e.getStatus())) {
                sum += e.getShares();
            }
        }
        return sum;
    }
}
