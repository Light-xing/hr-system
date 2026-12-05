package com.hr.model.dto.view;

import com.hr.model.entity.Resignation;
import java.util.ArrayList;
import java.util.List;

/** 离职员工详情视图。 */
public class ResignedView {
    private Resignation resignation;
    private ProfileView profile;
    private String handledByName;
    private List<String> steps = new ArrayList<>();

    public ResignedView() {
    }

    public Resignation getResignation() { return resignation; }

    public void setResignation(Resignation resignation) { this.resignation = resignation; }

    public ProfileView getProfile() { return profile; }

    public void setProfile(ProfileView profile) { this.profile = profile; }

    public String getHandledByName() { return handledByName; }

    public void setHandledByName(String handledByName) { this.handledByName = handledByName; }

    public List<String> getSteps() { return steps; }

    public void setSteps(List<String> steps) { this.steps = steps; }
}
