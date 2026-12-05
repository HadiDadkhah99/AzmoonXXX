package com.foc.exam.driver.model;

import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;

import com.foc.exam.driver.BR;

public class CategoryItem extends BaseObservable {
    private String key;
    private String title;
    private String description;
    private String countBadgeText;
    private String statusBadgeText;
    private boolean passedBest;
    private boolean hasBest;
    private String quickButtonText;
    private boolean locked;

    public CategoryItem(
            String key,
            String title,
            String description,
            String countBadgeText,
            String statusBadgeText,
            boolean passedBest,
            boolean hasBest,
            String quickButtonText,
            boolean locked
    ) {
        this.key = key;
        this.title = title;
        this.description = description;
        this.countBadgeText = countBadgeText;
        this.statusBadgeText = statusBadgeText;
        this.passedBest = passedBest;
        this.hasBest = hasBest;
        this.quickButtonText = quickButtonText;
        this.locked = locked;
    }

    @Bindable
    public String getKey() {
        return key;
    }

    @Bindable
    public String getTitle() {
        return title;
    }

    @Bindable
    public String getDescription() {
        return description;
    }

    @Bindable
    public String getCountBadgeText() {
        return countBadgeText;
    }

    @Bindable
    public String getStatusBadgeText() {
        return statusBadgeText;
    }

    public void setStatusBadgeText(String statusBadgeText) {
        this.statusBadgeText = statusBadgeText;
        notifyPropertyChanged(BR.statusBadgeText);
    }

    @Bindable
    public boolean isPassedBest() {
        return passedBest;
    }

    @Bindable
    public boolean isHasBest() {
        return hasBest;
    }

    @Bindable
    public String getQuickButtonText() {
        return quickButtonText;
    }

    public void setQuickButtonText(String quickButtonText) {
        this.quickButtonText = quickButtonText;
        notifyPropertyChanged(BR.quickButtonText);
    }

    @Bindable
    public boolean isLocked() {
        return locked;
    }
}
