# QSub — Product & Technical Specification (`docs/SPEC.md`)

- **App ID / Package:** `qsub` / `com.pmdeveloper.qsub`
- **Category:** Video Tools / Creator Productivity (`android`)
- **Min/Target SDK:** `26` / `36` (`compileSdk 34`, `arm64-v8a`, 16 KB page-aligned)
- **Monetization:** Hybrid Freemium — 3 free projects/day + AdMob Rewarded Video (`+2 credits`, `pub-9345246520898076` + UMP) + One-Time Lifetime Pro (`qsub_pro_lifetime`, `pro-lifetime`, fallback **฿79** / `$2.49` US).

## Core Architecture
1. **On-Device Media Decode (`AudioDecoder.java`):** Decodes `video/*` (MP4/MOV/MKV/WebM) and `audio/*` to 16 kHz 16-bit mono WAV via `MediaExtractor` + `MediaCodec` + `WavReader.java`.
2. **Offline AI Caption Engine (`OpenThaiSubEngine.java`):** Runs `SileroVadEngine` (bundled 2.2 MB) + `OpenThai2.1-ASR-Edge` (downloaded on-demand into `filesDir/asr_models/`) with creator-paced merging (`1s–4s`, max gap `0.4s`), proportional millisecond cue splitting (`<= maxCharsPerLine`), and optional Thai filler word removal.
3. **5-Style Live Video Preview (`MainActivity` + `SubCanvasViews`):** `VideoView` synced every 80ms with `StyledSubtitleOverlayView` supporting `TikTok Pop`, `Reels Glass`, `Neon Yellow`, `Minimal Cinema`, `Karaoke Pill`, `Bottom / Middle / Top` placement, and `S / M / L` font sizing.
4. **Pro Exports (`SubtitleExporter.java`):** Saves `.srt`, `.ass` (with styled colors/box/outline), `.vtt`, `.png` frame capture, and Shares `.srt`/script directly to CapCut/LINE/Edits via `SubShareProvider`.
