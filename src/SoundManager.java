import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;

/**
 * Safe javax.sound.sampled wrapper. Missing/corrupt audio never crashes the
 * game, never pops dialogs, and is logged once per filename.
 */
public class SoundManager {

    private static final String SOUND_DIR = "assets/sounds";

    private float musicVolume = 0.5f;
    private float sfxVolume = 0.7f;
    private Clip bgMusicClip;
    private String bgMusicName;
    private final Set<String> warnedFiles =
            Collections.synchronizedSet(new HashSet<String>());
    private final Map<Clip, String> activeSfxClips =
            Collections.synchronizedMap(new IdentityHashMap<Clip, String>());

    /** Starts a looping background track. Same track keeps playing (idempotent). */
    public void playMusic(String filename) {
        String requested = normalize(filename);
        if (requested.isEmpty()) {
            return;
        }
        if (bgMusicClip != null && bgMusicClip.isOpen() && requested.equals(bgMusicName)) {
            applyGain(bgMusicClip, musicVolume);
            if (!bgMusicClip.isRunning()) {
                try {
                    bgMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
                } catch (RuntimeException e) {
                    stopMusic();
                }
            }
            return;
        }
        File file = resolveFile(requested);
        if (file == null) {
            return;
        }
        stopMusic();
        Clip clip = createClip(file, musicVolume);
        if (clip == null) {
            return;
        }
        bgMusicClip = clip;
        bgMusicName = requested;
        try {
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (RuntimeException e) {
            stopMusic();
        }
    }

    /** Pauses background music without losing the current track/position. */
    public void pauseMusic() {
        Clip clip = bgMusicClip;
        if (clip == null) {
            return;
        }
        try {
            if (clip.isRunning()) {
                clip.stop();
            }
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
    }

    /** Resumes paused background music, or restarts the last track if needed. */
    public void resumeMusic() {
        if (bgMusicClip == null || !bgMusicClip.isOpen()) {
            if (bgMusicName != null && !bgMusicName.isEmpty()) {
                String name = bgMusicName;
                bgMusicName = null;
                playMusic(name);
            }
            return;
        }
        applyGain(bgMusicClip, musicVolume);
        if (!bgMusicClip.isRunning()) {
            try {
                bgMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (RuntimeException e) {
                stopMusic();
            }
        }
    }

    public void stopMusic() {
        Clip clip = bgMusicClip;
        bgMusicClip = null;
        bgMusicName = null;
        closeClip(clip);
    }

    /** Plays a one-shot SFX. The clip closes itself when playback stops. */
    public void playSfx(String filename) {
        String name = normalize(filename);
        File file = resolveFile(name);
        if (file == null) {
            return;
        }
        final Clip clip = createClip(file, sfxVolume);
        if (clip == null) {
            return;
        }
        activeSfxClips.put(clip, name);
        clip.addLineListener(new LineListener() {
            @Override
            public void update(LineEvent event) {
                if (event.getType() == LineEvent.Type.STOP
                        || event.getType() == LineEvent.Type.CLOSE) {
                    activeSfxClips.remove(clip);
                    closeClip(clip);
                }
            }
        });
        try {
            clip.start();
        } catch (RuntimeException e) {
            activeSfxClips.remove(clip);
            closeClip(clip);
        }
    }

    /** Stops and closes all active SFX clips. */
    public void stopAllSfx() {
        Clip[] clips;
        synchronized (activeSfxClips) {
            clips = activeSfxClips.keySet().toArray(new Clip[0]);
            activeSfxClips.clear();
        }
        for (Clip clip : clips) {
            closeClip(clip);
        }
    }

    /** Stops and closes active SFX clips matching the given filename. */
    public void stopSfx(String filename) {
        String target = normalize(filename);
        if (target.isEmpty()) {
            return;
        }
        Clip[] clips;
        synchronized (activeSfxClips) {
            java.util.ArrayList<Clip> matches = new java.util.ArrayList<Clip>();
            for (Map.Entry<Clip, String> entry : activeSfxClips.entrySet()) {
                if (target.equals(entry.getValue())) {
                    matches.add(entry.getKey());
                }
            }
            for (Clip clip : matches) {
                activeSfxClips.remove(clip);
            }
            clips = matches.toArray(new Clip[0]);
        }
        for (Clip clip : clips) {
            closeClip(clip);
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
        Clip[] clips;
        synchronized (activeSfxClips) {
            clips = activeSfxClips.keySet().toArray(new Clip[0]);
        }
        for (Clip clip : clips) {
            applyGain(clip, sfxVolume);
        }
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    private File resolveFile(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return null;
        }
        File file = new File(SOUND_DIR, filename);
        if (file.isFile()) {
            return file;
        }
        warnOnce(filename, "missing sound file: " + file.getPath());
        return null;
    }

    private Clip createClip(File file, float volume) {
        AudioInputStream stream = null;
        Clip clip = null;
        try {
            stream = openPlayableStream(file);
            clip = AudioSystem.getClip();
            clip.open(stream);
            applyGain(clip, volume);
            return clip;
        } catch (Exception | LinkageError e) {
            warnOnce(file.getName(), "could not load sound '" + file.getName() + "': " + e.getMessage());
            closeClip(clip);
            return null;
        } finally {
            closeStream(stream);
        }
    }

    private AudioInputStream openPlayableStream(File file) throws Exception {
        AudioInputStream source = AudioSystem.getAudioInputStream(file);
        AudioFormat format = source.getFormat();
        if (isDirectPcm(format)) {
            return source;
        }
        AudioFormat target = toPcm16(format);
        if (AudioSystem.isConversionSupported(target, format)) {
            AudioInputStream converted = AudioSystem.getAudioInputStream(target, source);
            // Keep source attached in case the conversion stream wraps it.
            return converted;
        }
        return source;
    }

    private static boolean isDirectPcm(AudioFormat format) {
        AudioFormat.Encoding encoding = format.getEncoding();
        int bits = format.getSampleSizeInBits();
        return (AudioFormat.Encoding.PCM_SIGNED.equals(encoding)
                || AudioFormat.Encoding.PCM_UNSIGNED.equals(encoding))
                && (bits == 8 || bits == 16);
    }

    private static AudioFormat toPcm16(AudioFormat source) {
        float sampleRate = source.getSampleRate();
        if (sampleRate <= 0f) {
            sampleRate = 44100f;
        }
        int channels = Math.max(1, source.getChannels());
        int frameSize = channels * 2;
        return new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, sampleRate, 16,
                channels, frameSize, sampleRate, false);
    }

    private void applyGain(Clip clip, float volume) {
        if (clip == null) {
            return;
        }
        float v = clampVolume(volume);
        applyMuteControl(clip, v <= 0.001f);
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        try {
            FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float min = control.getMinimum();
            float max = control.getMaximum();
            float decibels = v <= 0.001f
                    ? min
                    : 20f * (float) Math.log10(Math.max(v, 0.0001f));
            decibels = Math.max(min, Math.min(max, decibels));
            control.setValue(decibels);
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
    }

    private void applyMuteControl(Clip clip, boolean mute) {
        if (clip == null || !clip.isControlSupported(BooleanControl.Type.MUTE)) {
            return;
        }
        try {
            ((BooleanControl) clip.getControl(BooleanControl.Type.MUTE)).setValue(mute);
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
    }

    private void closeClip(Clip clip) {
        if (clip == null) {
            return;
        }
        try {
            if (clip.isRunning()) {
                clip.stop();
            }
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
        try {
            clip.close();
        } catch (RuntimeException ignored) {
            // Audio is optional.
        }
    }

    private void closeStream(AudioInputStream stream) {
        if (stream == null) {
            return;
        }
        try {
            stream.close();
        } catch (Exception ignored) {
            // Audio is optional.
        }
    }

    private void warnOnce(String filename, String message) {
        String key = normalize(filename);
        if (key.isEmpty()) {
            key = message;
        }
        if (warnedFiles.add(key)) {
            System.err.println("SoundManager: " + message);
        }
    }

    private static String normalize(String filename) {
        return filename == null ? "" : filename.trim();
    }

    public static float clampVolume(float value) {
        if (Float.isNaN(value)) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
