package com.foc.exam.driver.viewmodel;

import android.content.Context;

import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;

import com.foc.exam.driver.R;
import com.foc.exam.driver.util.PersianFormat;

public class ResultsObservableViewModel extends BaseObservable {
    private final Context appContext;

    private String modeTitle;
    private String verdictText;
    private boolean passed;
    private String headline;
    private String subtitle;
    private String scoreText;
    private String correctText;
    private String wrongText;
    private String percentText;
    private String reviewHeading;
    private boolean noMistakes;

    public ResultsObservableViewModel(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void bindSummary(
            String title,
            String mode,
            int correct,
            int total,
            boolean passed,
            int mistakeCount
    ) {
        this.modeTitle = (title != null && !title.isEmpty())
                ? title
                : appContext.getString(R.string.title_exam);
        this.passed = passed;
        this.verdictText = appContext.getString(
                passed ? R.string.results_verdict_passed : R.string.results_verdict_failed
        );
        int safeTotal = Math.max(1, total);
        int wrong = Math.max(0, safeTotal - correct);
        int pct = Math.round((correct * 100f) / safeTotal);

        if ("mistakes".equals(mode)) {
            this.headline = passed
                    ? appContext.getString(R.string.mistakes_results_headline_cleared)
                    : appContext.getString(R.string.results_headline_failed);
            this.subtitle = passed
                    ? appContext.getString(
                            R.string.mistakes_results_subtitle_passed_fmt,
                            PersianFormat.toFa(safeTotal)
                    )
                    : appContext.getString(
                            R.string.mistakes_results_subtitle_failed_fmt,
                            PersianFormat.toFa(correct),
                            PersianFormat.toFa(safeTotal),
                            PersianFormat.toFa(wrong)
                    );
        } else {
            int threshold = "official".equals(mode) ? 27 : (int) Math.ceil(safeTotal * 0.9);
            this.headline = appContext.getString(
                    passed ? R.string.results_headline_passed : R.string.results_headline_failed
            );
            this.subtitle = passed
                    ? appContext.getString(
                            R.string.results_subtitle_passed_fmt,
                            PersianFormat.toFa(correct),
                            PersianFormat.toFa(safeTotal),
                            PersianFormat.toFa(threshold)
                    )
                    : appContext.getString(
                            R.string.results_subtitle_failed_fmt,
                            PersianFormat.toFa(threshold)
                    );
        }

        this.scoreText = appContext.getString(
                R.string.results_score_fmt,
                PersianFormat.toFa(correct),
                PersianFormat.toFa(safeTotal)
        );
        this.correctText = PersianFormat.toFa(correct);
        this.wrongText = PersianFormat.toFa(wrong);
        this.percentText = appContext.getString(R.string.results_percent_fmt, PersianFormat.toFa(pct));
        this.noMistakes = mistakeCount == 0;
        this.reviewHeading = noMistakes
                ? appContext.getString(R.string.results_review_perfect)
                : appContext.getString(R.string.results_review_mistakes_fmt, PersianFormat.toFa(mistakeCount));
        notifyChange();
    }

    @Bindable public String getModeTitle() { return modeTitle; }
    @Bindable public String getVerdictText() { return verdictText; }
    @Bindable public boolean isPassed() { return passed; }
    @Bindable public String getHeadline() { return headline; }
    @Bindable public String getSubtitle() { return subtitle; }
    @Bindable public String getScoreText() { return scoreText; }
    @Bindable public String getCorrectText() { return correctText; }
    @Bindable public String getWrongText() { return wrongText; }
    @Bindable public String getPercentText() { return percentText; }
    @Bindable public String getReviewHeading() { return reviewHeading; }
    @Bindable public boolean isNoMistakes() { return noMistakes; }
}
