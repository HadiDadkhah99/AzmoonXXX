package com.foc.exam.driver.model;

public class ExamHistoryItem {
    public String title;
    public String mode;
    public String category;
    public String delivery; // "sheet" | "drive"
    public int correct;
    public int total;
    public boolean passed;
    public long timestamp;

    public int getPercent() {
        if (total <= 0) return 0;
        return Math.round((correct * 100f) / total);
    }

    public int getWrong() {
        return Math.max(0, total - correct);
    }
}
