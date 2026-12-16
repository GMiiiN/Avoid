package avoid;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;

public class SoundManager {

    public enum Sfx {
        CLICK("click.wav"), READY("ready.wav"), HIT("hit.wav"); //효과음

        final String file;

        Sfx(String file) {
            this.file = file;
        }
    }

    private static final String DIR = "src/sounds/";

    private static boolean bgmOn = true;
    private static boolean sfxOn = true;
    private static Clip bgm;
    private static final Map<Sfx, Clip> sfx = new EnumMap<>(Sfx.class);
    private static Clip gameBgm;

    private SoundManager() {
    }

    private static Clip load(String file) {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new File(DIR + file))) {
            Clip c = AudioSystem.getClip();
            c.open(in);
            return c;
        } catch (Exception e) {
            System.out.println("[sound] " + file + " 재생 불가: " + e.getMessage());
            return null;
        }
    }

    // ---- BGM ----
    public static synchronized void startBgm() {
        if (!bgmOn) return;
        if (bgm == null) bgm = load("bgm.wav");
        if (bgm != null && !bgm.isRunning()) bgm.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public static synchronized void stopBgm() {
        if (bgm != null) bgm.stop();
    }

    public static synchronized boolean toggleBgm() {
        bgmOn = !bgmOn;
        if (bgmOn) startBgm();
        else stopBgm();
        return bgmOn;
    }

    public static synchronized void inGameBgm() {
        if (!bgmOn) return;
        if (gameBgm == null) gameBgm = load("gameBgm.wav");
        if (gameBgm != null && !gameBgm.isRunning()) {
            gameBgm.setFramePosition(0); // 판마다 브금 처음부터 틀기.
            gameBgm.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    public static synchronized void stopGameBgm() {
        if (gameBgm != null) gameBgm.stop();
    }


    public static synchronized boolean isBgmOn() {
        return bgmOn;
    }

    // ---- 효과음 ----
    public static synchronized void play(Sfx s) {
        if (!sfxOn) return;
        Clip c = sfx.computeIfAbsent(s, k -> load(k.file));
        if (c == null) return;
        c.stop();
        c.setFramePosition(0); // 연타해도 처음부터 다시
        c.start();
    }

    public static synchronized boolean toggleSfx() {
        sfxOn = !sfxOn;
        return sfxOn;
    }

    public static synchronized boolean isSfxOn() {
        return sfxOn;
    }

    public static synchronized void preload(){
        for(SoundManager.Sfx s : SoundManager.Sfx.values()) {
            sfx.computeIfAbsent(s, k -> load(k.file));
        }
        if (gameBgm == null) gameBgm = load("gameBgm.wav");
    }
}
