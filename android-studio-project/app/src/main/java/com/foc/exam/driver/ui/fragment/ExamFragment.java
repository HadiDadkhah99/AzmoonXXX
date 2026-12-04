package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.foc.exam.driver.R;
import com.foc.exam.driver.databinding.FragmentExamBinding;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

public class ExamFragment extends Fragment {
    private FragmentExamBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentExamBinding.inflate(inflater, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        MainObservableViewModel vm = activity.getSharedViewModel();
        binding.setVm(vm);

        binding.btnStartOfficialExam.setOnClickListener(v -> {
            if ("drive".equals(vm.getExamStyle())) {
                activity.launchWebViewGame("official", "all", 30, getString(R.string.exam_title_drive));
            } else {
                activity.launchNativeQuiz("official", "all", 30, getString(R.string.exam_title_sheet));
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
