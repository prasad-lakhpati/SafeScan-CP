package com.safescan.android.util;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.safescan.android.R;

public final class RiskUiHelper {

    private RiskUiHelper() {
    }

    public static void applyRiskBadge(Context context, TextView badge, String riskStatus) {
        String status = riskStatus != null ? riskStatus : "NOT_ASSESSED";
        badge.setText(status.replace('_', ' '));
        int textColor;
        int bgColor;
        switch (status) {
            case "SAFE":
                textColor = ContextCompat.getColor(context, R.color.risk_safe);
                bgColor = ContextCompat.getColor(context, R.color.risk_safe_bg);
                break;
            case "SUSPICIOUS":
                textColor = ContextCompat.getColor(context, R.color.risk_suspicious);
                bgColor = ContextCompat.getColor(context, R.color.risk_suspicious_bg);
                break;
            case "DANGEROUS":
                textColor = ContextCompat.getColor(context, R.color.risk_dangerous);
                bgColor = ContextCompat.getColor(context, R.color.risk_dangerous_bg);
                break;
            default:
                textColor = ContextCompat.getColor(context, R.color.risk_neutral);
                bgColor = ContextCompat.getColor(context, R.color.risk_neutral_bg);
                break;
        }
        badge.setTextColor(textColor);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(bgColor);
        pill.setCornerRadius(999f);
        badge.setBackground(pill);
    }
}
