package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.DataBindingUtil;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.foc.exam.driver.R;
import com.foc.exam.driver.databinding.EnterCodeBinding;
import com.foc.exam.driver.viewmodel.EnterCodeVM;

public class EnterCodeFragment extends Fragment {

    public static final String NUMBER = "NUMBER";

    @Nullable
    private EnterCodeBinding binding;
    @Nullable
    private EnterCodeVM viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_enter_code, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null) {
            return;
        }
        NavController navController = Navigation.findNavController(view);
        viewModel = new EnterCodeVM(requireActivity(), navController, view, getNUMBER());
        binding.setViewModel(viewModel);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        if (binding == null) {
            return;
        }
        binding.etHiddenCode.setText("");
        if (viewModel != null) {
            viewModel.resetCode();
        }
    }

    @Override
    public void onDestroyView() {
        if (viewModel != null) {
            viewModel.destroy();
            viewModel = null;
        }
        if (binding != null) {
            binding.unbind();
            binding = null;
        }
        super.onDestroyView();
    }

    private String getNUMBER() {
        return getArguments() == null ? "" : getArguments().getString(NUMBER, "");
    }
}
