package com.samsbakery.main;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.File;

// ENCAPSULATION: Manages background music playback, looping, volume, and mute state
public class SoundManager {
    private Clip bgmClip;
    private boolean isMuted;

    public SoundManager() {
        this.isMuted = false;
    }

    public void playBackgroundMusic(String filePath) {
        try {
            File musicFile = new File(filePath);
            if (!musicFile.exists()) {
                System.err.println("Music file not found at: " + musicFile.getAbsolutePath());
                return;
            }

            if (bgmClip != null && bgmClip.isRunning()) {
                return; // Already playing
            }

            AudioInputStream rawStream = AudioSystem.getAudioInputStream(musicFile);
            AudioFormat baseFormat = rawStream.getFormat();

            // Convert 24-bit / 32-bit WAVs into standard 16-bit PCM so Java Clip always plays it
            AudioFormat pcmFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                baseFormat.getSampleRate(),
                16,
                baseFormat.getChannels(),
                baseFormat.getChannels() * 2,
                baseFormat.getSampleRate(),
                false
            );
            AudioInputStream decodedStream = AudioSystem.getAudioInputStream(pcmFormat, rawStream);

            bgmClip = AudioSystem.getClip();
            bgmClip.open(decodedStream);

            setVolume(-8.0f);

            if (!isMuted) {
                bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                bgmClip.start();
            }
        } catch (Exception e) {
            System.err.println("Could not play BGM (" + filePath + "): " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void setVolume(float decibels) {
        if (bgmClip != null && bgmClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gainControl = (FloatControl) bgmClip.getControl(FloatControl.Type.MASTER_GAIN);
            float clamped = Math.max(gainControl.getMinimum(), Math.min(gainControl.getMaximum(), decibels));
            gainControl.setValue(clamped);
        }
    }

    public void toggleMute() {
        if (bgmClip == null) return;

        isMuted = !isMuted;
        if (isMuted) {
            bgmClip.stop();
        } else {
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            bgmClip.start();
        }
    }

    public boolean isMuted() {
        return isMuted;
    }
}