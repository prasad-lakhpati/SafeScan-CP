package com.safescan.android.util;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.safescan.android.R;
import com.safescan.android.ui.widget.AuroraBackgroundView;
import com.safescan.android.ui.widget.QrFrameView;

/**
 * Single source of truth for semantic risk status styling across badges, cards, frames, and aurora.
 */
public final class RiskUiHelper {

    public static final class RiskStyle {
        public final String label;
        public final int mainColor;
        public final int tintColor;
        public final QrFrameView.State frameState;
        public final AuroraBackgroundView.Tone auroraTone;

        public RiskStyle(String label, int mainColor, int tintColor,
                         QrFrameView.State frameState, AuroraBackgroundView.Tone auroraTone) {
            this.label = label;
            this.mainColor = mainColor;
            this.tintColor = tintColor;
            this.frameState = frameState;
            this.auroraTone = auroraTone;
        }
    }

    private RiskUiHelper() {
    }

    public static RiskStyle styleFor(Context context, String riskStatus) {
        String status = riskStatus != null ? riskStatus.trim().toUpperCase() : "NOT_ASSESSED";
        switch (status) {
            case "SAFE":
            case "LOW":
                return new RiskStyle(
                        status.replace('_', ' '),
                        ContextCompat.getColor(context, R.color.mint),
                        ContextCompat.getColor(context, R.color.mint_12),
                        QrFrameView.State.SAFE,
                        AuroraBackgroundView.Tone.SAFE);
            case "SUSPICIOUS":
            case "MEDIUM":
                return new RiskStyle(
                        status.replace('_', ' '),
                        ContextCompat.getColor(context, R.color.amber),
                        ContextCompat.getColor(context, R.color.amber_12),
                        QrFrameView.State.WARN,
                        AuroraBackgroundView.Tone.WARN);
            case "DANGEROUS":
            case "HIGH":
                return new RiskStyle(
                        status.replace('_', ' '),
                        ContextCompat.getColor(context, R.color.red),
                        ContextCompat.getColor(context, R.color.red_12),
                        QrFrameView.State.DANGER,
                        AuroraBackgroundView.Tone.DANGER);
            default:
                return new RiskStyle(
                        status.replace('_', ' '),
                        ContextCompat.getColor(context, R.color.text_mid),
                        ContextCompat.getColor(context, R.color.color_neutral_bg),
                        QrFrameView.State.IDLE,
                        AuroraBackgroundView.Tone.NEUTRAL);
        }
    }

    public static void applyRiskBadge(Context context, TextView badge, String riskStatus) {
        if (badge == null) return;
        RiskStyle style = styleFor(context, riskStatus);
        badge.setText(style.label);
        badge.setTextColor(style.mainColor);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(style.tintColor);
        pill.setStroke((int) (1 * context.getResources().getDisplayMetrics().density),
                (style.mainColor & 0x00FFFFFF) | 0x66000000);
        pill.setCornerRadius(999f);
        badge.setBackground(pill);
    }
}
