package com.safescan.android.ui.widget;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.safescan.android.R;
import com.safescan.android.util.UiMotion;

/**
 * Full-screen ambient aurora backdrop with a subtle QR module dot grid.
 */
public class AuroraBackgroundView extends View {

    public enum Tone {
        NEUTRAL, SAFE, WARN, DANGER
    }

    private final Paint gridPaint = new Paint();
    private final Paint blobPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blobPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blobPaint3 = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int color1 = 0x16FFFFFF;
    private int color2 = 0x109E9EA9;
    private int color3 = 0x0C63636E;

    private float phase = 0f;
    private ValueAnimator driftAnim;
    private ValueAnimator toneAnim;
    private boolean shadersDirty = true;

    public AuroraBackgroundView(@NonNull Context context) {
        this(context, null);
    }

    public AuroraBackgroundView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AuroraBackgroundView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initGrid(context);
        if (attrs != null) {
            TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.AuroraBackgroundView);
            int toneOrd = ta.getInt(R.styleable.AuroraBackgroundView_auroraTone, 0);
            ta.recycle();
            applyToneImmediate(Tone.values()[Math.max(0, Math.min(toneOrd, Tone.values().length - 1))]);
        }
    }

    private void initGrid(Context context) {
        float d = context.getResources().getDisplayMetrics().density;
        int tile = Math.max(8, Math.round(18f * d));
        Bitmap bmp = Bitmap.createBitmap(tile, tile, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(0x0FF2F4FF); // ~6% opacity
        float r = Math.max(1f, 0.8f * d);
        c.drawCircle(tile / 2f, tile / 2f, r, dot);
        gridPaint.setShader(new BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    }

    private int[] colorsForTone(Tone tone) {
        switch (tone) {
            case SAFE:
                return new int[]{0x184ADE80, 0x129E9EA9, 0x0C4ADE80};
            case WARN:
                return new int[]{0x18EAB308, 0x129E9EA9, 0x0CEAB308};
            case DANGER:
                return new int[]{0x1CEF4444, 0x14B91C1C, 0x0CEF4444};
            case NEUTRAL:
            default:
                return new int[]{0x16FFFFFF, 0x109E9EA9, 0x0C63636E};
        }
    }

    private void applyToneImmediate(Tone tone) {
        int[] c = colorsForTone(tone);
        color1 = c[0];
        color2 = c[1];
        color3 = c[2];
        shadersDirty = true;
    }

    public void setTone(Tone tone) {
        if (tone == null) tone = Tone.NEUTRAL;
        int[] target = colorsForTone(tone);
        if (UiMotion.isReduced(getContext()) || getWidth() == 0) {
            applyToneImmediate(tone);
            invalidate();
            return;
        }
        if (toneAnim != null) toneAnim.cancel();
        final int s1 = color1, s2 = color2, s3 = color3;
        final ArgbEvaluator eval = new ArgbEvaluator();
        toneAnim = ValueAnimator.ofFloat(0f, 1f);
        toneAnim.setDuration(600);
        toneAnim.setInterpolator(UiMotion.EASE_INOUT);
        toneAnim.addUpdateListener(anim -> {
            float f = (float) anim.getAnimatedValue();
            color1 = (int) eval.evaluate(f, s1, target[0]);
            color2 = (int) eval.evaluate(f, s2, target[1]);
            color3 = (int) eval.evaluate(f, s3, target[2]);
            shadersDirty = true;
            invalidate();
        });
        toneAnim.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        shadersDirty = true;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.drawColor(0xFF000000);
        canvas.drawRect(0, 0, w, h, gridPaint);

        double angle = phase * Math.PI * 2.0;
        float cx1 = w * (0.22f + 0.10f * (float) Math.sin(angle));
        float cy1 = h * (0.16f + 0.06f * (float) Math.cos(angle));
        float r1 = Math.max(w, h) * 0.55f;

        float cx2 = w * (0.82f + 0.08f * (float) Math.cos(angle * 0.8));
        float cy2 = h * (0.38f + 0.08f * (float) Math.sin(angle * 0.8));
        float r2 = Math.max(w, h) * 0.48f;

        float cx3 = w * (0.48f + 0.12f * (float) Math.sin(angle + 1.8));
        float cy3 = h * (0.84f + 0.05f * (float) Math.cos(angle + 1.8));
        float r3 = Math.max(w, h) * 0.50f;

        if (shadersDirty || !UiMotion.isReduced(getContext())) {
            blobPaint1.setShader(new RadialGradient(cx1, cy1, r1, color1, 0x00000000, Shader.TileMode.CLAMP));
            blobPaint2.setShader(new RadialGradient(cx2, cy2, r2, color2, 0x00000000, Shader.TileMode.CLAMP));
            blobPaint3.setShader(new RadialGradient(cx3, cy3, r3, color3, 0x00000000, Shader.TileMode.CLAMP));
            shadersDirty = false;
        }

        canvas.drawCircle(cx1, cy1, r1, blobPaint1);
        canvas.drawCircle(cx2, cy2, r2, blobPaint2);
        canvas.drawCircle(cx3, cy3, r3, blobPaint3);
    }

    private void startDrift() {
        if (UiMotion.isReduced(getContext())) return;
        if (driftAnim != null && driftAnim.isRunning()) return;
        driftAnim = ValueAnimator.ofFloat(0f, 1f);
        driftAnim.setDuration(14000);
        driftAnim.setRepeatCount(ValueAnimator.INFINITE);
        driftAnim.setInterpolator(new LinearInterpolator());
        driftAnim.addUpdateListener(anim -> {
            phase = (float) anim.getAnimatedValue();
            invalidate();
        });
        driftAnim.start();
    }

    private void stopDrift() {
        if (driftAnim != null) {
            driftAnim.cancel();
            driftAnim = null;
        }
        if (toneAnim != null) {
            toneAnim.cancel();
            toneAnim = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == VISIBLE) startDrift();
    }

    @Override
    protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE && isAttachedToWindow()) {
            startDrift();
        } else {
            stopDrift();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopDrift();
        super.onDetachedFromWindow();
    }
}
