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

        if ("traffic_light".equals(question.scenarioType) && cfg.arrowRight != null) {
            drawTrafficLightArrowDiagram(canvas, cfg);
            canvas.restore();
            return;
        }

        fillPaint.setColor(Color.parseColor("#4A614D"));
        canvas.drawRect(0, 0, 240, 240, fillPaint);

        if ("roundabout".equals(question.scenarioType)) {
            float roadW = 54f;
            fillPaint.setColor(Color.parseColor("#334155"));
            canvas.drawRect(cx - roadW / 2f, 0, cx + roadW / 2f, 240, fillPaint);
            canvas.drawRect(0, cy - roadW / 2f, 240, cy + roadW / 2f, fillPaint);
            canvas.drawCircle(cx, cy, 62f, fillPaint);

            dashPaint.setColor(Color.parseColor("#E2E8F0"));
            dashPaint.setStrokeWidth(1.5f);
            canvas.drawCircle(cx, cy, 42f, dashPaint);

            fillPaint.setColor(Color.parseColor("#3B7A4A"));
            canvas.drawCircle(cx, cy, 24f, fillPaint);
            strokePaint.setColor(Color.parseColor("#CBD5E1"));
            strokePaint.setStrokeWidth(3f);
            canvas.drawCircle(cx, cy, 24f, strokePaint);

            if (cfg.circulatingCar) {
                float r = "inner".equals(cfg.circulatingLane) ? 34f : 50f;
                float ccx = cx - r * 0.72f;
                float ccy = cy - r * 0.65f;
                drawVehicle(canvas, ccx, ccy, 135f,
                        resolveColor(cfg.circulatingColor, cfg.circulatingType),
                        cfg.circulatingType, "straight", false, null);
                if ("circulating".equals(cfg.highlightArm)) {
                    strokePaint.setColor(Color.parseColor("#0F172A"));
                    strokePaint.setStrokeWidth(3.2f);
                    canvas.drawCircle(ccx, ccy, 25f, strokePaint);
                }
            }
            if (cfg.secondCirculatingCar) {
                float r2 = "inner".equals(cfg.circulatingLane) ? 50f : 35f;
                drawVehicle(canvas, cx + r2 * 0.72f, cy - r2 * 0.65f, -45f,
                        resolveColor(cfg.secondCirculatingColor, cfg.secondCirculatingType),
                        cfg.secondCirculatingType, "straight", false, null);
            }
            if (cfg.waitingArmCar) {
                String arm = cfg.waitingArm != null ? cfg.waitingArm : "east";
                float wx = cx + 82f;
                float wy = cy - 13f;
                float wa = -90f;
                if ("north".equals(arm)) {
                    wx = cx - 13f;
                    wy = cy - 84f;
                    wa = 180f;
                } else if ("west".equals(arm)) {
                    wx = cx - 82f;
                    wy = cy + 13f;
                    wa = 90f;
                }
                drawVehicle(canvas, wx, wy, wa,
                        resolveColor(cfg.waitingArmColor, cfg.waitingArmType),
                        cfg.waitingArmType, cfg.waitingArmTurn, false, null);
            }
            int bottomCol = cfg.bottomColor != null || cfg.bottomType != null
                    ? resolveColor(cfg.bottomColor, cfg.bottomType)
                    : Color.parseColor("#F1F5F9");
            boolean showPlayerBadge = !cfg.hidePlayerLabel;
            String label = showPlayerBadge ? getContext().getString(R.string.label_you) : null;
            drawVehicle(canvas, cx + 13f, cy + 84f, 0f, bottomCol, cfg.bottomType, cfg.exitTurn, showPlayerBadge, label);
            canvas.restore();
            return;
        }

        boolean isTJunction = "t_junction".equals(cfg.kind);
        boolean isTJunctionEast = "t_junction_east".equals(cfg.kind);
        float roadV = ("main_vs_side".equals(cfg.kind) && cfg.yieldForPlayer) ? 44f : 58f;
        float roadH = ("main_vs_side".equals(cfg.kind) && cfg.yieldForPlayer) ? 66f : 58f;

        fillPaint.setColor(Color.parseColor("#334155"));
        if (isTJunction) {
            canvas.drawRect(0, cy - roadH / 2f, 240, cy + roadH / 2f, fillPaint);
            canvas.drawRect(cx - roadV / 2f, cy, cx + roadV / 2f, 240, fillPaint);
        } else if (isTJunctionEast) {
            canvas.drawRect(cx - roadV / 2f, 0, cx + roadV / 2f, 240, fillPaint);
            canvas.drawRect(cx, cy - roadH / 2f, 240, cy + roadH / 2f, fillPaint);
        } else {
            canvas.drawRect(cx - roadV / 2f, 0, cx + roadV / 2f, 240, fillPaint);
            canvas.drawRect(0, cy - roadH / 2f, 240, cy + roadH / 2f, fillPaint);
        }

        dashPaint.setColor("main_vs_side".equals(cfg.kind) ? Color.parseColor("#FACC15") : Color.parseColor("#E2E8F0"));
        dashPaint.setStrokeWidth(2f);
        if (!isTJunction) canvas.drawLine(cx, 0, cx, cy - roadH / 2f, dashPaint);
        canvas.drawLine(cx, cy + roadH / 2f, cx, 240, dashPaint);
        if (!isTJunctionEast) canvas.drawLine(0, cy, cx - roadV / 2f, cy, dashPaint);
        canvas.drawLine(cx + roadV / 2f, cy, 240, cy, dashPaint);

        // علائم کنترل ترافیک بازوها (ایست، رعایت حق تقدم، خیابان اصلی)
        drawArmSigns(canvas, cx, cy, roadV, roadH, cfg);

        boolean isTrafficLight = "traffic_light".equals(question.scenarioType);
        String tlState = cfg.lightState != null ? cfg.lightState : cfg.trafficLightState;
        if (isTrafficLight && cfg.railway) {
            fillPaint.setColor(Color.parseColor("#78350F"));
            for (float rx = 10f; rx < 240f; rx += 14f) {
                canvas.drawRect(rx, cy - 12f, rx + 5f, cy + 12f, fillPaint);
            }
            strokePaint.setColor(Color.parseColor("#CBD5E1"));
            strokePaint.setStrokeWidth(2.5f);
            canvas.drawLine(0f, cy - 8f, 240f, cy - 8f, strokePaint);
            canvas.drawLine(0f, cy + 8f, 240f, cy + 8f, strokePaint);
        }

        if (cfg.hasCrosswalk || cfg.pedestrian || cfg.pedestrians) {
            fillPaint.setColor(Color.parseColor("#F8FAFC"));
            for (float sx = cx - roadV / 2f + 4f; sx <= cx + roadV / 2f - 8f; sx += 9f) {
                canvas.drawRect(sx, cy + roadH / 2f + 2f, sx + 5f, cy + roadH / 2f + 13f, fillPaint);
            }
        }

        if (isTrafficLight || tlState != null) {
            drawTrafficLightIndicator(canvas, cx + roadV / 2f + 15f, cy + roadH / 2f + 12f,
                    tlState != null ? tlState : "red");
        }

        if (cfg.pedestrian || cfg.pedestrians) {
            drawPedestrianBadge(canvas, cx - 10f, cy + roadH / 2f + 7f);
            if (cfg.pedestrians) {
                drawPedestrianBadge(canvas, cx + 8f, cy + roadH / 2f + 8f);
            }
        }

        if (cfg.policeOfficer) {
            float ox = cx + roadV / 2f - 4f;
            float oy = cy + roadH / 2f - 4f;
            fillPaint.setColor(Color.parseColor("#1E3A8A"));
            rect.set(ox - 7f, oy - 3.5f, ox + 7f, oy + 3.5f);
            canvas.drawRoundRect(rect, 3.5f, 3.5f, fillPaint);
            fillPaint.setColor(Color.parseColor("#F8FAFC"));
            canvas.drawCircle(ox, oy, 4.2f, fillPaint);
            strokePaint.setColor(Color.parseColor("#0F172A"));
            strokePaint.setStrokeWidth(1.1f);
            canvas.drawCircle(ox, oy, 4.2f, strokePaint);
        }

        String safeRightTurn = cfg.rightCarTurn != null ? cfg.rightCarTurn : "straight";
        if (isTJunction && "right".equals(safeRightTurn)) {
            safeRightTurn = "left";
        } else if (isTJunctionEast && "straight".equals(safeRightTurn)) {
            safeRightTurn = "right";
        }
        String safeLeftTurn = cfg.leftCarTurn != null ? cfg.leftCarTurn : "straight";
        if (isTJunction && "left".equals(safeLeftTurn)) {
            safeLeftTurn = "right";
        }
        String safeFrontTurn = cfg.frontCarTurn != null ? cfg.frontCarTurn : "straight";
        if (isTJunctionEast && "right".equals(safeFrontTurn)) {
            safeFrontTurn = "left";
        }
        String safePlayerTurn = cfg.playerTurn != null ? cfg.playerTurn : "straight";
        if (isTJunction && "straight".equals(safePlayerTurn)) {
            safePlayerTurn = "right";
        } else if (isTJunctionEast && "left".equals(safePlayerTurn)) {
            safePlayerTurn = "straight";
        }

        if (cfg.rightCar) {
            drawVehicle(canvas, cx + roadV / 2f + 34f, cy - 13f, -90f,
                    resolveColor(cfg.rightColor, cfg.rightType),
                    cfg.rightType, safeRightTurn, false, null);
        } else if (isTrafficLight && (cfg.police || (cfg.ambulance && !cfg.rearEmergency))) {
            String rType = cfg.police ? "police" : "ambulance";
            drawVehicle(canvas, cx + roadV / 2f + 34f, cy - 13f, -90f,
                    Color.parseColor("#F8FAFC"), rType, "straight", false, null);
        } else if (isTrafficLight && cfg.bus) {
            drawVehicle(canvas, cx + roadV / 2f + 34f, cy - 13f, -90f,
                    Color.parseColor("#FACC15"), "bus", "straight", false, null);
        }

        if (cfg.leftCar && !isTJunctionEast) {
            drawVehicle(canvas, cx - roadV / 2f - 34f, cy + 13f, 90f,
                    resolveColor(cfg.leftColor, cfg.leftType),
                    cfg.leftType, safeLeftTurn, false, null);
        } else if (isTrafficLight && cfg.taxi) {
            drawVehicle(canvas, cx - roadV / 2f - 34f, cy + 13f, 90f,
                    Color.parseColor("#F59E0B"), "taxi", "straight", false, null);
        }

        if (cfg.frontCar && !isTJunction) {
            drawVehicle(canvas, cx - 13f, cy - roadH / 2f - 34f, 180f,
                    resolveColor(cfg.frontColor, cfg.frontType),
                    cfg.frontType, safeFrontTurn, false, null);
        } else if (isTrafficLight && cfg.police && cfg.ambulance && !cfg.rearEmergency) {
            drawVehicle(canvas, cx - 13f, cy - roadH / 2f - 34f, 180f,
                    Color.parseColor("#F8FAFC"), "ambulance", "straight", false, null);
        }

        if (isTrafficLight && cfg.crossCar && !cfg.rightCar && !cfg.leftCar) {
            drawVehicle(canvas, cx - 4f, cy + 2f, -90f,
                    Color.parseColor("#2563EB"), "car", "straight", false, null);
        }

        if (cfg.bicycle) {
            drawVehicle(canvas, cx + roadV / 2f - 7f, cy + roadH / 2f + 30f, 0f,
                    Color.parseColor("#06B6D4"), "bicycle", "straight", false, null);
        }
        if (cfg.motorcycle && !cfg.frontCar && !cfg.rightCar && !cfg.leftCar) {
            drawVehicle(canvas, cx - 14f, cy + roadH / 2f + 40f, 0f,
                    Color.parseColor("#F97316"), "motorcycle", "straight", false, null);
        }
        if (isTrafficLight && cfg.ambulance && cfg.rearEmergency) {
            drawVehicle(canvas, cx + 13f, cy + roadH / 2f + 76f, 0f,
                    Color.parseColor("#F8FAFC"), "ambulance", "straight", false, null);
        }

        int bottomCol = cfg.bottomColor != null || cfg.bottomType != null
                ? resolveColor(cfg.bottomColor, cfg.bottomType)
                : Color.parseColor("#F1F5F9");
        boolean showPlayerBadge = !cfg.hidePlayerLabel;
        String label = showPlayerBadge ? getContext().getString(R.string.label_you) : null;
        float playerY = (isTrafficLight && cfg.ambulance && cfg.rearEmergency) ? cy + roadH / 2f + 32f : cy + roadH / 2f + 38f;
        drawVehicle(canvas, cx + 13f, playerY, 0f, bottomCol, cfg.bottomType, safePlayerTurn, showPlayerBadge, label);

        canvas.restore();
    }

    private void drawPedestrianBadge(Canvas canvas, float px, float py) {
        fillPaint.setColor(Color.parseColor("#38BDF8"));
        rect.set(px - 5f, py - 3f, px + 5f, py + 3f);
        canvas.drawRoundRect(rect, 3f, 3f, fillPaint);
        fillPaint.setColor(Color.parseColor("#FDE68A"));
        canvas.drawCircle(px, py, 3f, fillPaint);
        strokePaint.setColor(Color.parseColor("#0F172A"));
        strokePaint.setStrokeWidth(1f);
        canvas.drawCircle(px, py, 3f, strokePaint);
    }

    private void drawTrafficLightIndicator(Canvas canvas, float x, float y, String lightState) {
        fillPaint.setColor(Color.parseColor("#0F172A"));
        rect.set(x - 9f, y - 20f, x + 9f, y + 20f);
        canvas.drawRoundRect(rect, 5f, 5f, fillPaint);
        strokePaint.setColor(Color.parseColor("#CBD5E1"));
        strokePaint.setStrokeWidth(1.5f);
        canvas.drawRoundRect(rect, 5f, 5f, strokePaint);

        String active = "flashing_red".equals(lightState) ? "red"
                : ("flashing_yellow".equals(lightState) ? "yellow" : lightState);
        String[] keys = {"red", "yellow", "green"};
        int[] hexes = {Color.parseColor("#EF4444"), Color.parseColor("#FACC15"), Color.parseColor("#22C55E")};
        int offColor = Color.parseColor("#334155");
        for (int i = 0; i < 3; i++) {
            fillPaint.setColor(keys[i].equals(active) ? hexes[i] : offColor);
            canvas.drawCircle(x, y - 12f + i * 12f, 4f, fillPaint);
        }
    }

    private void drawTrafficLightArrowDiagram(Canvas canvas, SceneConfig cfg) {
        fillPaint.setColor(Color.parseColor("#E2E8F0"));
        canvas.drawRect(0, 0, 240, 240, fillPaint);

        // بدنه چراغ سه‌گانه
        fillPaint.setColor(Color.parseColor("#1E293B"));
        rect.set(58f, 24f, 134f, 216f);
        canvas.drawRoundRect(rect, 14f, 14f, fillPaint);
        strokePaint.setColor(Color.parseColor("#0F172A"));
        strokePaint.setStrokeWidth(3f);
        canvas.drawRoundRect(rect, 14f, 14f, strokePaint);

        // سه لنز چراغ (قرمز، زرد، سبز)
        fillPaint.setColor(Color.parseColor("#334155"));
        canvas.drawCircle(96f, 62f, 21f, fillPaint);
        canvas.drawCircle(96f, 120f, 21f, fillPaint);

        boolean greenMain = "green".equals(cfg.lightColor) || cfg.lightColor == null;
        fillPaint.setColor(greenMain ? Color.parseColor("#22C55E") : Color.parseColor("#EF4444"));
        float activeY = greenMain ? 178f : 62f;
        canvas.drawCircle(96f, activeY, 21f, fillPaint);
        if (!greenMain) {
            fillPaint.setColor(Color.parseColor("#334155"));
            canvas.drawCircle(96f, 178f, 21f, fillPaint);
        }

        // چراغ پیکان جانبی گردش به راست
        fillPaint.setColor(Color.parseColor("#1E293B"));
        rect.set(144f, 152f, 198f, 204f);
        canvas.drawRoundRect(rect, 10f, 10f, fillPaint);
        canvas.drawRoundRect(rect, 10f, 10f, strokePaint);

        boolean arrowGreen = "green".equals(cfg.arrowRight);
        fillPaint.setColor(arrowGreen ? Color.parseColor("#22C55E") : Color.parseColor("#EF4444"));
        canvas.drawCircle(171f, 178f, 20f, fillPaint);

        // پیکان رو به راست سفید
        fillPaint.setColor(Color.WHITE);
        Path p = new Path();
        p.moveTo(158f, 174f);
        p.lineTo(172f, 174f);
        p.lineTo(172f, 168f);
        p.lineTo(184f, 178f);
        p.lineTo(172f, 188f);
        p.lineTo(172f, 182f);
        p.lineTo(158f, 182f);
        p.close();
        canvas.drawPath(p, fillPaint);
    }

    private void drawArmSigns(Canvas canvas, float cx, float cy, float roadV, float roadH, SceneConfig cfg) {
        if (hasArm(cfg.yieldArms, "ns") || hasArm(cfg.yieldArms, "bottom")) {
            drawYieldSign(canvas, cx + roadV / 2f + 13f, cy + roadH / 2f + 13f);
        }
        if (hasArm(cfg.yieldArms, "ns") || hasArm(cfg.yieldArms, "top")) {
            drawYieldSign(canvas, cx - roadV / 2f - 13f, cy - roadH / 2f - 13f);
        }
        if (hasArm(cfg.yieldArms, "ew") || hasArm(cfg.yieldArms, "right")) {
            drawYieldSign(canvas, cx + roadV / 2f + 13f, cy - roadH / 2f - 13f);
        }
        if (hasArm(cfg.yieldArms, "ew") || hasArm(cfg.yieldArms, "left")) {
            drawYieldSign(canvas, cx - roadV / 2f - 13f, cy + roadH / 2f + 13f);
        }

        if (hasArm(cfg.stopArms, "ns") || hasArm(cfg.stopArms, "bottom")) {
            drawStopSign(canvas, cx + roadV / 2f + 13f, cy + roadH / 2f + 13f);
        }
        if (hasArm(cfg.stopArms, "ns") || hasArm(cfg.stopArms, "top")) {
            drawStopSign(canvas, cx - roadV / 2f - 13f, cy - roadH / 2f - 13f);
        }
        if (hasArm(cfg.stopArms, "ew") || hasArm(cfg.stopArms, "right")) {
            drawStopSign(canvas, cx + roadV / 2f + 13f, cy - roadH / 2f - 13f);
        }
        if (hasArm(cfg.stopArms, "ew") || hasArm(cfg.stopArms, "left")) {
            drawStopSign(canvas, cx - roadV / 2f - 13f, cy + roadH / 2f + 13f);
        }

        if (hasArm(cfg.priorityArms, "ew") || hasArm(cfg.priorityArms, "right")) {
            drawPrioritySign(canvas, cx + roadV / 2f + 13f, cy - roadH / 2f - 13f);
        }
        if (hasArm(cfg.priorityArms, "ew") || hasArm(cfg.priorityArms, "left")) {
            drawPrioritySign(canvas, cx - roadV / 2f - 13f, cy + roadH / 2f + 13f);
        }
        if (hasArm(cfg.priorityArms, "ns")) {
            drawPrioritySign(canvas, cx + roadV / 2f + 13f, cy + roadH / 2f + 13f);
            drawPrioritySign(canvas, cx - roadV / 2f - 13f, cy - roadH / 2f - 13f);
        }
    }

    private boolean hasArm(@Nullable String arms, String target) {
        if (arms == null || arms.isEmpty()) return false;
        String[] parts = arms.split(",");
        for (String p : parts) {
            if (target.equals(p.trim())) return true;
        }
        return false;
    }

    private void drawYieldSign(Canvas canvas, float sx, float sy) {
        Path tri = new Path();
        tri.moveTo(sx - 9f, sy - 7f);
        tri.lineTo(sx + 9f, sy - 7f);
        tri.lineTo(sx, sy + 9f);
        tri.close();
        fillPaint.setColor(Color.WHITE);
        canvas.drawPath(tri, fillPaint);
        strokePaint.setColor(Color.parseColor("#DC2626"));
        strokePaint.setStrokeWidth(2.6f);
        canvas.drawPath(tri, strokePaint);
    }

    private void drawStopSign(Canvas canvas, float sx, float sy) {
        Path oct = new Path();
        float r = 9.5f;
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(22.5 + i * 45.0);
            float px = sx + (float) (Math.cos(ang) * r);
            float py = sy + (float) (Math.sin(ang) * r);
            if (i == 0) oct.moveTo(px, py);
            else oct.lineTo(px, py);
        }
        oct.close();
        fillPaint.setColor(Color.parseColor("#DC2626"));
        canvas.drawPath(oct, fillPaint);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(1.5f);
        canvas.drawPath(oct, strokePaint);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(6.2f);
        canvas.drawText("ایست", sx, sy + 2.2f, textPaint);
    }

    private void drawPrioritySign(Canvas canvas, float sx, float sy) {
        Path dia = new Path();
        dia.moveTo(sx, sy - 9f);
        dia.lineTo(sx + 9f, sy);
        dia.lineTo(sx, sy + 9f);
        dia.lineTo(sx - 9f, sy);
        dia.close();
        fillPaint.setColor(Color.WHITE);
        canvas.drawPath(dia, fillPaint);
        strokePaint.setColor(Color.parseColor("#0F172A"));
        strokePaint.setStrokeWidth(1.4f);
        canvas.drawPath(dia, strokePaint);

        Path inner = new Path();
        inner.moveTo(sx, sy - 5.5f);
        inner.lineTo(sx + 5.5f, sy);
        inner.lineTo(sx, sy + 5.5f);
        inner.lineTo(sx - 5.5f, sy);
        inner.close();
        fillPaint.setColor(Color.parseColor("#FACC15"));
        canvas.drawPath(inner, fillPaint);
    }

    private void drawVehicle(Canvas canvas, float x, float y, float deg, int color, @Nullable String type,
                             String turn, boolean isPlayer, @Nullable String label) {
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

        if ("motorcycle".equals(type) || "bicycle".equals(type)) {
            boolean isBike = "bicycle".equals(type);
            float wHalf = isBike ? 1.4f : 2.2f;
            // چرخ‌های دوچرخه یا موتورسیکلت
            fillPaint.setColor(Color.parseColor("#0F172A"));
            rect.set(-wHalf, -15f, wHalf, -6f);
            canvas.drawRoundRect(rect, 1.2f, 1.2f, fillPaint);
            rect.set(-wHalf, 6f, wHalf, 15f);
            canvas.drawRoundRect(rect, 1.2f, 1.2f, fillPaint);

            // فرمان
            strokePaint.setColor(Color.parseColor(isBike ? "#38BDF8" : "#CBD5E1"));
            strokePaint.setStrokeWidth(isBike ? 1.8f : 2.2f);
            canvas.drawLine(isBike ? -5.5f : -7f, -8f, isBike ? 5.5f : 7f, -8f, strokePaint);

            // بدنه و راکب
            rect.set(isBike ? -2.0f : -3.8f, -9f, isBike ? 2.0f : 3.8f, 10f);
            fillPaint.setColor(isBike ? Color.parseColor("#06B6D4") : color);
            canvas.drawRoundRect(rect, 2.5f, 2.5f, fillPaint);
            fillPaint.setColor(isBike ? Color.parseColor("#38BDF8") : Color.parseColor("#F8FAFC"));
            canvas.drawCircle(0, 0f, isBike ? 3.4f : 4.6f, fillPaint);
            strokePaint.setColor(Color.parseColor("#0F172A"));
            strokePaint.setStrokeWidth(1.2f);
            canvas.drawCircle(0, 0f, isBike ? 3.4f : 4.6f, strokePaint);
        } else if ("truck".equals(type) || "bus".equals(type) || "fire".equals(type)) {
            boolean isBus = "bus".equals(type);
            boolean isFire = "fire".equals(type);
            rect.set(-10.5f, -20f, 10.5f, 20f);
            fillPaint.setColor(isFire ? Color.parseColor("#DC2626") : color);
            canvas.drawRoundRect(rect, 4f, 4f, fillPaint);
            strokePaint.setColor(Color.parseColor("#0F172A"));
            strokePaint.setStrokeWidth(1.4f);
            canvas.drawRoundRect(rect, 4f, 4f, strokePaint);

            if (isFire) {
                // نردبان آتش‌نشانی و چراغ گردان
                fillPaint.setColor(Color.parseColor("#E2E8F0"));
                canvas.drawRect(-3.5f, -4f, 3.5f, 16f, fillPaint);
                fillPaint.setColor(Color.parseColor("#3B82F6"));
                canvas.drawRect(-7f, -13f, 7f, -9f, fillPaint);
            } else if (isBus) {
                fillPaint.setColor(Color.parseColor("#0F172A"));
                canvas.drawRect(-8f, -17f, 8f, -12f, fillPaint);
                fillPaint.setColor(Color.parseColor("#CBD5E1"));
                canvas.drawRect(-7f, -8f, 7f, 14f, fillPaint);
            } else {
                // اتاق بار کامیون
                fillPaint.setColor(Color.parseColor("#F8FAFC"));
                canvas.drawRect(-8.5f, -4f, 8.5f, 18f, fillPaint);
                strokePaint.setColor(Color.parseColor("#475569"));
                strokePaint.setStrokeWidth(1f);
                canvas.drawRect(-8.5f, -4f, 8.5f, 18f, strokePaint);
            }
        } else {
            rect.set(-9f, -17f, 9f, 17f);
            fillPaint.setColor("police".equals(type) ? Color.parseColor("#F8FAFC") : color);
            canvas.drawRoundRect(rect, 5f, 5f, fillPaint);
            strokePaint.setColor(Color.parseColor("#0F172A"));
            strokePaint.setStrokeWidth(1.4f);
            canvas.drawRoundRect(rect, 5f, 5f, strokePaint);

            if ("ambulance".equals(type)) {
                fillPaint.setColor(Color.parseColor("#DC2626"));
                canvas.drawRect(-5f, -1.5f, 5f, 1.5f, fillPaint);
                canvas.drawRect(-1.5f, -5f, 1.5f, 5f, fillPaint);
            } else if ("police".equals(type)) {
                fillPaint.setColor(Color.parseColor("#059669"));
                canvas.drawRect(-8.2f, -5.5f, 8.2f, 5.5f, fillPaint);
                canvas.drawRect(-2.4f, -15f, 2.4f, -6.5f, fillPaint);
                fillPaint.setColor(Color.parseColor("#DC2626"));
                canvas.drawRect(-7.2f, -2f, 0f, 2f, fillPaint);
                fillPaint.setColor(Color.parseColor("#2563EB"));
                canvas.drawRect(0f, -2f, 7.2f, 2f, fillPaint);
                strokePaint.setColor(Color.parseColor("#0F172A"));
                strokePaint.setStrokeWidth(0.8f);
                canvas.drawRect(-7.2f, -2f, 7.2f, 2f, strokePaint);
            } else if ("taxi".equals(type)) {
                fillPaint.setColor(Color.parseColor("#0F172A"));
                canvas.drawRect(-4.5f, -3f, 4.5f, 1.5f, fillPaint);
            }
        }

        // جهت حرکت خودرو (فلش زرد واضح با حاشیه تیره تا با خط‌کشی خیابان اشتباه نشود)
        boolean isHeavyVehicle = "truck".equals(type) || "bus".equals(type) || "fire".equals(type);
        float arrowStartY = isHeavyVehicle ? -22f : -20f;

        Path shaftPath = new Path();
        Path headPath = new Path();
        shaftPath.moveTo(0f, arrowStartY);
        if ("left".equals(turn)) {
            shaftPath.lineTo(0f, arrowStartY - 6f);
            shaftPath.quadTo(0f, arrowStartY - 12f, -6f, arrowStartY - 12f);
            shaftPath.lineTo(-13f, arrowStartY - 12f);
            headPath.moveTo(-19.5f, arrowStartY - 12f);
            headPath.lineTo(-11f, arrowStartY - 17f);
            headPath.lineTo(-11f, arrowStartY - 7f);
            headPath.close();
        } else if ("right".equals(turn)) {
            shaftPath.lineTo(0f, arrowStartY - 6f);
            shaftPath.quadTo(0f, arrowStartY - 12f, 6f, arrowStartY - 12f);
            shaftPath.lineTo(13f, arrowStartY - 12f);
            headPath.moveTo(19.5f, arrowStartY - 12f);
            headPath.lineTo(11f, arrowStartY - 17f);
            headPath.lineTo(11f, arrowStartY - 7f);
            headPath.close();
        } else {
            shaftPath.lineTo(0f, arrowStartY - 15f);
            headPath.moveTo(0f, arrowStartY - 22f);
            headPath.lineTo(-5.2f, arrowStartY - 13f);
            headPath.lineTo(5.2f, arrowStartY - 13f);
            headPath.close();
        }

        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        // حاشیه تیره برای کنتراست کامل روی آسفالت و خط‌کشی زرد/سفید جاده
        strokePaint.setColor(Color.parseColor("#0F172A"));
        strokePaint.setStrokeWidth(4.2f);
        canvas.drawPath(shaftPath, strokePaint);
        canvas.drawPath(headPath, strokePaint);

        // بدنه و نوک فلش زرد روشن
        strokePaint.setColor(Color.parseColor("#FDE047"));
        strokePaint.setStrokeWidth(2.6f);
        canvas.drawPath(shaftPath, strokePaint);
        fillPaint.setColor(Color.parseColor("#FDE047"));
        canvas.drawPath(headPath, fillPaint);

        strokePaint.setStrokeCap(Paint.Cap.BUTT);
        strokePaint.setStrokeJoin(Paint.Join.MITER);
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
        if ("police".equals(type)) return Color.parseColor("#F8FAFC");
        if ("fire".equals(type)) return Color.parseColor("#DC2626");
        if ("red".equals(colorName)) return Color.parseColor("#DC2626");
        if ("green".equals(colorName)) return Color.parseColor("#16A34A");
        if ("yellow".equals(colorName)) return Color.parseColor("#FACC15");
        if ("orange".equals(colorName)) return Color.parseColor("#F97316");
        if ("purple".equals(colorName)) return Color.parseColor("#7C3AED");
        if ("brown".equals(colorName)) return Color.parseColor("#78350F");
        if ("black".equals(colorName)) return Color.parseColor("#111827");
        if ("silver".equals(colorName)) return Color.parseColor("#94A3B8");
        if ("white".equals(colorName)) return Color.parseColor("#F8FAFC");
        if ("cyan".equals(colorName)) return Color.parseColor("#06B6D4");
        return Color.parseColor("#2563EB");
    }
}
