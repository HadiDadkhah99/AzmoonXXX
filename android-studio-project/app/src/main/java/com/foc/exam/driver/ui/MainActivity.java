package com.foc.exam.driver.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import android.widget.Toast;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.databinding.DataBindingUtil;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.databinding.ActivityMainBinding;
import com.foc.exam.driver.ui.fragment.GameWebViewFragment;
import com.foc.exam.driver.ui.fragment.QuizFragment;
import com.foc.exam.driver.util.DeviceSecurityHelper;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

public class MainActivity extends AppCompatActivity {
    private static final long TRIAL_WATCH_INTERVAL_MS = 1000L;

    private ActivityMainBinding binding;
    private MainObservableViewModel viewModel;
    private SubscriptionManager subscriptionManager;
    private NavController navController;
    private boolean parallelBlocked = false;
    private boolean wasFullAccessActive = false;

    private final Handler trialWatchHandler = new Handler(Looper.getMainLooper());
    private final Runnable trialWatchRunnable = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed() || parallelBlocked) {
                return;
            }
            enforceTrialState(true);
            if (!subscriptionManager.isSubscribed() && subscriptionManager.hasFullAccess()) {
                trialWatchHandler.postDelayed(this, TRIAL_WATCH_INTERVAL_MS);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main);
        subscriptionManager = SubscriptionManager.getInstance(this);
        viewModel = new MainObservableViewModel(this);
        binding.setVm(viewModel);

        EdgeToEdgeHelper.setup(
                this,
                binding.mainRoot,
                binding.topBarContainer,
                binding.bottomNavContainer,
                false,
                true
        );

        NavHostFragment navHostFragment = (NavHostFragment)
                getSupportFragmentManager().findFragmentById(R.id.navHostFragment);
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                int id = destination.getId();
                if (id == R.id.examFragment) {
                    selectBottomTab(0, getString(R.string.title_exam));
                    EdgeToEdgeHelper.setAppearance(this, false, true);
                    viewModel.refreshFromHistory();
                } else if (id == R.id.gameFragment) {
                    selectBottomTab(1, getString(R.string.title_game));
                    EdgeToEdgeHelper.setAppearance(this, false, true);
                } else if (id == R.id.categoriesFragment) {
                    selectBottomTab(2, getString(R.string.title_categories));
                    EdgeToEdgeHelper.setAppearance(this, false, true);
                    viewModel.refreshFromHistory();
                    viewModel.refreshSubscriptionState();
                } else if (id == R.id.profileFragment) {
                    selectBottomTab(3, getString(R.string.title_profile));
                    EdgeToEdgeHelper.setAppearance(this, false, true);
                    viewModel.refreshFromHistory();
                    viewModel.refreshSubscriptionState();
                } else if (id == R.id.gameWebViewFragment) {
                    viewModel.setShowMainChrome(false);
                    EdgeToEdgeHelper.setAppearance(this, false, false);
                } else {
                    viewModel.setShowMainChrome(false);
                    EdgeToEdgeHelper.setAppearance(this, false, true);
                }
                binding.mainRoot.post(() -> ViewCompat.requestApplyInsets(binding.mainRoot));
            });
        }

        binding.navExamTab.setOnClickListener(v -> navigateToTab(v, R.id.examFragment));
        binding.navGameTab.setOnClickListener(v -> navigateToTab(v, R.id.gameFragment));
        binding.navCategoriesTab.setOnClickListener(v -> navigateToTab(v, R.id.categoriesFragment));
        binding.navProfileTab.setOnClickListener(v -> navigateToTab(v, R.id.profileFragment));

        if (DeviceSecurityHelper.isParallelOrClonedEnvironment(this)) {
            parallelBlocked = true;
            binding.mainRoot.setVisibility(View.INVISIBLE);
            binding.mainRoot.post(() ->
                    SubscriptionDialogHelper.showParallelEnvironmentBlockedDialog(this));
            return;
        }

        if (subscriptionManager.shouldShowFirstInstallDialog()) {
            binding.mainRoot.post(() ->
                    SubscriptionDialogHelper.showFirstInstallTrialDialog(this, subscriptionManager));
        }
        wasFullAccessActive = subscriptionManager.hasFullAccess();
    }

    private void selectBottomTab(int tabIndex, String title) {
        if (binding != null) {
            if (viewModel.getActiveTabIndex() != tabIndex) {
                AutoTransition transition = new AutoTransition();
                transition.setDuration(180);
                TransitionManager.beginDelayedTransition(binding.bottomNavRow, transition);
            }
            if (tabIndex == 3) {
                binding.topBarContainer.setBackgroundColor(getColor(R.color.navy_primary));
                binding.topBarContainer.setElevation(0f);
            } else {
                binding.topBarContainer.setBackgroundResource(R.drawable.bg_topbar_navy);
                binding.topBarContainer.setElevation(4f * getResources().getDisplayMetrics().density);
            }
        }
        viewModel.setShowMainChrome(true);
        viewModel.setActiveTabIndex(tabIndex);
        viewModel.setTopbarTitle(title);
    }

    private void navigateToTab(View tabView, @IdRes int destinationId) {
        animateTabTap(tabView);
        if (navController == null) return;
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == destinationId) {
            return;
        }
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setRestoreState(true)
                .setEnterAnim(R.anim.nav_tab_enter)
                .setExitAnim(R.anim.nav_tab_exit)
                .setPopEnterAnim(R.anim.nav_tab_enter)
                .setPopExitAnim(R.anim.nav_tab_exit)
                .setPopUpTo(navController.getGraph().getStartDestinationId(), false, true)
                .build();
        navController.navigate(destinationId, null, options);
    }

    private void animateTabTap(View tabView) {
        tabView.animate().cancel();
        tabView.setScaleX(0.92f);
        tabView.setScaleY(0.92f);
        tabView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220)
                .setInterpolator(new OvershootInterpolator(1.6f))
                .start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (parallelBlocked || DeviceSecurityHelper.isParallelOrClonedEnvironment(this)) {
            if (!parallelBlocked) {
                parallelBlocked = true;
                binding.mainRoot.setVisibility(View.INVISIBLE);
                SubscriptionDialogHelper.showParallelEnvironmentBlockedDialog(this);
            }
            return;
        }
        if (viewModel != null) {
            viewModel.refreshFromHistory();
        }
        enforceTrialState(true);
        startTrialWatcher();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopTrialWatcher();
    }

    @Override
    protected void onDestroy() {
        stopTrialWatcher();
        super.onDestroy();
    }

    private void startTrialWatcher() {
        stopTrialWatcher();
        if (!parallelBlocked && !subscriptionManager.isSubscribed() && subscriptionManager.hasFullAccess()) {
            trialWatchHandler.postDelayed(trialWatchRunnable, TRIAL_WATCH_INTERVAL_MS);
        }
    }

    private void stopTrialWatcher() {
        trialWatchHandler.removeCallbacks(trialWatchRunnable);
    }

    private void enforceTrialState(boolean promptOnJustExpired) {
        if (viewModel != null) {
            viewModel.refreshSubscriptionState();
        }
        boolean hasAccessNow = subscriptionManager.hasFullAccess();
        boolean justExpired = wasFullAccessActive && !hasAccessNow && !subscriptionManager.isSubscribed();
        wasFullAccessActive = hasAccessNow;

        if (!hasAccessNow) {
            stopTrialWatcher();
            boolean poppedGatedScreen = exitGatedScreenIfActive();
            if ((justExpired && promptOnJustExpired) || poppedGatedScreen) {
                SubscriptionDialogHelper.showSubscriptionRequiredDialog(this, null);
            }
        }
    }

    private boolean exitGatedScreenIfActive() {
        if (navController == null) return false;
        NavDestination current = navController.getCurrentDestination();
        if (current == null) return false;
        int id = current.getId();
        if (id == R.id.quizFragment
                || id == R.id.gameWebViewFragment
                || id == R.id.resultsFragment) {
            navController.popBackStack(id, true);
            return true;
        }
        return false;
    }

    public MainObservableViewModel getSharedViewModel() {
        return viewModel;
    }

    public void openSubscriptionPlansOnProfile() {
        if (parallelBlocked || isFinishing() || isDestroyed()) return;
        if (navController == null) {
            SubscriptionDialogHelper.showSubscriptionPlansBottomSheet(this, null);
            return;
        }
        NavDestination current = navController.getCurrentDestination();
        boolean alreadyOnProfile = current != null && current.getId() == R.id.profileFragment;
        if (alreadyOnProfile) {
            SubscriptionDialogHelper.showSubscriptionPlansBottomSheet(this, null);
            return;
        }
        navigateToTab(binding.navProfileTab, R.id.profileFragment);
        binding.mainRoot.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed() && !parallelBlocked) {
                SubscriptionDialogHelper.showSubscriptionPlansBottomSheet(this, null);
            }
        }, 240L);
    }

    public void activateSubscription(SubscriptionManager.SubscriptionType subscriptionType) {
        activateSubscription(subscriptionType, null);
    }

    public void activateSubscription(String subscriptionTypeKey) {
        activateSubscription(SubscriptionManager.SubscriptionType.fromKey(subscriptionTypeKey), null);
    }

    public void activateSubscription(
            @Nullable SubscriptionManager.SubscriptionPlan plan,
            @Nullable Runnable onSuccess
    ) {
        SubscriptionManager.SubscriptionType type =
                plan != null ? plan.getType() : SubscriptionManager.SubscriptionType.LIFETIME;
        String customTitle = (plan != null && !plan.getTitle().isEmpty()) ? plan.getTitle() : null;
        activateSubscriptionInternal(type, customTitle, onSuccess);
    }

    public void activateSubscription(
            SubscriptionManager.SubscriptionType subscriptionType,
            @Nullable Runnable onSuccess
    ) {
        activateSubscriptionInternal(subscriptionType, null, onSuccess);
    }

    private void activateSubscriptionInternal(
            @Nullable SubscriptionManager.SubscriptionType subscriptionType,
            @Nullable String customPlanTitle,
            @Nullable Runnable onSuccess
    ) {
        if (parallelBlocked) return;
        SubscriptionManager.SubscriptionType resolvedType =
                subscriptionType != null ? subscriptionType : SubscriptionManager.SubscriptionType.LIFETIME;
        subscriptionManager.purchaseSubscription(this, resolvedType, new SubscriptionManager.OnSubscriptionResultListener() {
            @Override
            public void onPurchaseSuccess() {
                wasFullAccessActive = true;
                stopTrialWatcher();
                if (viewModel != null) {
                    viewModel.refreshSubscriptionState();
                }
                String planTitle = (customPlanTitle != null && !customPlanTitle.isEmpty())
                        ? customPlanTitle
                        : subscriptionManager.getPlanTitle(resolvedType);
                Toast.makeText(
                        MainActivity.this,
                        getString(R.string.sub_activated_plan_toast_fmt, planTitle),
                        Toast.LENGTH_SHORT
                ).show();
                if (onSuccess != null) {
                    onSuccess.run();
                }
            }

            @Override
            public void onPurchaseCancelledOrFailed(String reason) {
                if (reason != null && !reason.isEmpty()) {
                    Toast.makeText(MainActivity.this, reason, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    public void purchaseSubscription(@Nullable Runnable onSuccess) {
        openSubscriptionPlansOnProfile();
    }

    public void launchNativeQuiz(String mode, String category, int count, String title) {
        if (parallelBlocked) return;
        if (!subscriptionManager.hasFullAccess()) {
            SubscriptionDialogHelper.showSubscriptionRequiredDialog(
                    this,
                    () -> launchNativeQuiz(mode, category, count, title)
            );
            return;
        }
        if (navController == null) return;
        Bundle args = new Bundle();
        args.putString(QuizFragment.ARG_MODE, mode);
        args.putString(QuizFragment.ARG_CATEGORY, category);
        args.putInt(QuizFragment.ARG_COUNT, count);
        args.putString(QuizFragment.ARG_TITLE, title);
        navController.navigate(R.id.action_global_to_quizFragment, args);
    }

    public void launchWebViewGame(String mode, String category, int count, String title) {
        if (parallelBlocked) return;
        if (!subscriptionManager.hasFullAccess()) {
            SubscriptionDialogHelper.showSubscriptionRequiredDialog(
                    this,
                    () -> launchWebViewGame(mode, category, count, title)
            );
            return;
        }
        if (navController == null) return;
        Bundle args = new Bundle();
        args.putString(GameWebViewFragment.ARG_MODE, mode);
        args.putString(GameWebViewFragment.ARG_CATEGORY, category);
        args.putInt(GameWebViewFragment.ARG_COUNT, count);
        args.putString(GameWebViewFragment.ARG_TITLE, title);
        args.putString(GameWebViewFragment.ARG_RENDER, viewModel.getRenderMode());
        args.putBoolean(GameWebViewFragment.ARG_MUTED, !viewModel.isSoundEnabled());
        navController.navigate(R.id.action_global_to_gameWebViewFragment, args);
    }

    public void openPdfReader() {
        if (parallelBlocked || navController == null) return;
        navController.navigate(R.id.action_global_to_pdfReaderFragment);
    }

    public void launchMistakesReview() {
        if (parallelBlocked || navController == null) return;
        Bundle args = new Bundle();
        args.putString(QuizFragment.ARG_MODE, "mistakes");
        args.putString(QuizFragment.ARG_CATEGORY, "all");
        args.putInt(QuizFragment.ARG_COUNT, 0);
        args.putString(QuizFragment.ARG_TITLE, getString(R.string.mistakes_quiz_title));
        navController.navigate(R.id.action_global_to_quizFragment, args);
    }
}
