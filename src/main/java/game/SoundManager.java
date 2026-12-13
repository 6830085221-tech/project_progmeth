package game;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * Loads and plays classpath WAV sound effects for game events.
 */
public final class SoundManager {
    private static final Map<String, byte[]> SOUND_CACHE = new ConcurrentHashMap<>();
    private static volatile boolean muted = false;

    private SoundManager() {
    }

    /**
     * Returns whether sound playback is currently muted.
     *
     * @return {@code true} if muted, {@code false} otherwise
     */
    public static boolean isMuted() {
        return muted;
    }

    /**
     * Sets the mute state for all sound effects.
     *
     * @param isMuted {@code true} to mute, {@code false} to unmute
     */
    public static void setMuted(boolean isMuted) {
        muted = isMuted;
    }

    /**
     * Toggles the mute state and returns the new state.
     *
     * @return the updated mute state
     */
    public static boolean toggleMute() {
        muted = !muted;
        return muted;
    }

    /**
     * Plays a named WAV sound effect from {@code /sounds/<name>.wav}.
     * Fails gracefully if audio hardware is unavailable (such as in headless tests).
     *
     * @param name sound asset name without extension
     */
    public static void play(String name) {
        if (muted) {
            return;
        }
        byte[] audioBytes = loadBytes(name);
        if (audioBytes == null) {
            return;
        }
        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(
                    new ByteArrayInputStream(audioBytes));
            Clip clip = AudioSystem.getClip();
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.open(stream);
            clip.start();
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException
                | IllegalArgumentException ex) {
            // Audio output may be unavailable in headless CI/test environments.
            muted = true;
        }
    }

    private static byte[] loadBytes(String name) {
        return SOUND_CACHE.computeIfAbsent(name, key -> {
            try (InputStream in = SoundManager.class.getResourceAsStream("/sounds/" + key + ".wav")) {
                if (in == null) {
                    return null;
                }
                return in.readAllBytes();
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to load sound: " + key, ex);
            }
        });
    }
}
