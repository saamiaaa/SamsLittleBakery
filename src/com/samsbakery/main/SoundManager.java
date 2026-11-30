package com.samsbakery.main;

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
                System.err.println("Music file not found: " + filePath);
                return;
            }

            AudioInputStream audioStream = AudioSystem.getAudioInputStream(musicFile);
            bgmClip = AudioSystem.getClip();
            bgmClip.open(audioStream);

            // Set a gentle, cozy volume (-8.0 decibels)
            setVolume(-8.0f);

            // Loop continuously
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            bgmClip.start();
        } catch (Exception e) {
            System.err.println("Could not play audio. Make sure the file is a standard 16-bit WAV.");
            e.printStackTrace();
        }
    }

    public void setVolume(float decibels) {
        if (bgmClip != null && bgmClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gainControl = (FloatControl) bgmClip.getControl(FloatControl.Type.MASTER_GAIN);
            gainControl.setValue(decibels);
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