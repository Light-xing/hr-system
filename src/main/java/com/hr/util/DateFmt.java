package com.hr.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;

/** 日期格式：中文长日期供 PDF 使用，“yyyy-MM-dd HH:mm”供页面使用，另有司龄文字。 */
public final class DateFmt {
    private static final DateTimeFormatter CN = DateTimeFormatter.ofPattern("yyyy年M月d日");
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DateFmt() {
    }

    /** 2026年9月30日 */
    public static String cn(LocalDate d) {
        return d == null ? "" : CN.format(d);
    }

    /** 2026-09-30 */
    public static String iso(LocalDate d) {
        return d == null ? "" : d.toString();
    }

    /** 2026-09-30 14:05 */
    public static String dateTime(LocalDateTime t) {
        return t == null ? "" : DT.format(t);
    }

    /** 司龄文字，例如“3 年 8 个月”“5 个月”“12 天”。 */
    public static String tenure(LocalDate hire, LocalDate today) {
        if (hire == null || today == null || today.isBefore(hire)) {
            return "";
        }
        Period p = Period.between(hire, today);
        if (p.getYears() > 0) {
            return p.getMonths() > 0 ? p.getYears() + " 年 " + p.getMonths() + " 个月" : p.getYears() + " 年";
        }
        if (p.getMonths() > 0) {
            return p.getMonths() + " 个月";
        }
        return p.getDays() + " 天";
    }
}
