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
import com.foc.exam.driver.databinding.LoginFragmentBinding;
import com.foc.exam.driver.viewmodel.LoginVM;

public class LoginFragment extends Fragment {
    @Nullable
    private LoginFragmentBinding binding;
    @Nullable
    private LoginVM viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_login, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null) {
            return;
        }
        NavController navController = Navigation.findNavController(view);
        viewModel = new LoginVM(requireActivity(), navController, view);
        binding.setViewModel(viewModel);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        if (binding == null) {
            return;
        }
        binding.editTextPhone.setText("");
        binding.editTextPhone2.setText("");
        binding.checkBox.setChecked(false);
        if (viewModel != null) {
            viewModel.resetInputs();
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
}
