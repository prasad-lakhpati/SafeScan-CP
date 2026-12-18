package com.safescan.android.ui.auth;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.safescan.android.R;
import com.safescan.android.security.SecureTokenStorage;
import com.safescan.android.ui.widget.AuroraBackgroundView;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.util.UiMotion;

public class OnboardingActivity extends AppCompatActivity {

    private static class Slide {
        final String badge;
        final String title;
        final String body;
        final int iconRes;
        final QrFrameView.State frameState;
        final AuroraBackgroundView.Tone tone;

        Slide(String badge, String title, String body, int iconRes,
              QrFrameView.State frameState, AuroraBackgroundView.Tone tone) {
            this.badge = badge;
            this.title = title;
            this.body = body;
            this.iconRes = iconRes;
            this.frameState = frameState;
            this.tone = tone;
        }
    }

    private final Slide[] slides = new Slide[]{
            new Slide(
                    "01 • ZERO-RISK SCAN",
                    "Scan Without Paying",
                    "Point your camera at any UPI QR code. SafeScan inspects the payload without ever initiating a payment.",
                    R.drawable.ic_nav_scan,
                    QrFrameView.State.SCANNING,
                    AuroraBackgroundView.Tone.NEUTRAL
            ),
            new Slide(
                    "02 • SIGNAL ANALYSIS",
                    "Spot Fraud Signals Early",
                    "Dissect UPI IDs, detect suspicious handles, and see community fraud reports before you open your payment app.",
                    R.drawable.ic_nav_reported,
                    QrFrameView.State.WARN,
                    AuroraBackgroundView.Tone.WARN
            ),
            new Slide(
                    "03 • PROTECTED PAY",
                    "Verify Before You Pay",
                    "On-device ML and community intelligence work together so every transaction starts with clarity.",
                    R.drawable.ic_shield_check,
                    QrFrameView.State.SAFE,
                    AuroraBackgroundView.Tone.SAFE
            )
    };

    private ViewPager2 viewPager;
    private MaterialButton btnAction;
    private LinearLayout indicatorContainer;
    private AuroraBackgroundView auroraBg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.onboardingRoot));

        auroraBg = findViewById(R.id.auroraBg);
        viewPager = findViewById(R.id.viewPager);
        btnAction = findViewById(R.id.btnGetStarted);
        indicatorContainer = findViewById(R.id.indicatorContainer);

        viewPager.setAdapter(new SlideAdapter());
        viewPager.setPageTransformer((page, position) -> {
            View hero = page.findViewById(R.id.slideHero);
            if (hero != null) {
                hero.setTranslationX(-position * page.getWidth() * 0.25f);
            }
            page.setAlpha(1f - Math.min(1f, Math.abs(position) * 0.4f));
        });

        buildIndicators();
        updateUiForPage(0);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateUiForPage(position);
            }
        });

        findViewById(R.id.btnSkip).setOnClickListener(v -> finishOnboarding());
        btnAction.setOnClickListener(v -> {
            int cur = viewPager.getCurrentItem();
            if (cur < slides.length - 1) {
                viewPager.setCurrentItem(cur + 1, true);
            } else {
                finishOnboarding();
            }
        });
    }

    private void finishOnboarding() {
        new SecureTokenStorage(this).setOnboardingDone(true);
        startActivity(new Intent(this, LoginActivity.class));
        overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
        finish();
    }

    private void buildIndicators() {
        indicatorContainer.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < slides.length; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Math.round(8 * d), Math.round(8 * d));
            lp.setMargins(Math.round(4 * d), 0, Math.round(4 * d), 0);
            dot.setLayoutParams(lp);
            indicatorContainer.addView(dot);
        }
    }

    private void updateUiForPage(int pos) {
        auroraBg.setTone(slides[pos].tone);
        btnAction.setText(pos == slides.length - 1 ? "Get started" : "Continue");

        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < indicatorContainer.getChildCount(); i++) {
            View dot = indicatorContainer.getChildAt(i);
            boolean active = i == pos;
            ViewGroup.LayoutParams lp = dot.getLayoutParams();
            lp.width = Math.round((active ? 24 : 8) * d);
            lp.height = Math.round(8 * d);
            dot.setLayoutParams(lp);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(999f);
            bg.setColor(ContextCompat.getColor(this, active ? R.color.cyan : R.color.line));
            dot.setBackground(bg);
        }
    }

    private class SlideAdapter extends RecyclerView.Adapter<SlideAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            float d = parent.getResources().getDisplayMetrics().density;
            LinearLayout root = new LinearLayout(parent.getContext());
            root.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            root.setOrientation(LinearLayout.VERTICAL);
            root.setGravity(Gravity.CENTER);
            root.setPadding(Math.round(8 * d), Math.round(16 * d), Math.round(8 * d), Math.round(16 * d));

            QrFrameView frame = new QrFrameView(parent.getContext());
            frame.setId(R.id.slideHero);
            LinearLayout.LayoutParams frameLp = new LinearLayout.LayoutParams(
                    Math.round(180 * d), Math.round(180 * d));
            frame.setLayoutParams(frameLp);
            frame.setBackgroundResource(R.drawable.bg_card_surface);

            ImageView iv = new ImageView(parent.getContext());
            QrFrameView.LayoutParams ivLp = new QrFrameView.LayoutParams(
                    Math.round(72 * d), Math.round(72 * d), Gravity.CENTER);
            iv.setLayoutParams(ivLp);
            frame.addView(iv);
            root.addView(frame);

            TextView tvBadge = new TextView(parent.getContext(), null, 0, R.style.TextAppearance_SafeScan_Label);
            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeLp.topMargin = Math.round(32 * d);
            tvBadge.setLayoutParams(badgeLp);
            tvBadge.setTextColor(ContextCompat.getColor(parent.getContext(), R.color.cyan));
            root.addView(tvBadge);

            TextView tvTitle = new TextView(parent.getContext(), null, 0, R.style.SafeScan_Text_H1);
            LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleLp.topMargin = Math.round(12 * d);
            tvTitle.setLayoutParams(titleLp);
            tvTitle.setGravity(Gravity.CENTER);
            root.addView(tvTitle);

            TextView tvBody = new TextView(parent.getContext(), null, 0, R.style.TextAppearance_SafeScan_Body);
            LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bodyLp.topMargin = Math.round(12 * d);
            tvBody.setLayoutParams(bodyLp);
            tvBody.setGravity(Gravity.CENTER);
            root.addView(tvBody);

            return new VH(root, frame, iv, tvBadge, tvTitle, tvBody);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Slide s = slides[position];
            h.frame.setState(s.frameState);
            h.frame.playMount();
            h.iv.setImageResource(s.iconRes);
            h.tvBadge.setText(s.badge);
            h.tvTitle.setText(s.title);
            h.tvBody.setText(s.body);
        }

        @Override
        public int getItemCount() {
            return slides.length;
        }

        class VH extends RecyclerView.ViewHolder {
            final QrFrameView frame;
            final ImageView iv;
            final TextView tvBadge, tvTitle, tvBody;

            VH(@NonNull View itemView, QrFrameView frame, ImageView iv,
               TextView tvBadge, TextView tvTitle, TextView tvBody) {
                super(itemView);
                this.frame = frame;
                this.iv = iv;
                this.tvBadge = tvBadge;
                this.tvTitle = tvTitle;
                this.tvBody = tvBody;
            }
        }
    }
}
