package com.pmdeveloper.qsub;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

/**
 * Constant-memory streaming WAV inspector, pause-split scanner, and slice reader
 * for 16 kHz mono float[-1..1] chunks.
 */
public final class WavReader {
    public static final class WavInfo {
        public final int sampleRate;
        public final int channels;
        public final long dataOffset;
        public final long totalFrames;
        public final int durationSec;

        public WavInfo(int sampleRate, int channels, long dataOffset, long totalFrames, int durationSec) {
            this.sampleRate = sampleRate;
            this.channels = channels;
            this.dataOffset = dataOffset;
            this.totalFrames = totalFrames;
            this.durationSec = durationSec;
        }
    }

    private WavReader() {}

    /** Inspects WAV header (<= 4 KB read) without loading audio payload into memory. */
    public static WavInfo inspectWav(File wav) throws Exception {
        long fileLen = wav.length();
        if (fileLen < 44) return new WavInfo(16000, 1, 44, 0, 0);
        int hdrLen = (int) Math.min(4096L, fileLen);
        byte[] hdr = new byte[hdrLen];
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.readFully(hdr);
        }
        int channels = (hdr[22] & 0xFF) | ((hdr[23] & 0xFF) << 8);
        int sr = (hdr[24] & 0xFF) | ((hdr[25] & 0xFF) << 8) | ((hdr[26] & 0xFF) << 16) | ((hdr[27] & 0xFF) << 24);
        if (channels < 1) channels = 1;
        if (sr < 8000) sr = 16000;

        long dataOffset = 44;
        long dataBytes = Math.max(0L, fileLen - 44L);
        for (int i = 12; i < hdrLen - 8; ) {
            int sz = (hdr[i + 4] & 0xFF) | ((hdr[i + 5] & 0xFF) << 8) | ((hdr[i + 6] & 0xFF) << 16) | ((hdr[i + 7] & 0xFF) << 24);
            if (hdr[i] == 'd' && hdr[i + 1] == 'a' && hdr[i + 2] == 't' && hdr[i + 3] == 'a') {
                dataOffset = i + 8L;
                long avail = Math.max(0L, fileLen - dataOffset);
                dataBytes = (sz > 0 && sz <= avail) ? sz : avail;
                break;
            }
            if (sz < 0) break;
            i += 8 + sz + (sz & 1);
        }
        int frameBytes = 2 * channels;
        long totalFrames = dataBytes / frameBytes;
        int durSec = Math.max(0, (int) (totalFrames / sr));
        return new WavInfo(sr, channels, dataOffset, totalFrames, durSec);
    }

    /**
     * Streams WAV in 64 KB buffers to compute 200ms RMS blocks and find quiet pause cut frames
     * every <= maxChunkSec, returning [0, cut1, cut2, ..., totalFrames].
     */
    public static List<Long> scanPauseSplitPoints(File wav, WavInfo info, int maxChunkSec) throws Exception {
        List<Long> cuts = new ArrayList<>();
        cuts.add(0L);
        long maxFrames = (long) maxChunkSec * info.sampleRate;
        if (info.totalFrames <= maxFrames) {
            cuts.add(info.totalFrames);
            return cuts;
        }

        int blockFrames = Math.max(1, info.sampleRate / 5);
        int nBlocks = (int) ((info.totalFrames + blockFrames - 1) / blockFrames);
        float[] blockRms = new float[nBlocks];

        int frameBytes = 2 * info.channels;
        byte[] buf = new byte[(65536 / frameBytes) * frameBytes];
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(info.dataOffset);
            long remBytes = info.totalFrames * frameBytes;
            int curBlock = 0;
            double blockSq = 0.0;
            long blockCount = 0;

            while (remBytes > 0) {
                int toRead = (int) Math.min(buf.length, remBytes);
                int n = raf.read(buf, 0, toRead);
                if (n <= 0) break;
                int usable = n - (n % frameBytes);
                for (int off = 0; off < usable; off += frameBytes) {
                    float mono = 0f;
                    for (int c = 0; c < info.channels; c++) {
                        short s = (short) ((buf[off + c * 2] & 0xFF) | (buf[off + c * 2 + 1] << 8));
                        mono += s / 32768.0f;
                    }
                    mono /= info.channels;
                    blockSq += mono * mono;
                    blockCount++;
                    if (blockCount == blockFrames && curBlock < nBlocks) {
                        blockRms[curBlock++] = (float) Math.sqrt(blockSq / blockCount);
                        blockSq = 0.0;
                        blockCount = 0;
                    }
                }
                remBytes -= n;
            }
            if (blockCount > 0 && curBlock < nBlocks) {
                blockRms[curBlock] = (float) Math.sqrt(blockSq / blockCount);
            }
        }

        int maxBlocks = Math.max(10, (int) (maxFrames / blockFrames));
        int minBlocks = Math.max(5, (int) (maxBlocks * 0.65));
        int posBlock = 0;
        while (nBlocks - posBlock > maxBlocks) {
            int lo = posBlock + minBlocks;
            int hi = Math.min(nBlocks - 1, posBlock + maxBlocks);
            int bestB = hi;
            float minRms = Float.MAX_VALUE;
            for (int b = lo; b <= hi; b++) {
                if (blockRms[b] < minRms) {
                    minRms = blockRms[b];
                    bestB = b;
                }
            }
            long cutFrame = Math.min(info.totalFrames, (long) bestB * blockFrames);
            cuts.add(cutFrame);
            posBlock = bestB;
        }
        cuts.add(info.totalFrames);
        return cuts;
    }

    /** Reads only [startFrame .. startFrame + frameCount) from disk and returns 16kHz mono float[-1..1]. */
    public static float[] readWavSliceAs16kMono(File wav, WavInfo info, long startFrame, long frameCount) throws Exception {
        if (frameCount <= 0 || startFrame >= info.totalFrames) return new float[0];
        long count = Math.min(frameCount, info.totalFrames - startFrame);
        int nFrames = (int) count;
        int frameBytes = 2 * info.channels;
        float[] mono = new float[nFrames];
        byte[] buf = new byte[(65536 / frameBytes) * frameBytes];

        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(info.dataOffset + startFrame * frameBytes);
            long remBytes = count * frameBytes;
            int outIdx = 0;
            while (remBytes > 0 && outIdx < nFrames) {
                int toRead = (int) Math.min(buf.length, remBytes);
                int n = raf.read(buf, 0, toRead);
                if (n <= 0) break;
                int usable = n - (n % frameBytes);
                for (int off = 0; off < usable && outIdx < nFrames; off += frameBytes) {
                    float sum = 0f;
                    for (int c = 0; c < info.channels; c++) {
                        short s = (short) ((buf[off + c * 2] & 0xFF) | (buf[off + c * 2 + 1] << 8));
                        sum += s / 32768.0f;
                    }
                    mono[outIdx++] = sum / info.channels;
                }
                remBytes -= n;
            }
        }

        if (info.sampleRate == 16000) return mono;
        int targetLen = Math.max(1, (int) Math.round(mono.length * (16000.0 / info.sampleRate)));
        float[] resampled = new float[targetLen];
        double ratio = (double) (mono.length - 1) / Math.max(1, targetLen - 1);
        for (int i = 0; i < targetLen; i++) {
            double srcPos = i * ratio;
            int i0 = (int) srcPos;
            int i1 = Math.min(mono.length - 1, i0 + 1);
            float frac = (float) (srcPos - i0);
            resampled[i] = mono[i0] * (1f - frac) + mono[i1] * frac;
        }
        return resampled;
    }
}
