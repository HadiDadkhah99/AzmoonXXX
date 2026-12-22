package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewPropertyAnimator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.Observable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.R;
import com.foc.exam.driver.databinding.FragmentProfileBinding;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.ui.SubscriptionDialogHelper;
import com.foc.exam.driver.ui.adapter.HistoryAdapter;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

public class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private MainObservableViewModel vm;
    private HistoryAdapter historyAdapter;
    private boolean clearingWithAnimation = false;

    private final Observable.OnPropertyChangedCallback vmCallback = new Observable.OnPropertyChangedCallback() {
        @Override
        public void onPropertyChanged(Observable sender, int propertyId) {
            if (propertyId == BR.historyEmpty
                    || propertyId == BR.totalExamsText
                    || propertyId == BR._all) {
                refreshList();
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        vm = activity.getSharedViewModel();
        binding.setVm(vm);

        historyAdapter = new HistoryAdapter();
        binding.rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistory.setAdapter(historyAdapter);

        binding.btnBuySubscription.setOnClickListener(v -> activity.openSubscriptionPlansOnProfile());
        binding.btnClearHistory.setOnClickListener(v -> onClearHistoryClicked(activity));

        vm.addOnPropertyChangedCallback(vmCallback);
        vm.refreshSubscriptionState();
        refreshList();

        return binding.getRoot();
    }

    private void onClearHistoryClicked(MainActivity activity) {
        if (clearingWithAnimation || vm == null) return;
        if (vm.isHistoryEmpty()) {
            Toast.makeText(requireContext(), R.string.profile_clear_empty_toast, Toast.LENGTH_SHORT).show();
            return;
        }
        SubscriptionDialogHelper.showClearHistoryConfirmDialog(activity, this::animateAndClearHistory);
    }

    private void animateAndClearHistory() {
        if (binding == null || vm == null || clearingWithAnimation) return;
        clearingWithAnimation = true;
        binding.btnClearHistory.setEnabled(false);

        int childCount = binding.rvHistory.getChildCount();
        if (childCount <= 0) {
            finishClearHistoryWithTransition();
            return;
        }

        float slideOffset = -64f * getResources().getDisplayMetrics().density;
        AccelerateInterpolator accel = new AccelerateInterpolator(1.3f);

        for (int i = 0; i < childCount; i++) {
            View child = binding.rvHistory.getChildAt(i);
            if (child == null) continue;
            child.animate().cancel();
            boolean isLast = (i == childCount - 1);
            long delay = Math.min(i, 5) * 50L;
            ViewPropertyAnimator anim = child.animate()
                    .alpha(0f)
                    .translationX(slideOffset)
                    .scaleX(0.92f)
                    .scaleY(0.92f)
                    .setStartDelay(delay)
                    .setDuration(240L)
                    .setInterpolator(accel);
            if (isLast) {
                anim.withEndAction(this::finishClearHistoryWithTransition);
            }
            anim.start();
        }
    }

    private void finishClearHistoryWithTransition() {
        if (!isAdded() || binding == null || vm == null) {
            clearingWithAnimation = false;
            return;
        }
        AutoTransition transition = new AutoTransition();
        transition.setDuration(260L);
        transition.setInterpolator(new DecelerateInterpolator());
        TransitionManager.beginDelayedTransition(binding.profileRoot, transition);

        vm.clearHistory();
        binding.btnClearHistory.setEnabled(true);
        clearingWithAnimation = false;
        Toast.makeText(requireContext(), R.string.profile_clear_done_toast, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (vm != null) {
            vm.refreshFromHistory();
            vm.refreshSubscriptionState();
        }
        refreshList();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).refreshMyCreditFromServer(null);
        }
    }

    private void refreshList() {
        if (historyAdapter != null && vm != null) {
            historyAdapter.submitList(vm.getHistoryItems());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        clearingWithAnimation = false;
        if (binding != null) {
            for (int i = 0; i < binding.rvHistory.getChildCount(); i++) {
                View child = binding.rvHistory.getChildAt(i);
                if (child != null) {
                    child.animate().cancel();
                }
            }
        }
        if (vm != null) {
            vm.removeOnPropertyChangedCallback(vmCallback);
        }
        binding = null;
    }
}
