package com.hr.service;

import com.hr.dao.AchievementDao;
import com.hr.dao.DepartmentDao;
import com.hr.dao.EmployeeDao;
import com.hr.dao.JobLevelDao;
import com.hr.dao.PerfCycleDao;
import com.hr.dao.PerfRatingDao;
import com.hr.dao.ResignationDao;
import com.hr.dao.SalaryChangeDao;
import com.hr.dao.SalaryDao;
import com.hr.dao.SpecialRewardDao;
import com.hr.dao.StockGrantDao;
import com.hr.dao.WorkHistoryDao;
import com.hr.dao.support.Db;
import com.hr.exception.NotFoundException;
import com.hr.model.dto.view.PdfFile;
import com.hr.model.dto.view.RatingHistoryRow;
import com.hr.model.entity.Achievement;
import com.hr.model.entity.Department;
import com.hr.model.entity.Employee;
import com.hr.model.entity.JobLevel;
import com.hr.model.entity.PerfCycle;
import com.hr.model.entity.Resignation;
import com.hr.model.entity.Salary;
import com.hr.model.entity.SalaryChange;
import com.hr.model.entity.SpecialReward;
import com.hr.model.entity.StockGrant;
import com.hr.model.entity.WorkHistory;
import com.hr.model.enums.ChangeType;
import com.hr.util.DateFmt;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PDF 生成（R5 + F5）：每次请求现场生成，不在服务端落盘。
 * 简历默认导出个人信息表的全部内容（A3），可按 sections 去掉部分；离职证明不含补偿金额、离职原因和任何评价。
 * 中文字体从类路径 /fonts/simhei.ttf 读取（服务端私有资源，不对外暴露）。
 */
public class PdfService {
    public static final String S_HISTORY = "history";
    public static final String S_ACHIEVEMENTS = "achievements";
    public static final String S_SALARY = "salary";
    public static final String S_PERF = "perf";
    public static final String S_REWARDS = "rewards";
    public static final Set<String> ALL_SECTIONS = Collections.unmodifiableSet(new LinkedHashSet<>(
            List.of(S_HISTORY, S_ACHIEVEMENTS, S_SALARY, S_PERF, S_REWARDS)));

    private static final Color HEAD_BG = new Color(0xF1, 0xF3, 0xF5);
    private static final Color LINE = new Color(0xDE, 0xE2, 0xE6);
    private static volatile BaseFont baseFont;

    private final EmployeeDao employees;
    private final WorkHistoryDao histories;
    private final DepartmentDao departments;
    private final JobLevelDao levels;
    private final ResignationDao resignations;
    private final AchievementDao achievements;
    private final PerfCycleDao cycles;
    private final PerfRatingDao ratings;
    private final SalaryDao salaries;
    private final SalaryChangeDao changes;
    private final SpecialRewardDao rewards;
    private final StockGrantDao grants;
    private final ConfigService config;

    public PdfService(EmployeeDao employees, WorkHistoryDao histories, DepartmentDao departments, JobLevelDao levels,
                      ResignationDao resignations, AchievementDao achievements, PerfCycleDao cycles,
                      PerfRatingDao ratings, SalaryDao salaries, SalaryChangeDao changes, SpecialRewardDao rewards,
                      StockGrantDao grants, ConfigService config) {
        this.employees = employees;
        this.histories = histories;
        this.departments = departments;
        this.levels = levels;
        this.resignations = resignations;
        this.achievements = achievements;
        this.cycles = cycles;
        this.ratings = ratings;
        this.salaries = salaries;
        this.changes = changes;
        this.rewards = rewards;
        this.grants = grants;
        this.config = config;
    }

    // ------------------------------------------------------------------ 简历

    /**
     * 本人简历；empNo 由调用方从 session 取。sections 为 null 时导出全部（A3：默认导出全量信息）；
     * 为空集合时只导出基本信息与任职信息。
     */
    public PdfFile resume(int empNo, Set<String> sections) {
        Set<String> sec = sections == null ? ALL_SECTIONS : sections;
        ResumeData d = Db.read(c -> {
            ResumeData x = new ResumeData();
            x.emp = employees.findActive(c, empNo).orElseThrow(() -> new NotFoundException("员工不存在或已离职"));
            x.dept = departments.findById(c, x.emp.getDeptId()).map(Department::getName).orElse("");
            x.level = levels.find(c, x.emp.getLevelCode()).orElse(null);
            x.history = histories.listByEmp(c, empNo);
            x.achievements = achievements.listByEmp(c, empNo);
            for (PerfCycle p : cycles.findAll(c)) {
                x.cycleNames.put(p.getId(), p.getName());
            }
            x.salary = salaries.find(c, empNo).orElse(null);
            x.changes = changes.listByEmp(c, empNo);
            x.ratings = ratings.recentClosed(c, empNo, 20);
            x.rewards = rewards.listGrantedByEmp(c, empNo);
            for (StockGrant g : grants.listByEmp(c, empNo)) {
                x.stockByReward.put(g.getRewardId(), g);
            }
            return x;
        });
        return new PdfFile("简历-" + d.emp.getName() + ".pdf", render((doc, pw) -> writeResume(doc, pw, d, sec)));
    }

    private static final class ResumeData {
        Employee emp;
        String dept;
        JobLevel level;
        List<WorkHistory> history;
        List<Achievement> achievements;
        Map<Integer, String> cycleNames = new HashMap<>();
        Salary salary;
        List<SalaryChange> changes;
        List<RatingHistoryRow> ratings;
        List<SpecialReward> rewards;
        Map<Integer, StockGrant> stockByReward = new HashMap<>();
    }

    private void writeResume(Document doc, PdfWriter pw, ResumeData d, Set<String> sec) throws DocumentException {
        Employee e = d.emp;
        Paragraph title = new Paragraph("个人简历", font(20, Font.BOLD));
        title.setAlignment(Element.ALIGN_CENTER);
        doc.add(title);
        Paragraph sub = new Paragraph(nz(e.getName()) + " · " + d.dept + " · " + nz(e.getPosition()), font(11, Font.NORMAL));
        sub.setAlignment(Element.ALIGN_CENTER);
        sub.setSpacingAfter(12);
        doc.add(sub);

        section(doc, pw, "基本信息");
        PdfPTable t = kv(4);
        kvRow(t, "姓名", e.getName(), "工号", String.valueOf(e.getEmpNo()));
        kvRow(t, "性别", e.getGender() == null ? "" : e.getGender().getLabel(), "出生日期", DateFmt.iso(e.getBirthDate()));
        kvRow(t, "籍贯", e.getNativePlace(), "最高学历", e.getEducation() == null ? "" : e.getEducation().getLabel());
        kvRow(t, "毕业院校", e.getSchool(), "专业", e.getMajor());
        kvRow(t, "手机", e.getPhone(), "邮箱", e.getEmail());
        kvRow(t, "紧急联系人", e.getEmergencyContact(), "紧急联系电话", e.getEmergencyPhone());
        kvRow(t, "住址", e.getAddress(), "", "");
        doc.add(t);

        section(doc, pw, "任职信息");
        PdfPTable o = kv(4);
        kvRow(o, "部门", d.dept, "岗位", e.getPosition());
        kvRow(o, "职级", d.level == null ? e.getLevelCode() : d.level.getCode() + " " + d.level.getTitle(),
                "入职日期", DateFmt.iso(e.getHireDate()));
        kvRow(o, "司龄", DateFmt.tenure(e.getHireDate(), LocalDate.now()), "", "");
        doc.add(o);

        if (e.getSelfIntro() != null && !e.getSelfIntro().isBlank()) {
            section(doc, pw, "自我介绍");
            doc.add(new Paragraph(e.getSelfIntro(), font(10.5f, Font.NORMAL)));
        }

        if (sec.contains(S_HISTORY)) {
            section(doc, pw, "曾经就职经历");
            PdfPTable h = grid(new float[]{2.2f, 3f, 2.2f, 4f}, "起止时间", "公司", "职位", "工作描述");
            for (WorkHistory w : d.history) {
                cells(h, w.getStartDate() + " ～ " + w.getEndDate(), w.getCompany(), w.getPosition(), w.getDescription());
            }
            addOrEmpty(doc, h, d.history.isEmpty());
        }
        if (sec.contains(S_ACHIEVEMENTS)) {
            section(doc, pw, "业绩记录");
            PdfPTable a = grid(new float[]{1.4f, 3f, 5f, 1.4f}, "周期", "标题", "内容", "状态");
            for (Achievement x : d.achievements) {
                cells(a, d.cycleNames.getOrDefault(x.getCycleId(), ""), x.getTitle(), x.getDetail(),
                        x.getStatus() == null ? "" : x.getStatus().getLabel());
            }
            addOrEmpty(doc, a, d.achievements.isEmpty());
        }
        if (sec.contains(S_SALARY)) {
            section(doc, pw, "薪酬");
            if (d.salary != null) {
                PdfPTable s = kv(4);
                kvRow(s, "当前月薪", yuan(d.salary.getBaseMonthly()), "月补贴", yuan(d.salary.getAllowance()));
                kvRow(s, "N 薪", d.salary.getMonthsPerYear().stripTrailingZeros().toPlainString(),
                        "年度现金", yuan(d.salary.getAnnualCash()));
                doc.add(s);
            }
            PdfPTable sc = grid(new float[]{2f, 2f, 3.2f, 2f, 1.6f}, "生效日", "类型", "月薪", "职级", "涨幅");
            List<SalaryChange> list = new ArrayList<>(d.changes);
            Collections.reverse(list);
            for (SalaryChange x : list) {
                String base = x.getOldBase() == null || x.getChangeType() == ChangeType.PAY_ITEMS
                        ? yuan(x.getNewBase()) : yuan(x.getOldBase()) + " → " + yuan(x.getNewBase());
                String lv = x.getOldLevel() == null || x.getOldLevel().equals(x.getNewLevel()) ? x.getNewLevel()
                        : x.getOldLevel() + " → " + x.getNewLevel();
                cells(sc, DateFmt.iso(x.getEffectiveDate()), x.getChangeType().getLabel(), base, lv, pct(x.getRaisePct()));
            }
            addOrEmpty(doc, sc, list.isEmpty());
        }
        if (sec.contains(S_PERF)) {
            section(doc, pw, "绩效");
            // 不含校准说明：那是管理者校准强制分布时的内部说明，员工只能看到自己的等级与含义
            PdfPTable p = grid(new float[]{2f, 1.4f, 3f}, "周期", "等级", "含义");
            for (RatingHistoryRow r : d.ratings) {
                cells(p, r.getCycleName(), r.getGrade(), r.getGradeLabel());
            }
            addOrEmpty(doc, p, d.ratings.isEmpty());
        }
        if (sec.contains(S_REWARDS)) {
            section(doc, pw, "奖励");
            PdfPTable r = grid(new float[]{2f, 2f, 2.6f, 5f}, "发放日", "类型", "金额 / 股数", "理由");
            for (SpecialReward x : d.rewards) {
                StockGrant g = d.stockByReward.get(x.getId());
                String amt = g == null ? yuan(x.getAmount()) : g.getShares() + " 股（授予价 " + yuan(g.getPricePerShare()) + "）";
                cells(r, x.getGrantedAt() == null ? "" : DateFmt.iso(x.getGrantedAt().toLocalDate()),
                        x.getType().getLabel(), amt, x.getReason());
            }
            addOrEmpty(doc, r, d.rewards.isEmpty());
        }

        Paragraph foot = new Paragraph(config.companyName() + " · 生成于 " + DateFmt.cn(LocalDate.now()), font(9, Font.NORMAL));
        foot.setAlignment(Element.ALIGN_RIGHT);
        foot.setSpacingBefore(18);
        doc.add(foot);
    }

    // ------------------------------------------------------------------ 离职证明

    /** 离职证明：编号、姓名、工号、部门、岗位、入离职日期、公司名称、开具日期。调用方负责权限。 */
    public PdfFile separationCert(int resignationId) {
        Object[] data = Db.read(c -> {
            Resignation r = resignations.findById(c, resignationId)
                    .orElseThrow(() -> new NotFoundException("离职记录不存在"));
            Employee e = employees.findByEmpNo(c, r.getEmpNo()).orElseThrow(NotFoundException::new);
            String dept = departments.findById(c, e.getDeptId()).map(Department::getName).orElse("");
            return new Object[]{r, e, dept};
        });
        Resignation r = (Resignation) data[0];
        Employee e = (Employee) data[1];
        String dept = (String) data[2];
        String company = config.companyName();
        byte[] bytes = render((doc, pw) -> {
            Paragraph title = new Paragraph("离 职 证 明", font(22, Font.BOLD));
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(6);
            doc.add(title);
            Paragraph no = new Paragraph("编号：" + r.getCertNo(), font(10, Font.NORMAL));
            no.setAlignment(Element.ALIGN_RIGHT);
            no.setSpacingAfter(24);
            doc.add(no);
            Paragraph body = new Paragraph("兹证明 " + e.getName() + "（工号 " + e.getEmpNo() + "）自 "
                    + DateFmt.cn(e.getHireDate()) + " 起在我公司" + dept + "担任" + e.getPosition() + "一职，于 "
                    + DateFmt.cn(r.getLastDay()) + " 与我公司解除劳动关系，相关离职手续已办理完毕。",
                    font(13, Font.NORMAL));
            body.setFirstLineIndent(26);
            body.setLeading(26);
            doc.add(body);
            Paragraph end = new Paragraph("特此证明。", font(13, Font.NORMAL));
            end.setFirstLineIndent(26);
            end.setSpacingBefore(8);
            doc.add(end);
            Paragraph sign = new Paragraph(company + "\n" + DateFmt.cn(LocalDate.now()), font(13, Font.NORMAL));
            sign.setAlignment(Element.ALIGN_RIGHT);
            sign.setSpacingBefore(60);
            sign.setLeading(26);
            doc.add(sign);
        });
        return new PdfFile("离职证明-" + e.getName() + "-" + r.getCertNo() + ".pdf", bytes);
    }

    // ------------------------------------------------------------------ 渲染工具

    @FunctionalInterface
    private interface Writer {
        void write(Document doc, PdfWriter pw) throws DocumentException;
    }

    private static byte[] render(Writer w) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 48, 48, 48, 48);
        try {
            PdfWriter pw = PdfWriter.getInstance(doc, out);
            doc.open();
            w.write(doc, pw);
        } catch (DocumentException e) {
            throw new IllegalStateException("生成 PDF 失败", e);
        } finally {
            if (doc.isOpen()) {
                doc.close();
            }
        }
        return out.toByteArray();
    }

    private static BaseFont baseFont() {
        BaseFont f = baseFont;
        if (f == null) {
            synchronized (PdfService.class) {
                f = baseFont;
                if (f == null) {
                    try (InputStream in = PdfService.class.getResourceAsStream("/fonts/simhei.ttf")) {
                        if (in == null) {
                            throw new IllegalStateException("缺少字体文件 /fonts/simhei.ttf");
                        }
                        f = BaseFont.createFont("simhei.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true,
                                in.readAllBytes(), null);
                        baseFont = f;
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    } catch (DocumentException e) {
                        throw new IllegalStateException("加载字体失败", e);
                    }
                }
            }
        }
        return f;
    }

    private static Font font(float size, int style) {
        return new Font(baseFont(), size, style);
    }

    /** 标题之后至少要容得下一行表头加一行内容，否则先换页：避免标题孤零零留在页尾、表格跑到下一页。 */
    private static final float SECTION_MIN_SPACE = 120f;

    private static void section(Document doc, PdfWriter pw, String text) throws DocumentException {
        if (pw.getVerticalPosition(true) - doc.bottomMargin() < SECTION_MIN_SPACE) {
            doc.newPage();
        }
        Paragraph p = new Paragraph(text, font(13, Font.BOLD));
        p.setSpacingBefore(12);
        p.setSpacingAfter(6);
        doc.add(p);
    }

    private static PdfPTable kv(int cols) {
        PdfPTable t = new PdfPTable(cols);
        t.setWidthPercentage(100);
        try {
            t.setWidths(new float[]{1.4f, 3f, 1.4f, 3f});
        } catch (DocumentException e) {
            throw new IllegalStateException(e);
        }
        return t;
    }

    private static void kvRow(PdfPTable t, String k1, String v1, String k2, String v2) {
        t.addCell(cell(k1, true));
        t.addCell(cell(v1, false));
        t.addCell(cell(k2, true));
        t.addCell(cell(v2, false));
    }

    private static PdfPTable grid(float[] widths, String... heads) {
        PdfPTable t = new PdfPTable(widths.length);
        t.setWidthPercentage(100);
        try {
            t.setWidths(widths);
        } catch (DocumentException e) {
            throw new IllegalStateException(e);
        }
        for (String h : heads) {
            t.addCell(cell(h, true));
        }
        t.setHeaderRows(1);
        return t;
    }

    private static void cells(PdfPTable t, String... values) {
        for (String v : values) {
            t.addCell(cell(v, false));
        }
    }

    private static PdfPCell cell(String text, boolean head) {
        PdfPCell c = new PdfPCell(new Phrase(nz(text), font(head ? 10 : 10.5f, head ? Font.BOLD : Font.NORMAL)));
        c.setPadding(5);
        c.setBorderColor(LINE);
        if (head) {
            c.setBackgroundColor(HEAD_BG);
        }
        return c;
    }

    private static void addOrEmpty(Document doc, PdfPTable t, boolean empty) throws DocumentException {
        if (empty) {
            doc.add(new Paragraph(new Chunk("—", font(10.5f, Font.NORMAL))));
        } else {
            doc.add(t);
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String yuan(BigDecimal v) {
        return v == null ? "" : "¥" + new DecimalFormat("#,##0.00").format(v);
    }

    private static String pct(BigDecimal v) {
        return v == null ? "" : v.movePointRight(2).setScale(1, RoundingMode.HALF_UP).toPlainString() + "%";
    }
}
