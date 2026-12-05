package com.foc.exam.driver.ui.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class ZoomableRecyclerContainer extends FrameLayout {
    private static final float MIN_SCALE = 1.0f;
    private static final float MAX_SCALE = 2.6f;

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    private float scaleFactor = 1.0f;
    private float transX = 0f;
    private float lastTouchX = 0f;
    private boolean scalingInProgress = false;
    private int basePadTop = -1;
    private int basePadBottom = -1;

    public ZoomableRecyclerContainer(@NonNull Context context) {
        this(context, null);
    }

    public ZoomableRecyclerContainer(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ZoomableRecyclerContainer(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(@NonNull ScaleGestureDetector detector) {
                scalingInProgress = true;
                return true;
            }

            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                float next = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scaleFactor * detector.getScaleFactor()));
                if (Math.abs(next - scaleFactor) > 0.001f) {
                    scaleFactor = next;
                    applyTransform();
                }
                return true;
            }

            @Override
            public void onScaleEnd(@NonNull ScaleGestureDetector detector) {
                if (scaleFactor < 1.04f) {
                    resetZoom();
                }
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                if (scaleFactor > 1.05f) {
                    resetZoom();
                } else {
                    scaleFactor = 2.0f;
                    float focusOffset = (getWidth() / 2f) - e.getX();
                    transX = clampTransX(focusOffset * (scaleFactor - 1f));
                    applyTransform();
                }
                return true;
            }
        });
    }

    private void resetZoom() {
        scaleFactor = 1.0f;
        transX = 0f;
        applyTransform();
    }

    private float clampTransX(float candidate) {
        float maxOffset = Math.max(0f, getWidth() * (scaleFactor - 1f) / 2f);
        return Math.max(-maxOffset, Math.min(maxOffset, candidate));
    }

    private void applyTransform() {
        if (getChildCount() == 0) return;
        View child = getChildAt(0);
        if (basePadTop < 0) {
            basePadTop = child.getPaddingTop();
            basePadBottom = child.getPaddingBottom();
        }
        int h = getHeight();
        int extraVert = h > 0 ? Math.round((h * (scaleFactor - 1f)) / (2f * scaleFactor)) : 0;
        child.setPadding(
                child.getPaddingLeft(),
                basePadTop + extraVert,
                child.getPaddingRight(),
                basePadBottom + extraVert
        );
        child.setPivotX(getWidth() / 2f);
        child.setPivotY(getHeight() / 2f);
        child.setScaleX(scaleFactor);
        child.setScaleY(scaleFactor);
        transX = clampTransX(transX);
        child.setTranslationX(transX);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (scaleFactor > 1.01f) {
            applyTransform();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        scaleDetector.onTouchEvent(ev);
        gestureDetector.onTouchEvent(ev);

        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lastTouchX = ev.getX();
            scalingInProgress = false;
        } else if (action == MotionEvent.ACTION_MOVE && scaleFactor > 1.02f && !scalingInProgress && ev.getPointerCount() == 1) {
            float dx = ev.getX() - lastTouchX;
            lastTouchX = ev.getX();
            transX = clampTransX(transX + dx);
            if (getChildCount() > 0) {
                getChildAt(0).setTranslationX(transX);
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            scalingInProgress = false;
        }

        if (scalingInProgress && ev.getPointerCount() > 1) {
            MotionEvent cancelEvent = MotionEvent.obtain(ev);
            cancelEvent.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancelEvent);
            cancelEvent.recycle();
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }
}
