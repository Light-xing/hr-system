package com.hr.service;

import com.hr.dao.EmployeeDao;
import com.hr.dao.TimelineDao;
import com.hr.dao.support.Db;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.view.Badge;
import com.hr.model.dto.view.TimelineEvent;
import com.hr.model.entity.Employee;
import com.hr.service.rule.TenureCalculator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 司龄勋章与成长时间轴（F4）。隐私规则：只显示已关闭周期的绩效；调薪只显示涨幅百分比，不显示金额。
 * 管理者查看他人时间轴时内容相同（只读），且对象必须在职。
 */
public class TimelineService {
    private final TimelineDao timeline;
    private final EmployeeDao employees;

    public TimelineService(TimelineDao timeline, EmployeeDao employees) {
        this.timeline = timeline;
        this.employees = employees;
    }

    public Employee subject(int empNo) {
        return Db.read(c -> employees.findActive(c, empNo))
                .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
    }

    /** SQL 取出五类事件，再合并 Java 计算的司龄周年事件，按日期倒序排列。 */
    public List<TimelineEvent> timeline(int empNo) {
        LocalDate today = LocalDate.now();
        return Db.read(c -> {
            Employee e = employees.findActive(c, empNo)
                    .orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            List<TimelineEvent> all = new ArrayList<>(timeline.events(c, empNo));
            all.addAll(TenureCalculator.anniversaries(e.getHireDate(), today));
            all.sort(Comparator.comparing(TimelineEvent::getDate).reversed());
            return all;
        });
    }

    public List<Badge> badges(int empNo) {
        Employee e = subject(empNo);
        return TenureCalculator.badges(e.getHireDate(), LocalDate.now());
    }
}
