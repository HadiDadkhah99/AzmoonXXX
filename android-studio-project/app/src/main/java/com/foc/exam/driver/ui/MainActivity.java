package com.foc.exam.driver.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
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
import com.foc.exam.driver.api.ApiService;
import com.foc.exam.driver.api.model.wallet.SkuModel;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.databinding.ActivityMainBinding;
import com.foc.exam.driver.ui.fragment.GameWebViewFragment;
import com.foc.exam.driver.ui.fragment.QuizFragment;
import com.foc.exam.driver.util.AppStorage;
import com.foc.exam.driver.util.AppUtil;
import com.foc.exam.driver.util.DeviceSecurityHelper;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.util.myket.MyketInAppPurchase;
import com.foc.exam.driver.viewmodel.MainObservableViewModel;

import org.greenrobot.eventbus.EventBus;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private MyketInAppPurchase myketInAppPurchase;
    private static final long TRIAL_WATCH_INTERVAL_MS = 1000L;

    private ActivityMainBinding binding;
    private MainObservableViewModel viewModel;
    private SubscriptionManager subscriptionManager;
    private NavController navController;
    public interface OnMyCreditListener {
        void onMyCreditLoaded();
        void onMyCreditFailed(@NonNull String errorMessage);
    }

    private boolean parallelBlocked = false;
    private boolean wasFullAccessActive = false;
    private boolean isLoadingMyCredit = false;
    private final List<OnMyCreditListener> myCreditListeners = new ArrayList<>();

    private final Handler trialWatchHandler = new Handler(Looper.getMainLooper());
    private final Runnable trialWatchRunnable = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed() || parallelBlocked) {
                return;
            }
            enforceTrialState(true);
            if (subscriptionManager.hasTimedCountdown()) {
                trialWatchHandler.postDelayed(this, TRIAL_WATCH_INTERVAL_MS);
            }
        }
    };



    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppUtil.lockLayoutDirection(newBase, true));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppUtil.applyWindowLayoutDirection(this, true);
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main);
        subscriptionManager = SubscriptionManager.getInstance(this);
        viewModel = new MainObservableViewModel(this);
        binding.setVm(viewModel);

        // init myket payment
        myketInAppPurchase = new MyketInAppPurchase(this, (sku, planTitle) ->
                handlePurchaseSuccess(planTitle));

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
        if (myketInAppPurchase != null) {
            myketInAppPurchase.release();
            myketInAppPurchase = null;
        }
        myCreditListeners.clear();
        stopTrialWatcher();
        super.onDestroy();
    }

    private void startTrialWatcher() {
        stopTrialWatcher();
        if (!parallelBlocked && subscriptionManager.hasTimedCountdown()) {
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
        boolean justExpired = wasFullAccessActive && !hasAccessNow;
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
            SubscriptionDialogHelper.showSubscriptionPlansBottomSheet(this);
            return;
        }
        NavDestination current = navController.getCurrentDestination();
        boolean alreadyOnProfile = current != null && current.getId() == R.id.profileFragment;
        if (alreadyOnProfile) {
            SubscriptionDialogHelper.showSubscriptionPlansBottomSheet(this);
            return;
        }
        navigateToTab(binding.navProfileTab, R.id.profileFragment);
        binding.mainRoot.postDelayed(() -> {
            if (!isFinishing() && !isDestroyed() && !parallelBlocked) {
                SubscriptionDialogHelper.showSubscriptionPlansBottomSheet(this);
            }
        }, 240L);
    }

    private boolean isAccountLoggedIn() {
        AppStorage storage = AppStorage.instance(this);
        return storage.isLogin() && !storage.isGuestLogin();
    }

    public void activateSubscription(@Nullable SubscriptionManager.SubscriptionPlan plan) {
        if (parallelBlocked || plan == null) return;
        if (!isAccountLoggedIn()) {
            SubscriptionDialogHelper.showLoginRequiredForPurchaseDialog(
                    this,
                    () -> startActivity(new Intent(this, StartActivity.class))
            );
            return;
        }
        String planId = plan.getId().trim();
        if (planId.isEmpty()) return;
        EventBus.getDefault().post(new SkuModel(planId, plan.getTitle()));
    }

    private void handlePurchaseSuccess(@Nullable String planTitle) {
        if (isFinishing() || isDestroyed() || parallelBlocked) return;
        refreshMyCreditFromServer(new OnMyCreditListener() {
            @Override
            public void onMyCreditLoaded() {
                if (isFinishing() || isDestroyed() || parallelBlocked) return;
                if (viewModel != null) {
                    viewModel.refreshSubscriptionState();
                }
            }

            @Override
            public void onMyCreditFailed(@NonNull String errorMessage) {
                if (isFinishing() || isDestroyed() || parallelBlocked) return;
                subscriptionManager.activateSubscription(planTitle);
                wasFullAccessActive = true;
                stopTrialWatcher();
                if (viewModel != null) {
                    viewModel.refreshSubscriptionState();
                }
            }
        });
    }

    public void refreshMyCreditFromServer(@Nullable OnMyCreditListener listener) {
        if (parallelBlocked || isFinishing() || isDestroyed()) {
            return;
        }
        if (listener != null && !myCreditListeners.contains(listener)) {
            myCreditListeners.add(listener);
        }
        if (isLoadingMyCredit) {
            return;
        }
        String token = AppStorage.instance(this).getToken();
        if (token == null || token.trim().isEmpty()) {
            notifyMyCreditFailed(getString(R.string.err));
            return;
        }
        isLoadingMyCredit = true;
        AppStorage storage = AppStorage.instance(this);
        if (storage.hasPendingPurchase() && (myketInAppPurchase == null || !myketInAppPurchase.isPurchasing())) {
            String pendingToken = storage.getPendingPurchaseToken();
            String pendingSku = storage.getPendingProductId();
            ApiService.init(this).goSecondPayment(pendingToken, pendingSku, response -> {
                if (isFinishing() || isDestroyed() || parallelBlocked) {
                    isLoadingMyCredit = false;
                    myCreditListeners.clear();
                    return;
                }
                if (response == null) {
                    isLoadingMyCredit = false;
                    notifyMyCreditFailed(getString(R.string.sub_pending_retry_err));
                    return;
                }
                storage.clearPendingPurchase();
                fetchMyCreditInternal();
            }, error -> {
                isLoadingMyCredit = false;
                if (isFinishing() || isDestroyed() || parallelBlocked) {
                    myCreditListeners.clear();
                    return;
                }
                notifyMyCreditFailed(getString(R.string.sub_pending_retry_err));
            });
            return;
        }
        fetchMyCreditInternal();
    }

    private void fetchMyCreditInternal() {
        ApiService.init(this).getMyCredit(response -> {
            isLoadingMyCredit = false;
            if (isFinishing() || isDestroyed() || parallelBlocked) {
                myCreditListeners.clear();
                return;
            }
            if (response == null || !response.status) {
                String message = (response != null && response.message != null && !response.message.trim().isEmpty())
                        ? response.message.trim()
                        : getString(R.string.err);
                notifyMyCreditFailed(message);
                return;
            }
            subscriptionManager.applyWalletModel(response);
            enforceTrialState(false);
            if (subscriptionManager.hasTimedCountdown()) {
                startTrialWatcher();
            } else {
                stopTrialWatcher();
            }
            notifyMyCreditLoaded();
        }, error -> {
            isLoadingMyCredit = false;
            if (isFinishing() || isDestroyed() || parallelBlocked) {
                myCreditListeners.clear();
                return;
            }
            notifyMyCreditFailed(getString(R.string.err));
        });
    }

    public void removeMyCreditListener(@Nullable OnMyCreditListener listener) {
        if (listener != null) {
            myCreditListeners.remove(listener);
        }
    }

    private void notifyMyCreditLoaded() {
        List<OnMyCreditListener> snapshot = new ArrayList<>(myCreditListeners);
        myCreditListeners.clear();
        for (OnMyCreditListener listener : snapshot) {
            listener.onMyCreditLoaded();
        }
    }

    private void notifyMyCreditFailed(@NonNull String message) {
        List<OnMyCreditListener> snapshot = new ArrayList<>(myCreditListeners);
        myCreditListeners.clear();
        for (OnMyCreditListener listener : snapshot) {
            listener.onMyCreditFailed(message);
        }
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
