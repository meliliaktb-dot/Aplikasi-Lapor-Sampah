package com.laporsampah.app.util;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

public final class StatusUtil {
    private StatusUtil() {}

    public static int colorFor(String status) {
        if (Constants.STATUS_DIPROSES.equals(status)) return Color.parseColor("#2563EB");
        if (Constants.STATUS_SELESAI.equals(status)) return Color.parseColor("#16A34A");
        if (Constants.STATUS_DITOLAK.equals(status)) return Color.parseColor("#DC2626");
        return Color.parseColor("#F59E0B");
    }

    /** Menampilkan status sebagai lencana berwarna. */
    public static void applyBadge(TextView tv, String status) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colorFor(status));
        bg.setCornerRadius(tv.getResources().getDisplayMetrics().density * 12f);
        tv.setBackground(bg);
        tv.setTextColor(Color.WHITE);
        tv.setText(status);
    }
}
