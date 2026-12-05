package com.hr.service.rule;

import com.hr.model.dto.view.Badge;
import com.hr.model.dto.view.TimelineEvent;
import com.hr.model.enums.TimelineKind;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** 司龄勋章（满 1 年“一年香”、满 3 年“三年醇”、满 5 年“五年陈”）与司龄周年事件。 */
public final class TenureCalculator {
    private static final int[] YEARS = {1, 3, 5};
    private static final String[] NAMES = {"一年香", "三年醇", "五年陈"};

    private TenureCalculator() {
    }

    public static List<Badge> badges(LocalDate hire, LocalDate today) {
        List<Badge> out = new ArrayList<>();
        for (int i = 0; i < YEARS.length; i++) {
            LocalDate d = hire.plusYears(YEARS[i]);
            boolean lit = !today.isBefore(d);
            long left = lit ? 0 : ChronoUnit.DAYS.between(today, d);
            out.add(new Badge("year" + YEARS[i], NAMES[i], YEARS[i], lit, d, left));
        }
        return out;
    }

    /** 入职以来每个已到达的周年日各一个事件。 */
    public static List<TimelineEvent> anniversaries(LocalDate hire, LocalDate today) {
        List<TimelineEvent> out = new ArrayList<>();
        for (int n = 1; ; n++) {
            LocalDate d = hire.plusYears(n);
            if (d.isAfter(today)) {
                break;
            }
            out.add(new TimelineEvent(d, TimelineKind.ANNIV, "司龄 " + n + " 周年", null));
        }
        return out;
    }
}
