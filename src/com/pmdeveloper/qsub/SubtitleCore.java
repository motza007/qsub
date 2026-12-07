package com.pmdeveloper.qsub;

import com.pmdeveloper.qsub.SubtitleModels.SubtitleCue;
import com.pmdeveloper.qsub.SubtitleModels.SubtitlePosition;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Pure-Java subtitle formatting, timing splitter, and Thai/English filler cleanup
 * shared identically by Android runtime and host JDK unit tests.
 */
public final class SubtitleCore {
    private static final Pattern FILLER_PATTERN = Pattern.compile(
            "(?:^|\\s+)(?:เอ่อ+|อ่า+|อืม+|แบบว่า|คือว่า|uh+|um+)(?=\\s+|$|[.,!?])",
            Pattern.CASE_INSENSITIVE
    );

    private SubtitleCore() {}

    public static String cleanThaiFillers(String raw) {
        if (raw == null) return "";
        String cleaned = FILLER_PATTERN.matcher(raw).replaceAll(" ");
        return cleaned.replaceAll("\\s+", " ").trim();
    }

    public static List<SubtitleCue> splitTextProportionally(
            long startMs, long endMs, String rawText, int maxCharsPerLine) {
        List<SubtitleCue> out = new ArrayList<>();
        String text = rawText == null ? "" : rawText.replaceAll("\\s+", " ").trim();
        if (text.isEmpty()) return out;
        long safeStart = Math.max(0L, startMs);
        long safeEnd = Math.max(safeStart + 350L, endMs);
        int maxChars = Math.max(14, maxCharsPerLine);

        if (text.length() <= maxChars) {
            out.add(new SubtitleCue(safeStart, safeEnd, text));
            return out;
        }

        List<String> parts = new ArrayList<>();
        int idx = 0;
        int n = text.length();
        while (idx < n) {
            int rem = n - idx;
            if (rem <= maxChars) {
                parts.add(text.substring(idx).trim());
                break;
            }
            int limit = Math.min(n, idx + maxChars);
            int splitAt = -1;
            for (int k = limit; k > idx + (maxChars / 2); k--) {
                char ch = text.charAt(k - 1);
                if (ch == ' ' || ch == ',' || ch == '.' || ch == '!' || ch == '?' || ch == 'ๆ') {
                    splitAt = k;
                    break;
                }
            }
            if (splitAt <= idx) splitAt = limit;
            String chunk = text.substring(idx, splitAt).trim();
            if (!chunk.isEmpty()) parts.add(chunk);
            idx = splitAt;
            while (idx < n && text.charAt(idx) == ' ') idx++;
        }

        if (parts.isEmpty()) return out;
        int totalWeight = 0;
        for (String p : parts) totalWeight += Math.max(1, p.length());
        long totalDur = safeEnd - safeStart;
        long cursor = safeStart;
        int cum = 0;
        for (int i = 0; i < parts.size(); i++) {
            String p = parts.get(i);
            cum += Math.max(1, p.length());
            long segEnd = (i == parts.size() - 1)
                    ? safeEnd
                    : Math.max(cursor + 250L, safeStart + (totalDur * cum) / totalWeight);
            out.add(new SubtitleCue(cursor, Math.min(safeEnd, segEnd), p));
            cursor = segEnd;
        }
        return out;
    }

    public static String formatSrtTimestamp(long ms) {
        long safe = Math.max(0L, ms);
        long h = safe / 3_600_000L;
        long m = (safe % 3_600_000L) / 60_000L;
        long s = (safe % 60_000L) / 1000L;
        long millis = safe % 1000L;
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", h, m, s, millis);
    }

    public static String formatVttTimestamp(long ms) {
        long safe = Math.max(0L, ms);
        long h = safe / 3_600_000L;
        long m = (safe % 3_600_000L) / 60_000L;
        long s = (safe % 60_000L) / 1000L;
        long millis = safe % 1000L;
        return String.format(Locale.US, "%02d:%02d:%02d.%03d", h, m, s, millis);
    }

    public static String formatAssTimestamp(long ms) {
        long safe = Math.max(0L, ms);
        long h = safe / 3_600_000L;
        long m = (safe % 3_600_000L) / 60_000L;
        long s = (safe % 60_000L) / 1000L;
        long cs = (safe % 1000L) / 10L;
        return String.format(Locale.US, "%d:%02d:%02d.%02d", h, m, s, cs);
    }

    public static String toSrt(List<SubtitleCue> cues) {
        StringBuilder sb = new StringBuilder();
        if (cues == null) return "";
        int num = 1;
        for (SubtitleCue c : cues) {
            if (c == null || c.text == null || c.text.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(num++).append('\n');
            sb.append(formatSrtTimestamp(c.startMs)).append(" --> ").append(formatSrtTimestamp(c.endMs)).append('\n');
            sb.append(c.text.trim()).append('\n');
        }
        return sb.toString();
    }

    public static String toVtt(List<SubtitleCue> cues) {
        StringBuilder sb = new StringBuilder("WEBVTT\n\n");
        if (cues == null) return sb.toString();
        for (SubtitleCue c : cues) {
            if (c == null || c.text == null || c.text.trim().isEmpty()) continue;
            sb.append(formatVttTimestamp(c.startMs)).append(" --> ").append(formatVttTimestamp(c.endMs)).append('\n');
            sb.append(c.text.trim()).append("\n\n");
        }
        return sb.toString();
    }

    public static String toAss(List<SubtitleCue> cues, SubtitleStyle style, SubtitlePosition pos, int fontSizeSp) {
        SubtitleStyle st = style != null ? style : SubtitleStyle.TIKTOK_POP;
        SubtitlePosition p = pos != null ? pos : SubtitlePosition.BOTTOM;
        int fontSz = Math.max(36, fontSizeSp * 3);
        int align = (p == SubtitlePosition.TOP) ? 8 : (p == SubtitlePosition.MIDDLE ? 5 : 2);
        int marginV = (p == SubtitlePosition.MIDDLE) ? 0 : 120;

        String primaryColour = "&H00FFFFFF";
        String backColour = "&HAA000000";
        String outlineColour = "&H00120D1A";
        int borderStyle = 1;
        int outline = 4;

        if (st == SubtitleStyle.NEON_YELLOW) {
            primaryColour = "&H0018E7FF";
            outline = 5;
        } else if (st == SubtitleStyle.KARAOKE_PILL) {
            primaryColour = "&H00FFFFFF";
            backColour = "&H447C3AED";
            borderStyle = 3;
            outline = 12;
        } else if (st == SubtitleStyle.REELS_GLASS) {
            backColour = "&H80141020";
            borderStyle = 3;
            outline = 10;
        } else if (st == SubtitleStyle.MINIMAL_CINEMA) {
            primaryColour = "&H00F8F7FC";
            outline = 2;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("[Script Info]\n");
        sb.append("Title: QSub Auto Subtitles\n");
        sb.append("ScriptType: v4.00+\n");
        sb.append("PlayResX: 1080\nPlayResY: 1920\n\n");
        sb.append("[V4+ Styles]\n");
        sb.append("Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\n");
        sb.append(String.format(Locale.US,
                "Style: Default,Noto Sans Thai,%d,%s,&H000000FF,%s,%s,-1,0,0,0,100,100,0,0,%d,%d,2,%d,48,48,%d,1\n\n",
                fontSz, primaryColour, outlineColour, backColour, borderStyle, outline, align, marginV));
        sb.append("[Events]\n");
        sb.append("Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n");
        if (cues != null) {
            for (SubtitleCue c : cues) {
                if (c == null || c.text == null || c.text.trim().isEmpty()) continue;
                String clean = c.text.trim().replace("\n", "\\N");
                sb.append("Dialogue: 0,")
                        .append(formatAssTimestamp(c.startMs)).append(',')
                        .append(formatAssTimestamp(c.endMs))
                        .append(",Default,,0,0,0,,")
                        .append(clean).append('\n');
            }
        }
        return sb.toString();
    }

    public static String toPlainText(List<SubtitleCue> cues) {
        if (cues == null || cues.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (SubtitleCue c : cues) {
            if (c == null || c.text == null || c.text.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(c.text.trim());
        }
        return sb.toString();
    }
}
