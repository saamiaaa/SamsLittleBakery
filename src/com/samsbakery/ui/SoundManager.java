package com.samsbakery.ui;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Random;

// ENCAPSULATION: Manages .wav sound effects (auto-generates cozy .wav files if custom ones aren't in assets/)
public class SoundManager {
    private static final String CLICK_WAV = "assets/sfx_click.wav";
    private static final String BAG_WAV = "assets/sfx_bag.wav";
    private static final String CASH_WAV = "assets/sfx_cash.wav";
    private static final String BUZZ_WAV = "assets/sfx_buzz.wav";

    private static boolean muted = false;

    public static void init() {
        ensureDefaultWavsExist();
    }

    public static void setMuted(boolean isMuted) {
        muted = isMuted;
    }

    public static boolean isMuted() {
        return muted;
    }

    public static void playClickSound() {
        playWav(CLICK_WAV, -5.0f);
    }

    public static void playBagSound() {
        playWav(BAG_WAV, -4.0f);
    }

    public static void playCashSound() {
        playWav(CASH_WAV, -3.0f);
    }

    public static void playBuzzSound() {
        playWav(BUZZ_WAV, -5.0f);
    }

    private static void playWav(String path, float gainDb) {
        if (muted) return;
        new Thread(() -> {
            try {
                File file = new File(path);
                if (!file.exists()) return;
                AudioInputStream ais = AudioSystem.getAudioInputStream(file);
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                    gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), gainDb)));
                }
                clip.start();
            } catch (Exception e) {
                System.err.println("Audio playback skipped for: " + path);
            }
        }).start();
    }

    private static void ensureDefaultWavsExist() {
        try {
            File clickFile = new File(CLICK_WAV);
            if (!clickFile.exists()) {
                writeWav(clickFile, generateWoodClick());
            }
            File bagFile = new File(BAG_WAV);
            if (!bagFile.exists()) {
                writeWav(bagFile, generatePaperBagRustle());
            }
            File cashFile = new File(CASH_WAV);
            if (!cashFile.exists()) {
                writeWav(cashFile, generateCashChime());
            }
            File buzzFile = new File(BUZZ_WAV);
            if (!buzzFile.exists()) {
                writeWav(buzzFile, generateSoftBuzz());
            }
        } catch (Exception e) {
            System.err.println("Could not initialize default .wav files: " + e.getMessage());
        }
    }

    private static void writeWav(File outFile, byte[] pcmData) throws Exception {
        AudioFormat format = new AudioFormat(44100f, 16, 1, true, false);
        try (ByteArrayInputStream bais = new ByteArrayInputStream(pcmData);
             AudioInputStream ais = new AudioInputStream(bais, format, pcmData.length / 2)) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, outFile);
        }
    }

    // Crisp cozy wooden tap / button click (0.045s)
    private static byte[] generateWoodClick() {
        int sampleRate = 44100;
        int samples = (int) (sampleRate * 0.045);
        byte[] data = new byte[samples * 2];

        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double env = Math.exp(-t * 95.0);
            double pitch = 520.0 + 360.0 * Math.exp(-t * 140.0);
            double wave = Math.sin(2 * Math.PI * pitch * t)
                        + 0.4 * Math.sin(2 * Math.PI * (pitch * 1.8) * t);
            short val = (short) (wave * env * 14000);
            data[i * 2] = (byte) (val & 0xff);
            data[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return data;
    }

    // Soft paper-bag crinkle + gentle pop (0.14s)
    private static byte[] generatePaperBagRustle() {
        int sampleRate = 44100;
        int samples = (int) (sampleRate * 0.14);
        byte[] data = new byte[samples * 2];
        Random rand = new Random(42);
        double lastNoise = 0;

        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double env = Math.sin(Math.PI * (i / (double) samples));
            double white = rand.nextDouble() * 2.0 - 1.0;
            lastNoise = 0.65 * lastNoise + 0.35 * white;
            double pop = Math.sin(2 * Math.PI * (240 + 480 * t) * t) * 0.35;
            short val = (short) ((lastNoise * 0.65 + pop) * env * 18000);
            data[i * 2] = (byte) (val & 0xff);
            data[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return data;
    }

    // Bright two-note cash register / coin chime: B5 -> E6 (0.34s)
    private static byte[] generateCashChime() {
        int sampleRate = 44100;
        int samples = (int) (sampleRate * 0.34);
        byte[] data = new byte[samples * 2];

        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double freq = (t < 0.10) ? 987.77 : 1318.51;
            double localT = (t < 0.10) ? t : (t - 0.10);
            double env = Math.exp(-localT * 11.0);
            double tone = Math.sin(2 * Math.PI * freq * t)
                        + 0.35 * Math.sin(2 * Math.PI * (freq * 2.0) * t);
            short val = (short) (tone * env * 14000);
            data[i * 2] = (byte) (val & 0xff);
            data[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return data;
    }

    // Gentle low double-buzz for wrong order or VIP timeout (0.28s)
    private static byte[] generateSoftBuzz() {
        int sampleRate = 44100;
        int samples = (int) (sampleRate * 0.28);
        byte[] data = new byte[samples * 2];

        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            boolean gap = (t > 0.12 && t < 0.15);
            double env = gap ? 0.0 : Math.sin(Math.PI * ((t % 0.14) / 0.14));
            double wave = Math.sin(2 * Math.PI * 155.0 * t)
                        + 0.4 * Math.sin(2 * Math.PI * 232.0 * t);
            short val = (short) (wave * env * 12000);
            data[i * 2] = (byte) (val & 0xff);
            data[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return data;
    }
}