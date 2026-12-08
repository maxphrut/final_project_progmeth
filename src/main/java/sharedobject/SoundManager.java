package sharedobject;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Plays the game's sound effects and background music.
 * <ul>
 *   <li>Effects are short clips; the same sound is not restarted more than once every
 *   {@link #MIN_GAP_SECONDS}, so ten Pokemon attacking together do not turn into noise.</li>
 *   <li>Music loops forever; switching to the track that is already playing does nothing,
 *   so the screen can ask for the right track every frame.</li>
 * </ul>
 * All sounds are made by tools/make_sounds.py. A track can be replaced by putting an MP3 with
 * the same name (bgm_normal.mp3 / bgm_boss.mp3) in /sounds.
 */
public final class SoundManager {

    public static final String MUSIC_NORMAL = "bgm_normal";
    public static final String MUSIC_BOSS = "bgm_boss";
    /** Shortest time between two plays of the same effect. */
    public static final double MIN_GAP_SECONDS = 0.07;
    private static final double EFFECT_VOLUME = 0.35;
    private static final double MUSIC_VOLUME = 0.3;

    private static final Map<String, Long> LAST_PLAYED = new HashMap<>();
    private static MediaPlayer music;
    private static String musicKey;
    private static boolean muted;

    private SoundManager() {
    }

    /** Plays effect key (a file /sounds/key.wav) unless it just played or the game is muted. */
    public static void play(String key) {
        if (key == null || muted) {
            return;
        }
        long now = System.nanoTime();
        Long last = LAST_PLAYED.get(key);
        if (last != null && (now - last) / 1e9 < MIN_GAP_SECONDS) {
            return;
        }
        AudioClip clip = ResourceLoader.getClip(key);
        if (clip != null) {
            LAST_PLAYED.put(key, now);
            clip.play(EFFECT_VOLUME);
        }
    }

    /** Loops music track key (keeps playing if it is already the current track). */
    public static void playMusic(String key) {
        if (key.equals(musicKey)) {
            return;
        }
        stopMusic();
        URL url = ResourceLoader.getMusicUrl(key);
        if (url == null) {
            return;
        }
        try {
            music = new MediaPlayer(new Media(url.toExternalForm()));
            music.setCycleCount(MediaPlayer.INDEFINITE);
            music.setVolume(MUSIC_VOLUME);
            music.setMute(muted);
            music.play();
            musicKey = key;
        } catch (RuntimeException e) {
            // No audio device or unsupported file: the game simply stays silent.
            music = null;
            musicKey = null;
        }
    }

    /** Pauses or continues the music (when the game is paused). */
    public static void setMusicPaused(boolean pausedNow) {
        if (music == null) {
            return;
        }
        if (pausedNow) {
            music.pause();
        } else {
            music.play();
        }
    }

    public static void stopMusic() {
        if (music != null) {
            music.stop();
            music.dispose();
        }
        music = null;
        musicKey = null;
    }

    /** Turns all sound on or off (key M). */
    public static void toggleMute() {
        muted = !muted;
        if (music != null) {
            music.setMute(muted);
        }
    }

    public static boolean isMuted() {
        return muted;
    }
}
