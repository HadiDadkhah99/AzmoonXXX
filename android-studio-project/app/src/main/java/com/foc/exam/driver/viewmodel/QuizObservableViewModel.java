package com.foc.exam.driver.viewmodel;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.R;
import com.foc.exam.driver.data.HistoryRepository;
import com.foc.exam.driver.data.MistakeRepository;
import com.foc.exam.driver.data.QuestionRepository;
import com.foc.exam.driver.model.ExamHistoryItem;
import com.foc.exam.driver.model.MistakeItem;
import com.foc.exam.driver.model.Question;
import com.foc.exam.driver.util.PersianFormat;

import java.util.ArrayList;
import java.util.List;

public class QuizObservableViewModel extends BaseObservable {
    public interface QuizListener {
        void onQuizFinished(ExamHistoryItem summary, ArrayList<MistakeItem> mistakes);
    }

    private final Context appContext;
    private final QuestionRepository questionRepository;
    private final HistoryRepository historyRepository;
    private final MistakeRepository mistakeRepository;
    private final QuizListener listener;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());

    private String mode = "official";
    private String categoryFilter = "all";
    private String sessionTitle;
    private List<Question> deck = new ArrayList<>();
    private final ArrayList<MistakeItem> mistakes = new ArrayList<>();

    private int currentIndex = 0;
    private int correctCount = 0;
    private int wrongCount = 0;
    private int selectedOptionIndex = -1;
    private boolean answered = false;
    private boolean currentCorrect = false;
    private int timerSeconds = 1200;
    private boolean countdown = true;
    private boolean finished = false;

    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            if (finished) return;
            if (countdown) {
                timerSeconds--;
                notifyPropertyChanged(BR.timerText);
                if (timerSeconds <= 0) {
                    finishQuiz();
                    return;
                }
            } else {
                timerSeconds++;
                notifyPropertyChanged(BR.timerText);
            }
            timerHandler.postDelayed(this, 1000);
        }
    };

    public QuizObservableViewModel(Context context, QuizListener listener) {
        this.appContext = context.getApplicationContext();
        this.questionRepository = QuestionRepository.getInstance(this.appContext);
        this.historyRepository = new HistoryRepository(this.appContext);
        this.mistakeRepository = new MistakeRepository(this.appContext);
        this.listener = listener;
        this.sessionTitle = appContext.getString(R.string.exam_title_sheet);
    }

    public void startQuiz(String mode, String categoryFilter, int count, String title) {
        this.mode = mode != null ? mode : "official";
        this.categoryFilter = categoryFilter != null ? categoryFilter : "all";
        if (title != null && !title.isEmpty()) {
            this.sessionTitle = title;
        } else if ("mistakes".equals(this.mode)) {
            this.sessionTitle = appContext.getString(R.string.mistakes_quiz_title);
        } else {
            this.sessionTitle = appContext.getString("official".equals(this.mode)
                    ? R.string.exam_title_sheet
                    : R.string.practice_title_default);
        }

        if ("mistakes".equals(this.mode)) {
            this.deck = questionRepository.generateMistakesDeck(mistakeRepository.getSavedMistakeIds());
        } else {
            this.deck = questionRepository.generateExamDeck(this.mode, this.categoryFilter, count);
        }

        this.mistakes.clear();
        this.currentIndex = 0;
        this.correctCount = 0;
        this.wrongCount = 0;
        this.selectedOptionIndex = -1;
        this.answered = false;
        this.finished = false;
        this.countdown = "official".equals(this.mode);
        this.timerSeconds = this.countdown ? 20 * 60 : 0;

        notifyChange();
        timerHandler.removeCallbacks(timerTick);
        timerHandler.postDelayed(timerTick, 1000);
    }

    public void selectOption(int optIdx) {
        if (answered || deck.isEmpty()) return;
        Question q = getCurrentQuestion();
        if (q == null || q.options == null || optIdx < 0 || optIdx >= q.options.size()) return;

        this.selectedOptionIndex = optIdx;
        this.answered = true;
        this.currentCorrect = (optIdx == q.correctIndex);

        if (currentCorrect) {
            correctCount++;
            if ("mistakes".equals(mode) && q.id != null) {
                mistakeRepository.removeMistake(q.id);
            }
        } else {
            wrongCount++;
            if (q.id != null) {
                mistakeRepository.recordMistake(q.id);
            }
            String correctText = q.correctIndex >= 0 && q.correctIndex < q.options.size()
                    ? q.options.get(q.correctIndex)
                    : "";
            mistakes.add(new MistakeItem(q.question, q.options.get(optIdx), correctText, q.explanation));
        }

        notifyPropertyChanged(BR.selectedOptionIndex);
        notifyPropertyChanged(BR.answered);
        notifyPropertyChanged(BR.currentCorrect);
        notifyPropertyChanged(BR.correctCountText);
        notifyPropertyChanged(BR.wrongCountText);
        notifyPropertyChanged(BR.verdictText);
        notifyPropertyChanged(BR.explanationText);
        notifyPropertyChanged(BR.nextButtonText);
        notifyPropertyChanged(BR.correctIndex);
    }

    public void nextQuestion() {
        if (!answered) return;
        if (currentIndex >= deck.size() - 1) {
            finishQuiz();
        } else {
            currentIndex++;
            selectedOptionIndex = -1;
            answered = false;
            currentCorrect = false;
            notifyChange();
        }
    }

    private void finishQuiz() {
        if (finished) return;
        finished = true;
        timerHandler.removeCallbacks(timerTick);

        int total = Math.max(1, deck.size());
        int threshold = "official".equals(mode)
                ? 27
                : ("mistakes".equals(mode) ? total : (int) Math.ceil(total * 0.9));
        boolean passed = correctCount >= threshold;

        ExamHistoryItem summary = new ExamHistoryItem();
        summary.title = sessionTitle;
        summary.mode = mode;
        summary.category = categoryFilter;
        summary.delivery = "sheet";
        summary.correct = correctCount;
        summary.total = total;
        summary.passed = passed;
        summary.timestamp = System.currentTimeMillis();

        if (!"mistakes".equals(mode)) {
            historyRepository.saveResult(summary);
        }
        if (listener != null) {
            listener.onQuizFinished(summary, new ArrayList<>(mistakes));
        }
    }

    public void dispose() {
        timerHandler.removeCallbacks(timerTick);
    }

    public Question getCurrentQuestion() {
        if (deck == null || currentIndex < 0 || currentIndex >= deck.size()) return null;
        return deck.get(currentIndex);
    }

    @Bindable
    public String getSessionTitle() {
        return sessionTitle;
    }

    @Bindable
    public String getTimerText() {
        return PersianFormat.formatTimer(timerSeconds);
    }

    @Bindable
    public int getProgressPercent() {
        if (deck.isEmpty()) return 0;
        return Math.round(((currentIndex + 1) * 100f) / deck.size());
    }

    @Bindable
    public String getCategoryLabel() {
        Question q = getCurrentQuestion();
        if (q == null) return appContext.getString(R.string.category_fallback);
        return questionRepository.getCategoryLabel(q.category);
    }

    @Bindable
    public String getQuestionNumberText() {
        return appContext.getString(
                R.string.quiz_question_num_fmt,
                PersianFormat.toFa(currentIndex + 1),
                PersianFormat.toFa(Math.max(1, deck.size()))
        );
    }

    @Bindable
    public String getPassHintText() {
        if ("mistakes".equals(mode)) {
            return appContext.getString(R.string.mistakes_quiz_hint);
        }
        int total = Math.max(1, deck.size());
        int threshold = "official".equals(mode) ? 27 : (int) Math.ceil(total * 0.9);
        return appContext.getString(
                R.string.quiz_pass_hint_fmt,
                PersianFormat.toFa(threshold),
                PersianFormat.toFa(total)
        );
    }

    @Bindable
    public String getQuestionText() {
        Question q = getCurrentQuestion();
        return q != null ? q.question : "";
    }

    @Bindable
    public String getOption0() { return getOptionAt(0); }

    @Bindable
    public String getOption1() { return getOptionAt(1); }

    @Bindable
    public String getOption2() { return getOptionAt(2); }

    @Bindable
    public String getOption3() { return getOptionAt(3); }

    private String getOptionAt(int idx) {
        Question q = getCurrentQuestion();
        if (q == null || q.options == null || idx >= q.options.size()) return "";
        return q.options.get(idx);
    }

    @Bindable
    public int getSelectedOptionIndex() {
        return selectedOptionIndex;
    }

    @Bindable
    public int getCorrectIndex() {
        Question q = getCurrentQuestion();
        return q != null ? q.correctIndex : -1;
    }

    @Bindable
    public boolean isAnswered() {
        return answered;
    }

    @Bindable
    public boolean isCurrentCorrect() {
        return currentCorrect;
    }

    @Bindable
    public String getVerdictText() {
        if (!answered) return "";
        if (currentCorrect) return appContext.getString(R.string.quiz_verdict_correct);
        return appContext.getString(
                R.string.quiz_verdict_wrong_fmt,
                PersianFormat.toFa(getCorrectIndex() + 1)
        );
    }

    @Bindable
    public String getExplanationText() {
        Question q = getCurrentQuestion();
        return q != null && q.explanation != null ? q.explanation : "";
    }

    @Bindable
    public String getCorrectCountText() {
        return PersianFormat.toFa(correctCount);
    }

    @Bindable
    public String getWrongCountText() {
        return PersianFormat.toFa(wrongCount);
    }

    @Bindable
    public String getNextButtonText() {
        return appContext.getString(
                currentIndex >= deck.size() - 1 ? R.string.quiz_next_results : R.string.quiz_next_question
        );
    }

    @Bindable
    public boolean isHasSignVisual() {
        Question q = getCurrentQuestion();
        return q != null && "sign".equals(q.scenarioType) && q.sceneConfig != null && q.sceneConfig.signKey != null;
    }

    @Bindable
    public boolean isHasDiagramVisual() {
        Question q = getCurrentQuestion();
        if (q == null) return false;
        return "intersection".equals(q.scenarioType)
                || "roundabout".equals(q.scenarioType)
                || "traffic_light".equals(q.scenarioType);
    }

    @Bindable
    public Question getVisualQuestion() {
        return getCurrentQuestion();
    }
}
