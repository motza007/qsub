package com.pmdeveloper.qsub;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

import com.pmdeveloper.qsub.SubtitleModels.SubtitlePosition;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleStyle;

/**
 * Figma Glassmorphism 3D Sphere & Aurora Backdrop + real-time styled subtitle overlay view.
 */
public final class SubCanvasViews {
    private SubCanvasViews() {}

    public static class Aurora3DBackdropView extends View {
        private final boolean lightMode;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int lastW = -1, lastH = -1;
        private Shader bgShader;
        private Shader[] orbShaders;
        private float[] orbCx, orbCy, orbR;
        private Shader[] sphereShaders;
        private Shader[] haloShaders;
        private float[] spCx, spCy, spR;

        public Aurora3DBackdropView(Context ctx, boolean light) {
            super(ctx);
            this.lightMode = light;
        }

        private void prepare(int w, int h) {
            if (w <= 0 || h <= 0) return;
            lastW = w;
            lastH = h;
            bgShader = lightMode
                    ? new LinearGradient(0f, 0f, w, h,
                            new int[]{ Color.parseColor("#E3FAFD"), Color.parseColor("#EFE8FF"), Color.parseColor("#FFEBF2") },
                            new float[]{ 0f, 0.48f, 1f }, Shader.TileMode.CLAMP)
                    : null;
            orbCx = new float[]{ w * 0.16f, w * 0.86f, w * 0.24f, w * 0.78f };
            orbCy = new float[]{ h * 0.14f, h * 0.34f, h * 0.68f, h * 0.86f };
            orbR  = new float[]{ w * 0.84f, w * 0.78f, w * 0.76f, w * 0.82f };
            int[] cols = lightMode
                    ? new int[]{
                            Color.argb(145, 130, 232, 245),  // Ice Aqua glow
                            Color.argb(140, 255, 94, 126),   // Sunset Coral-Rose
                            Color.argb(135, 139, 92, 246),   // Electric Violet
                            Color.argb(125, 255, 166, 118)   // Warm Peach-Gold
                    }
                    : new int[]{
                            Color.argb(145, 124, 58, 237),
                            Color.argb(120, 255, 94, 126),
                            Color.argb(105, 14, 165, 233),
                            Color.argb(90, 245, 158, 11)
                    };
            orbShaders = new Shader[4];
            for (int i = 0; i < 4; i++) {
                orbShaders[i] = new RadialGradient(orbCx[i], orbCy[i], orbR[i],
                        new int[]{ cols[i], Color.argb(0, Color.red(cols[i]), Color.green(cols[i]), Color.blue(cols[i])) },
                        new float[]{ 0f, 1f }, Shader.TileMode.CLAMP);
            }

            // 4 luminous 3D frosted glass spheres positioned behind cards so frosted translucency pops
            spCx = new float[]{ w * 0.82f, w * 0.16f, w * 0.74f, w * 0.24f };
            spCy = new float[]{ h * 0.22f, h * 0.42f, h * 0.68f, h * 0.85f };
            spR  = new float[]{ w * 0.21f, w * 0.16f, w * 0.22f, w * 0.15f };
            sphereShaders = new Shader[4];
            haloShaders = new Shader[4];
            int[] tintRgb = new int[]{
                    Color.rgb(255, 108, 142),
                    Color.rgb(124, 224, 244),
                    Color.rgb(142, 108, 248),
                    Color.rgb(255, 168, 120)
            };
            for (int i = 0; i < 4; i++) {
                float r = spR[i];
                int c = tintRgb[i];
                haloShaders[i] = new RadialGradient(spCx[i], spCy[i], r * 1.45f,
                        new int[]{ Color.argb(lightMode ? 65 : 55, Color.red(c), Color.green(c), Color.blue(c)),
                                Color.argb(0, Color.red(c), Color.green(c), Color.blue(c)) },
                        new float[]{ 0f, 1f }, Shader.TileMode.CLAMP);

                int hi = lightMode ? Color.argb(185, 255, 255, 255) : Color.argb(110, 235, 232, 255);
                int mid = lightMode ? Color.argb(95, Color.red(c), Color.green(c), Color.blue(c))
                        : Color.argb(80, Color.red(c), Color.green(c), Color.blue(c));
                int rim = lightMode ? Color.argb(28, 255, 255, 255) : Color.argb(22, 196, 181, 253);
                sphereShaders[i] = new RadialGradient(
                        spCx[i] - r * 0.36f, spCy[i] - r * 0.36f, r * 1.25f,
                        new int[]{ hi, mid, rim },
                        new float[]{ 0f, 0.56f, 1f }, Shader.TileMode.CLAMP);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            if (w != lastW || h != lastH || orbShaders == null) prepare(w, h);
            if (bgShader != null) {
                paint.setShader(bgShader);
                canvas.drawRect(0f, 0f, w, h, paint);
            } else {
                canvas.drawColor(SubTheme.bg(lightMode));
            }
            if (orbShaders != null) {
                for (int i = 0; i < orbShaders.length; i++) {
                    paint.setShader(orbShaders[i]);
                    canvas.drawCircle(orbCx[i], orbCy[i], orbR[i], paint);
                }
            }
            if (haloShaders != null) {
                for (int i = 0; i < haloShaders.length; i++) {
                    paint.setShader(haloShaders[i]);
                    canvas.drawCircle(spCx[i], spCy[i], spR[i] * 1.45f, paint);
                }
            }
            if (sphereShaders != null) {
                for (int i = 0; i < sphereShaders.length; i++) {
                    paint.setShader(sphereShaders[i]);
                    canvas.drawCircle(spCx[i], spCy[i], spR[i], paint);
                }
            }
            paint.setShader(null);
        }
    }

    public static class StyledSubtitleOverlayView extends View {
        private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF pillRect = new RectF();
        private String text = "";
        private SubtitleStyle style = SubtitleStyle.TIKTOK_POP;
        private SubtitlePosition position = SubtitlePosition.BOTTOM;
        private int fontSizeSp = 18;

        public StyledSubtitleOverlayView(Context ctx) {
            super(ctx);
            tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        }

        public void updateCaption(String caption, SubtitleStyle st, SubtitlePosition pos, int sizeSp) {
            String next = caption == null ? "" : caption.trim();
            if (next.equals(text) && st == style && pos == position && sizeSp == fontSizeSp) return;
            this.text = next;
            this.style = st != null ? st : SubtitleStyle.TIKTOK_POP;
            this.position = pos != null ? pos : SubtitlePosition.BOTTOM;
            this.fontSizeSp = Math.max(13, Math.min(26, sizeSp));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (text.isEmpty()) return;
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float density = getResources().getDisplayMetrics().density;
            float scaledPx = Math.max(12f, (fontSizeSp * 0.85f)) * density;
            tp.setTextSize(scaledPx);
            tp.clearShadowLayer();
            pillPaint.setShader(null);

            int maxTextW = Math.max(80, Math.round(w * 0.86f));
            StaticLayout sl = StaticLayout.Builder.obtain(text, 0, text.length(), tp, maxTextW)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(2f * density, 1.05f)
                    .build();

            float lineMaxW = 0f;
            for (int i = 0; i < sl.getLineCount(); i++) {
                lineMaxW = Math.max(lineMaxW, sl.getLineWidth(i));
            }
            float padX = 12f * density;
            float padY = 6f * density;
            float boxW = lineMaxW + padX * 2f;
            float boxH = sl.getHeight() + padY * 2f;
            float boxL = (w - boxW) * 0.5f;
            float boxT;
            if (position == SubtitlePosition.TOP) boxT = h * 0.08f;
            else if (position == SubtitlePosition.MIDDLE) boxT = (h - boxH) * 0.5f;
            else boxT = Math.max(8f, h - boxH - h * 0.08f);

            if (style == SubtitleStyle.KARAOKE_PILL) {
                pillPaint.setShader(new LinearGradient(boxL, boxT, boxL + boxW, boxT + boxH,
                        0xEEFF5E7E, 0xEE7C3AED, Shader.TileMode.CLAMP));
                tp.setColor(Color.WHITE);
            } else if (style == SubtitleStyle.REELS_GLASS) {
                pillPaint.setColor(0xBB181326);
                tp.setColor(Color.WHITE);
            } else if (style == SubtitleStyle.NEON_YELLOW) {
                pillPaint.setColor(0x99000000);
                tp.setColor(0xFFFFE53B);
                tp.setShadowLayer(3f * density, 0f, 1.5f * density, 0xDD000000);
            } else if (style == SubtitleStyle.MINIMAL_CINEMA) {
                pillPaint.setColor(Color.TRANSPARENT);
                tp.setColor(0xFFF8F7FC);
                tp.setShadowLayer(4f * density, 0f, 1.5f * density, 0xE6000000);
            } else {
                pillPaint.setColor(0xEEFFFFFF);
                tp.setColor(0xFF161124);
            }

            if (pillPaint.getColor() != Color.TRANSPARENT || pillPaint.getShader() != null) {
                pillRect.set(boxL, boxT, boxL + boxW, boxT + boxH);
                canvas.drawRoundRect(pillRect, 11f * density, 11f * density, pillPaint);
            }

            canvas.save();
            canvas.translate((w - maxTextW) * 0.5f, boxT + padY);
            sl.draw(canvas);
            canvas.restore();
        }
    }
}
