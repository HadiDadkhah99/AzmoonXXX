package com.foc.exam.driver.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.DataBindingUtil;
import androidx.fragment.app.Fragment;

import com.foc.exam.driver.R;
import com.foc.exam.driver.databinding.EnterCodeBinding;
import com.foc.exam.driver.viewmodel.EnterCodeVM;

public class EnterCodeFragment extends Fragment {

    public static String NUMBER = "NUMBER";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {

        EnterCodeBinding binding = DataBindingUtil.inflate(inflater, R.layout.fragment_enter_code, container, false);
        binding.setViewModel(new EnterCodeVM(getContext(), binding.getRoot(), getNUMBER()));


        return binding.getRoot();
    }

    String getNUMBER() {

        return getArguments() == null ? "" : getArguments().getString(NUMBER, "");
    }
}
