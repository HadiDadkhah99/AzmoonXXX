package com.foc.exam.driver.ui.fragment;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.Observable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.R;
import com.foc.exam.driver.data.QuestionRepository;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.databinding.FragmentCategoriesBinding;
import com.foc.exam.driver.model.CategoryItem;
import com.foc.exam.driver.model.SignCatalogItem;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.ui.adapter.CategoryAdapter;
import com.foc.exam.driver.ui.adapter.SignsAdapter;
import com.foc.exam.driver.util.PersianFormat;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategoriesFragment extends Fragment {
    private static final int COLOR_FILTER_ACTIVE_BG = Color.parseColor("#2B364B");
    private static final int COLOR_FILTER_INACTIVE_BG = Color.TRANSPARENT;
    private static final int COLOR_FILTER_ACTIVE_TEXT = Color.parseColor("#FFFFFF");
    private static final int COLOR_FILTER_INACTIVE_TEXT = Color.parseColor("#475569");

    private FragmentCategoriesBinding binding;
    private MainObservableViewModel vm;
    private CategoryAdapter categoryAdapter;
    private SignsAdapter signsAdapter;
    private List<SignCatalogItem> allSigns = new ArrayList<>();
    private String activeSignGroup = "all";
    private String currentSearch = "";

    private final Observable.OnPropertyChangedCallback vmCallback = new Observable.OnPropertyChangedCallback() {
        @Override
        public void onPropertyChanged(Observable sender, int propertyId) {
            if (binding == null || vm == null) return;
            if (propertyId == BR.categoryQuestionCount
                    || propertyId == BR.totalExamsText
                    || propertyId == BR._all) {
                refreshCategories();
            } else if (propertyId == BR.hasFullAccess || propertyId == BR.subscribed) {
                refreshCategories();
                filterSigns(true);
            } else if (propertyId == BR.categoriesSubTab || propertyId == BR.topicsSubTabActive) {
                AutoTransition transition = new AutoTransition();
                transition.setDuration(260);
                transition.setInterpolator(new DecelerateInterpolator());
                TransitionManager.beginDelayedTransition(binding.categoriesRoot, transition);
                if (vm.isTopicsSubTabActive()) {
                    binding.rvCategories.scheduleLayoutAnimation();
                } else {
                    binding.rvSigns.scheduleLayoutAnimation();
                }
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCategoriesBinding.inflate(inflater, container, false);
        MainActivity activity = (MainActivity) requireActivity();
        vm = activity.getSharedViewModel();
        binding.setVm(vm);

        categoryAdapter = new CategoryAdapter(new CategoryAdapter.OnCategoryActionListener() {
            @Override
            public void onQuickTest(CategoryItem item) {
                activity.launchNativeQuiz("practice", item.getKey(), vm.getCategoryQuestionCount(), item.getTitle());
            }

            @Override
            public void onDriveTest(CategoryItem item) {
                activity.launchWebViewGame(
                        "practice",
                        item.getKey(),
                        vm.getCategoryQuestionCount(),
                        getString(R.string.game_title_category_fmt, item.getTitle())
                );
            }
        });

        binding.rvCategories.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCategories.setAdapter(categoryAdapter);

        signsAdapter = new SignsAdapter();
        binding.rvSigns.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSigns.setAdapter(signsAdapter);

        allSigns = QuestionRepository.getInstance(requireContext()).getUniqueSignsCatalog();

        binding.btnCount10.setOnClickListener(v -> vm.setCategoryQuestionCount(10));
        binding.btnCount20.setOnClickListener(v -> vm.setCategoryQuestionCount(20));
        binding.btnCount30.setOnClickListener(v -> vm.setCategoryQuestionCount(30));

        binding.btnSignFilterAll.setOnClickListener(v -> selectSignFilter("all", true));
        binding.btnSignFilterProhibitory.setOnClickListener(v -> selectSignFilter("prohibitory", true));
        binding.btnSignFilterMandatory.setOnClickListener(v -> selectSignFilter("mandatory", true));
        binding.btnSignFilterWarning.setOnClickListener(v -> selectSignFilter("warning", true));
        binding.btnSignFilterInfo.setOnClickListener(v -> selectSignFilter("info", true));
        binding.btnSignFilterGuide.setOnClickListener(v -> selectSignFilter("guide", true));
        binding.btnSignFilterSupplementary.setOnClickListener(v -> selectSignFilter("supplementary", true));

        binding.etSignsSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearch = s != null ? s.toString().trim() : "";
                filterSigns(false);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        updateSignsLockedDescription();
        binding.btnUnlockSigns.setOnClickListener(v -> activity.openSubscriptionPlansOnProfile());

        vm.addOnPropertyChangedCallback(vmCallback);
        vm.refreshSubscriptionState();
        refreshCategories();
        selectSignFilter("all", false);

        return binding.getRoot();
    }

    private void updateSignsLockedDescription() {
        if (binding == null || getContext() == null) return;
        String limitText = PersianFormat.toFa(SubscriptionManager.FREE_SIGNS_PREVIEW_LIMIT);
        String durationAdj = SubscriptionManager.getInstance(requireContext())
                .getFormattedTrialDurationAdjective();
        if (!durationAdj.isEmpty()) {
            binding.tvSignsLockedDesc.setText(getString(
                    R.string.sub_signs_locked_desc_duration_fmt,
                    durationAdj,
                    limitText
            ));
        } else {
            binding.tvSignsLockedDesc.setText(getString(
                    R.string.sub_signs_locked_desc_fmt,
                    limitText
            ));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (vm != null) {
            vm.refreshSubscriptionState();
        }
        updateSignsLockedDescription();
        refreshCategories();
        filterSigns(false);
    }

    private void refreshCategories() {
        if (categoryAdapter != null && vm != null) {
            categoryAdapter.submitList(vm.buildCategoryItems());
        }
    }

    private void selectSignFilter(String group, boolean animate) {
        if (animate && group.equals(activeSignGroup)) {
            return;
        }
        String previousGroup = activeSignGroup;
        activeSignGroup = group;

        styleFilterButton(binding.btnSignFilterAll, "all".equals(group), animate && ("all".equals(group) || "all".equals(previousGroup)));
        styleFilterButton(binding.btnSignFilterProhibitory, "prohibitory".equals(group), animate && ("prohibitory".equals(group) || "prohibitory".equals(previousGroup)));
        styleFilterButton(binding.btnSignFilterMandatory, "mandatory".equals(group), animate && ("mandatory".equals(group) || "mandatory".equals(previousGroup)));
        styleFilterButton(binding.btnSignFilterWarning, "warning".equals(group), animate && ("warning".equals(group) || "warning".equals(previousGroup)));
        styleFilterButton(binding.btnSignFilterInfo, "info".equals(group), animate && ("info".equals(group) || "info".equals(previousGroup)));
        styleFilterButton(binding.btnSignFilterGuide, "guide".equals(group), animate && ("guide".equals(group) || "guide".equals(previousGroup)));
        styleFilterButton(binding.btnSignFilterSupplementary, "supplementary".equals(group), animate && ("supplementary".equals(group) || "supplementary".equals(previousGroup)));

        filterSigns(animate);
    }

    private void styleFilterButton(Button btn, boolean active, boolean animate) {
        float density = btn.getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(8.5f * density);
        btn.setBackground(bg);
        btn.setIncludeFontPadding(false);
        int padH = Math.round(4f * density);
        btn.setPadding(padH, 0, padH, 0);

        if (!animate) {
            bg.setColor(active ? COLOR_FILTER_ACTIVE_BG : COLOR_FILTER_INACTIVE_BG);
            btn.setTextColor(active ? COLOR_FILTER_ACTIVE_TEXT : COLOR_FILTER_INACTIVE_TEXT);
            btn.setScaleX(1f);
            btn.setScaleY(1f);
            return;
        }

        int fromBg = active ? COLOR_FILTER_INACTIVE_BG : COLOR_FILTER_ACTIVE_BG;
        int toBg = active ? COLOR_FILTER_ACTIVE_BG : COLOR_FILTER_INACTIVE_BG;
        int fromText = active ? COLOR_FILTER_INACTIVE_TEXT : COLOR_FILTER_ACTIVE_TEXT;
        int toText = active ? COLOR_FILTER_ACTIVE_TEXT : COLOR_FILTER_INACTIVE_TEXT;

        ValueAnimator colorAnim = ValueAnimator.ofFloat(0f, 1f);
        colorAnim.setDuration(220);
        ArgbEvaluator evaluator = new ArgbEvaluator();
        colorAnim.addUpdateListener(anim -> {
            float f = (float) anim.getAnimatedValue();
            bg.setColor((int) evaluator.evaluate(f, fromBg, toBg));
            btn.setTextColor((int) evaluator.evaluate(f, fromText, toText));
        });
        colorAnim.start();

        if (active) {
            btn.animate().cancel();
            btn.setScaleX(0.93f);
            btn.setScaleY(0.93f);
            btn.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(240)
                    .setInterpolator(new OvershootInterpolator(1.7f))
                    .start();
        }
    }

    private List<SignCatalogItem> getAccessibleSigns(boolean fullAccess) {
        if (fullAccess) {
            return allSigns;
        }
        Map<String, Integer> countByGroup = new HashMap<>();
        List<SignCatalogItem> limited = new ArrayList<>();
        for (SignCatalogItem item : allSigns) {
            String groupKey = (item.group != null && !item.group.isEmpty()) ? item.group : "other";
            Integer existing = countByGroup.get(groupKey);
            int currentCount = existing != null ? existing : 0;
            if (currentCount < SubscriptionManager.FREE_SIGNS_PREVIEW_LIMIT) {
                limited.add(item);
                countByGroup.put(groupKey, currentCount + 1);
            }
        }
        return limited;
    }

    private void filterSigns(boolean animateCascade) {
        if (signsAdapter == null || getContext() == null) return;
        boolean fullAccess = SubscriptionManager.getInstance(requireContext()).hasFullAccess();
        List<SignCatalogItem> sourceSigns = getAccessibleSigns(fullAccess);

        List<SignCatalogItem> filtered = new ArrayList<>();
        for (SignCatalogItem item : sourceSigns) {
            boolean matchesGroup = "all".equals(activeSignGroup) || activeSignGroup.equals(item.group);
            boolean matchesQuery = currentSearch.isEmpty()
                    || (item.title != null && item.title.contains(currentSearch))
                    || (item.explanation != null && item.explanation.contains(currentSearch));
            if (matchesGroup && matchesQuery) {
                filtered.add(item);
            }
        }
        signsAdapter.submitList(filtered);
        if (animateCascade && binding != null) {
            binding.rvSigns.scrollToPosition(0);
            binding.rvSigns.scheduleLayoutAnimation();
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
