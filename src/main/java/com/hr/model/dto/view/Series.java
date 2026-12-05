package com.hr.model.dto.view;

import java.util.List;

/** 图表序列视图，三个列表按曲线类型择一填充。 */
public class Series {
    private int empNo;
    private String name;
    private List<Object[]> points;
    private List<Integer> scores;
    private List<Integer> counts;

    public Series() {
    }

    public int getEmpNo() { return empNo; }

    public void setEmpNo(int empNo) { this.empNo = empNo; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public List<Object[]> getPoints() { return points; }

    public void setPoints(List<Object[]> points) { this.points = points; }

    public List<Integer> getScores() { return scores; }

    public void setScores(List<Integer> scores) { this.scores = scores; }

    public List<Integer> getCounts() { return counts; }

    public void setCounts(List<Integer> counts) { this.counts = counts; }
}
