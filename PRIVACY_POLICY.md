# Privacy Policy — QSub: AI Auto Subtitle

**Last Updated:** December 7, 2026  
**Developer:** PM.Developer  
**Package ID:** `com.pmdeveloper.qsub`  
**Website:** `https://motza007.github.io`  
**Contact:** `pm.androids@gmail.com`

## 1. 100% On-Device Video & Speech-to-Subtitle Processing
QSub generates Thai and English subtitles locally on your Android device using ONNX Runtime (`OpenThai2.1-ASR-Edge` + `Silero VAD v5`).
- Videos, audio tracks, generated subtitles (`.srt`, `.vtt`, `.ass`), and styled caption frame PNGs are **never uploaded** to PM.Developer servers or external cloud AI APIs.
- Internet access is used solely when you opt to download the open-weight OpenThai2.1-ASR-Edge ONNX files from Hugging Face (`iapp/OpenThai2.1-ASR-Edge-20261205`) into your app's private storage, to verify Google Play Billing purchases, and to load Google AdMob rewarded ads with User Messaging Platform (UMP) consent.

## 2. Permissions & Storage Access
- **SAF Document Picker & MediaStore:** Used only when you pick a video/audio file to caption or save `.srt`/`.vtt`/`.ass`/PNG outputs to `Downloads/QSub`. QSub never requests broad storage permissions (`READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`, or `READ_EXTERNAL_STORAGE`).

## 3. Advertising & In-App Purchases
- **Google AdMob (`AD_ID`):** Optional rewarded video ads let free users earn bonus daily caption credits, subject to Google UMP privacy consent.
- **Google Play Billing:** Optional one-time lifetime Pro upgrade (`qsub_pro_lifetime`) is processed securely by Google Play Billing.

## 4. Open-Weight Attribution
Powered by OpenThai2.1-ASR-Edge (iApp Technology, OpenThai Community License 1.0) and Silero VAD v5.
