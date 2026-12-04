package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.Observable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.databinding.FragmentProfileBinding;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.ui.adapter.HistoryAdapter;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

public class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private MainObservableViewModel vm;
    private HistoryAdapter historyAdapter;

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

        binding.btnBuySubscription.setOnClickListener(v -> activity.purchaseSubscription(null));

        vm.addOnPropertyChangedCallback(vmCallback);
        vm.refreshSubscriptionState();
        refreshList();

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (vm != null) {
            vm.refreshFromHistory();
            vm.refreshSubscriptionState();
        }
        refreshList();
    }

    private void refreshList() {
        if (historyAdapter != null && vm != null) {
            historyAdapter.submitList(vm.getHistoryItems());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (vm != null) {
            vm.removeOnPropertyChangedCallback(vmCallback);
        }
        binding = null;
    }
}
