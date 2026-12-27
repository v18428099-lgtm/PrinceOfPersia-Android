package com.persia.clone;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Procedural retro PC-Speaker / AdLib style sound effects via AudioTrack.
 */
public class SoundManager {
    private static final int SAMPLE_RATE = 22050;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean muted = false;

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean isMuted() {
        return muted;
    }

    public void playJump() {
        playToneSequence(new int[]{220, 310, 420}, new int[]{40, 45, 50}, 0.18f);
    }

    public void playStep() {
        playNoiseBurst(25, 0.08f);
    }

    public void playSwordClang() {
        playToneSequence(new int[]{1400, 1100, 1750}, new int[]{35, 30, 55}, 0.22f);
    }

    public void playHit() {
        playNoiseBurst(70, 0.25f);
        playToneSequence(new int[]{180, 110}, new int[]{50, 70}, 0.22f);
    }

    public void playGate() {
        playToneSequence(new int[]{150, 190, 160}, new int[]{60, 60, 80}, 0.18f);
    }

    public void playLoose() {
        playNoiseBurst(90, 0.18f);
    }

    public void playPotion() {
        playToneSequence(new int[]{523, 659, 784, 1046}, new int[]{70, 70, 70, 140}, 0.22f);
    }

    public void playSwordPickup() {
        playToneSequence(new int[]{440, 554, 659, 880}, new int[]{75, 75, 75, 160}, 0.22f);
    }

    public void playLevelClear() {
        playToneSequence(new int[]{523, 659, 784, 659, 784, 1046}, new int[]{90, 90, 90, 70, 90, 260}, 0.25f);
    }

    public void playDeath() {
        playToneSequence(new int[]{300, 250, 200, 140, 95}, new int[]{110, 110, 120, 140, 240}, 0.26f);
    }

    private void playToneSequence(final int[] freqs, final int[] durationsMs, final float volume) {
        if (muted) return;
        executor.execute(() -> {
            try {
                int totalSamples = 0;
                for (int d : durationsMs) {
                    totalSamples += (SAMPLE_RATE * d) / 1000;
                }
                short[] pcm = new short[totalSamples];
                int offset = 0;
                for (int i = 0; i < freqs.length; i++) {
                    int len = (SAMPLE_RATE * durationsMs[i]) / 1000;
                    double period = (double) SAMPLE_RATE / freqs[i];
                    for (int s = 0; s < len; s++) {
                        // Retro square-ish wave with slight fade out
                        double env = 1.0 - (double) s / len;
                        double wave = Math.sin(2.0 * Math.PI * s / period) >= 0 ? 1.0 : -1.0;
                        pcm[offset + s] = (short) (wave * env * volume * Short.MAX_VALUE);
                    }
                    offset += len;
                }
                writePcm(pcm);
            } catch (Exception ignored) {
            }
        });
    }

    private void playNoiseBurst(final int durationMs, final float volume) {
        if (muted) return;
        executor.execute(() -> {
            try {
                int len = (SAMPLE_RATE * durationMs) / 1000;
                short[] pcm = new short[len];
                for (int s = 0; s < len; s++) {
                    double env = 1.0 - (double) s / len;
                    double noise = Math.random() * 2.0 - 1.0;
                    pcm[s] = (short) (noise * env * volume * Short.MAX_VALUE);
                }
                writePcm(pcm);
            } catch (Exception ignored) {
            }
        });
    }

    private void writePcm(short[] pcm) {
        int byteLen = pcm.length * 2;
        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setBufferSizeInBytes(Math.max(byteLen, 1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
        track.write(pcm, 0, pcm.length);
        track.play();
        try {
            Thread.sleep((pcm.length * 1000L) / SAMPLE_RATE + 25);
        } catch (InterruptedException ignored) {
        }
        track.release();
    }

    public void release() {
        executor.shutdownNow();
    }
}
