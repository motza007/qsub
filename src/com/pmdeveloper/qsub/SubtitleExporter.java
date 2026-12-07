package com.pmdeveloper.qsub;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import com.pmdeveloper.qsub.SubtitleModels.SubtitleCue;
import com.pmdeveloper.qsub.SubtitleModels.SubtitlePosition;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleStyle;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * Android exporter delegating pure text/timing logic to SubtitleCore and handling MediaStore/Frame PNG rendering.
 */
public final class SubtitleExporter {
    private SubtitleExporter() {}

    public static String cleanThaiFillers(String raw) { return SubtitleCore.cleanThaiFillers(raw); }

    public static List<SubtitleCue> splitTextProportionally(long s, long e, String t, int maxChars) {
        return SubtitleCore.splitTextProportionally(s, e, t, maxChars);
    }

    public static String toSrt(List<SubtitleCue> cues) { return SubtitleCore.toSrt(cues); }
    public static String toVtt(List<SubtitleCue> cues) { return SubtitleCore.toVtt(cues); }
    public static String toAss(List<SubtitleCue> cues, SubtitleStyle st, SubtitlePosition pos, int sp) {
        return SubtitleCore.toAss(cues, st, pos, sp);
    }
    public static String toPlainText(List<SubtitleCue> cues) { return SubtitleCore.toPlainText(cues); }

    public static void exportStyledFramePng(
            Context ctx, Uri mediaUri, boolean isVideo, long timeMs, String captionText,
            SubtitleStyle style, SubtitlePosition pos, int fontSizeSp, File outPng) throws Exception {
        Bitmap base = null;
        if (isVideo && mediaUri != null) {
            MediaMetadataRetriever mmr = new MediaMetadataRetriever();
            try {
                mmr.setDataSource(ctx, mediaUri);
                Bitmap raw = mmr.getFrameAtTime(Math.max(0L, timeMs) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST);
                if (raw != null) {
                    base = raw.copy(Bitmap.Config.ARGB_8888, true);
                    raw.recycle();
                }
            } catch (Throwable ignored) {
            } finally {
                try { mmr.release(); } catch (Throwable ignored) {}
            }
        }
        if (base == null) {
            base = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);
            Canvas bgc = new Canvas(base);
            Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
            gp.setShader(new LinearGradient(0f, 0f, 1080f, 1920f,
                    0xFF21163A, 0xFF4C1D57, Shader.TileMode.CLAMP));
            bgc.drawRect(0f, 0f, 1080f, 1920f, gp);
        }

        int w = base.getWidth();
        int h = base.getHeight();
        Canvas c = new Canvas(base);
        String msg = captionText == null ? "" : captionText.trim();
        if (!msg.isEmpty()) {
            float scale = w / 420f;
            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setTextSize(Math.max(14, fontSizeSp) * scale);
            tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            int maxTextW = Math.round(w * 0.82f);
            StaticLayout sl = StaticLayout.Builder.obtain(msg, 0, msg.length(), tp, maxTextW)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(4f * scale, 1.05f)
                    .build();

            float textW = 0f;
            for (int i = 0; i < sl.getLineCount(); i++) textW = Math.max(textW, sl.getLineWidth(i));
            float padX = 18f * scale;
            float padY = 10f * scale;
            float boxW = textW + padX * 2f;
            float boxH = sl.getHeight() + padY * 2f;
            float boxL = (w - boxW) * 0.5f;
            float boxT = (pos == SubtitlePosition.TOP) ? h * 0.10f
                    : (pos == SubtitlePosition.MIDDLE ? (h - boxH) * 0.5f : h * 0.82f - boxH);

            Paint pill = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (style == SubtitleStyle.KARAOKE_PILL) {
                pill.setShader(new LinearGradient(boxL, boxT, boxL + boxW, boxT + boxH,
                        0xEEFF5E7E, 0xEE7C3AED, Shader.TileMode.CLAMP));
                tp.setColor(Color.WHITE);
            } else if (style == SubtitleStyle.REELS_GLASS) {
                pill.setColor(0xB8181326);
                tp.setColor(Color.WHITE);
            } else if (style == SubtitleStyle.NEON_YELLOW) {
                pill.setColor(0x99000000);
                tp.setColor(0xFFFFE53B);
                tp.setShadowLayer(4f * scale, 0f, 2f * scale, 0xCC000000);
            } else if (style == SubtitleStyle.MINIMAL_CINEMA) {
                pill.setColor(Color.TRANSPARENT);
                tp.setColor(0xFFF8F7FC);
                tp.setShadowLayer(6f * scale, 0f, 2f * scale, 0xE6000000);
            } else {
                pill.setColor(0xE8FFFFFF);
                tp.setColor(0xFF141122);
            }
            if (pill.getColor() != Color.TRANSPARENT || pill.getShader() != null) {
                c.drawRoundRect(new RectF(boxL, boxT, boxL + boxW, boxT + boxH), 14f * scale, 14f * scale, pill);
            }

            c.save();
            c.translate((w - maxTextW) * 0.5f, boxT + padY);
            sl.draw(c);
            c.restore();
        }

        File parent = outPng.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        try (FileOutputStream fos = new FileOutputStream(outPng)) {
            base.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        } finally {
            base.recycle();
        }
    }

    public static Uri saveToDownloads(Context ctx, String fileName, String mimeType, byte[] bytes) throws Exception {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver cr = ctx.getContentResolver();
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            cv.put(MediaStore.Downloads.MIME_TYPE, mimeType);
            cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/QSub");
            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new IllegalStateException("Cannot create download entry");
            try (OutputStream out = cr.openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("Cannot open download stream");
                out.write(bytes);
                out.flush();
            }
            return uri;
        }
        File dir = new File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "QSub");
        if (!dir.exists()) dir.mkdirs();
        File f = new File(dir, fileName);
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(bytes);
            fos.flush();
        }
        return Uri.fromFile(f);
    }
}
