package com.pmdeveloper.qsub;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Core domain models for QSub subtitle cues, styles, and saved creator projects.
 */
public final class SubtitleModels {
    public enum SubtitleStyle {
        TIKTOK_POP("TikTok Pop", "TikTok Pop"),
        REELS_GLASS("Reels Glass", "Reels Glass"),
        NEON_YELLOW("Neon Yellow", "Neon Yellow"),
        MINIMAL_CINEMA("Minimal Cinema", "Minimal Cinema"),
        KARAOKE_PILL("Karaoke Pill", "Karaoke Pill");

        public final String labelEn;
        public final String labelTh;

        SubtitleStyle(String labelEn, String labelTh) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
        }

        public static SubtitleStyle fromName(String s) {
            if (s != null) {
                for (SubtitleStyle v : values()) {
                    if (v.name().equalsIgnoreCase(s)) return v;
                }
            }
            return TIKTOK_POP;
        }
    }

    public enum SubtitlePosition {
        BOTTOM("Bottom", "ล่าง"),
        MIDDLE("Middle", "กลาง"),
        TOP("Top", "บน");

        public final String labelEn;
        public final String labelTh;

        SubtitlePosition(String labelEn, String labelTh) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
        }

        public static SubtitlePosition fromName(String s) {
            if (s != null) {
                for (SubtitlePosition v : values()) {
                    if (v.name().equalsIgnoreCase(s)) return v;
                }
            }
            return BOTTOM;
        }
    }

    public static final class SubtitleCue {
        public final String id;
        public long startMs;
        public long endMs;
        public String text;

        public SubtitleCue(long startMs, long endMs, String text) {
            this(UUID.randomUUID().toString(), startMs, endMs, text);
        }

        public SubtitleCue(String id, long startMs, long endMs, String text) {
            this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
            this.startMs = Math.max(0L, startMs);
            this.endMs = Math.max(this.startMs + 200L, endMs);
            this.text = text == null ? "" : text;
        }
    }

    public static final class SubtitleProject {
        public String id;
        public String title;
        public String mediaUri;
        public boolean isVideo;
        public long durationMs;
        public SubtitleStyle style;
        public SubtitlePosition position;
        public int fontSizeSp;
        public int maxCharsPerLine;
        public boolean cleanFillers;
        public long updatedAt;
        public final List<SubtitleCue> cues = new ArrayList<>();

        public SubtitleProject() {
            this.id = UUID.randomUUID().toString();
            this.title = "Untitled Clip";
            this.mediaUri = "";
            this.isVideo = true;
            this.durationMs = 0L;
            this.style = SubtitleStyle.TIKTOK_POP;
            this.position = SubtitlePosition.BOTTOM;
            this.fontSizeSp = 18;
            this.maxCharsPerLine = 34;
            this.cleanFillers = true;
            this.updatedAt = System.currentTimeMillis();
        }
    }

    private SubtitleModels() {}
}
