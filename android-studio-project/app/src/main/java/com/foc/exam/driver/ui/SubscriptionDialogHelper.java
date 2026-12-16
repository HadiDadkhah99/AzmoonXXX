package com.foc.exam.driver.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.SubscriptionManager;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.lang.ref.WeakReference;
import java.util.List;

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
            MainActivity activity,
            @Nullable Runnable onPurchaseCompleted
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
        Button btnClose = sheetView.findViewById(R.id.btnClosePlansSheet);

        List<SubscriptionManager.SubscriptionPlan> plans =
                SubscriptionManager.getInstance(activity).getSubscriptionPlans();
        int cardSpacingPx = Math.round(10f * activity.getResources().getDisplayMetrics().density);

        plansContainer.removeAllViews();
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
                activity.activateSubscription(plan, onPurchaseCompleted);
            });

            plansContainer.addView(card);
        }

        btnClose.setOnClickListener(v -> sheetDialog.dismiss());

        activePlansSheetRef = new WeakReference<>(sheetDialog);
        sheetDialog.show();
    }

    public static void showFirstInstallTrialDialog(MainActivity activity, SubscriptionManager subManager) {
        if (activity == null || activity.isFinishing()) return;
        dismissActiveDialog();

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_subscription_prompt, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(false);

        TextView tvBadge = view.findViewById(R.id.tvDialogBadge);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvBody = view.findViewById(R.id.tvDialogBody);
        Button btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        Button btnSecondary = view.findViewById(R.id.btnDialogSecondary);

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_ok);
        tvBadge.setText(R.string.sub_welcome_badge);
        tvTitle.setText(R.string.sub_welcome_title);
        tvBody.setText(R.string.sub_welcome_body);
        btnPrimary.setText(R.string.sub_btn_start_trial);
        btnSecondary.setVisibility(View.GONE);

        btnPrimary.setOnClickListener(v -> {
            subManager.markFirstInstallDialogShown();
            dialog.dismiss();
        });

        applyDialogWindowStyle(dialog, activity);
        trackAndShow(dialog);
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

        tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
        tvBadge.setText(R.string.sub_locked_badge);
        tvTitle.setText(R.string.sub_locked_title);
        tvBody.setText(R.string.sub_locked_body);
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

    private static void applyDialogWindowStyle(Dialog dialog, Activity activity) {
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.90f);
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}
