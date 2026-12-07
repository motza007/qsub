package com.pmdeveloper.qsub;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 1-Tap In-App Bilingual Localization Engine (EN / TH) with automatic Thai/Global system default.
 */
public final class AppLang {
    private static final String PREFS = "qsub_lang_prefs";
    private static final String KEY_LANG = "app_lang_code";
    private static final Map<String, String> TH = new HashMap<>();

    static {
        // Header & status
        TH.put("PRO", "PRO");
        TH.put("AI Ready", "AI พร้อม");
        TH.put("Setup AI", "ตั้งค่า AI");
        TH.put("Menu", "เมนู");

        // Primary Hero & Actions
        TH.put("Tap Pick Video or Audio to start offline captions", "แตะเลือกวิดีโอหรือเสียงเพื่อสร้างซับไตเติลออฟไลน์");
        TH.put("Pick Video / Audio", "เลือกวิดีโอ / เสียง");
        TH.put("Auto Subtitle", "สร้างซับอัตโนมัติ");
        TH.put("Re-Generate", "สร้างซับใหม่");
        TH.put("Decoding audio track...", "กำลังถอดเสียงจากวิดีโอ...");
        TH.put("Downloading OpenThai2.1 AI Engine...", "กำลังดาวน์โหลดโมเดล OpenThai2.1...");
        TH.put("Generating offline subtitles...", "กำลังสร้างซับไตเติลออฟไลน์...");
        TH.put("Done! Generated %d subtitle cues", "เสร็จแล้ว! สร้างซับไตเติล %d บรรทัด");
        TH.put("No speech detected in clip", "ไม่พบเสียงพูดในคลิปนี้");
        TH.put("Failed: %s", "ไม่สำเร็จ: %s");

        // Segmented Tabs
        TH.put("Cues", "คิวซับ");
        TH.put("Style", "สไตล์ซับ");
        TH.put("Export", "ส่งออก");

        // Cues tab & Editor Modal
        TH.put("No cues yet. Pick a video/audio and tap Auto Subtitle.", "ยังไม่มีซับไตเติล — เลือกคลิปแล้วกดสร้างซับอัตโนมัติ");
        TH.put("Edit Subtitle Cue", "แก้ไขข้อความ & เวลาซับ");
        TH.put("Caption text", "ข้อความซับไตเติล");
        TH.put("Start:", "เริ่ม:");
        TH.put("End:", "จบ:");
        TH.put("Split", "แบ่งครึ่ง");
        TH.put("Merge Next", "รวมบรรทัดถัดไป");
        TH.put("Delete", "ลบ");
        TH.put("Cancel", "ยกเลิก");
        TH.put("Save", "บันทึก");
        TH.put("Add Cue", "เพิ่มบรรทัด");

        // Style tab
        TH.put("Subtitle Style Preset", "สไตล์ซับไตเติล");
        TH.put("Position", "ตำแหน่งบนจอ");
        TH.put("Size", "ขนาดตัวอักษร");
        TH.put("Small", "เล็ก");
        TH.put("Medium", "กลาง");
        TH.put("Large", "ใหญ่");
        TH.put("Max Chars / Cue", "ความยาวต่อบรรทัด");
        TH.put("22 (Reels)", "22 (Reels)");
        TH.put("34 (Balanced)", "34 (สมดุล)");
        TH.put("52 (Wide)", "52 (เต็มจอ)");
        TH.put("Clean Fillers (uh / um / เอ่อ)", "ตัดคำติดปากอัตโนมัติ (เอ่อ / อ่า)");

        // Export tab
        TH.put("Save .SRT (Downloads)", "บันทึก .SRT (Downloads)");
        TH.put("Save .ASS (Styled)", "บันทึก .ASS (พร้อมสไตล์)");
        TH.put("Save .VTT (Web / YouTube)", "บันทึก .VTT (Web / YouTube)");
        TH.put("Share .SRT to CapCut / Apps", "แชร์ .SRT ไป CapCut / แอปอื่น");
        TH.put("Save Styled Frame PNG", "บันทึกภาพเฟรมพร้อมซับ PNG");
        TH.put("Copy Full Script", "คัดลอกสคริปต์ทั้งหมด");
        TH.put("Saved Projects", "โปรเจกต์ที่บันทึกไว้");
        TH.put("Saved to Downloads/QSub/%s", "บันทึกแล้วที่ Downloads/QSub/%s");
        TH.put("Copied full script to clipboard", "คัดลอกข้อความทั้งหมดแล้ว");
        TH.put("No saved projects yet", "ยังไม่มีโปรเจกต์ที่บันทึกไว้");

        // Hamburger Menu & Monetization
        TH.put("App Menu & AI Settings", "เมนูและการตั้งค่า AI");
        TH.put("Language: EN / TH (Switch)", "ภาษา: ไทย / English (สลับ)");
        TH.put("Theme: Switch Light / Dark", "ธีม: สลับโหมดสว่าง / มืด");
        TH.put("Offline AI Engine (%s)", "สถานะ AI ออฟไลน์ (%s)");
        TH.put("Ready (~128 MB)", "พร้อมใช้งาน (~128 MB)");
        TH.put("Download Required (~128 MB)", "ต้องดาวน์โหลดโมเดล (~128 MB)");
        TH.put("Download Offline AI Engine", "ดาวน์โหลดโมเดล AI ออฟไลน์");
        TH.put("OpenThai2.1 AI downloaded & ready!", "ดาวน์โหลดโมเดล OpenThai2.1 สำเร็จ!");
        TH.put("Pro Unlocked (Lifetime)", "ปลดล็อก Pro ตลอดชีพแล้ว");
        TH.put("Free: %d left today", "ฟรี: เหลืออีก %d คลิปวันนี้");
        TH.put("Watch Ad for +2 Free Credits", "ดูโฆษณารับฟรี +2 คลิป");
        TH.put("+2 Free Credits added! (%d left today)", "ได้รับสิทธิ์ฟรี +2 คลิปแล้ว! (เหลือ %d คลิปวันนี้)");
        TH.put("Ad loading... please try again in a moment", "กำลังโหลดโฆษณา กรุณาลองอีกครั้งในสักครู่");
        TH.put("Upgrade to QSub Pro (%s Lifetime)", "อัปเกรดเป็น QSub Pro (%s ตลอดชีพ)");
        TH.put("Restore Purchase", "กู้คืนการซื้อ (Restore)");
        TH.put("Privacy Policy (100% On-Device)", "นโยบายความเป็นส่วนตัว");
        TH.put("Daily free limit reached — Watch an Ad (+2) or unlock QSub Pro (%s)", "ครบโควตาฟรีวันนี้แล้ว — ดูโฆษณารับฟรี (+2) หรือปลดล็อก QSub Pro (%s)");
        TH.put("QSub Pro unlocked!", "ปลดล็อก QSub Pro เรียบร้อยแล้ว!");
        TH.put("Checking Play Store...", "กำลังเชื่อมต่อ Google Play Store...");
        TH.put("Play Store unavailable offline — check connection to buy or restore", "เชื่อมต่อ Play Store ไม่ได้ในขณะนี้ กรุณาตรวจสอบอินเทอร์เน็ต");
        TH.put("Pro license restored!", "กู้คืนสิทธิ์ Pro เรียบร้อยแล้ว!");
        TH.put("No previous purchase found for this Google account", "ไม่พบประวัติการซื้อในบัญชี Google นี้");
        TH.put("Upgrade to QSub Pro", "อัปเกรดเป็น QSub Pro");
        TH.put("Unlimited offline AI subtitles for TikTok, Reels & YouTube + full ASS/SRT/VTT & styled PNG exports for a one-time %s purchase.", "สร้างซับไตเติล AI ออฟไลน์ไม่จำกัดสำหรับ TikTok, Reels & YouTube พร้อมส่งออก ASS/SRT/VTT และภาพ PNG จ่ายครั้งเดียว %s ใช้ได้ตลอดชีพ");
        TH.put("Unlock Pro (%s)", "ปลดล็อก Pro (%s)");
        TH.put("Watch Ad (+2 Free)", "ดูโฆษณา (+2 คลิป)");
    }

    private AppLang() {}

    public static boolean isThai(Context ctx) {
        if (ctx == null) return false;
        SharedPreferences sp = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String saved = sp.getString(KEY_LANG, "");
        if ("th".equals(saved)) return true;
        if ("en".equals(saved)) return false;
        Locale loc = ctx.getResources().getConfiguration().getLocales().get(0);
        return loc != null && "th".equalsIgnoreCase(loc.getLanguage());
    }

    public static void toggleLanguage(Context ctx) {
        if (ctx == null) return;
        boolean nextThai = !isThai(ctx);
        ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_LANG, nextThai ? "th" : "en").apply();
    }

    public static String t(Context ctx, String en) {
        if (!isThai(ctx)) return en;
        String th = TH.get(en);
        return th != null ? th : en;
    }

    public static String tf(Context ctx, String enFmt, Object... args) {
        return String.format(isThai(ctx) ? new Locale("th", "TH") : Locale.US, t(ctx, enFmt), args);
    }
}
