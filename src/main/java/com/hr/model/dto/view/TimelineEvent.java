package com.hr.model.dto.view;

import com.hr.model.enums.TimelineKind;
import java.time.LocalDate;

/** 员工时间轴事件视图。 */
public class TimelineEvent {
    private LocalDate date;
    private TimelineKind kind;
    private String title;
    private String detail;

    public TimelineEvent() {
    }

    public TimelineEvent(LocalDate date, TimelineKind kind, String title, String detail) {
        this.date = date;
        this.kind = kind;
        this.title = title;
        this.detail = detail;
    }

    public LocalDate getDate() { return date; }

    public void setDate(LocalDate date) { this.date = date; }

    public TimelineKind getKind() { return kind; }

    public void setKind(TimelineKind kind) { this.kind = kind; }

    public String getTitle() { return title; }

    public void setTitle(String title) { this.title = title; }

    public String getDetail() { return detail; }

    public void setDetail(String detail) { this.detail = detail; }
}
