package com.safescan.android.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.safescan.android.util.UiMotion;

/**
 * Viewfinder scrim with a clear square cutout and a sweeping cyan scan beam.
 */
public class ScanOverlayView extends View {

    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beamGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF holeRect = new RectF();

    private float beamFraction = 0f;
    private float cornerRadius;
    private ValueAnimator beamAnim;

    public ScanOverlayView(@NonNull Context context) {
        this(context, null);
    }

    public ScanOverlayView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ScanOverlayView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        float d = context.getResources().getDisplayMetrics().density;
        cornerRadius = 18f * d;

        scrimPaint.setColor(0xBF000000);
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

        beamPaint.setStrokeWidth(2.4f * d);
        beamPaint.setStyle(Paint.Style.STROKE);
        beamPaint.setStrokeCap(Paint.Cap.ROUND);

        beamGlowPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float boxSize = Math.min(w * 0.72f, h * 0.44f);
        float cx = w / 2f;
        float cy = h * 0.44f;
        holeRect.set(cx - boxSize / 2f, cy - boxSize / 2f, cx + boxSize / 2f, cy + boxSize / 2f);

        beamPaint.setShader(new LinearGradient(
                holeRect.left, 0, holeRect.right, 0,
                new int[]{0x00F5F5F7, 0xFFD4D4DC, 0xFFFFFFFF, 0xFFD4D4DC, 0x00F5F5F7},
                null, Shader.TileMode.CLAMP));
    }

    public RectF getHoleRect() {
        return holeRect;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.drawRect(0, 0, w, h, scrimPaint);
        canvas.drawRoundRect(holeRect, cornerRadius, cornerRadius, clearPaint);

        // Sweeping scan beam inside hole
        float pad = 12f * getResources().getDisplayMetrics().density;
        float y = holeRect.top + pad + (holeRect.height() - pad * 2f) * beamFraction;
        float glowH = 26f * getResources().getDisplayMetrics().density;
        beamGlowPaint.setShader(new LinearGradient(
                0, y - glowH, 0, y + glowH,
                new int[]{0x00FFFFFF, 0x26FFFFFF, 0x00FFFFFF},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(holeRect.left + pad, y - glowH, holeRect.right - pad, y + glowH, beamGlowPaint);
        canvas.drawLine(holeRect.left + pad, y, holeRect.right - pad, y, beamPaint);
    }

    private void startBeam() {
        if (UiMotion.isReduced(getContext())) return;
        if (beamAnim != null && beamAnim.isRunning()) return;
        beamAnim = ValueAnimator.ofFloat(0f, 1f);
        beamAnim.setDuration(2000);
        beamAnim.setRepeatMode(ValueAnimator.REVERSE);
        beamAnim.setRepeatCount(ValueAnimator.INFINITE);
        beamAnim.setInterpolator(UiMotion.EASE_INOUT);
        beamAnim.addUpdateListener(a -> {
            beamFraction = (float) a.getAnimatedValue();
            invalidate();
        });
        beamAnim.start();
    }

    private void stopBeam() {
        if (beamAnim != null) {
            beamAnim.cancel();
            beamAnim = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == VISIBLE) startBeam();
    }

    @Override
    protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE && isAttachedToWindow()) {
            startBeam();
        } else {
            stopBeam();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopBeam();
        super.onDetachedFromWindow();
    }
}
