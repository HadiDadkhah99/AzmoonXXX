package com.foc.exam.driver.ui;

import android.animation.Animator;
import android.animation.Keyframe;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.SubscriptionManager;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SubscriptionDialogHelper {
    private static WeakReference<Dialog> activeDialogRef;
    private static WeakReference<BottomSheetDialog> activePlansSheetRef;

    private SubscriptionDialogHelper() {
    }

    private static void dismissActiveDialog() {
        if (activeDialogRef != null) {
            Dialog existing = activeDialogRef.get();
            if (existing != null && existing.isShowing()) {
                try {
                    existing.dismiss();
                } catch (Exception ignored) {
                }
            }
            activeDialogRef = null;
        }
    }

    private static void dismissActivePlansSheet() {
        if (activePlansSheetRef != null) {
            BottomSheetDialog existing = activePlansSheetRef.get();
            if (existing != null && existing.isShowing()) {
                try {
                    existing.dismiss();
                } catch (Exception ignored) {
                }
            }
            activePlansSheetRef = null;
        }
    }

    private static void trackAndShow(Dialog dialog) {
        activeDialogRef = new WeakReference<>(dialog);
        dialog.show();
    }

    public static void showSubscriptionPlansBottomSheet(
            MainActivity activity
    ) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        dismissActiveDialog();
        dismissActivePlansSheet();

        BottomSheetDialog sheetDialog = new BottomSheetDialog(activity);
        View sheetView = LayoutInflater.from(activity)
                .inflate(R.layout.bottom_sheet_subscription_plans, null, false);
        sheetDialog.setContentView(sheetView);
        sheetDialog.setCancelable(true);
        sheetDialog.setCanceledOnTouchOutside(true);

        sheetDialog.setOnShowListener(d -> {
            FrameLayout bottomSheet = sheetDialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundColor(Color.TRANSPARENT);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        LayoutInflater inflater = LayoutInflater.from(activity);
        LinearLayout plansContainer = sheetView.findViewById(R.id.plansContainer);
        View loadingGroup = sheetView.findViewById(R.id.plansLoadingGroup);
        View errorGroup = sheetView.findViewById(R.id.plansErrorGroup);
        TextView tvPlansError = sheetView.findViewById(R.id.tvPlansError);
        Button btnRetry = sheetView.findViewById(R.id.btnRetryLoadPlans);
        Button btnClose = sheetView.findViewById(R.id.btnClosePlansSheet);

        SubscriptionManager subManager = SubscriptionManager.getInstance(activity);
        int cardSpacingPx = Math.round(10f * activity.getResources().getDisplayMetrics().density);

        Runnable renderPlans = () -> {
            List<SubscriptionManager.SubscriptionPlan> plans = subManager.getSubscriptionPlans();
            loadingGroup.setVisibility(View.GONE);
            plansContainer.removeAllViews();

            if (plans.isEmpty()) {
                plansContainer.setVisibility(View.GONE);
                tvPlansError.setText(R.string.sub_sheet_empty_plans);
                errorGroup.setVisibility(View.VISIBLE);
                return;
            }

            errorGroup.setVisibility(View.GONE);
            plansContainer.setVisibility(View.VISIBLE);

            for (int i = 0; i < plans.size(); i++) {
                final SubscriptionManager.SubscriptionPlan plan = plans.get(i);
                View card = inflater.inflate(R.layout.item_subscription_plan, plansContainer, false);

                if (i > 0) {
                    LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) card.getLayoutParams();
                    params.topMargin = cardSpacingPx;
                    card.setLayoutParams(params);
                }

                TextView tvTitle = card.findViewById(R.id.tvPlanTitle);
                TextView tvBestBadge = card.findViewById(R.id.tvPlanBestBadge);
                TextView tvDescription = card.findViewById(R.id.tvPlanDescription);
                TextView tvPrice = card.findViewById(R.id.tvPlanPrice);

                tvTitle.setText(plan.getTitle());
                tvPrice.setText(plan.getPriceText());

                if (plan.getDescription().isEmpty()) {
                    tvDescription.setVisibility(View.GONE);
                } else {
                    tvDescription.setVisibility(View.VISIBLE);
                    tvDescription.setText(plan.getDescription());
                }

                boolean isBest = plan.isBestValue();
                int padStart = card.getPaddingStart();
                int padTop = card.getPaddingTop();
                int padEnd = card.getPaddingEnd();
                int padBottom = card.getPaddingBottom();
                card.setBackgroundResource(isBest
                        ? R.drawable.bg_plan_card_featured
                        : R.drawable.bg_plan_card_standard);
                card.setPaddingRelative(padStart, padTop, padEnd, padBottom);
                tvBestBadge.setVisibility(isBest ? View.VISIBLE : View.GONE);

                card.setOnClickListener(v -> {
                    sheetDialog.dismiss();
                    activity.activateSubscription(plan);
                });

                plansContainer.addView(card);
            }
        };

        MainActivity.OnMyCreditListener creditListener = new MainActivity.OnMyCreditListener() {
            @Override
            public void onMyCreditLoaded() {
                if (!sheetDialog.isShowing() || activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                renderPlans.run();
            }

            @Override
            public void onMyCreditFailed(@NonNull String errorMessage) {
                if (!sheetDialog.isShowing() || activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                if (subManager.isPlansLoaded() && !subManager.getSubscriptionPlans().isEmpty()) {
                    renderPlans.run();
                    return;
                }
                loadingGroup.setVisibility(View.GONE);
                plansContainer.setVisibility(View.GONE);
                tvPlansError.setText(errorMessage.isEmpty()
                        ? activity.getString(R.string.splash_error_network)
                        : errorMessage);
                errorGroup.setVisibility(View.VISIBLE);
            }
        };

        btnRetry.setOnClickListener(v -> {
            errorGroup.setVisibility(View.GONE);
            plansContainer.setVisibility(View.GONE);
            loadingGroup.setVisibility(View.VISIBLE);
            activity.refreshMyCreditFromServer(creditListener);
        });

        sheetDialog.setOnDismissListener(d -> activity.removeMyCreditListener(creditListener));

        if (subManager.isPlansLoaded() && !subManager.getSubscriptionPlans().isEmpty()) {
            renderPlans.run();
        } else {
            errorGroup.setVisibility(View.GONE);
            plansContainer.setVisibility(View.GONE);
            loadingGroup.setVisibility(View.VISIBLE);
            activity.refreshMyCreditFromServer(creditListener);
        }

        btnClose.setOnClickListener(v -> sheetDialog.dismiss());

        activePlansSheetRef = new WeakReference<>(sheetDialog);
        sheetDialog.show();
    }

    public static void showFirstInstallTrialDialog(MainActivity activity, SubscriptionManager subManager) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed() || subManager == null) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_welcome_trial, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        View card = view.findViewById(R.id.welcomeDialogCard);
        View btnStart = view.findViewById(R.id.btnWelcomeStart);
        TextView tvTitle = view.findViewById(R.id.tvWelcomeTitle);
        TextView tvFootnote = view.findViewById(R.id.tvWelcomeFootnote);
        String duration = subManager.getFormattedTrialDuration();
        if (!duration.isEmpty()) {
            tvTitle.setText(activity.getString(R.string.sub_welcome_title_fmt, duration));
            tvFootnote.setText(activity.getString(R.string.sub_welcome_footnote_fmt, duration));
        } else {
            tvTitle.setText(R.string.sub_welcome_title);
            tvFootnote.setText(R.string.sub_welcome_footnote);
        }
        btnStart.setClipToOutline(true);

        boolean animationsEnabled = Settings.Global.getFloat(
                activity.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
        ) > 0f;

        List<Animator> runningAnimators = new ArrayList<>();
        if (animationsEnabled) {
            setupWelcomeDialogAnimations(dialog, view, runningAnimators,
                    activity.getResources().getDisplayMetrics().density);
        }

        AtomicBoolean dismissing = new AtomicBoolean(false);
        btnStart.setOnClickListener(v -> {
            if (!dismissing.compareAndSet(false, true)) return;
            subManager.markFirstInstallDialogShown();
            for (Animator animator : runningAnimators) {
                animator.cancel();
            }
            runningAnimators.clear();
            if (!animationsEnabled) {
                safeDismiss(dialog);
                return;
            }
            card.animate()
                    .scaleX(0.94f)
                    .scaleY(0.94f)
                    .alpha(0f)
                    .setDuration(150L)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> safeDismiss(dialog))
                    .start();
        });

        dialog.setOnDismissListener(d -> {
            card.animate().cancel();
            for (Animator animator : runningAnimators) {
                animator.cancel();
            }
            runningAnimators.clear();
        });

        Window window = dialog.getWindow();
        if (window != null) {
            DisplayMetrics dm = activity.getResources().getDisplayMetrics();
            int width = Math.min(Math.round(dm.widthPixels * 0.94f), Math.round(416f * dm.density));
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.60f);
            window.setWindowAnimations(0);
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        trackAndShow(dialog);
    }

    private static void safeDismiss(@Nullable Dialog dialog) {
        if (dialog != null && dialog.isShowing()) {
            try {
                dialog.dismiss();
            } catch (Exception ignored) {
            }
        }
    }

    private static void setupWelcomeDialogAnimations(
            @NonNull Dialog dialog,
            @NonNull View root,
            @NonNull List<Animator> animators,
            float density
    ) {
        View card = root.findViewById(R.id.welcomeDialogCard);
        View giftPill = root.findViewById(R.id.welcomeGiftPill);
        View glow = root.findViewById(R.id.welcomeHeroGlow);
        View roadDashes = root.findViewById(R.id.welcomeRoadDashes);
        View carRig = root.findViewById(R.id.welcomeCarRig);
        View carSpring = root.findViewById(R.id.welcomeCarSpringGroup);
        View carShadow = root.findViewById(R.id.welcomeCarShadow);
        View headlight = root.findViewById(R.id.welcomeHeadlightBeam);
        View wheelRear = root.findViewById(R.id.welcomeWheelRear);
        View wheelFront = root.findViewById(R.id.welcomeWheelFront);
        View windTop = root.findViewById(R.id.welcomeWindTop);
        View windBottom = root.findViewById(R.id.welcomeWindBottom);
        View star1 = root.findViewById(R.id.welcomeStar1);
        View star2 = root.findViewById(R.id.welcomeStar2);
        View star3 = root.findViewById(R.id.welcomeStar3);
        View star4 = root.findViewById(R.id.welcomeStar4);
        View title = root.findViewById(R.id.tvWelcomeTitle);
        View subtitle = root.findViewById(R.id.tvWelcomeSubtitle);
        View feat1 = root.findViewById(R.id.welcomeFeat1);
        View feat2 = root.findViewById(R.id.welcomeFeat2);
        View feat3 = root.findViewById(R.id.welcomeFeat3);
        View feat4 = root.findViewById(R.id.welcomeFeat4);
        View footnote = root.findViewById(R.id.welcomeFootnote);
        View btnStart = root.findViewById(R.id.btnWelcomeStart);
        View ctaSheen = root.findViewById(R.id.welcomeCtaSheen);

        // 1. Card pop-in entrance
        card.setAlpha(0f);
        card.setScaleX(0.90f);
        card.setScaleY(0.90f);
        card.setTranslationY(22f * density);
        ObjectAnimator cardScale = ObjectAnimator.ofPropertyValuesHolder(
                card,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.90f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.90f, 1f)
        );
        cardScale.setDuration(380L);
        cardScale.setInterpolator(new OvershootInterpolator(0.85f));
        cardScale.start();
        animators.add(cardScale);

        ObjectAnimator cardFade = ObjectAnimator.ofPropertyValuesHolder(
                card,
                PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 22f * density, 0f)
        );
        cardFade.setDuration(280L);
        cardFade.setInterpolator(new DecelerateInterpolator());
        cardFade.start();
        animators.add(cardFade);

        // 2. Top gift pill spring-in
        giftPill.setAlpha(0f);
        giftPill.setScaleX(0.76f);
        giftPill.setScaleY(0.76f);
        ObjectAnimator pillAnim = ObjectAnimator.ofPropertyValuesHolder(
                giftPill,
                PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.76f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.76f, 1f)
        );
        pillAnim.setStartDelay(100L);
        pillAnim.setDuration(380L);
        pillAnim.setInterpolator(new OvershootInterpolator(1.35f));
        pillAnim.start();
        animators.add(pillAnim);

        // 3. Car smoothly cruises into frame from the left
        carRig.setAlpha(0f);
        carRig.setTranslationX(-56f * density);
        ObjectAnimator carEnter = ObjectAnimator.ofPropertyValuesHolder(
                carRig,
                PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_X, -56f * density, 0f)
        );
        carEnter.setStartDelay(80L);
        carEnter.setDuration(520L);
        carEnter.setInterpolator(new DecelerateInterpolator(1.8f));
        carEnter.start();
        animators.add(carEnter);

        // 4. Staggered rise-in for text, 2x2 feature tiles, footnote, and CTA
        animateRiseIn(title, 12f * density, 140L, animators);
        animateRiseIn(subtitle, 10f * density, 175L, animators);
        animateRiseIn(feat1, 12f * density, 210L, animators);
        animateRiseIn(feat2, 12f * density, 255L, animators);
        animateRiseIn(feat3, 12f * density, 300L, animators);
        animateRiseIn(feat4, 12f * density, 345L, animators);
        animateRiseIn(footnote, 10f * density, 385L, animators);
        animateRiseIn(btnStart, 12f * density, 425L, animators);

        // 5. Continuous seamless road scroll (40dp period matches ic_welcome_road_dashes)
        ObjectAnimator roadAnim = ObjectAnimator.ofFloat(roadDashes, View.TRANSLATION_X, 0f, -40f * density);
        roadAnim.setDuration(420L);
        roadAnim.setRepeatCount(ValueAnimator.INFINITE);
        roadAnim.setRepeatMode(ValueAnimator.RESTART);
        roadAnim.setInterpolator(new LinearInterpolator());
        roadAnim.start();
        animators.add(roadAnim);

        // 6. Physically matched spinning alloy wheels (circumference ~70dp / 95dp/s ~= 740ms)
        startWheelSpin(wheelRear, 740L, animators);
        startWheelSpin(wheelFront, 740L, animators);

        // 7. Gentle suspension bounce on body + headlight while wheels stay planted
        ObjectAnimator bounceAnim = ObjectAnimator.ofFloat(carSpring, View.TRANSLATION_Y, 0f, -1.8f * density);
        bounceAnim.setDuration(380L);
        bounceAnim.setRepeatCount(ValueAnimator.INFINITE);
        bounceAnim.setRepeatMode(ValueAnimator.REVERSE);
        bounceAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        bounceAnim.start();
        animators.add(bounceAnim);

        ObjectAnimator shadowAnim = ObjectAnimator.ofPropertyValuesHolder(
                carShadow,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 0.96f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.92f, 0.68f)
        );
        shadowAnim.setDuration(380L);
        shadowAnim.setRepeatCount(ValueAnimator.INFINITE);
        shadowAnim.setRepeatMode(ValueAnimator.REVERSE);
        shadowAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        shadowAnim.start();
        animators.add(shadowAnim);

        // 8. Soft headlight pulse & ambient emerald hero glow pulse
        ObjectAnimator beamAnim = ObjectAnimator.ofFloat(headlight, View.ALPHA, 0.68f, 1f);
        beamAnim.setDuration(1200L);
        beamAnim.setRepeatCount(ValueAnimator.INFINITE);
        beamAnim.setRepeatMode(ValueAnimator.REVERSE);
        beamAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        beamAnim.start();
        animators.add(beamAnim);

        ObjectAnimator glowAnim = ObjectAnimator.ofPropertyValuesHolder(
                glow,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.93f, 1.08f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.93f, 1.08f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.68f, 1f)
        );
        glowAnim.setDuration(2200L);
        glowAnim.setRepeatCount(ValueAnimator.INFINITE);
        glowAnim.setRepeatMode(ValueAnimator.REVERSE);
        glowAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        glowAnim.start();
        animators.add(glowAnim);

        // 9. Drifting motion wind streaks & twinkling sky stars
        startWindStreak(windTop, 22f * density, 680L, 420L, animators);
        startWindStreak(windBottom, 18f * density, 840L, 760L, animators);

        startStarTwinkle(star1, 1450L, 0L, animators);
        startStarTwinkle(star2, 1800L, 420L, animators);
        startStarTwinkle(star3, 1550L, 260L, animators);
        startStarTwinkle(star4, 1950L, 780L, animators);

        // 10. Periodic glossy sheen sweep across primary CTA once laid out
        btnStart.post(() -> {
            if (!dialog.isShowing()) return;
            int btnWidth = btnStart.getWidth();
            int sheenWidth = ctaSheen.getWidth();
            if (btnWidth <= 0 || sheenWidth <= 0) return;

            float startX = -sheenWidth * 1.4f;
            float endX = btnWidth + sheenWidth * 0.6f;
            DecelerateInterpolator sweepEase = new DecelerateInterpolator(1.2f);
            ValueAnimator sheenAnim = ValueAnimator.ofFloat(0f, 1f);
            sheenAnim.setStartDelay(850L);
            sheenAnim.setDuration(3600L);
            sheenAnim.setRepeatCount(ValueAnimator.INFINITE);
            sheenAnim.setRepeatMode(ValueAnimator.RESTART);
            sheenAnim.setInterpolator(new LinearInterpolator());
            sheenAnim.addUpdateListener(anim -> {
                float t = (float) anim.getAnimatedValue();
                if (t <= 0.22f) {
                    float p = sweepEase.getInterpolation(t / 0.22f);
                    ctaSheen.setAlpha(1f);
                    ctaSheen.setTranslationX(startX + (endX - startX) * p);
                } else if (ctaSheen.getAlpha() != 0f) {
                    ctaSheen.setAlpha(0f);
                }
            });
            sheenAnim.start();
            animators.add(sheenAnim);
        });
    }

    private static void animateRiseIn(
            @NonNull View target,
            float offsetPx,
            long delayMs,
            @NonNull List<Animator> animators
    ) {
        target.setAlpha(0f);
        target.setTranslationY(offsetPx);
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(
                target,
                PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, offsetPx, 0f)
        );
        anim.setStartDelay(delayMs);
        anim.setDuration(300L);
        anim.setInterpolator(new DecelerateInterpolator(1.5f));
        anim.start();
        animators.add(anim);
    }

    private static void startWheelSpin(
            @NonNull View wheel,
            long durationMs,
            @NonNull List<Animator> animators
    ) {
        ObjectAnimator spin = ObjectAnimator.ofFloat(wheel, View.ROTATION, 0f, 360f);
        spin.setDuration(durationMs);
        spin.setRepeatCount(ValueAnimator.INFINITE);
        spin.setRepeatMode(ValueAnimator.RESTART);
        spin.setInterpolator(new LinearInterpolator());
        spin.start();
        animators.add(spin);
    }

    private static void startWindStreak(
            @NonNull View streak,
            float travelPx,
            long durationMs,
            long delayMs,
            @NonNull List<Animator> animators
    ) {
        PropertyValuesHolder moveX = PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0f, -travelPx);
        PropertyValuesHolder alpha = PropertyValuesHolder.ofKeyframe(
                View.ALPHA,
                Keyframe.ofFloat(0f, 0f),
                Keyframe.ofFloat(0.28f, 0.75f),
                Keyframe.ofFloat(1f, 0f)
        );
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(streak, moveX, alpha);
        anim.setStartDelay(delayMs);
        anim.setDuration(durationMs);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.RESTART);
        anim.setInterpolator(new LinearInterpolator());
        anim.start();
        animators.add(anim);
    }

    private static void startStarTwinkle(
            @NonNull View star,
            long durationMs,
            long delayMs,
            @NonNull List<Animator> animators
    ) {
        star.setAlpha(0.25f);
        star.setScaleX(0.70f);
        star.setScaleY(0.70f);
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(
                star,
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.22f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.68f, 1.15f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.68f, 1.15f)
        );
        anim.setStartDelay(delayMs);
        anim.setDuration(durationMs);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.setInterpolator(new AccelerateDecelerateInterpolator());
        anim.start();
        animators.add(anim);
    }

    public static void showSubscriptionRequiredDialog(
            MainActivity activity,
            @Nullable Runnable onPurchaseCompleted
    ) {
        if (activity == null || activity.isFinishing()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(true);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        String durationAdj = SubscriptionManager.getInstance(activity).getFormattedTrialDurationAdjective();
        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
        tvBadge.setText(R.string.sub_locked_badge);
        if (!durationAdj.isEmpty()) {
            tvTitle.setText(activity.getString(R.string.sub_locked_title_fmt, durationAdj));
            tvBody.setText(activity.getString(R.string.sub_locked_body_fmt, durationAdj));
        } else {
            tvTitle.setText(R.string.sub_locked_title);
            tvBody.setText(R.string.sub_locked_body);
        }
        btnPrimary.setText(R.string.sub_btn_buy_now);
        btnSecondary.setVisibility(View.VISIBLE);

        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            activity.openSubscriptionPlansOnProfile();
        });
        btnSecondary.setOnClickListener(v -> dialog.dismiss());

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
    }

    public static void showParallelEnvironmentBlockedDialog(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
        tvBadge.setText(R.string.security_parallel_badge);
        tvTitle.setText(R.string.security_parallel_title);
        tvBody.setText(R.string.security_parallel_body);
        btnPrimary.setText(R.string.security_parallel_confirm);
        btnSecondary.setVisibility(View.GONE);

        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            activity.finishAffinity();
        });

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
    }

    public static void showClearHistoryConfirmDialog(MainActivity activity, @Nullable Runnable onConfirm) {
        if (activity == null || activity.isFinishing()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(true);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
        tvBadge.setText(R.string.profile_clear_confirm_badge);
        tvTitle.setText(R.string.profile_clear_confirm_title);
        tvBody.setText(R.string.profile_clear_confirm_body);
        btnPrimary.setText(R.string.profile_clear_confirm_yes);
        btnSecondary.setVisibility(View.VISIBLE);
        btnSecondary.setText(R.string.profile_clear_confirm_cancel);

        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
        btnSecondary.setOnClickListener(v -> dialog.dismiss());

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
    }

    public static void showLogoutConfirmDialog(
            MainActivity activity,
            @NonNull String username,
            @Nullable Runnable onConfirm
    ) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(true);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
        tvBadge.setText(R.string.profile_logout_confirm_badge);
        tvTitle.setText(R.string.profile_logout_confirm_title);
        tvBody.setText(activity.getString(R.string.profile_logout_confirm_body, username));
        btnPrimary.setText(R.string.profile_logout_confirm_yes);
        btnSecondary.setVisibility(View.VISIBLE);
        btnSecondary.setText(R.string.profile_logout_confirm_cancel);

        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
        btnSecondary.setOnClickListener(v -> dialog.dismiss());

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
    }

    public static void showEmptyMistakesDialog(MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(true);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_ok);
        tvBadge.setText(R.string.mistakes_empty_badge);
        tvTitle.setText(R.string.mistakes_empty_title);
        tvBody.setText(R.string.mistakes_empty_body);
        btnPrimary.setText(R.string.mistakes_empty_ok);
        btnSecondary.setVisibility(View.GONE);

        btnPrimary.setOnClickListener(v -> dialog.dismiss());

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
    }

    public static void showPendingPurchaseRetryDialog(
            @NonNull Activity activity,
            @Nullable Runnable onRetry
    ) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(true);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
        tvBadge.setText(R.string.sub_pending_dialog_badge);
        tvTitle.setText(R.string.sub_pending_dialog_title);
        tvBody.setText(R.string.sub_pending_dialog_body);
        btnPrimary.setText(R.string.sub_pending_dialog_retry);
        btnSecondary.setVisibility(View.VISIBLE);
        btnSecondary.setText(R.string.sub_pending_dialog_later);

        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            if (onRetry != null) {
                onRetry.run();
            }
        });
        btnSecondary.setOnClickListener(v -> dialog.dismiss());

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
    }

    public static void showLoginRequiredForPurchaseDialog(
            @NonNull Activity activity,
            @Nullable Runnable onLogin
    ) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(true);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
        tvBadge.setText(R.string.sub_login_required_badge);
        tvTitle.setText(R.string.sub_login_required_title);
        tvBody.setText(R.string.sub_login_required_body);
        btnPrimary.setText(R.string.sub_login_required_login);
        btnSecondary.setVisibility(View.VISIBLE);
        btnSecondary.setText(R.string.sub_login_required_cancel);

        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            if (onLogin != null) {
                onLogin.run();
            }
        });
        btnSecondary.setOnClickListener(v -> dialog.dismiss());

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
    }

    private static void applyDialogWindowStyle(Dialog dialog, Activity activity) {
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.90f);
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}
