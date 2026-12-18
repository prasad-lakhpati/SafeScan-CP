package com.safescan.android.ui.widget;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.safescan.android.R;
import com.safescan.android.util.UiMotion;

/**
 * Brand framing container that draws four QR finder-pattern L-shaped corner brackets.
 */
public class QrFrameView extends FrameLayout {

    public enum State {
        IDLE, SCANNING, SAFE, WARN, DANGER
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private float arm;
    private float inset;
    private float strokeWidth;
    private float drawProgress = 1f;
    private float breathe = 1f;
    private float spread = 0f;
    private boolean breatheEnabled = true;
    private State state = State.IDLE;

    private ObjectAnimator breatheAnim;
    private AnimatorSet dangerPulseAnim;

    public QrFrameView(@NonNull Context context) {
        this(context, null);
    }

    public QrFrameView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public QrFrameView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setWillNotDraw(false);
        float d = context.getResources().getDisplayMetrics().density;
        arm = 18f * d;
        inset = 4f * d;
        strokeWidth = 2.6f * d;

        if (attrs != null) {
            TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.QrFrameView);
            int stateOrd = ta.getInt(R.styleable.QrFrameView_qrFrameState, 0);
            state = State.values()[Math.max(0, Math.min(stateOrd, State.values().length - 1))];
            arm = ta.getDimension(R.styleable.QrFrameView_qrFrameArm, arm);
            inset = ta.getDimension(R.styleable.QrFrameView_qrFrameInset, inset);
            strokeWidth = ta.getDimension(R.styleable.QrFrameView_qrFrameStroke, strokeWidth);
            breatheEnabled = ta.getBoolean(R.styleable.QrFrameView_qrFrameBreathe, true);
            ta.recycle();
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(strokeWidth);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateShader(w, h);
    }

    private void updateShader(int w, int h) {
        if (w <= 0 || h <= 0) return;
        int[] colors;
        switch (state) {
            case SCANNING:
                colors = new int[]{0xFFF5F5F7, 0xFF9E9EA9, 0xFFF5F5F7};
                break;
            case SAFE:
                colors = new int[]{0xFF4ADE80, 0xFF22C55E};
                break;
            case WARN:
                colors = new int[]{0xFFEAB308, 0xFFCA8A04};
                break;
            case DANGER:
                colors = new int[]{0xFFEF4444, 0xFFB91C1C};
                break;
            case IDLE:
            default:
                colors = new int[]{0xFF63636E, 0xFFD4D4DC, 0xFF63636E};
                break;
        }
        paint.setShader(new LinearGradient(0, 0, w, h, colors, null, Shader.TileMode.CLAMP));
        invalidate();
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        super.dispatchDraw(canvas);
        float l = inset - spread;
        float t = inset - spread;
        float r = getWidth() - l;
        float b = getHeight() - t;
        float a = arm * drawProgress;
        if (a <= 0.5f || r <= l || b <= t) return;

        paint.setAlpha((int) (255 * Math.max(0f, Math.min(1f, breathe))));
        path.reset();
        // Top-left
        path.moveTo(l, t + a);
        path.lineTo(l, t);
        path.lineTo(l + a, t);
        // Top-right
        path.moveTo(r - a, t);
        path.lineTo(r, t);
        path.lineTo(r, t + a);
        // Bottom-right
        path.moveTo(r, b - a);
        path.lineTo(r, b);
        path.lineTo(r - a, b);
        // Bottom-left
        path.moveTo(l + a, b);
        path.lineTo(l, b);
        path.lineTo(l, b - a);

        canvas.drawPath(path, paint);
    }

    public void setState(State newState) {
        if (newState == null) newState = State.IDLE;
        this.state = newState;
        updateShader(getWidth(), getHeight());
        if (newState == State.DANGER && !UiMotion.isReduced(getContext())) {
            playDangerPulse();
        }
    }

    public void setDraw(float drawProgress) {
        this.drawProgress = drawProgress;
        invalidate();
    }

    public float getDraw() {
        return drawProgress;
    }

    public void setBreathe(float breathe) {
        this.breathe = breathe;
        invalidate();
    }

    public float getBreathe() {
        return breathe;
    }

    public void setSpread(float spread) {
        this.spread = spread;
        invalidate();
    }

    public float getSpread() {
        return spread;
    }

    public void playMount() {
        if (UiMotion.isReduced(getContext())) {
            setDraw(1f);
            return;
        }
        setDraw(0f);
        ObjectAnimator anim = ObjectAnimator.ofFloat(this, "draw", 0f, 1f);
        anim.setDuration(450);
        anim.setInterpolator(UiMotion.EASE_OUT);
        anim.start();
    }

    public void snapTight() {
        if (UiMotion.isReduced(getContext())) return;
        float d = getResources().getDisplayMetrics().density;
        ObjectAnimator anim = ObjectAnimator.ofFloat(this, "spread", 0f, -4f * d, 0f);
        anim.setDuration(220);
        anim.setInterpolator(UiMotion.EASE_OUT);
        anim.start();
    }

    private void playDangerPulse() {
        if (dangerPulseAnim != null) dangerPulseAnim.cancel();
        float d = getResources().getDisplayMetrics().density;
        ObjectAnimator p1 = ObjectAnimator.ofFloat(this, "spread", 0f, 4f * d, 0f);
        p1.setDuration(180);
        ObjectAnimator p2 = ObjectAnimator.ofFloat(this, "spread", 0f, 4f * d, 0f);
        p2.setDuration(180);
        dangerPulseAnim = new AnimatorSet();
        dangerPulseAnim.playSequentially(p1, p2);
        dangerPulseAnim.start();
    }

    private void startBreathe() {
        if (!breatheEnabled || UiMotion.isReduced(getContext())) return;
        if (breatheAnim != null && breatheAnim.isRunning()) return;
        breatheAnim = ObjectAnimator.ofFloat(this, "breathe", 0.62f, 1f);
        breatheAnim.setDuration(3000);
        breatheAnim.setRepeatMode(ValueAnimator.REVERSE);
        breatheAnim.setRepeatCount(ValueAnimator.INFINITE);
        breatheAnim.setInterpolator(new LinearInterpolator());
        breatheAnim.start();
    }

    private void stopBreathe() {
        if (breatheAnim != null) {
            breatheAnim.cancel();
            breatheAnim = null;
        }
        if (dangerPulseAnim != null) {
            dangerPulseAnim.cancel();
            dangerPulseAnim = null;
        }
        breathe = 1f;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == View.VISIBLE) {
            startBreathe();
        }
    }

    @Override
    protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == View.VISIBLE && isAttachedToWindow()) {
            startBreathe();
        } else {
            stopBreathe();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopBreathe();
        super.onDetachedFromWindow();
    }
}
