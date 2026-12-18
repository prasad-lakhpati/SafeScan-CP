package com.safescan.android.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.safescan.android.util.UiMotion;

/**
 * Circular safety score ring for PaymentDetailsActivity verdict hero.
 */
public class SafetyScoreRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private float progress = 0f; // 0..1
    private int startColor = 0xFFE4E4EA;
    private int endColor = 0xFF4ADE80;
    private ValueAnimator anim;

    public SafetyScoreRingView(@NonNull Context context) {
        this(context, null);
    }

    public SafetyScoreRingView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SafetyScoreRingView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float d = context.getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(8f * d);
        trackPaint.setColor(0xFF1B1B22);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(8f * d);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeWidth(16f * d);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setAlpha(45);
    }

    public void setStatusColors(int startColor, int endColor) {
        this.startColor = startColor;
        this.endColor = endColor;
        updateShader();
        invalidate();
    }

    public void animateTo(float targetFraction) {
        float clamped = Math.max(0.04f, Math.min(1f, targetFraction));
        if (UiMotion.isReduced(getContext())) {
            progress = clamped;
            invalidate();
            return;
        }
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(0f, clamped);
        anim.setDuration(900);
        anim.setInterpolator(UiMotion.EASE_OUT);
        anim.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    private void updateShader() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        arcPaint.setShader(new SweepGradient(w / 2f, h / 2f,
                new int[]{startColor, endColor, startColor}, null));
        glowPaint.setColor(endColor);
        glowPaint.setAlpha(42);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float pad = 12f * getResources().getDisplayMetrics().density;
        arcRect.set(pad, pad, w - pad, h - pad);
        updateShader();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        canvas.drawOval(arcRect, trackPaint);
        float sweep = 360f * progress;
        canvas.drawArc(arcRect, -90f, sweep, false, glowPaint);
        canvas.drawArc(arcRect, -90f, sweep, false, arcPaint);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }
}
