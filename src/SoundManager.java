import java.io.File;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;

/**
 * Safe wrapper around javax.sound.sampled.
 * assets/sounds currently contains no .wav files, so every call is a silent
 * no-op until the .wav files are added. No dialogs, no uncaught exceptions.
 */
public class SoundManager {

    private static final String SOUND_DIR = "assets/sounds";

    private float musicVolume = 0.5f;
    private float sfxVolume = 0.7f;
    private Clip bgMusicClip;

    /** Starts the given .wav as a continuously looping background track. */
    public void playMusic(String filename) {
        File file = resolveFile(filename);
        if (file == null) {
            return;
        }
        stopMusic();
        Clip clip = createClip(file, musicVolume);
        if (clip == null) {
            return;
        }
        bgMusicClip = clip;
        try {
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (RuntimeException e) {
            stopMusic();
        }
    }

    public void stopMusic() {
        Clip clip = bgMusicClip;
        bgMusicClip = null;
        if (clip == null) {
            return;
        }
        try {
            clip.stop();
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
        try {
            clip.close();
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
    }

    /** Plays a one-shot sound effect; the clip closes itself when it finishes. */
    public void playSfx(String filename) {
        File file = resolveFile(filename);
        if (file == null) {
            return;
        }
        final Clip clip = createClip(file, sfxVolume);
        if (clip == null) {
            return;
        }
        clip.addLineListener(new LineListener() {
            @Override
            public void update(LineEvent event) {
                if (event.getType() == LineEvent.Type.STOP) {
                    try {
                        event.getLine().close();
                    } catch (RuntimeException ignored) {
                        // Audio is optional.
                    }
                }
            }
        });
        try {
            clip.start();
        } catch (RuntimeException e) {
            try {
                clip.close();
            } catch (RuntimeException ignored) {
                // Audio is optional.
            }
        }
    }

    public void setMusicVolume(float v) {
        musicVolume = clampVolume(v);
        if (bgMusicClip != null) {
            applyGain(bgMusicClip, musicVolume);
        }
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public void setSfxVolume(float v) {
        sfxVolume = clampVolume(v);
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    private File resolveFile(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return null;
        }
        File file = new File(SOUND_DIR, filename);
        return file.isFile() ? file : null;
    }

    private Clip createClip(File file, float volume) {
        AudioInputStream stream = null;
        Clip clip = null;
        try {
            stream = AudioSystem.getAudioInputStream(file);
            clip = AudioSystem.getClip();
            clip.open(stream);
            applyGain(clip, volume);
            return clip;
        } catch (Exception | LinkageError e) {
            if (clip != null) {
                try {
                    clip.close();
                } catch (RuntimeException ignored) {
                    // Audio is optional.
                }
            }
            return null;
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (Exception ignored) {
                    // Audio is optional.
                }
            }
        }
    }

    private void applyGain(Clip clip, float volume) {
        float v = clampVolume(volume);
        applyMuteControl(clip, v <= 0.001f);
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        try {
            FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float decibels = v <= 0.001f
                    ? control.getMinimum()
                    : 20f * (float) Math.log10(Math.max(v, 0.0001f));
            decibels = Math.max(control.getMinimum(), Math.min(control.getMaximum(), decibels));
            control.setValue(decibels);
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
    }

    private void applyMuteControl(Clip clip, boolean mute) {
        if (!clip.isControlSupported(BooleanControl.Type.MUTE)) {
            return;
        }
        try {
            ((BooleanControl) clip.getControl(BooleanControl.Type.MUTE)).setValue(mute);
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
    }

    private static float clampVolume(float value) {
        if (Float.isNaN(value)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
