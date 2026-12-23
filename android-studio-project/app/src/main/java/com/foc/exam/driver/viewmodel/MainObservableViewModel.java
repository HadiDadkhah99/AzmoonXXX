package com.foc.exam.driver.viewmodel;

import android.content.Context;

import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.R;
import com.foc.exam.driver.data.HandbookStorage;
import com.foc.exam.driver.data.HistoryRepository;
import com.foc.exam.driver.data.MistakeRepository;
import com.foc.exam.driver.data.QuestionRepository;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.model.CategoryItem;
import com.foc.exam.driver.model.ExamHistoryItem;
import com.foc.exam.driver.util.AppStorage;
import com.foc.exam.driver.util.PersianFormat;

import java.util.ArrayList;
import java.util.List;

public class MainObservableViewModel extends BaseObservable {
    private final Context appContext;
    private final QuestionRepository questionRepository;
    private final HistoryRepository historyRepository;
    private final MistakeRepository mistakeRepository;
    private final SubscriptionManager subscriptionManager;

    private String topbarTitle;
    private int activeTabIndex = 0; // 0=exam, 1=game, 2=categories, 3=profile
    private boolean showMainChrome = true;
    private String examStyle = "sheet"; // "sheet" | "drive"
    private String renderMode = "3d";   // "3d" | "2d"
    private boolean soundEnabled = true;
    private int categoryQuestionCount = 10;
    private String categoriesSubTab = "topics"; // "topics" | "signs_guide"

    private String examReadinessText;
    private int examReadinessStatus = 0; // 0 = neutral, 1 = ok, -1 = err
    private String totalExamsText;
    private String avgScoreText;
    private boolean historyEmpty = true;

    private boolean subscribed;
    private boolean trialActive;
    private boolean hasFullAccess;
    private String subscriptionBadgeText;
    private String subscriptionTitle;
    private String subscriptionSubtitle;

    private boolean handbookDownloaded;
    private String handbookStatusText;
    private int mistakeCount;
    private String mistakesStatusText;
    private boolean accountLoggedIn;
    private String accountUsername = "";

    public MainObservableViewModel(Context context) {
        this.appContext = context.getApplicationContext();
        this.questionRepository = QuestionRepository.getInstance(this.appContext);
        this.historyRepository = new HistoryRepository(this.appContext);
        this.mistakeRepository = new MistakeRepository(this.appContext);
        this.subscriptionManager = SubscriptionManager.getInstance(this.appContext);
        this.topbarTitle = appContext.getString(R.string.title_exam);
        this.examReadinessText = appContext.getString(R.string.exam_ready_default);
        this.soundEnabled = historyRepository.isSoundEnabled();
        this.renderMode = historyRepository.getRenderMode();
        refreshFromHistory();
        refreshSubscriptionState();
        refreshAccountState();
    }

    public void refreshSubscriptionState() {
        boolean newSubscribed = subscriptionManager.isSubscribed();
        boolean newTrialActive = subscriptionManager.isTrialActive();
        boolean newHasFullAccess = subscriptionManager.hasFullAccess();

        String newBadgeText;
        String newTitle;
        String newSubtitle;
        if (newSubscribed) {
            newBadgeText = appContext.getString(R.string.sub_badge_active);
            String serverPlanName = subscriptionManager.getActiveSubscriptionName();
            if (!serverPlanName.isEmpty()) {
                newTitle = serverPlanName.contains("فعال")
                        ? serverPlanName
                        : appContext.getString(R.string.sub_card_title_named_active_fmt, serverPlanName);
            } else {
                newTitle = appContext.getString(R.string.sub_card_title_active);
            }
            newSubtitle = subscriptionManager.getFormattedRemainingSubscription();
        } else if (newTrialActive) {
            if (subscriptionManager.isServerTrialUnlimited()) {
                newBadgeText = appContext.getString(R.string.sub_badge_trial);
                newTitle = appContext.getString(R.string.sub_card_title_trial);
                newSubtitle = subscriptionManager.getFormattedRemainingTrial();
            } else {
                String duration = subscriptionManager.getFormattedTrialDuration();
                String durationAdj = subscriptionManager.getFormattedTrialDurationAdjective();
                newBadgeText = !duration.isEmpty()
                        ? appContext.getString(R.string.sub_badge_trial_fmt, duration)
                        : appContext.getString(R.string.sub_badge_trial);
                newTitle = !durationAdj.isEmpty()
                        ? appContext.getString(R.string.sub_card_title_trial_fmt, durationAdj)
                        : appContext.getString(R.string.sub_card_title_trial);
                newSubtitle = subscriptionManager.getFormattedRemainingTrial();
            }
        } else {
            String durationAdj = subscriptionManager.getFormattedTrialDurationAdjective();
            newBadgeText = appContext.getString(R.string.sub_badge_expired);
            newTitle = !durationAdj.isEmpty()
                    ? appContext.getString(R.string.sub_card_title_expired_fmt, durationAdj)
                    : appContext.getString(R.string.sub_card_title_expired);
            newSubtitle = appContext.getString(R.string.sub_card_desc_expired);
        }

        boolean subscribedChanged = this.subscribed != newSubscribed;
        boolean trialActiveChanged = this.trialActive != newTrialActive;
        boolean hasFullAccessChanged = this.hasFullAccess != newHasFullAccess;
        boolean badgeChanged = !newBadgeText.equals(this.subscriptionBadgeText);
        boolean titleChanged = !newTitle.equals(this.subscriptionTitle);
        boolean subtitleChanged = !newSubtitle.equals(this.subscriptionSubtitle);

        this.subscribed = newSubscribed;
        this.trialActive = newTrialActive;
        this.hasFullAccess = newHasFullAccess;
        this.subscriptionBadgeText = newBadgeText;
        this.subscriptionTitle = newTitle;
        this.subscriptionSubtitle = newSubtitle;

        if (subscribedChanged) notifyPropertyChanged(BR.subscribed);
        if (trialActiveChanged) notifyPropertyChanged(BR.trialActive);
        if (hasFullAccessChanged) notifyPropertyChanged(BR.hasFullAccess);
        if (badgeChanged) notifyPropertyChanged(BR.subscriptionBadgeText);
        if (titleChanged) notifyPropertyChanged(BR.subscriptionTitle);
        if (subtitleChanged) notifyPropertyChanged(BR.subscriptionSubtitle);
    }

    public void refreshFromHistory() {
        List<ExamHistoryItem> list = historyRepository.getHistory();
        int total = list.size();
        int passedCount = 0;
        int pctSum = 0;
        ExamHistoryItem lastOfficial = null;

        for (ExamHistoryItem item : list) {
            if (item.passed) passedCount++;
            pctSum += item.getPercent();
            if (lastOfficial == null && "official".equals(item.mode)) {
                lastOfficial = item;
            }
        }

        int avgPct = total > 0 ? Math.round(pctSum / (float) total) : 0;
        this.totalExamsText = appContext.getString(R.string.profile_total_exams_fmt, PersianFormat.toFa(total));
        this.avgScoreText = appContext.getString(
                R.string.profile_avg_score_fmt,
                PersianFormat.toFa(avgPct),
                PersianFormat.toFa(passedCount)
        );
        this.historyEmpty = list.isEmpty();

        if (lastOfficial != null) {
            int resId = lastOfficial.passed ? R.string.exam_last_passed_fmt : R.string.exam_last_failed_fmt;
            this.examReadinessText = appContext.getString(
                    resId,
                    PersianFormat.toFa(lastOfficial.correct),
                    PersianFormat.toFa(lastOfficial.total)
            );
            this.examReadinessStatus = lastOfficial.passed ? 1 : -1;
        } else {
            this.examReadinessText = appContext.getString(R.string.exam_ready_default);
            this.examReadinessStatus = 0;
        }

        notifyPropertyChanged(BR.totalExamsText);
        notifyPropertyChanged(BR.avgScoreText);
        notifyPropertyChanged(BR.historyEmpty);
        notifyPropertyChanged(BR.examReadinessText);
        notifyPropertyChanged(BR.examReadinessStatus);
        refreshHandbookAndMistakes();
        refreshAccountState();
    }

    public void refreshAccountState() {
        String user = AppStorage.instance(appContext).getUser();
        String trimmed = user != null ? user.trim() : "";
        boolean loggedIn = !trimmed.isEmpty();
        boolean changed = (loggedIn != this.accountLoggedIn) || !trimmed.equals(this.accountUsername);
        this.accountLoggedIn = loggedIn;
        this.accountUsername = trimmed;
        if (changed) {
            notifyPropertyChanged(BR.accountLoggedIn);
            notifyPropertyChanged(BR.accountUsername);
        }
    }

    public void refreshHandbookAndMistakes() {
        boolean downloaded = HandbookStorage.isDownloaded(appContext);
        String nextBookText = appContext.getString(
                downloaded ? R.string.exam_book_desc_ready : R.string.exam_book_desc_download
        );
        int nextMistakeCount = mistakeRepository.getMistakeCount();
        String nextMistakesText = nextMistakeCount > 0
                ? appContext.getString(R.string.exam_mistakes_count_fmt, PersianFormat.toFa(nextMistakeCount))
                : appContext.getString(R.string.exam_mistakes_empty_desc);

        boolean bookChanged = downloaded != this.handbookDownloaded || !nextBookText.equals(this.handbookStatusText);
        boolean mistakesChanged = nextMistakeCount != this.mistakeCount || !nextMistakesText.equals(this.mistakesStatusText);

        this.handbookDownloaded = downloaded;
        this.handbookStatusText = nextBookText;
        this.mistakeCount = nextMistakeCount;
        this.mistakesStatusText = nextMistakesText;

        if (bookChanged) {
            notifyPropertyChanged(BR.handbookDownloaded);
            notifyPropertyChanged(BR.handbookStatusText);
        }
        if (mistakesChanged) {
            notifyPropertyChanged(BR.mistakeCount);
            notifyPropertyChanged(BR.mistakesStatusText);
        }
    }

    public List<CategoryItem> buildCategoryItems() {
        List<CategoryItem> items = new ArrayList<>();
        String[] keys = {"signs", "right_of_way", "technical_safety", "speed_highway", "overtaking_parking", "lights_pedestrians"};
        int[] titleRes = {
                R.string.cat_signs_title,
                R.string.cat_right_of_way_title,
                R.string.cat_technical_safety_title,
                R.string.cat_speed_highway_title,
                R.string.cat_overtaking_parking_title,
                R.string.cat_lights_pedestrians_title
        };
        int[] descRes = {
                R.string.cat_signs_desc,
                R.string.cat_right_of_way_desc,
                R.string.cat_technical_safety_desc,
                R.string.cat_speed_highway_desc,
                R.string.cat_overtaking_parking_desc,
                R.string.cat_lights_pedestrians_desc
        };

        int[] iconRes = {
                R.drawable.ic_cat_signs,
                R.drawable.ic_cat_right_of_way,
                R.drawable.ic_cat_technical_safety,
                R.drawable.ic_cat_speed_highway,
                R.drawable.ic_cat_overtaking_parking,
                R.drawable.ic_cat_lights_pedestrians
        };

        boolean locked = !subscriptionManager.hasFullAccess();
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            int available = questionRepository.countByCategory(key);
            Integer best = historyRepository.getBestPercentForCategory(key);
            String countBadge = appContext.getString(R.string.cat_count_fmt, PersianFormat.toFa(available));
            String statusBadge = best != null
                    ? appContext.getString(R.string.cat_best_fmt, PersianFormat.toFa(best))
                    : countBadge;
            boolean passedBest = best != null && best >= 90;
            int quickCount = Math.min(categoryQuestionCount, Math.max(1, available));
            String quickBtn = appContext.getString(R.string.cat_quick_btn_fmt, PersianFormat.toFa(quickCount));
            items.add(new CategoryItem(
                    key,
                    appContext.getString(titleRes[i]),
                    appContext.getString(descRes[i]),
                    countBadge,
                    statusBadge,
                    passedBest,
                    best != null,
                    quickBtn,
                    locked,
                    iconRes[i]
            ));
        }
        return items;
    }

    public List<ExamHistoryItem> getHistoryItems() {
        return historyRepository.getHistory();
    }

    @Bindable
    public String getTopbarTitle() {
        return topbarTitle;
    }

    public void setTopbarTitle(String topbarTitle) {
        this.topbarTitle = topbarTitle;
        notifyPropertyChanged(BR.topbarTitle);
    }

    @Bindable
    public int getActiveTabIndex() {
        return activeTabIndex;
    }

    public void setActiveTabIndex(int index) {
        this.activeTabIndex = index;
        notifyPropertyChanged(BR.activeTabIndex);
    }

    @Bindable
    public boolean isShowMainChrome() {
        return showMainChrome;
    }

    public void setShowMainChrome(boolean showMainChrome) {
        if (this.showMainChrome != showMainChrome) {
            this.showMainChrome = showMainChrome;
            notifyPropertyChanged(BR.showMainChrome);
        }
    }

    @Bindable
    public String getExamStyle() {
        return examStyle;
    }

    public void selectExamStyle(String style) {
        this.examStyle = style;
        notifyPropertyChanged(BR.examStyle);
        notifyPropertyChanged(BR.sheetExamStyle);
        notifyPropertyChanged(BR.driveExamStyle);
    }

    @Bindable
    public boolean isSheetExamStyle() {
        return "sheet".equals(examStyle);
    }

    @Bindable
    public boolean isDriveExamStyle() {
        return "drive".equals(examStyle);
    }

    @Bindable
    public String getRenderMode() {
        return renderMode;
    }

    public void selectRenderMode(String mode) {
        this.renderMode = mode;
        historyRepository.setRenderMode(mode);
        notifyPropertyChanged(BR.renderMode);
        notifyPropertyChanged(BR.render3d);
        notifyPropertyChanged(BR.renderModeLabel);
    }

    @Bindable
    public boolean isRender3d() {
        return "3d".equals(renderMode);
    }

    @Bindable
    public String getRenderModeLabel() {
        return appContext.getString(isRender3d() ? R.string.render_mode_3d : R.string.render_mode_2d);
    }

    @Bindable
    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public void toggleSound() {
        this.soundEnabled = !this.soundEnabled;
        historyRepository.setSoundEnabled(soundEnabled);
        notifyPropertyChanged(BR.soundEnabled);
        notifyPropertyChanged(BR.soundLabel);
    }

    @Bindable
    public String getSoundLabel() {
        return appContext.getString(soundEnabled ? R.string.sound_on_label : R.string.sound_off_label);
    }

    @Bindable
    public int getCategoryQuestionCount() {
        return categoryQuestionCount;
    }

    public void setCategoryQuestionCount(int count) {
        this.categoryQuestionCount = count;
        notifyPropertyChanged(BR.categoryQuestionCount);
    }

    @Bindable
    public String getCategoriesSubTab() {
        return categoriesSubTab;
    }

    public void setCategoriesSubTab(String subTab) {
        this.categoriesSubTab = subTab;
        notifyPropertyChanged(BR.categoriesSubTab);
        notifyPropertyChanged(BR.topicsSubTabActive);
    }

    @Bindable
    public boolean isTopicsSubTabActive() {
        return "topics".equals(categoriesSubTab);
    }

    @Bindable
    public String getExamReadinessText() {
        return examReadinessText;
    }

    @Bindable
    public int getExamReadinessStatus() {
        return examReadinessStatus;
    }

    @Bindable
    public String getTotalExamsText() {
        return totalExamsText;
    }

    @Bindable
    public String getAvgScoreText() {
        return avgScoreText;
    }

    @Bindable
    public boolean isHistoryEmpty() {
        return historyEmpty;
    }

    public void clearHistory() {
        historyRepository.clearHistory();
        refreshFromHistory();
    }

    @Bindable
    public boolean isSubscribed() {
        return subscribed;
    }

    @Bindable
    public boolean isTrialActive() {
        return trialActive;
    }

    @Bindable
    public boolean isHasFullAccess() {
        return hasFullAccess;
    }

    @Bindable
    public String getSubscriptionBadgeText() {
        return subscriptionBadgeText;
    }

    @Bindable
    public String getSubscriptionTitle() {
        return subscriptionTitle;
    }

    @Bindable
    public String getSubscriptionSubtitle() {
        return subscriptionSubtitle;
    }

    @Bindable
    public boolean isHandbookDownloaded() {
        return handbookDownloaded;
    }

    @Bindable
    public String getHandbookStatusText() {
        return handbookStatusText;
    }

    @Bindable
    public int getMistakeCount() {
        return mistakeCount;
    }

    @Bindable
    public String getMistakesStatusText() {
        return mistakesStatusText;
    }

    @Bindable
    public boolean isAccountLoggedIn() {
        return accountLoggedIn;
    }

    @Bindable
    public String getAccountUsername() {
        return accountUsername;
    }
}
