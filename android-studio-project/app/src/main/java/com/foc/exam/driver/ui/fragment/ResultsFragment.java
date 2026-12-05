package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.MistakeRepository;
import com.foc.exam.driver.databinding.FragmentResultsBinding;
import com.foc.exam.driver.model.MistakeItem;
import com.foc.exam.driver.ui.adapter.MistakesAdapter;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.viewmodel.ResultsObservableViewModel;

import java.util.ArrayList;

public class ResultsFragment extends Fragment {
    public static final String ARG_TITLE = "arg_title";
    public static final String ARG_MODE = "arg_mode";
    public static final String ARG_CATEGORY = "arg_category";
    public static final String ARG_DELIVERY = "arg_delivery";
    public static final String ARG_RENDER = "arg_render";
    public static final String ARG_MUTED = "arg_muted";
    public static final String ARG_COUNT = "arg_count";
    public static final String ARG_CORRECT = "arg_correct";
    public static final String ARG_TOTAL = "arg_total";
    public static final String ARG_PASSED = "arg_passed";
    public static final String ARG_MISTAKES = "arg_mistakes";

    private FragmentResultsBinding binding;
    private ResultsObservableViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentResultsBinding.inflate(inflater, container, false);
        EdgeToEdgeHelper.applyInsets(
                binding.resultsRoot,
                binding.resultsTopBarContainer,
                binding.resultsScrollView
        );

        viewModel = new ResultsObservableViewModel(requireContext());
        binding.setVm(viewModel);

        Bundle args = getArguments();
        String title = args != null ? args.getString(ARG_TITLE) : null;
        String mode = args != null ? args.getString(ARG_MODE) : "official";
        String category = args != null ? args.getString(ARG_CATEGORY) : "all";
        String delivery = args != null ? args.getString(ARG_DELIVERY) : "sheet";
        String render = args != null ? args.getString(ARG_RENDER) : "3d";
        boolean muted = args != null && args.getBoolean(ARG_MUTED, false);
        int count = args != null ? args.getInt(ARG_COUNT, 30) : 30;
        int correct = args != null ? args.getInt(ARG_CORRECT, 0) : 0;
        int total = args != null ? args.getInt(ARG_TOTAL, 30) : 30;
        boolean passed = args != null && args.getBoolean(ARG_PASSED, false);

        ArrayList<MistakeItem> mistakes = new ArrayList<>();
        Object rawMistakes = args != null ? args.getSerializable(ARG_MISTAKES) : null;
        if (rawMistakes instanceof ArrayList<?>) {
            for (Object obj : (ArrayList<?>) rawMistakes) {
                if (obj instanceof MistakeItem) {
                    mistakes.add((MistakeItem) obj);
                }
            }
        }

        viewModel.bindSummary(title, mode, correct, total, passed, mistakes.size());

        MistakesAdapter adapter = new MistakesAdapter();
        binding.rvMistakes.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMistakes.setAdapter(adapter);
        adapter.submitList(mistakes);
        binding.rvMistakes.scheduleLayoutAnimation();

        NavController navController = NavHostFragment.findNavController(this);

        binding.btnRetryExam.setOnClickListener(v -> {
            if ("mistakes".equals(mode) && new MistakeRepository(requireContext()).getMistakeCount() == 0) {
                Toast.makeText(requireContext(), R.string.mistakes_all_cleared_toast, Toast.LENGTH_SHORT).show();
                navController.popBackStack();
                return;
            }
            Bundle retryArgs = new Bundle();
            if ("drive".equals(delivery)) {
                retryArgs.putString(GameWebViewFragment.ARG_MODE, mode);
                retryArgs.putString(GameWebViewFragment.ARG_CATEGORY, category);
                retryArgs.putInt(GameWebViewFragment.ARG_COUNT, count);
                retryArgs.putString(GameWebViewFragment.ARG_TITLE, title);
                retryArgs.putString(GameWebViewFragment.ARG_RENDER, render != null ? render : "3d");
                retryArgs.putBoolean(GameWebViewFragment.ARG_MUTED, muted);
                navController.navigate(R.id.action_resultsFragment_to_gameWebViewFragment, retryArgs);
            } else {
                retryArgs.putString(QuizFragment.ARG_MODE, mode);
                retryArgs.putString(QuizFragment.ARG_CATEGORY, category);
                retryArgs.putInt(QuizFragment.ARG_COUNT, count);
                retryArgs.putString(QuizFragment.ARG_TITLE, title);
                navController.navigate(R.id.action_resultsFragment_to_quizFragment, retryArgs);
            }
        });

        binding.btnBackHome.setOnClickListener(v -> navController.popBackStack());

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
