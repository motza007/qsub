# QSub v1.0.0 (1) — Release & QA Verification Report

- **Package ID:** `com.pmdeveloper.qsub` | **Version:** `1.0.0 (1)` | **targetSdk:** `36` | **minSdk:** `26` | **ABI:** `arm64-v8a`
- **Monetization:** Hybrid Freemium — `qsub_pro_lifetime` (`pro-lifetime`, fallback **฿79** / `$2.49`) + AdMob Rewarded (`ca-app-pub-9345246520898076~3987500281` / `ca-app-pub-9345246520898076/2839563436`) + Google UMP Consent.

## Verified Evidence
1. **Host Unit Tests (`HostSubtitleExporterTest.java`):** **27 / 27 PASS** (SRT/VTT/ASS formatting, negative timestamp clamping, Thai filler cleanup, non-overlapping proportional line splitting, plain text export).
2. **Release Build & Signing (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL in 1m 21s` (AGP `8.7.2`, R8 `minifyEnabled true` + `shrinkResources true`, NDK `SYMBOL_TABLE`).
   - `release_out/qsub-release.aab`: `32.23 MB` | `jarsigner -verify`: `jar verified.`
   - `release_out/qsub-release.apk`: `38.93 MB` | `zipalign -c -P 16 4`: **exit 0** (16 KB aligned) | `apksigner verify`: **exit 0**.
3. **Device Smoke Check (`220333QAG` / `adb-fae1903e-lAK3vV._adb-tls-connect._tcp`):**
   - `adb install -r release_out/qsub-release.apk`: **Success**
   - Launch via `monkey`: running PID `19393`, `0` FATAL crashes in `logcat`.
   - Note: Device screen was asleep/locked (`mWakefulness=Asleep`), so live unlocked screenshot inspection awaits device unlock.
