package com.foc.exam.driver.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.foc.exam.driver.R;
import com.foc.exam.driver.model.Question;
import com.foc.exam.driver.model.SceneConfig;

public class JunctionDiagramView extends View {
    private Question question;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public JunctionDiagramView(Context context) {
        super(context);
        init();
    }

    public JunctionDiagramView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        dashPaint.setStyle(Paint.Style.STROKE);
        dashPaint.setPathEffect(new DashPathEffect(new float[]{12f, 12f}, 0));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    public void setQuestion(@Nullable Question q) {
        this.question = q;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(getWidth(), getHeight());
        if (size <= 0 || question == null) return;

        float scale = size / 240f;
        canvas.save();
        canvas.scale(scale, scale);

        SceneConfig cfg = question.sceneConfig != null ? question.sceneConfig : new SceneConfig();
        float cx = 120f;
        float cy = 120f;

        fillPaint.setColor(Color.parseColor("#4A614D"));
        canvas.drawRect(0, 0, 240, 240, fillPaint);

        if ("roundabout".equals(question.scenarioType)) {
            float roadW = 54f;
            fillPaint.setColor(Color.parseColor("#334155"));
            canvas.drawRect(cx - roadW / 2f, 0, cx + roadW / 2f, 240, fillPaint);
            canvas.drawRect(0, cy - roadW / 2f, 240, cy + roadW / 2f, fillPaint);
            canvas.drawCircle(cx, cy, 62f, fillPaint);

            fillPaint.setColor(Color.parseColor("#3B7A4A"));
            canvas.drawCircle(cx, cy, 24f, fillPaint);
            strokePaint.setColor(Color.parseColor("#CBD5E1"));
            strokePaint.setStrokeWidth(3f);
            canvas.drawCircle(cx, cy, 24f, strokePaint);

            if (cfg.circulatingCar) {
                float r = "inner".equals(cfg.circulatingLane) ? 35f : 50f;
                drawCar(canvas, cx - r * 0.72f, cy - r * 0.65f, 135f, resolveColor(cfg.circulatingColor, cfg.circulatingType), "straight", false, null);
            }
            if (cfg.waitingArmCar) {
                drawCar(canvas, cx + 82f, cy - 13f, -90f, resolveColor(cfg.waitingArmColor, cfg.waitingArmType), cfg.waitingArmTurn, false, null);
            }
            drawCar(canvas, cx + 13f, cy + 84f, 0f, Color.parseColor("#F1F5F9"), cfg.exitTurn, true, getContext().getString(R.string.label_you));
            canvas.restore();
            return;
        }

        boolean isTJunction = "t_junction".equals(cfg.kind);
        float roadV = ("main_vs_side".equals(cfg.kind) && cfg.yieldForPlayer) ? 44f : 58f;
        float roadH = ("main_vs_side".equals(cfg.kind) && cfg.yieldForPlayer) ? 66f : 58f;

        fillPaint.setColor(Color.parseColor("#334155"));
        if (isTJunction) {
            canvas.drawRect(0, cy - roadH / 2f, 240, cy + roadH / 2f, fillPaint);
            canvas.drawRect(cx - roadV / 2f, cy, cx + roadV / 2f, 240, fillPaint);
        } else {
            canvas.drawRect(cx - roadV / 2f, 0, cx + roadV / 2f, 240, fillPaint);
            canvas.drawRect(0, cy - roadH / 2f, 240, cy + roadH / 2f, fillPaint);
        }

        dashPaint.setColor("main_vs_side".equals(cfg.kind) ? Color.parseColor("#FACC15") : Color.parseColor("#E2E8F0"));
        dashPaint.setStrokeWidth(2f);
        if (!isTJunction) canvas.drawLine(cx, 0, cx, cy - roadH / 2f, dashPaint);
        canvas.drawLine(cx, cy + roadH / 2f, cx, 240, dashPaint);
        canvas.drawLine(0, cy, cx - roadV / 2f, cy, dashPaint);
        canvas.drawLine(cx + roadV / 2f, cy, 240, cy, dashPaint);

        if (cfg.rightCar) {
            drawCar(canvas, cx + roadV / 2f + 34f, cy - 13f, -90f, resolveColor(cfg.rightColor, cfg.rightType), cfg.rightCarTurn, false, null);
        }
        if (cfg.leftCar) {
            drawCar(canvas, cx - roadV / 2f - 34f, cy + 13f, 90f, resolveColor(cfg.leftColor, cfg.leftType), cfg.leftCarTurn, false, null);
        }
        if (cfg.frontCar && !isTJunction) {
            drawCar(canvas, cx - 13f, cy - roadH / 2f - 34f, 180f, resolveColor(cfg.frontColor, cfg.frontType), cfg.frontCarTurn, false, null);
        }
        drawCar(canvas, cx + 13f, cy + roadH / 2f + 38f, 0f, Color.parseColor("#F1F5F9"), cfg.playerTurn, true, getContext().getString(R.string.label_you));

        canvas.restore();
    }

    private void drawCar(Canvas canvas, float x, float y, float deg, int color, String turn, boolean isPlayer, @Nullable String label) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(deg);

        if (isPlayer) {
            fillPaint.setColor(Color.argb(56, 22, 146, 214));
            canvas.drawCircle(0, 0, 24f, fillPaint);
            strokePaint.setColor(Color.parseColor("#1692D6"));
            strokePaint.setStrokeWidth(2f);
            canvas.drawCircle(0, 0, 24f, strokePaint);
        }

        rect.set(-9f, -17f, 9f, 17f);
        fillPaint.setColor(color);
        canvas.drawRoundRect(rect, 5f, 5f, fillPaint);
        strokePaint.setColor(Color.parseColor("#0F172A"));
        strokePaint.setStrokeWidth(1.4f);
        canvas.drawRoundRect(rect, 5f, 5f, strokePaint);

        // جهت حرکت
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(2f);
        Path arrow = new Path();
        arrow.moveTo(0, -21f);
        if ("left".equals(turn)) {
            arrow.lineTo(0, -31f);
            arrow.lineTo(-9f, -31f);
        } else if ("right".equals(turn)) {
            arrow.lineTo(0, -31f);
            arrow.lineTo(9f, -31f);
        } else {
            arrow.lineTo(0, -35f);
        }
        canvas.drawPath(arrow, strokePaint);
        canvas.restore();

        if (label != null) {
            fillPaint.setColor(Color.parseColor("#1692D6"));
            rect.set(x - 16f, y + 21f, x + 16f, y + 36f);
            canvas.drawRoundRect(rect, 5f, 5f, fillPaint);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(10.5f);
            canvas.drawText(label, x, y + 32f, textPaint);
        }
    }

    private int resolveColor(String colorName, String type) {
        if ("taxi".equals(type)) return Color.parseColor("#F59E0B");
        if ("ambulance".equals(type)) return Color.parseColor("#F8FAFC");
        if ("police".equals(type)) return Color.parseColor("#1E3A8A");
        if ("fire".equals(type)) return Color.parseColor("#DC2626");
        if ("red".equals(colorName)) return Color.parseColor("#DC2626");
        if ("green".equals(colorName)) return Color.parseColor("#16A34A");
        if ("yellow".equals(colorName)) return Color.parseColor("#F59E0B");
        if ("orange".equals(colorName)) return Color.parseColor("#F97316");
        return Color.parseColor("#2563EB");
    }
}
