package com.hr.web.me;

import com.hr.exception.BizException;
import com.hr.model.dto.LoginUser;
import com.hr.model.dto.ProfileForm;
import com.hr.model.enums.Education;
import com.hr.model.enums.Gender;
import com.hr.service.PdfService;
import com.hr.util.Params;
import com.hr.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** /me/profile：本人个人信息；锁定字段首次提交后只读，可维护字段随时保存。 */
@WebServlet("/me/profile")
public class ProfileServlet extends BaseServlet {

    /** 读取只读档案与表单选项；GET 渲染和 POST 回填共用。 */
    private void load(HttpServletRequest req) {
        int empNo = me(req).getEmpNo();
        req.setAttribute("view", app().profile.getReadonly(empNo));
        req.setAttribute("genders", Gender.values());
        req.setAttribute("educations", Education.values());
        req.setAttribute("sections", PdfService.ALL_SECTIONS);
    }

    /** 展示本人档案与编辑表单。 */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        load(req);
        render(req, resp, "me/profile");
    }

    /** 保存个人信息：首次提交会锁定 7 个字段，失败时回填表单。 */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        LoginUser me = me(req);
        ProfileForm form = new ProfileForm();
        try {
            form.setName(Params.text(req, "name", "姓名", 30));
            form.setGender(Params.optionalEnum(req, "gender", Gender.class, "性别"));
            form.setBirthDate(Params.optionalDate(req, "birthDate", "出生日期"));
            form.setNativePlace(Params.text(req, "nativePlace", "籍贯", 50));
            form.setEducation(Params.optionalEnum(req, "education", Education.class, "最高学历"));
            form.setSchool(Params.text(req, "school", "毕业院校", 60));
            form.setMajor(Params.text(req, "major", "专业", 60));
            form.setPhone(Params.text(req, "phone", "手机", 20));
            form.setEmail(Params.text(req, "email", "邮箱", 100));
            form.setAddress(Params.text(req, "address", "住址", 200));
            form.setEmergencyContact(Params.text(req, "emergencyContact", "紧急联系人", 30));
            form.setEmergencyPhone(Params.text(req, "emergencyPhone", "紧急联系电话", 20));
            form.setSelfIntro(Params.text(req, "selfIntro", "自我介绍", 1000));
            boolean locked = app().profile.save(me.getEmpNo(), form);
            success(req, locked ? "个人信息已提交，锁定字段已锁定" : "已保存");
            redirect(req, resp, "/me/profile");
        } catch (BizException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("form", form);
            load(req);
            render(req, resp, "me/profile");
        }
    }
}
