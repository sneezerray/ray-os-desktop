package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.widget.TextView;

public final class Theme {
    public static final int RED = Color.parseColor("#C42B1C");
    public static final int BLUE = Color.parseColor("#0067C0");
    public static final int GREEN = Color.parseColor("#0F7B0F");
    public static final int YELLOW = Color.parseColor("#FFB900");
    public static final int WIN_BLUE = Color.parseColor("#0067C0");
    public static final int TXT = Color.parseColor("#FFFFFFFF");
    public static final int TXT2 = Color.parseColor("#C9CDD6");
    public static final int TXT3 = Color.parseColor("#8A909E");
    public static final int ACCENT = Color.parseColor("#60CDFF");
    public static final int DARK1 = Color.parseColor("#2C2C2C");
    public static final int DARK2 = Color.parseColor("#202020");
    public static final int DARK3 = Color.parseColor("#1C1C1C");
    public static final int STROKE = Color.parseColor("#38FFFFFF");
    public static final int GLASS = Color.parseColor("#CC2C2C2C");
    public static final int GLASS_HI = Color.parseColor("#E6323232");
    public static final int LIGHT_BG = Color.parseColor("#FFF3F3F3");
    public static final int LIGHT_PANEL = Color.parseColor("#E6FFFFFF");

    private Theme() {}

    public static boolean isDark(Context c) { return new Prefs(c).theme() == 0; }
    public static int bg(Context c) { return isDark(c) ? DARK3 : LIGHT_BG; }
    public static int surface(Context c) { return isDark(c) ? 0xFF2C2C2C : 0xFFFFFFFF; }
    public static int surface2(Context c) { return isDark(c) ? 0xFF383838 : 0xFFF3F3F3; }
    public static int surface3(Context c) { return isDark(c) ? 0xFF3A3A3A : 0xFFE5E5E5; }
    public static int text(Context c) { return isDark(c) ? 0xFFFFFFFF : 0xFF202020; }
    public static int text2(Context c) { return isDark(c) ? 0xFFC9CDD6 : 0xFF444444; }
    public static int text3(Context c) { return isDark(c) ? 0xFF8A909E : 0xFF666666; }
    public static int stroke(Context c) { return isDark(c) ? 0x38FFFFFF : 0x22000000; }
    public static int card(Context c) { return isDark(c) ? 0xCC2C2C2C : 0xF2FFFFFF; }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static int sp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable glass(Context c, float radiusDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                isDark(c) ? new int[]{DARK1, DARK3} : new int[]{0xF2FFFFFF, 0xE6F3F3F3});
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(dp(c, 1), stroke(c));
        return d;
    }

    public static GradientDrawable rgb(Context c, float radiusDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{WIN_BLUE, ACCENT, WIN_BLUE, ACCENT});
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable rounded(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static TextView text(Context c, String s, float spSize, int color, int style) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, spSize);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", style));
        t.setSingleLine(true);
        return t;
    }
}
