package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.foc.exam.driver.R;
import com.foc.exam.driver.databinding.FragmentGameBinding;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

public class GameFragment extends Fragment {
    private FragmentGameBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGameBinding.inflate(inflater, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        MainObservableViewModel vm = activity.getSharedViewModel();
        binding.setVm(vm);

        binding.btnPlaySignsGame.setOnClickListener(v ->
                activity.launchWebViewGame("practice", "signs", 10, getString(R.string.game_title_signs)));

        binding.btnPlayRightOfWayGame.setOnClickListener(v ->
                activity.launchWebViewGame("practice", "right_of_way", 10, getString(R.string.game_title_right_of_way)));

        binding.btnPlayLightsGame.setOnClickListener(v ->
                activity.launchWebViewGame("practice", "lights_pedestrians", 10, getString(R.string.game_title_lights)));

        binding.btnPlayMixedGame.setOnClickListener(v ->
                activity.launchWebViewGame("practice", "all", 15, getString(R.string.game_title_mixed)));

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
