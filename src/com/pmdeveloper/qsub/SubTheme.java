package com.pmdeveloper.qsub;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

/**
 * Sunset Coral-Violet Cinema Aurora (KAIZEN-018 / KAIZEN-019) Design Tokens for QSub:
 * Borderless frosted Liquid Glass surfaces, floating 3D popup buttons with depth shadows,
 * Coral-Rose (#FF5E7E) to Electric-Violet (#7C3AED) gradients, zero borders/emojis.
 */
public final class SubTheme {
    private static final String PREFS = "qsub_theme_prefs";
    private static final String KEY_LIGHT = "is_light_mode";

    public static final int DARK_BG = Color.parseColor("#0B0A10");
    public static final int LIGHT_BG = Color.parseColor("#F8F7FC");

    public static final int DARK_TEXT = Color.parseColor("#F8FAFC");
    public static final int LIGHT_TEXT = Color.parseColor("#1D1635");
    public static final int DARK_MUTED = Color.parseColor("#C7C1DE");
    public static final int LIGHT_MUTED = Color.parseColor("#6D658C");

    public static final int ACCENT_CORAL = Color.parseColor("#FF5E7E");
    public static final int ACCENT_VIOLET = Color.parseColor("#7C3AED");
    public static final int ACCENT_GOLD = Color.parseColor("#F59E0B");
    public static final int ACCENT_MINT = Color.parseColor("#10B981");

    private SubTheme() {}

    public static boolean isLight(Context ctx) {
        if (ctx == null) return true;
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_LIGHT, true);
    }

    public static void toggleTheme(Context ctx) {
        if (ctx == null) return;
        boolean next = !isLight(ctx);
        ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_LIGHT, next).apply();
    }

    public static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    public static int bg(boolean light) { return light ? LIGHT_BG : DARK_BG; }
    public static int textPrimary(boolean light) { return light ? LIGHT_TEXT : DARK_TEXT; }
    public static int textMuted(boolean light) { return light ? LIGHT_MUTED : DARK_MUTED; }
    public static int primary(boolean light) { return light ? Color.parseColor("#7C3AED") : Color.parseColor("#A78BFA"); }
    public static int coral(boolean light) { return light ? Color.parseColor("#E11D48") : Color.parseColor("#FF5E7E"); }

    private static Drawable smoothLayered(
            Context ctx, int radiusDp, GradientDrawable.Orientation orient,
            int[] bodyColors, int sheenTopColor) {
        float r = dp(ctx, radiusDp);
        GradientDrawable base = new GradientDrawable(orient, bodyColors);
        base.setCornerRadius(r);

        GradientDrawable sheen = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ sheenTopColor, Color.argb(12, 255, 255, 255), Color.TRANSPARENT });
        sheen.setCornerRadius(r);
        return new LayerDrawable(new Drawable[]{ base, sheen });
    }

    public static Drawable glassSurface(Context ctx, int radiusDp, boolean light) {
        int r = Math.max(radiusDp, 22);
        int[] fills = light
                ? new int[]{ Color.parseColor("#EEFFFFFF"), Color.parseColor("#D8FAF5FF"), Color.parseColor("#C8F3ECFF") }
                : new int[]{ Color.parseColor("#E8251F3A"), Color.parseColor("#E01A162B"), Color.parseColor("#DC131020") };
        int sheen = light ? Color.parseColor("#78FFFFFF") : Color.parseColor("#2AFFFFFF");
        return smoothLayered(ctx, r, GradientDrawable.Orientation.TOP_BOTTOM, fills, sheen);
    }

    public static void applyGlassDepth(View v, int radiusDp, boolean light, int elevationDp) {
        v.setBackground(glassSurface(v.getContext(), radiusDp, light));
        v.setElevation(dp(v.getContext(), Math.max(8, elevationDp)));
        if (Build.VERSION.SDK_INT >= 28) {
            int sc = light ? Color.parseColor("#449E82D9") : Color.parseColor("#8800000A");
            v.setOutlineAmbientShadowColor(sc);
            v.setOutlineSpotShadowColor(sc);
        }
    }

    public static void applyButtonDepth(View v, boolean primary, boolean light) {
        v.setElevation(dp(v.getContext(), primary ? 11 : 7));
        if (Build.VERSION.SDK_INT >= 28) {
            int sc = primary
                    ? Color.parseColor("#66FF5E7E")
                    : (light ? Color.parseColor("#42A48EE0") : Color.parseColor("#66000010"));
            v.setOutlineAmbientShadowColor(sc);
            v.setOutlineSpotShadowColor(sc);
        }
    }

    public static void attachPressScale(View v) {
        v.setOnTouchListener((view, ev) -> {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(95).start();
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(155).start();
            }
            return false;
        });
    }

    public static Drawable modalSurface(Context ctx, int radiusDp, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#FCFFFFFF"), Color.parseColor("#FAF6FEFF"), Color.parseColor("#F6F0FDFF") }
                : new int[]{ Color.parseColor("#FA1E1930"), Color.parseColor("#F8171326"), Color.parseColor("#F6110E1D") };
        int sheen = light ? Color.parseColor("#58FFFFFF") : Color.parseColor("#22FFFFFF");
        return smoothLayered(ctx, Math.max(radiusDp, 26), GradientDrawable.Orientation.TOP_BOTTOM, fills, sheen);
    }

    public static GradientDrawable modalInput(Context ctx, int radiusDp, boolean light) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                light
                        ? new int[]{ Color.parseColor("#F1EBFF"), Color.parseColor("#F8F4FF") }
                        : new int[]{ Color.parseColor("#EE211B36"), Color.parseColor("#EE2B2347") });
        gd.setCornerRadius(dp(ctx, radiusDp));
        return gd;
    }

    /** Sunset Coral-Rose (#FF5E7E) -> Electric Violet (#7C3AED) borderless 3D popup CTA. */
    public static Drawable luminousPill(Context ctx, int radiusDp) {
        int[] fills = new int[]{ Color.parseColor("#FF5E7E"), Color.parseColor("#B845B8"), Color.parseColor("#7C3AED") };
        return smoothLayered(ctx, Math.max(radiusDp, 20), GradientDrawable.Orientation.TL_BR,
                fills, Color.parseColor("#4DFFFFFF"));
    }

    public static Drawable solidPill(Context ctx, int radiusDp, int fillColor) {
        int[] fills = new int[]{ fillColor, fillColor, Color.argb(245,
                Math.max(0, Color.red(fillColor) - 22),
                Math.max(0, Color.green(fillColor) - 22),
                Math.max(0, Color.blue(fillColor) - 18)) };
        return smoothLayered(ctx, Math.max(radiusDp, 20), GradientDrawable.Orientation.TOP_BOTTOM,
                fills, Color.parseColor("#38FFFFFF"));
    }

    public static Drawable mutedPill(Context ctx, int radiusDp, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#F5FFFFFF"), Color.parseColor("#E6F4EEFF"), Color.parseColor("#D8EBE3FC") }
                : new int[]{ Color.parseColor("#DE31284F"), Color.parseColor("#D6251E3D"), Color.parseColor("#CE1B1630") };
        int sheen = light ? Color.parseColor("#66FFFFFF") : Color.parseColor("#24FFFFFF");
        return smoothLayered(ctx, Math.max(radiusDp, 20), GradientDrawable.Orientation.TOP_BOTTOM, fills, sheen);
    }
}
