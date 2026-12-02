package pl.desmoxan.kalendarz;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Male pomocnicze funkcje do budowania ekranow w kodzie. */
final class Ui {

    static final int BLUE = 0xFF1E88E5;
    static final int DARK_BLUE = 0xFF1565C0;
    static final int GREEN = 0xFF2E7D32;
    static final int ORANGE = 0xFFEF6C00;
    static final int RED = 0xFFC62828;
    static final int GREY = 0xFF757575;
    static final int LIGHT_GREY = 0xFFE0E0E0;
    static final int TEXT = 0xFF212121;
    static final int WHITE = 0xFFFFFFFF;
    static final int TODAY_BG = 0xFFE3F2FD;
    static final int PAST_BG = 0xFFF5F5F5;

    private Ui() {
    }

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static Button button(Context c, String s, int bg) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(WHITE);
        b.setBackgroundTintList(ColorStateList.valueOf(bg));
        return b;
    }

    static GradientDrawable rounded(Context c, int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, 12));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    static LinearLayout card(Context c, int fill) {
        LinearLayout l = vbox(c);
        l.setBackground(rounded(c, fill, LIGHT_GREY));
        int p = dp(c, 14);
        l.setPadding(p, p, p, p);
        return l;
    }

    /** Dodaje widok z odstepem od gory. */
    static void add(ViewGroup parent, View v, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(parent.getContext(), topDp);
        parent.addView(v, lp);
    }

    /** Dodaje widok w poziomie, z waga (rozciaganiem). */
    static void addWeighted(LinearLayout parent, View v, float weight, int leftDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        lp.leftMargin = dp(parent.getContext(), leftDp);
        parent.addView(v, lp);
    }
}
