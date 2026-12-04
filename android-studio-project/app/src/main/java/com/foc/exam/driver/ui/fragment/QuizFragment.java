package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.Observable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.R;
import com.foc.exam.driver.databinding.FragmentQuizBinding;
import com.foc.exam.driver.model.ExamHistoryItem;
import com.foc.exam.driver.model.MistakeItem;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.viewmodel.QuizObservableViewModel;

import java.util.ArrayList;

public class QuizFragment extends Fragment implements QuizObservableViewModel.QuizListener {
    public static final String ARG_MODE = "arg_mode";
    public static final String ARG_CATEGORY = "arg_category";
    public static final String ARG_COUNT = "arg_count";
    public static final String ARG_TITLE = "arg_title";

    private FragmentQuizBinding binding;
    private QuizObservableViewModel viewModel;

    private final Observable.OnPropertyChangedCallback uiAnimCallback = new Observable.OnPropertyChangedCallback() {
        @Override
        public void onPropertyChanged(Observable sender, int propertyId) {
            if (binding == null) return;
            if (propertyId == BR.answered) {
                TransitionManager.beginDelayedTransition(
                        binding.quizCardContainer,
                        new AutoTransition().setDuration(220)
                );
            } else if (propertyId == BR.questionNumberText) {
                binding.quizScrollView.smoothScrollTo(0, 0);
                binding.quizCardContainer.animate().cancel();
                binding.quizCardContainer.setAlpha(0f);
                binding.quizCardContainer.setTranslationY(22f);
                binding.quizCardContainer.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(250)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentQuizBinding.inflate(inflater, container, false);
        EdgeToEdgeHelper.applyInsets(
                binding.quizRoot,
                binding.quizTopBarContainer,
                binding.quizFooter
        );

        Bundle args = getArguments();
        String mode = args != null ? args.getString(ARG_MODE) : "official";
        String category = args != null ? args.getString(ARG_CATEGORY) : "all";
        int count = args != null ? args.getInt(ARG_COUNT, 30) : 30;
        String title = args != null ? args.getString(ARG_TITLE) : null;

        viewModel = new QuizObservableViewModel(requireContext(), this);
        binding.setVm(viewModel);
        viewModel.addOnPropertyChangedCallback(uiAnimCallback);

        binding.btnQuizBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());

        viewModel.startQuiz(mode, category, count, title);
        return binding.getRoot();
    }

    @Override
    public void onQuizFinished(ExamHistoryItem summary, ArrayList<MistakeItem> mistakes) {
        if (!isAdded()) return;
        Bundle args = new Bundle();
        args.putString(ResultsFragment.ARG_TITLE, summary.title);
        args.putString(ResultsFragment.ARG_MODE, summary.mode);
        args.putString(ResultsFragment.ARG_CATEGORY, summary.category);
        args.putString(ResultsFragment.ARG_DELIVERY, "sheet");
        args.putInt(ResultsFragment.ARG_COUNT, summary.total);
        args.putInt(ResultsFragment.ARG_CORRECT, summary.correct);
        args.putInt(ResultsFragment.ARG_TOTAL, summary.total);
        args.putBoolean(ResultsFragment.ARG_PASSED, summary.passed);
        args.putSerializable(ResultsFragment.ARG_MISTAKES, mistakes);
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_quizFragment_to_resultsFragment, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (viewModel != null) {
            viewModel.removeOnPropertyChangedCallback(uiAnimCallback);
            viewModel.dispose();
        }
        binding = null;
    }
}
