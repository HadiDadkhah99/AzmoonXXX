package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.transition.ChangeBounds;
import androidx.transition.Fade;
import androidx.transition.TransitionManager;
import androidx.transition.TransitionSet;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.MistakeRepository;
import com.foc.exam.driver.databinding.FragmentExamBinding;
import com.foc.exam.driver.ui.HandbookDownloadHelper;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.ui.SubscriptionDialogHelper;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

public class ExamFragment extends Fragment {
    private FragmentExamBinding binding;
    private MainObservableViewModel vm;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentExamBinding.inflate(inflater, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        vm = activity.getSharedViewModel();
        binding.setVm(vm);
        vm.refreshHandbookAndMistakes();

        binding.btnStyleSheet.setOnClickListener(v -> selectStyleWithAnimation("sheet"));
        binding.btnStyleDrive.setOnClickListener(v -> selectStyleWithAnimation("drive"));

        binding.btnStartOfficialExam.setOnClickListener(v -> {
            if ("drive".equals(vm.getExamStyle())) {
                activity.launchWebViewGame("official", "all", 30, getString(R.string.exam_title_drive));
            } else {
                activity.launchNativeQuiz("official", "all", 30, getString(R.string.exam_title_sheet));
            }
        });

        binding.btnHandbookBook.setOnClickListener(v ->
                HandbookDownloadHelper.openOrDownloadHandbook(
                        activity,
                        () -> vm.refreshHandbookAndMistakes(),
                        activity::openPdfReader
                )
        );

        binding.btnMistakesReview.setOnClickListener(v -> {
            int count = new MistakeRepository(activity).getMistakeCount();
            if (count <= 0) {
                SubscriptionDialogHelper.showEmptyMistakesDialog(activity);
            } else {
                activity.launchMistakesReview();
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (vm != null) {
            vm.refreshHandbookAndMistakes();
        }
    }

    private void selectStyleWithAnimation(String style) {
        if (binding == null || vm == null || style.equals(vm.getExamStyle())) return;
        TransitionSet transition = new TransitionSet()
                .setOrdering(TransitionSet.ORDERING_TOGETHER)
                .addTransition(new ChangeBounds()
                        .setDuration(260L)
                        .setInterpolator(new DecelerateInterpolator(1.4f)))
                .addTransition(new Fade(Fade.IN)
                        .setDuration(220L)
                        .setStartDelay(60L))
                .addTransition(new Fade(Fade.OUT)
                        .setDuration(150L));
        TransitionManager.beginDelayedTransition(binding.examContainer, transition);
        vm.selectExamStyle(style);
        binding.executePendingBindings();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
