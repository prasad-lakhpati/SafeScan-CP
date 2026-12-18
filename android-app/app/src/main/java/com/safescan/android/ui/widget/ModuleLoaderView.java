package com.safescan.android.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.safescan.android.util.UiMotion;

/**
 * 3x3 QR module square loader that pulses in a diagonal wave.
 */
public class ModuleLoaderView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float phase = 0f;
    private ValueAnimator animator;

    private static final int[] PALETTE = {
            0xFFF5F5F7, 0xFF9E9EA9, 0xFF63636E
    };

    public ModuleLoaderView(@NonNull Context context) {
        this(context, null);
    }

    public ModuleLoaderView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ModuleLoaderView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desired = Math.round(36 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(
                resolveSize(desired, widthMeasureSpec),
                resolveSize(desired, heightMeasureSpec));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int size = Math.min(getWidth(), getHeight());
        if (size <= 0) return;
        float gap = size * 0.10f;
        float cell = (size - gap * 2f) / 3f;
        float radius = cell * 0.22f;

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                float diag = (r + c) / 4f;
                float wave = 0.5f + 0.5f * (float) Math.sin((phase - diag * 0.6f) * Math.PI * 2.0);
                float scale = 0.62f + 0.38f * wave;
                int color = PALETTE[(r + c) % PALETTE.length];
                paint.setColor(color);
                paint.setAlpha((int) (80 + 175 * wave));

                float cx = c * (cell + gap) + cell / 2f;
                float cy = r * (cell + gap) + cell / 2f;
                float half = (cell * scale) / 2f;
                rect.set(cx - half, cy - half, cx + half, cy + half);
                canvas.drawRoundRect(rect, radius, radius, paint);
            }
        }
    }

    private void startAnim() {
        if (UiMotion.isReduced(getContext())) return;
        if (animator != null && animator.isRunning()) return;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1050);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void stopAnim() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == VISIBLE) startAnim();
    }

    @Override
    protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE && isAttachedToWindow()) {
            startAnim();
        } else {
            stopAnim();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnim();
        super.onDetachedFromWindow();
    }
}
