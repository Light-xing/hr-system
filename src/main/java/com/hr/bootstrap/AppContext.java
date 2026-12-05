package com.hr.bootstrap;

import com.hr.dao.AchievementDao;
import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.GradeConfigDao;
import com.hr.dao.JobLevelDao;
import com.hr.dao.MeritMatrixDao;
import com.hr.dao.PerfCycleDao;
import com.hr.dao.PerfRatingDao;
import com.hr.dao.ResignationDao;
import com.hr.dao.SalaryBudgetDao;
import com.hr.dao.SalaryChangeDao;
import com.hr.dao.SalaryDao;
import com.hr.dao.SpecialRewardDao;
import com.hr.dao.StockGrantDao;
import com.hr.dao.SysConfigDao;
import com.hr.dao.TimelineDao;
import com.hr.dao.UserAccountDao;
import com.hr.dao.WorkHistoryDao;
import com.hr.dao.support.Db;
import com.hr.service.AccountAdminService;
import com.hr.service.AchievementService;
import com.hr.service.AnalyticsService;
import com.hr.service.AuthService;
import com.hr.service.ConfigService;
import com.hr.service.PackageService;
import com.hr.service.PdfService;
import com.hr.service.PerfService;
import com.hr.service.ProfileService;
import com.hr.service.RewardService;
import com.hr.service.SalaryService;
import com.hr.service.SeveranceService;
import com.hr.service.TimelineService;
import jakarta.servlet.ServletContext;
import javax.sql.DataSource;

/**
 * 组合根：手工创建 18 个 DAO 与 13 个 Service 并完成组装。所有依赖关系集中在这里，不使用框架。
 */
public final class AppContext {
    public static final String ATTR = "app";

    public final ConfigService config;
    public final AuthService auth;
    public final AccountAdminService accounts;
    public final ProfileService profile;
    public final AchievementService achievements;
    public final PackageService packages;
    public final SalaryService salary;
    public final PerfService perf;
    public final RewardService rewards;
    public final TimelineService timeline;
    public final AnalyticsService analytics;
    public final SeveranceService severance;
    public final PdfService pdf;

    public AppContext(DataSource ds) {
        Db.init(ds);

        DepartmentDao departmentDao = new DepartmentDao();
        EmployeeDao employeeDao = new EmployeeDao();
        UserAccountDao userAccountDao = new UserAccountDao();
        WorkHistoryDao workHistoryDao = new WorkHistoryDao();
        SalaryDao salaryDao = new SalaryDao();
        SalaryChangeDao salaryChangeDao = new SalaryChangeDao();
        SalaryBudgetDao salaryBudgetDao = new SalaryBudgetDao();
        PerfCycleDao perfCycleDao = new PerfCycleDao();
        AchievementDao achievementDao = new AchievementDao();
        PerfRatingDao perfRatingDao = new PerfRatingDao();
        GradeConfigDao gradeConfigDao = new GradeConfigDao();
        JobLevelDao jobLevelDao = new JobLevelDao();
        MeritMatrixDao meritMatrixDao = new MeritMatrixDao();
        SpecialRewardDao specialRewardDao = new SpecialRewardDao();
        StockGrantDao stockGrantDao = new StockGrantDao();
        ResignationDao resignationDao = new ResignationDao();
        SysConfigDao sysConfigDao = new SysConfigDao();
        TimelineDao timelineDao = new TimelineDao();

        config = new ConfigService(sysConfigDao);
        auth = new AuthService(userAccountDao, employeeDao, departmentDao);
        accounts = new AccountAdminService(employeeDao, userAccountDao, salaryDao, salaryChangeDao, jobLevelDao,
                departmentDao);
        profile = new ProfileService(employeeDao, workHistoryDao, departmentDao, jobLevelDao);
        achievements = new AchievementService(achievementDao, perfCycleDao);
        packages = new PackageService(salaryDao, salaryChangeDao, specialRewardDao, stockGrantDao, employeeDao, config);
        salary = new SalaryService(employeeDao, salaryDao, salaryChangeDao, jobLevelDao, meritMatrixDao,
                gradeConfigDao, perfCycleDao, perfRatingDao, salaryBudgetDao, achievementDao, departmentDao, packages,
                config);
        perf = new PerfService(perfCycleDao, perfRatingDao, achievementDao, gradeConfigDao, salaryDao,
                specialRewardDao, employeeDao, departmentDao, config);
        rewards = new RewardService(specialRewardDao, stockGrantDao, employeeDao, config);
        timeline = new TimelineService(timelineDao, employeeDao);
        analytics = new AnalyticsService(employeeDao, departmentDao, salaryDao, salaryChangeDao, perfCycleDao,
                perfRatingDao, achievementDao, gradeConfigDao, specialRewardDao, stockGrantDao, config);
        severance = new SeveranceService(employeeDao, userAccountDao, salaryChangeDao, specialRewardDao,
                resignationDao, profile, config);
        pdf = new PdfService(employeeDao, workHistoryDao, departmentDao, jobLevelDao, resignationDao, achievementDao,
                perfCycleDao, perfRatingDao, salaryDao, salaryChangeDao, specialRewardDao, stockGrantDao, config);
    }

    public static AppContext of(ServletContext sc) {
        return (AppContext) sc.getAttribute(ATTR);
    }
}
