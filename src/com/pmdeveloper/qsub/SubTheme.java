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
 * Figma Glassmorphism 2.5D Design Tokens for QSub:
 * Translucent frosted Liquid Glass panels + sleek 2.5D tactile buttons
 * (subtle underside bevel lip, satin gradient face, whisper-thin top-edge sheen,
 * soft contact shadow — zero puffy candy-gloss glare or hard borders).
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

    /** Sleek 2.5D slab button: subtle underside bevel lip + smooth satin top face + whisper top sheen. */
    private static Drawable slabButton25D(
            Context ctx, int radiusDp, GradientDrawable.Orientation orient,
            int[] faceColors, int bevelColor, int sheenTopColor) {
        float r = dp(ctx, radiusDp);
        int lip = Math.max(2, dp(ctx, 2));

        GradientDrawable bevel = new GradientDrawable();
        bevel.setColor(bevelColor);
        bevel.setCornerRadius(r);

        GradientDrawable face = new GradientDrawable(orient, faceColors);
        face.setCornerRadius(r);

        GradientDrawable topEdge = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ sheenTopColor, Color.TRANSPARENT, Color.TRANSPARENT });
        topEdge.setCornerRadius(r);

        LayerDrawable ld = new LayerDrawable(new Drawable[]{ bevel, face, topEdge });
        ld.setLayerInset(1, 0, 0, 0, lip);
        ld.setLayerInset(2, 0, 0, 0, lip);
        return ld;
    }

    /** Translucent frosted Liquid Glass card with whisper top-edge sheen. */
    public static Drawable glassSurface(Context ctx, int radiusDp, boolean light) {
        int r = Math.max(radiusDp, 24);
        int[] fills = light
                ? new int[]{ Color.parseColor("#A8FFFFFF"), Color.parseColor("#7EF8F1FF"), Color.parseColor("#6AF0E4FF") }
                : new int[]{ Color.parseColor("#A8261E3C"), Color.parseColor("#881C1630"), Color.parseColor("#74141024") };
        int sheenTop = light ? Color.parseColor("#48FFFFFF") : Color.parseColor("#28FFFFFF");
        int sheenMid = light ? Color.parseColor("#0AFFFFFF") : Color.parseColor("#08FFFFFF");
        return smoothLayered(ctx, r, GradientDrawable.Orientation.TOP_BOTTOM, fills, sheenTop, sheenMid);
    }

    public static void applyGlassDepth(View v, int radiusDp, boolean light, int elevationDp) {
        v.setBackground(glassSurface(v.getContext(), radiusDp, light));
        v.setElevation(dp(v.getContext(), Math.max(8, elevationDp)));
        if (Build.VERSION.SDK_INT >= 28) {
            int sc = light ? Color.parseColor("#4CA68EE0") : Color.parseColor("#8800000E");
            v.setOutlineAmbientShadowColor(sc);
            v.setOutlineSpotShadowColor(sc);
        }
    }

    public static void applyButtonDepth(View v, boolean primary, boolean light) {
        v.setElevation(dp(v.getContext(), primary ? 8 : 5));
        if (Build.VERSION.SDK_INT >= 28) {
            int sc = primary
                    ? Color.parseColor("#587C3AED")
                    : (light ? Color.parseColor("#3CA48EE0") : Color.parseColor("#66000010"));
            v.setOutlineAmbientShadowColor(sc);
            v.setOutlineSpotShadowColor(sc);
        }
    }

    public static void attachPressScale(View v) {
        v.setOnTouchListener((view, ev) -> {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                view.animate().translationY(dp(view.getContext(), 1)).scaleX(0.985f).scaleY(0.985f).setDuration(80).start();
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                view.animate().translationY(0f).scaleX(1f).scaleY(1f).setDuration(140).start();
            }
            return false;
        });
    }

    public static Drawable modalSurface(Context ctx, int radiusDp, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#F5FFFFFF"), Color.parseColor("#EDF6EEFF"), Color.parseColor("#E6EDE3FD") }
                : new int[]{ Color.parseColor("#F4241E3A"), Color.parseColor("#EE1A152C"), Color.parseColor("#E8130F22") };
        int sheenTop = light ? Color.parseColor("#48FFFFFF") : Color.parseColor("#24FFFFFF");
        int sheenMid = light ? Color.parseColor("#0AFFFFFF") : Color.parseColor("#08FFFFFF");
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

    /** Sleek 2.5D satin CTA button (#FF6B8B -> #9B4DFF -> #7C3AED) with subtle 2dp underside bevel. */
    public static Drawable luminousPill(Context ctx, int radiusDp) {
        int[] fills = new int[]{ Color.parseColor("#FF6B8B"), Color.parseColor("#9B4DFF"), Color.parseColor("#7C3AED") };
        return slabButton25D(ctx, Math.max(radiusDp, 20), GradientDrawable.Orientation.TL_BR,
                fills, Color.parseColor("#5420AA"), Color.parseColor("#2CFFFFFF"));
    }

    public static Drawable solidPill(Context ctx, int radiusDp, int fillColor) {
        int bevel = Color.argb(255,
                Math.max(0, Color.red(fillColor) - 36),
                Math.max(0, Color.green(fillColor) - 36),
                Math.max(0, Color.blue(fillColor) - 28));
        return slabButton25D(ctx, Math.max(radiusDp, 20), GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ fillColor, fillColor }, bevel, Color.parseColor("#28FFFFFF"));
    }

    /** Sleek 2.5D frosted white-lavender secondary button with 2dp underside thickness. */
    public static Drawable mutedPill(Context ctx, int radiusDp, boolean light) {
        int[] fills = light
                ? new int[]{ Color.parseColor("#E6FFFFFF"), Color.parseColor("#D6F4EEFF") }
                : new int[]{ Color.parseColor("#D030284D"), Color.parseColor("#C2221B3B") };
        int bevel = light ? Color.parseColor("#C9BBE8") : Color.parseColor("#141024");
        int sheen = light ? Color.parseColor("#38FFFFFF") : Color.parseColor("#20FFFFFF");
        return slabButton25D(ctx, Math.max(radiusDp, 20), GradientDrawable.Orientation.TOP_BOTTOM,
                fills, bevel, sheen);
    }
}
