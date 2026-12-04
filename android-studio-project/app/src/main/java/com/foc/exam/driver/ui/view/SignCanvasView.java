package com.foc.exam.driver.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * نمایشگر برداری تابلوهای راهنمایی و رانندگی در اندروید نیتیو.
 * دستورهای ترسیم مستقیماً از خروجی نسخه وب (512x512) بازپخش می‌شوند
 * تا شکل تمام ۲۳۰ تابلو دقیقاً مشابه نسخه وب و کاملاً بدون ایموجی باشد.
 */
public class SignCanvasView extends View {

    private static final int OP_SAVE = 1;
    private static final int OP_RESTORE = 2;
    private static final int OP_TRANSLATE = 3;
    private static final int OP_ROTATE = 4;
    private static final int OP_SCALE = 5;
    private static final int OP_BEGIN_PATH = 6;
    private static final int OP_MOVE_TO = 7;
    private static final int OP_LINE_TO = 8;
    private static final int OP_CLOSE = 9;
    private static final int OP_RECT = 10;
    private static final int OP_ROUND_RECT = 11;
    private static final int OP_QUAD = 12;
    private static final int OP_CUBIC = 13;
    private static final int OP_ARC = 14;
    private static final int OP_ELLIPSE = 15;
    private static final int OP_CLIP = 16;
    private static final int OP_FILL = 17;
    private static final int OP_STROKE = 18;
    private static final int OP_FILL_RECT = 19;
    private static final int OP_STROKE_RECT = 20;
    private static final int OP_FILL_TEXT = 21;

    private static final float BASE_SIZE = 512f;

    private static final Typeface TF_NORMAL = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);
    private static final Typeface TF_BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

    private static volatile Map<String, DrawOp[]> cachedSigns;
    private static final Object CACHE_LOCK = new Object();

    private static final class DrawOp {
        final int type;
        final float[] nums;
        final int color;
        final int flags;
        final String text;
        final DashPathEffect dashEffect;

        DrawOp(int type, float[] nums, int color, int flags, String text, DashPathEffect dashEffect) {
            this.type = type;
            this.nums = nums;
            this.color = color;
            this.flags = flags;
            this.text = text;
            this.dashEffect = dashEffect;
        }
    }

    private String signKey = "";
    private String shape = "circle";

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path tempPath = new Path();
    private final Path outerClipPath = new Path();
    private final RectF tempRect = new RectF();
    private final Matrix tempMatrix = new Matrix();

    public SignCanvasView(Context context) {
        super(context);
        init();
    }

    public SignCanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SignCanvasView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        textPaint.setStyle(Paint.Style.FILL);
        ensureCacheLoaded(getContext());
    }

    public void setSign(String signKey, String shape) {
        this.signKey = signKey != null ? signKey : "";
        this.shape = shape != null ? shape : "circle";
        invalidate();
    }

    private static void ensureCacheLoaded(Context context) {
        if (cachedSigns != null || context == null) return;
        synchronized (CACHE_LOCK) {
            if (cachedSigns != null) return;
            Map<String, DrawOp[]> parsed = new HashMap<>();
            try (InputStream is = context.getApplicationContext().getAssets().open("signs_draw_ops.json");
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int read;
                while ((read = is.read(buf)) != -1) {
                    bos.write(buf, 0, read);
                }
                String jsonStr = bos.toString(StandardCharsets.UTF_8.name());
                JSONObject root = new JSONObject(jsonStr);
                JSONObject signsObj = root.optJSONObject("signs");
                if (signsObj != null) {
                    Iterator<String> keys = signsObj.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        JSONArray arr = signsObj.optJSONArray(key);
                        if (arr != null) {
                            parsed.put(key, parseOpsArray(arr));
                        }
                    }
                }
            } catch (Exception ignored) {
                // fallback renderer handles missing asset gracefully
            }
            cachedSigns = parsed;
        }
    }

    private static DrawOp[] parseOpsArray(JSONArray arr) {
        int len = arr.length();
        DrawOp[] ops = new DrawOp[len];
        for (int i = 0; i < len; i++) {
            JSONArray raw = arr.optJSONArray(i);
            if (raw == null || raw.length() == 0) {
                ops[i] = new DrawOp(OP_BEGIN_PATH, null, 0, 0, null, null);
                continue;
            }
            String code = raw.optString(0, "");
            switch (code) {
                case "sv":
                    ops[i] = new DrawOp(OP_SAVE, null, 0, 0, null, null);
                    break;
                case "rs":
                    ops[i] = new DrawOp(OP_RESTORE, null, 0, 0, null, null);
                    break;
                case "tr":
                    ops[i] = new DrawOp(OP_TRANSLATE, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2)
                    }, 0, 0, null, null);
                    break;
                case "rt":
                    ops[i] = new DrawOp(OP_ROTATE, new float[]{
                            (float) raw.optDouble(1)
                    }, 0, 0, null, null);
                    break;
                case "sc":
                    ops[i] = new DrawOp(OP_SCALE, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2)
                    }, 0, 0, null, null);
                    break;
                case "bp":
                    ops[i] = new DrawOp(OP_BEGIN_PATH, null, 0, 0, null, null);
                    break;
                case "m":
                    ops[i] = new DrawOp(OP_MOVE_TO, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2)
                    }, 0, 0, null, null);
                    break;
                case "l":
                    ops[i] = new DrawOp(OP_LINE_TO, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2)
                    }, 0, 0, null, null);
                    break;
                case "z":
                    ops[i] = new DrawOp(OP_CLOSE, null, 0, 0, null, null);
                    break;
                case "r":
                    ops[i] = new DrawOp(OP_RECT, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4)
                    }, 0, 0, null, null);
                    break;
                case "rr": {
                    float tl = (float) raw.optDouble(5);
                    float tr = (float) raw.optDouble(6);
                    float br = (float) raw.optDouble(7);
                    float bl = (float) raw.optDouble(8);
                    ops[i] = new DrawOp(OP_ROUND_RECT, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4),
                            tl, tl, tr, tr, br, br, bl, bl
                    }, 0, 0, null, null);
                    break;
                }
                case "q":
                    ops[i] = new DrawOp(OP_QUAD, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4)
                    }, 0, 0, null, null);
                    break;
                case "c":
                    ops[i] = new DrawOp(OP_CUBIC, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4),
                            (float) raw.optDouble(5), (float) raw.optDouble(6)
                    }, 0, 0, null, null);
                    break;
                case "a":
                    ops[i] = new DrawOp(OP_ARC, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4),
                            (float) raw.optDouble(5)
                    }, 0, raw.optInt(6, 1), null, null);
                    break;
                case "e":
                    ops[i] = new DrawOp(OP_ELLIPSE, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4),
                            (float) raw.optDouble(5), (float) raw.optDouble(6),
                            (float) raw.optDouble(7)
                    }, 0, raw.optInt(8, 1), null, null);
                    break;
                case "cl":
                    ops[i] = new DrawOp(OP_CLIP, null, 0, 0, null, null);
                    break;
                case "f":
                    ops[i] = new DrawOp(OP_FILL, null, raw.optInt(1, Color.BLACK), 0, null, null);
                    break;
                case "s": {
                    int color = raw.optInt(1, Color.BLACK);
                    float lw = (float) raw.optDouble(2, 1.0);
                    int cap = raw.optInt(3, 0);
                    int join = raw.optInt(4, 0);
                    DashPathEffect dash = parseDashEffect(raw.optJSONArray(5));
                    ops[i] = new DrawOp(OP_STROKE, new float[]{lw}, color, cap | (join << 4), null, dash);
                    break;
                }
                case "fr":
                    ops[i] = new DrawOp(OP_FILL_RECT, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4)
                    }, raw.optInt(5, Color.BLACK), 0, null, null);
                    break;
                case "sr": {
                    int color = raw.optInt(5, Color.BLACK);
                    float lw = (float) raw.optDouble(6, 1.0);
                    int cap = raw.optInt(7, 0);
                    int join = raw.optInt(8, 0);
                    DashPathEffect dash = parseDashEffect(raw.optJSONArray(9));
                    ops[i] = new DrawOp(OP_STROKE_RECT, new float[]{
                            (float) raw.optDouble(1), (float) raw.optDouble(2),
                            (float) raw.optDouble(3), (float) raw.optDouble(4), lw
                    }, color, cap | (join << 4), null, dash);
                    break;
                }
                case "ft": {
                    String txt = raw.optString(1, "");
                    float x = (float) raw.optDouble(2);
                    float y = (float) raw.optDouble(3);
                    int color = raw.optInt(4, Color.BLACK);
                    float fontSize = (float) raw.optDouble(5, 16.0);
                    int bold = raw.optInt(6, 0);
                    int align = raw.optInt(7, 0);
                    int base = raw.optInt(8, 0);
                    int flags = (bold & 1) | ((align & 3) << 2) | ((base & 3) << 4);
                    ops[i] = new DrawOp(OP_FILL_TEXT, new float[]{x, y, fontSize}, color, flags, txt, null);
                    break;
                }
                default:
                    ops[i] = new DrawOp(OP_BEGIN_PATH, null, 0, 0, null, null);
                    break;
            }
        }
        return ops;
    }

    @Nullable
    private static DashPathEffect parseDashEffect(@Nullable JSONArray arr) {
        if (arr == null || arr.length() < 2) return null;
        float[] intervals = new float[arr.length()];
        boolean hasPositive = false;
        for (int i = 0; i < arr.length(); i++) {
            float v = (float) arr.optDouble(i, 0.0);
            intervals[i] = Math.max(0f, v);
            if (intervals[i] > 0f) hasPositive = true;
        }
        return hasPositive ? new DashPathEffect(intervals, 0f) : null;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float minDim = Math.min(w, h);
        if (minDim <= 0f) return;

        ensureCacheLoaded(getContext());
        DrawOp[] ops = cachedSigns != null ? cachedSigns.get(signKey) : null;
        if (ops == null || ops.length == 0) {
            drawBasicFallback(canvas, w, h, minDim);
            return;
        }

        float scale = minDim / BASE_SIZE;
        float dx = (w - BASE_SIZE * scale) * 0.5f;
        float dy = (h - BASE_SIZE * scale) * 0.5f;

        int rootSave = canvas.save();
        canvas.translate(dx, dy);
        canvas.scale(scale, scale);

        outerClipPath.reset();
        tempRect.set(0f, 0f, BASE_SIZE, BASE_SIZE);
        outerClipPath.addRoundRect(tempRect, 26f, 26f, Path.Direction.CW);
        canvas.clipPath(outerClipPath);

        path.reset();
        for (DrawOp op : ops) {
            float[] n = op.nums;
            switch (op.type) {
                case OP_SAVE:
                    canvas.save();
                    break;
                case OP_RESTORE:
                    canvas.restore();
                    break;
                case OP_TRANSLATE:
                    canvas.translate(n[0], n[1]);
                    break;
                case OP_ROTATE:
                    canvas.rotate(n[0]);
                    break;
                case OP_SCALE:
                    canvas.scale(n[0], n[1]);
                    break;
                case OP_BEGIN_PATH:
                    path.reset();
                    break;
                case OP_MOVE_TO:
                    path.moveTo(n[0], n[1]);
                    break;
                case OP_LINE_TO:
                    path.lineTo(n[0], n[1]);
                    break;
                case OP_CLOSE:
                    path.close();
                    break;
                case OP_RECT:
                    tempRect.set(n[0], n[1], n[0] + n[2], n[1] + n[3]);
                    path.addRect(tempRect, Path.Direction.CW);
                    break;
                case OP_ROUND_RECT:
                    tempRect.set(n[0], n[1], n[0] + n[2], n[1] + n[3]);
                    path.addRoundRect(tempRect, new float[]{
                            n[4], n[5], n[6], n[7], n[8], n[9], n[10], n[11]
                    }, Path.Direction.CW);
                    break;
                case OP_QUAD:
                    path.quadTo(n[0], n[1], n[2], n[3]);
                    break;
                case OP_CUBIC:
                    path.cubicTo(n[0], n[1], n[2], n[3], n[4], n[5]);
                    break;
                case OP_ARC: {
                    float cx = n[0];
                    float cy = n[1];
                    float r = n[2];
                    float startDeg = n[3];
                    float sweepDeg = n[4];
                    boolean forceMove = op.flags == 1;
                    tempRect.set(cx - r, cy - r, cx + r, cy + r);
                    if (forceMove && Math.abs(sweepDeg) >= 359.9f) {
                        path.addCircle(cx, cy, r, sweepDeg >= 0f ? Path.Direction.CW : Path.Direction.CCW);
                    } else if (Math.abs(sweepDeg) >= 359.9f) {
                        float half = sweepDeg * 0.5f;
                        path.arcTo(tempRect, startDeg, half, false);
                        path.arcTo(tempRect, startDeg + half, half, false);
                    } else {
                        path.arcTo(tempRect, startDeg, sweepDeg, forceMove);
                    }
                    break;
                }
                case OP_ELLIPSE: {
                    float cx = n[0];
                    float cy = n[1];
                    float rx = n[2];
                    float ry = n[3];
                    float rotDeg = n[4];
                    float startDeg = n[5];
                    float sweepDeg = n[6];
                    boolean forceMove = op.flags == 1;
                    tempPath.reset();
                    tempRect.set(-rx, -ry, rx, ry);
                    if (Math.abs(sweepDeg) >= 359.9f) {
                        tempPath.addOval(tempRect, sweepDeg >= 0f ? Path.Direction.CW : Path.Direction.CCW);
                    } else {
                        tempPath.arcTo(tempRect, startDeg, sweepDeg, forceMove);
                    }
                    tempMatrix.reset();
                    if (Math.abs(rotDeg) > 0.001f) {
                        tempMatrix.setRotate(rotDeg);
                    }
                    tempMatrix.postTranslate(cx, cy);
                    path.addPath(tempPath, tempMatrix);
                    break;
                }
                case OP_CLIP:
                    canvas.clipPath(path);
                    break;
                case OP_FILL:
                    fillPaint.setColor(op.color);
                    canvas.drawPath(path, fillPaint);
                    break;
                case OP_STROKE:
                    applyStrokeStyle(op.color, n[0], op.flags, op.dashEffect);
                    canvas.drawPath(path, strokePaint);
                    break;
                case OP_FILL_RECT:
                    fillPaint.setColor(op.color);
                    canvas.drawRect(n[0], n[1], n[0] + n[2], n[1] + n[3], fillPaint);
                    break;
                case OP_STROKE_RECT:
                    applyStrokeStyle(op.color, n[4], op.flags, op.dashEffect);
                    canvas.drawRect(n[0], n[1], n[0] + n[2], n[1] + n[3], strokePaint);
                    break;
                case OP_FILL_TEXT:
                    drawTextOp(canvas, op);
                    break;
            }
        }
        canvas.restoreToCount(rootSave);
    }

    private void applyStrokeStyle(int color, float width, int flags, @Nullable DashPathEffect dashEffect) {
        strokePaint.setColor(color);
        strokePaint.setStrokeWidth(width);
        int cap = flags & 3;
        strokePaint.setStrokeCap(cap == 1 ? Paint.Cap.ROUND : (cap == 2 ? Paint.Cap.SQUARE : Paint.Cap.BUTT));
        int join = (flags >> 4) & 3;
        strokePaint.setStrokeJoin(join == 1 ? Paint.Join.ROUND : (join == 2 ? Paint.Join.BEVEL : Paint.Join.MITER));
        strokePaint.setPathEffect(dashEffect);
    }

    private void drawTextOp(Canvas canvas, DrawOp op) {
        if (op.text == null || op.text.isEmpty()) return;
        float x = op.nums[0];
        float y = op.nums[1];
        float fontSize = op.nums[2];
        boolean isBold = (op.flags & 1) == 1;
        int align = (op.flags >> 2) & 3;
        int baseline = (op.flags >> 4) & 3;

        textPaint.setColor(op.color);
        textPaint.setTextSize(fontSize);
        textPaint.setTypeface(isBold ? TF_BOLD : TF_NORMAL);
        textPaint.setTextAlign(align == 1 ? Paint.Align.CENTER : (align == 2 ? Paint.Align.RIGHT : Paint.Align.LEFT));

        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float drawY = y;
        if (baseline == 1) { // middle
            drawY = y - (fm.ascent + fm.descent) * 0.5f;
        } else if (baseline == 2) { // top
            drawY = y - fm.ascent;
        } else if (baseline == 3) { // bottom
            drawY = y - fm.descent;
        }
        canvas.drawText(op.text, x, drawY, textPaint);
    }

    private void drawBasicFallback(Canvas canvas, float w, float h, float size) {
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = size * 0.40f;
        fillPaint.setColor(Color.WHITE);
        strokePaint.setPathEffect(null);
        strokePaint.setStrokeCap(Paint.Cap.BUTT);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        if ("triangle".equals(shape)) {
            path.reset();
            path.moveTo(cx, cy - r * 0.9f);
            path.lineTo(cx + r * 0.95f, cy + r * 0.78f);
            path.lineTo(cx - r * 0.95f, cy + r * 0.78f);
            path.close();
            canvas.drawPath(path, fillPaint);
            strokePaint.setColor(Color.parseColor("#D61F26"));
            strokePaint.setStrokeWidth(size * 0.10f);
            canvas.drawPath(path, strokePaint);
        } else if ("rect".equals(shape) || "square".equals(shape)) {
            tempRect.set(cx - r, cy - r, cx + r, cy + r);
            fillPaint.setColor(Color.parseColor("#1D4ED8"));
            canvas.drawRoundRect(tempRect, size * 0.06f, size * 0.06f, fillPaint);
        } else {
            canvas.drawCircle(cx, cy, r, fillPaint);
            strokePaint.setColor(Color.parseColor("#D61F26"));
            strokePaint.setStrokeWidth(size * 0.09f);
            canvas.drawCircle(cx, cy, r, strokePaint);
        }
    }
}
