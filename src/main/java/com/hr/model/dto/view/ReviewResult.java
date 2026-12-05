package com.hr.model.dto.view;

/** 批量审核结果视图。 */
public class ReviewResult {
    private int success;
    private int skipped;

    public ReviewResult() {
    }

    public ReviewResult(int success, int skipped) {
        this.success = success;
        this.skipped = skipped;
    }

    public int getSuccess() { return success; }

    public void setSuccess(int success) { this.success = success; }

    public int getSkipped() { return skipped; }

    public void setSkipped(int skipped) { this.skipped = skipped; }
}
