import com.pmdeveloper.qsub.SubtitleCore;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleCue;
import com.pmdeveloper.qsub.SubtitleModels.SubtitlePosition;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleStyle;

import java.util.Arrays;
import java.util.List;

/**
 * Pure JDK host unit tests for QSub formatting, timestamps, proportional cue splitting, and filler cleanup.
 */
public final class HostSubtitleExporterTest {
    private static int passed = 0;

    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAILED: " + name);
        passed++;
        System.out.println("PASS: " + name);
    }

    public static void main(String[] args) {
        // 1. Timestamp formatters
        check("00:00:00,000".equals(SubtitleCore.formatSrtTimestamp(-50)), "SRT negative clamp");
        check("01:02:03,456".equals(SubtitleCore.formatSrtTimestamp(3723456L)), "SRT HMSms format");
        check("01:02:03.456".equals(SubtitleCore.formatVttTimestamp(3723456L)), "VTT dot ms format");
        check("1:02:03.45".equals(SubtitleCore.formatAssTimestamp(3723456L)), "ASS centisecond format");

        // 2. Thai & English filler cleanup
        String cleaned = SubtitleCore.cleanThaiFillers("เอ่อ วันนี้ อ่า เราจะมารีวิว แบบว่า สินค้าดีมาก");
        check(!cleaned.contains("เอ่อ") && !cleaned.contains("อ่า") && !cleaned.contains("แบบว่า"), "Thai filler removal");
        check("วันนี้ เราจะมารีวิว สินค้าดีมาก".equals(cleaned), "Thai cleaned wording exact");

        // 3. Proportional cue splitting
        List<SubtitleCue> split = SubtitleCore.splitTextProportionally(
                1000L, 5000L, "Hello creators welcome to QSub offline subtitle generator today", 22);
        check(split.size() >= 2, "Splits long sentence into multiple cues");
        check(split.get(0).startMs == 1000L, "First cue preserves startMs");
        check(split.get(split.size() - 1).endMs == 5000L, "Last cue preserves endMs");
        for (int i = 0; i < split.size(); i++) {
            check(split.get(i).text.length() <= 22, "Chunk <= maxCharsPerLine: " + split.get(i).text);
            check(split.get(i).endMs > split.get(i).startMs, "Positive duration");
            if (i > 0) check(split.get(i).startMs >= split.get(i - 1).endMs, "Non-overlapping split cues");
        }

        // 4. SRT & VTT export
        List<SubtitleCue> cues = Arrays.asList(
                new SubtitleCue(0L, 1800L, "สวัสดีทุกคน"),
                new SubtitleCue(2000L, 4200L, "ทดสอบซับไตเติลออฟไลน์")
        );
        String srt = SubtitleCore.toSrt(cues);
        check(srt.contains("1\n00:00:00,000 --> 00:00:01,800\nสวัสดีทุกคน"), "SRT cue 1 valid");
        check(srt.contains("2\n00:00:02,000 --> 00:00:04,200\nทดสอบซับไตเติลออฟไลน์"), "SRT cue 2 valid");

        String vtt = SubtitleCore.toVtt(cues);
        check(vtt.startsWith("WEBVTT\n\n") && vtt.contains("00:00:02.000 --> 00:00:04.200"), "VTT valid");

        // 5. ASS export style & alignment
        String ass = SubtitleCore.toAss(cues, SubtitleStyle.KARAOKE_PILL, SubtitlePosition.TOP, 22);
        check(ass.contains("[Script Info]") && ass.contains("[V4+ Styles]") && ass.contains("[Events]"), "ASS sections valid");
        check(ass.contains(",8,48,48,120,1"), "ASS TOP alignment = 8");
        check(ass.contains("Dialogue: 0,0:00:00.00,0:00:01.80,Default,,0,0,0,,สวัสดีทุกคน"), "ASS dialogue valid");

        // 6. Plain script export
        check("สวัสดีทุกคน\nทดสอบซับไตเติลออฟไลน์".equals(SubtitleCore.toPlainText(cues)), "Plain text join valid");

        System.out.println("ALL " + passed + " TESTS PASSED");
    }
}
