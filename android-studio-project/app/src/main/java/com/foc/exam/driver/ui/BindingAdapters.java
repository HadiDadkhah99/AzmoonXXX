package com.foc.exam.driver.ui;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.databinding.BindingAdapter;

import com.foc.exam.driver.R;
import com.foc.exam.driver.model.Question;
import com.foc.exam.driver.ui.view.JunctionDiagramView;
import com.foc.exam.driver.ui.view.SignCanvasView;

public final class BindingAdapters {
    private BindingAdapters() {
    }

    @BindingAdapter("navTint")
    public static void bindNavTint(ImageView view, int color) {
        ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(color));
    }

    @BindingAdapter("navBold")
    public static void bindNavBold(TextView view, boolean bold) {
        Typeface tf = ResourcesCompat.getFont(view.getContext(), bold ? R.font.yekanbold : R.font.yekan);
        if (tf != null) {
            view.setTypeface(tf);
        } else {
            view.setTypeface(view.getTypeface(), bold ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    @BindingAdapter("signQuestion")
    public static void bindSignQuestion(SignCanvasView view, Question q) {
        if (q != null && q.sceneConfig != null) {
            view.setSign(q.sceneConfig.signKey, q.sceneConfig.shape);
        }
    }

    @BindingAdapter(value = {"signKey", "signShape"}, requireAll = true)
    public static void bindSignKeyAndShape(SignCanvasView view, String signKey, String signShape) {
        view.setSign(signKey, signShape);
    }

    @BindingAdapter("junctionQuestion")
    public static void bindJunctionQuestion(JunctionDiagramView view, Question q) {
        view.setQuestion(q);
    }

    @BindingAdapter("navyChoiceSelected")
    public static void bindNavyChoiceSelected(View view, boolean selected) {
        float density = view.getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(12f * density);
        bg.setColor(Color.parseColor(selected ? "#1D273B" : "#34405A"));
        if (selected) {
            bg.setStroke(Math.max(2, Math.round(1.5f * density)), Color.parseColor("#1692D6"));
        }
        view.setBackground(bg);
    }

    @BindingAdapter("segActive")
    public static void bindSegActive(Button btn, boolean active) {
        float density = btn.getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(8.5f * density);
        bg.setColor(active ? Color.parseColor("#2B364B") : Color.TRANSPARENT);
        btn.setBackground(bg);
        btn.setIncludeFontPadding(false);
        int padH = Math.round(6f * density);
        btn.setPadding(padH, 0, padH, 0);
        btn.setTextColor(Color.parseColor(active ? "#FFFFFF" : "#475569"));
    }

    @BindingAdapter(value = {"optionIndex", "selectedIndex", "correctIndex", "answered"}, requireAll = true)
    public static void bindOptionState(Button btn, int optionIndex, int selectedIndex, int correctIndex, boolean answered) {
        float density = btn.getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(11f * density);
        int strokeW = Math.max(2, Math.round(1.5f * density));

        if (!answered) {
            bg.setColor(Color.parseColor("#34405A"));
            btn.setAlpha(1f);
            btn.setEnabled(true);
        } else {
            btn.setEnabled(false);
            if (optionIndex == correctIndex) {
                bg.setColor(Color.parseColor("#059669"));
                bg.setStroke(strokeW, Color.parseColor("#10B981"));
                btn.setAlpha(1f);
            } else if (optionIndex == selectedIndex) {
                bg.setColor(Color.parseColor("#BE123C"));
                bg.setStroke(strokeW, Color.parseColor("#FB7185"));
                btn.setAlpha(1f);
            } else {
                bg.setColor(Color.parseColor("#34405A"));
                btn.setAlpha(0.52f);
            }
        }
        btn.setBackground(bg);
        btn.setTextColor(Color.WHITE);
    }

    @BindingAdapter("statusTone")
    public static void bindStatusTone(View view, int status) {
        float density = view.getResources().getDisplayMetrics().density;
        float rOuter = 14f * density;
        float rInner = 12f * density;
        GradientDrawable bg = new GradientDrawable();
        float[] radii = {rOuter, rOuter, 0f, 0f, rInner, rInner, 0f, 0f};
        bg.setCornerRadii(radii);
        if (status > 0) {
            bg.setColor(Color.parseColor("#0ACF83"));
        } else if (status < 0) {
            bg.setColor(Color.parseColor("#E11D48"));
        } else {
            bg.setColor(Color.parseColor("#64748B"));
        }
        view.setBackground(bg);
    }
}
