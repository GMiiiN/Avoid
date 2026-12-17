package avoid;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;

// 소리는 전부 여기서: 파일 불러오기, BGM 바꾸기, 효과음, ON/OFF
// 다른 클래스는 "지금 이 소리" 만 부른다 → playBgm(Bgm.LOBBY), play(Sfx.CLICK)
// 파일은 src/sounds 의 WAV (javax.sound는 mp3를 못 읽음). 같은 이름의 WAV로 바꾸면 소리가 바뀐다.
public class SoundManager {

    // ---- 배경음: 화면마다 하나 ----
    public enum Bgm {
        LOBBY("bgm.wav", false),     // 대기실: 이어서 재생 (게임 다녀와도 처음부터 다시 안 함)
        GAME("gameBgm.wav", true),   // 인게임: 판마다 처음부터
        WIN("winBgm.wav", true),     // 결과 화면 승리
        LOSE("loseBgm.wav", true);   // 결과 화면 패배

        final String file;
        final boolean fromStart;

        Bgm(String file, boolean fromStart) {
            this.file = file;
            this.fromStart = fromStart;
        }
    }

    // ---- 효과음 ----
    public enum Sfx {
        CLICK("click.wav"), READY("ready.wav"), HIT("hit.wav");

        final String file;

        Sfx(String file) {
            this.file = file;
        }
    }

    private static final String DIR = "src/sounds/";

    private static boolean bgmOn = true;
    private static boolean sfxOn = true;
    private static Bgm current;                                         // 지금 화면의 BGM (없으면 null)
    private static final Map<Bgm, Clip> bgms = new EnumMap<>(Bgm.class); // 한 번 불러온 BGM
    private static final Map<Sfx, Clip> sfx = new EnumMap<>(Sfx.class);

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
    // 화면이 바뀔 때 이것만 부르면 됨: 다른 BGM은 끄고 b만 반복 재생 (BGM OFF면 기억만 해 둠)
    public static synchronized void playBgm(Bgm b) {
        if (current != b) {
            stopClips();
            current = b;
            Clip c = clip(b);
            if (c != null && b.fromStart) c.setFramePosition(0);
        }
        if (bgmOn) {
            Clip c = clip(b);
            if (c != null && !c.isRunning()) c.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    // BGM 전부 끄기 (접속 화면, 프로그램 종료)
    public static synchronized void stopBgm() {
        stopClips();
        current = null;
    }

    public static synchronized boolean toggleBgm() {
        bgmOn = !bgmOn;
        if (!bgmOn) stopClips();
        else if (current != null) playBgm(current); // 다시 켜면 지금 화면의 BGM
        return bgmOn;
    }

    public static synchronized boolean isBgmOn() {
        return bgmOn;
    }

    // 지금 b가 실제로 재생 중인지 (테스트·확인용)
    public static synchronized boolean isPlaying(Bgm b) {
        Clip c = bgms.get(b);
        return c != null && c.isRunning();
    }

    private static Clip clip(Bgm b) {
        return bgms.computeIfAbsent(b, k -> load(k.file));
    }

    private static void stopClips() {
        for (Clip c : bgms.values()) if (c != null) c.stop();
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

    // 시작할 때 미리 불러두기: 효과음 전부 + 게임 BGM (게임 시작 순간 끊김 방지)
    public static synchronized void preload() {
        for (Sfx s : Sfx.values()) sfx.computeIfAbsent(s, k -> load(k.file));
        clip(Bgm.GAME);
    }
}
