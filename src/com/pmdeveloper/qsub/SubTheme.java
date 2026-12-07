package com.pmdeveloper.qsub;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

/**
 * Figma Glassmorphism (node-id=1-1083) Design Tokens for QSub:
 * Translucent frosted Liquid Glass panels (spheres & aurora glow softly through cards),
 * glossy 3D floating popup pills with wide colored depth shadows, and strictly zero hard borders.
 */
public final class SubTheme {
    private static final String PREFS = "qsub_theme_prefs";
    private static final String KEY_LIGHT = "is_light_mode";

    public static final int DARK_BG = Color.parseColor("#0B0A14");
    public static final int LIGHT_BG = Color.parseColor("#F5F0FF");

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
            int[] bodyColors, int sheenTopColor, int sheenMidColor) {
        float r = dp(ctx, radiusDp);
        GradientDrawable base = new GradientDrawable(orient, bodyColors);
        base.setCornerRadius(r);

        GradientDrawable sheen = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ sheenTopColor, sheenMidColor, Color.TRANSPARENT });
        sheen.setCornerRadius(r);
        return new LayerDrawable(new Drawable[]{ base, sheen });
    }

    /** Truly translucent frosted Liquid Glass card so 3D spheres & aurora orbs glow softly through. */
    public static Drawable glassSurface(Context ctx, int radiusDp, boolean light) {
        int r = Math.max(radiusDp, 24);
        int[] fills = light
                ? new int[]{ Color.parseColor("#ACFFFFFF"), Color.parseColor("#7EF8F1FF"), Color.parseColor("#68F0E4FF") }
                : new int[]{ Color.parseColor("#AC282040"), Color.parseColor("#881C1630"), Color.parseColor("#76141024") };
        int sheenTop = light ? Color.parseColor("#96FFFFFF") : Color.parseColor("#42FFFFFF");
        int sheenMid = light ? Color.parseColor("#20FFFFFF") : Color.parseColor("#12FFFFFF");
        return smoothLayered(ctx, r, GradientDrawable.Orientation.TOP_BOTTOM, fills, sheenTop, sheenMid);
    }

    public static void applyGlassDepth(View v, int radiusDp, boolean light, int elevationDp) {
        v.setBackground(glassSurface(v.getContext(), radiusDp, light));
        v.setElevation(dp(v.getContext(), Math.max(10, elevationDp)));
        if (Build.VERSION.SDK_INT >= 28) {
            int sc = light ? Color.parseColor("#58A68EE0") : Color.parseColor("#9600000E");
            v.setOutlineAmbientShadowColor(sc);
            v.setOutlineSpotShadowColor(sc);
        }
    }

    public static void applyButtonDepth(View v, boolean primary, boolean light) {
        v.setElevation(dp(v.getContext(), primary ? 14 : 9));
        if (Build.VERSION.SDK_INT >= 28) {
            int sc = primary
                    ? Color.parseColor("#88FF5E7E")
                    : (light ? Color.parseColor("#5CA48EE0") : Color.parseColor("#7A000010"));
            v.setOutlineAmbientShadowColor(sc);
            v.setOutlineSpotShadowColor(sc);
        }
    }

    public static void attachPressScale(View v) {
        v.setOnTouchListener((view, ev) -> {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.965f).scaleY(0.965f).setDuration(90).start();
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(165).start();
            }
            return false;
        });
    }

    public static Drawable modalSurface(Context ctx, int radiusDp, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#F5FFFFFF"), Color.parseColor("#EDF6EEFF"), Color.parseColor("#E6EDE3FD") }
                : new int[]{ Color.parseColor("#F4241E3A"), Color.parseColor("#EE1A152C"), Color.parseColor("#E8130F22") };
        int sheenTop = light ? Color.parseColor("#88FFFFFF") : Color.parseColor("#32FFFFFF");
        int sheenMid = light ? Color.parseColor("#24FFFFFF") : Color.parseColor("#10FFFFFF");
        return smoothLayered(ctx, Math.max(radiusDp, 26), GradientDrawable.Orientation.TOP_BOTTOM, fills, sheenTop, sheenMid);
    }

    public static GradientDrawable modalInput(Context ctx, int radiusDp, boolean light) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                light
                        ? new int[]{ Color.parseColor("#ECE3FF"), Color.parseColor("#F8F4FF") }
                        : new int[]{ Color.parseColor("#EE211B36"), Color.parseColor("#EE2B2347") });
        gd.setCornerRadius(dp(ctx, radiusDp));
        return gd;
    }

    /** Plump glossy 3D floating CTA pill (#FF7491 -> #C246C8 -> #6F35E8) with top specular sheen. */
    public static Drawable luminousPill(Context ctx, int radiusDp) {
        int[] fills = new int[]{ Color.parseColor("#FF7491"), Color.parseColor("#C246C8"), Color.parseColor("#6F35E8") };
        return smoothLayered(ctx, Math.max(radiusDp, 22), GradientDrawable.Orientation.TOP_BOTTOM,
                fills, Color.parseColor("#78FFFFFF"), Color.parseColor("#22FFFFFF"));
    }

    public static Drawable solidPill(Context ctx, int radiusDp, int fillColor) {
        int[] fills = new int[]{ fillColor, fillColor, Color.argb(245,
                Math.max(0, Color.red(fillColor) - 24),
                Math.max(0, Color.green(fillColor) - 24),
                Math.max(0, Color.blue(fillColor) - 18)) };
        return smoothLayered(ctx, Math.max(radiusDp, 22), GradientDrawable.Orientation.TOP_BOTTOM,
                fills, Color.parseColor("#54FFFFFF"), Color.parseColor("#16FFFFFF"));
    }

    /** Borderless plump frosted white-lavender 3D popup button. */
    public static Drawable mutedPill(Context ctx, int radiusDp, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#EBFFFFFF"), Color.parseColor("#D4F2EBFF"), Color.parseColor("#C4E5DAFC") }
                : new int[]{ Color.parseColor("#D6352B56"), Color.parseColor("#C8261E42"), Color.parseColor("#BE1C1634") };
        int sheenTop = light ? Color.parseColor("#88FFFFFF") : Color.parseColor("#34FFFFFF");
        int sheenMid = light ? Color.parseColor("#22FFFFFF") : Color.parseColor("#12FFFFFF");
        return smoothLayered(ctx, Math.max(radiusDp, 22), GradientDrawable.Orientation.TOP_BOTTOM, fills, sheenTop, sheenMid);
    }
}
