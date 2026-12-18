package com.safescan.android.ui.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.safescan.android.util.UiMotion;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Custom Canvas view implementing the "Modules Assemble" splash animation.
 */
public class SplashLogoView extends View {

    private static class Module {
        float targetX, targetY, size;
        float startX, startY, startRot;
        float delayFraction;
        int color;
    }

    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint modulePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shieldFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shieldStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path shieldPath = new Path();
    private final Path shieldTrimPath = new Path();
    private final Path checkPath = new Path();
    private final Path checkTrimPath = new Path();
    private final PathMeasure shieldMeasure = new PathMeasure();
    private final PathMeasure checkMeasure = new PathMeasure();

    private final List<Module> modules = new ArrayList<>();
    private final RectF rect = new RectF();

    private float gridAlpha = 0f;
    private float assembleProgress = 0f;
    private float shieldProgress = 0f;
    private float eyeProgress = 0f;
    private float checkProgress = 0f;
    private float beamProgress = -0.2f;

    private AnimatorSet animatorSet;

    public SplashLogoView(@NonNull Context context) {
        this(context, null);
    }

    public SplashLogoView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SplashLogoView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float d = context.getResources().getDisplayMetrics().density;

        dotPaint.setColor(0x22FFFFFF);
        shieldFillPaint.setColor(0xFF0A0A0D);
        shieldFillPaint.setStyle(Paint.Style.FILL);

        shieldStrokePaint.setStyle(Paint.Style.STROKE);
        shieldStrokePaint.setStrokeWidth(3.4f * d);
        shieldStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        shieldStrokePaint.setStrokeCap(Paint.Cap.ROUND);

        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeWidth(4.5f * d);
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        checkPaint.setStrokeJoin(Paint.Join.ROUND);

        beamPaint.setStrokeWidth(3f * d);
        beamPaint.setStyle(Paint.Style.STROKE);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        float s = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        float scale = s / 108f;

        // Build shield path in view coordinates (108x108 viewport centered)
        float ox = cx - 54f * scale;
        float oy = cy - 54f * scale;

        shieldPath.reset();
        shieldPath.moveTo(ox + 54 * scale, oy + 22 * scale);
        shieldPath.lineTo(ox + 79 * scale, oy + 31 * scale);
        shieldPath.lineTo(ox + 79 * scale, oy + 54 * scale);
        shieldPath.cubicTo(
                ox + 79 * scale, oy + 70 * scale,
                ox + 68 * scale, oy + 81 * scale,
                ox + 54 * scale, oy + 87 * scale);
        shieldPath.cubicTo(
                ox + 40 * scale, oy + 81 * scale,
                ox + 29 * scale, oy + 70 * scale,
                ox + 29 * scale, oy + 54 * scale);
        shieldPath.lineTo(ox + 29 * scale, oy + 31 * scale);
        shieldPath.close();
        shieldMeasure.setPath(shieldPath, false);

        checkPath.reset();
        checkPath.moveTo(ox + 42 * scale, oy + 64 * scale);
        checkPath.lineTo(ox + 51 * scale, oy + 72 * scale);
        checkPath.lineTo(ox + 67 * scale, oy + 55 * scale);
        checkMeasure.setPath(checkPath, false);

        shieldStrokePaint.setShader(new LinearGradient(
                ox + 29 * scale, oy + 22 * scale,
                ox + 79 * scale, oy + 87 * scale,
                new int[]{0xFFF5F5F7, 0xFF9E9EA9, 0xFF63636E}, null, Shader.TileMode.CLAMP));

        checkPaint.setShader(new LinearGradient(
                ox + 42 * scale, oy + 72 * scale,
                ox + 67 * scale, oy + 55 * scale,
                new int[]{0xFFD4D4DC, 0xFFF5F5F7}, null, Shader.TileMode.CLAMP));

        beamPaint.setShader(new LinearGradient(
                ox + 24 * scale, 0, ox + 84 * scale, 0,
                new int[]{0x00FFFFFF, 0xFFD4D4DC, 0xFFFFFFFF, 0x00FFFFFF},
                null, Shader.TileMode.CLAMP));

        // Precompute ~56 modules inside the shield silhouette
        modules.clear();
        Random rnd = new Random(42L);
        int[] palette = {0xFFF5F5F7, 0xFF9E9EA9, 0xFF63636E};
        float modSize = 3.2f * scale;
        float step = 5.4f * scale;
        for (float y = oy + 28 * scale; y <= oy + 78 * scale; y += step) {
            for (float x = ox + 33 * scale; x <= ox + 75 * scale; x += step) {
                float dx = Math.abs(x - cx) / (24f * scale);
                float dy = (y - (oy + 28 * scale)) / (52f * scale);
                if (dy > 0.55f && dx > (1f - (dy - 0.55f) * 1.9f)) continue;
                Module m = new Module();
                m.targetX = x;
                m.targetY = y;
                m.size = modSize;
                float angle = rnd.nextFloat() * (float) (Math.PI * 2);
                float dist = s * (0.45f + rnd.nextFloat() * 0.45f);
                m.startX = cx + (float) Math.cos(angle) * dist;
                m.startY = cy + (float) Math.sin(angle) * dist;
                m.startRot = (rnd.nextFloat() - 0.5f) * 180f;
                float normDist = (float) Math.hypot(x - cx, y - cy) / (s * 0.4f);
                m.delayFraction = Math.min(0.45f, normDist * 0.45f);
                m.color = palette[rnd.nextInt(palette.length)];
                modules.add(m);
            }
        }
    }

    public void play(@Nullable Runnable onBeamDone) {
        if (UiMotion.isReduced(getContext())) {
            gridAlpha = 1f;
            assembleProgress = 1f;
            shieldProgress = 1f;
            eyeProgress = 1f;
            checkProgress = 1f;
            beamProgress = 1.2f;
            setAlpha(0f);
            animate().alpha(1f).setDuration(300).withEndAction(() -> {
                if (onBeamDone != null) onBeamDone.run();
            }).start();
            return;
        }

        if (animatorSet != null) animatorSet.cancel();

        ValueAnimator gridAnim = ValueAnimator.ofFloat(0f, 1f);
        gridAnim.setDuration(250);
        gridAnim.addUpdateListener(a -> {
            gridAlpha = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator modAnim = ValueAnimator.ofFloat(0f, 1f);
        modAnim.setStartDelay(150);
        modAnim.setDuration(600);
        modAnim.setInterpolator(UiMotion.EASE_OUT);
        modAnim.addUpdateListener(a -> {
            assembleProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator shieldAnim = ValueAnimator.ofFloat(0f, 1f);
        shieldAnim.setStartDelay(700);
        shieldAnim.setDuration(450);
        shieldAnim.setInterpolator(UiMotion.EASE_OUT);
        shieldAnim.addUpdateListener(a -> {
            shieldProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator eyeAnim = ValueAnimator.ofFloat(0f, 1f);
        eyeAnim.setStartDelay(820);
        eyeAnim.setDuration(220);
        eyeAnim.addUpdateListener(a -> {
            eyeProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator checkAnim = ValueAnimator.ofFloat(0f, 1f);
        checkAnim.setStartDelay(920);
        checkAnim.setDuration(300);
        checkAnim.setInterpolator(new OvershootInterpolator(1.1f));
        checkAnim.addUpdateListener(a -> {
            checkProgress = (float) a.getAnimatedValue();
            invalidate();
        });

        ValueAnimator beamAnim = ValueAnimator.ofFloat(-0.1f, 1.15f);
        beamAnim.setStartDelay(1150);
        beamAnim.setDuration(360);
        beamAnim.setInterpolator(UiMotion.EASE_INOUT);
        beamAnim.addUpdateListener(a -> {
            beamProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        beamAnim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                performHapticFeedback(HapticFeedbackConstants.CONFIRM);
                if (onBeamDone != null) onBeamDone.run();
            }
        });

        animatorSet = new AnimatorSet();
        animatorSet.playTogether(gridAnim, modAnim, shieldAnim, eyeAnim, checkAnim, beamAnim);
        animatorSet.start();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float s = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        float scale = s / 108f;
        float ox = cx - 54f * scale;
        float oy = cy - 54f * scale;

        // 1. 9x9 faint module dot grid around center
        if (gridAlpha > 0f) {
            dotPaint.setAlpha((int) (75 * gridAlpha));
            float step = 9f * scale;
            float startX = cx - 4f * step;
            float startY = cy - 4f * step;
            float r = 1.2f * scale;
            for (int row = 0; row < 9; row++) {
                for (int col = 0; col < 9; col++) {
                    canvas.drawCircle(startX + col * step, startY + row * step, r, dotPaint);
                }
            }
        }

        // 2. Flying modules converging into shield
        if (assembleProgress > 0f && shieldProgress < 0.9f) {
            float fadeOut = shieldProgress > 0.4f ? 1f - ((shieldProgress - 0.4f) / 0.5f) : 1f;
            for (Module m : modules) {
                float localT = Math.max(0f, Math.min(1f,
                        (assembleProgress - m.delayFraction) / (1f - m.delayFraction)));
                float x = m.startX + (m.targetX - m.startX) * localT;
                float y = m.startY + (m.targetY - m.startY) * localT;
                float rot = m.startRot * (1f - localT);
                modulePaint.setColor(m.color);
                modulePaint.setAlpha((int) (220 * localT * fadeOut));
                canvas.save();
                canvas.rotate(rot, x, y);
                rect.set(x - m.size / 2f, y - m.size / 2f, x + m.size / 2f, y + m.size / 2f);
                canvas.drawRoundRect(rect, 1f * scale, 1f * scale, modulePaint);
                canvas.restore();
            }
        }

        // 3. Shield fill & stroke trim
        if (shieldProgress > 0f) {
            shieldFillPaint.setAlpha((int) (255 * Math.min(1f, shieldProgress * 1.4f)));
            canvas.drawPath(shieldPath, shieldFillPaint);

            shieldTrimPath.reset();
            shieldMeasure.getSegment(0f, shieldMeasure.getLength() * shieldProgress, shieldTrimPath, true);
            canvas.drawPath(shieldTrimPath, shieldStrokePaint);
        }

        // 4. Finder eye & top-right data modules
        if (eyeProgress > 0f) {
            eyePaint.setColor(0xFFD4D4DC);
            eyePaint.setAlpha((int) (255 * eyeProgress));
            eyePaint.setStyle(Paint.Style.STROKE);
            eyePaint.setStrokeWidth(3f * scale);
            canvas.drawRect(ox + 38.5f * scale, oy + 36.5f * scale,
                    ox + 48.5f * scale, oy + 46.5f * scale, eyePaint);

            if (eyeProgress > 0.35f) {
                float coreAlpha = Math.min(1f, (eyeProgress - 0.35f) / 0.65f);
                eyePaint.setStyle(Paint.Style.FILL);
                eyePaint.setColor(0xFF9E9EA9);
                eyePaint.setAlpha((int) (255 * coreAlpha));
                canvas.drawRect(ox + 42 * scale, oy + 40 * scale, ox + 45 * scale, oy + 43 * scale, eyePaint);
                // scattered data modules
                canvas.drawRect(ox + 54 * scale, oy + 35 * scale, ox + 58 * scale, oy + 39 * scale, eyePaint);
                canvas.drawRect(ox + 61 * scale, oy + 35 * scale, ox + 65 * scale, oy + 39 * scale, eyePaint);
                canvas.drawRect(ox + 68 * scale, oy + 35 * scale, ox + 72 * scale, oy + 39 * scale, eyePaint);
                canvas.drawRect(ox + 54 * scale, oy + 42 * scale, ox + 58 * scale, oy + 46 * scale, eyePaint);
                canvas.drawRect(ox + 68 * scale, oy + 42 * scale, ox + 72 * scale, oy + 46 * scale, eyePaint);
                canvas.drawRect(ox + 61 * scale, oy + 49 * scale, ox + 65 * scale, oy + 53 * scale, eyePaint);
            }
        }

        // 5. Checkmark draw
        if (checkProgress > 0f) {
            checkTrimPath.reset();
            float clamped = Math.max(0f, Math.min(1f, checkProgress));
            checkMeasure.getSegment(0f, checkMeasure.getLength() * clamped, checkTrimPath, true);
            canvas.drawPath(checkTrimPath, checkPaint);
        }

        // 6. Cyan scan beam sweep
        if (beamProgress >= 0f && beamProgress <= 1f) {
            float y = oy + (22f + 65f * beamProgress) * scale;
            canvas.drawLine(ox + 24 * scale, y, ox + 84 * scale, y, beamPaint);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animatorSet != null) animatorSet.cancel();
        super.onDetachedFromWindow();
    }
}
