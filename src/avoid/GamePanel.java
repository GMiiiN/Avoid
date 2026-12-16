package avoid;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Arrays;

// 화면 + 입력 + 시계 + 상대와 주고받기
public class GamePanel extends JPanel implements ActionListener, KeyListener {
    // ---- 화면·게임 루프 관련 변수 ----
    private Image background = new ImageIcon("src/images/background.jpg").getImage(); // 배경
    private Timer timer = new Timer(20, this);
    private Game game; // 게임 규칙
    private final MainPanel main;

    // ---- 서버와 주고받기 관련 변수 ----
    private static final int POS_SEND_INTERVAL = 3; // 3틱(60ms)마다 위치 전송
    private final NetClient net;
    private int tick;
    private int lastSentX = -1, lastSentHp = -1;
    private boolean resultSent; // 결과 전송여부 플래그.

    // ---- 키 입력 관련 변수 ----
    private boolean[] keys = new boolean[256]; //키보드 상태표

    // ---- 생성·시작·정지 관련 메서드 ----
    public GamePanel(Game game, MainPanel main, NetClient net) { // 그릴 대상
        this.game = game;
        this.main = main;
        this.net = net;
        setFocusable(true); // 패널 포커스
        setPreferredSize(new Dimension(Main.SCREEN_WIDTH, Main.SCREEN_HEIGHT));
        addKeyListener(this);
    }

    // 서버의 /start 시드로 시작 → 두 사람이 같은 장애물을 본다
    public void start(long seed) {
        game.reset(seed);
        Arrays.fill(keys, false);
        tick = 0;
        lastSentX = -1;
        lastSentHp = -1;
        resultSent = false;
        SoundManager.inGameBgm();
        timer.start();
    }

    public void stop() {
        timer.stop();
        SoundManager.stopGameBgm();
    }

    // ---- 게임 루프·그리기 관련 메서드 ----
    @Override
    public void actionPerformed(ActionEvent e) {
        boolean left  = keys[KeyEvent.VK_LEFT]  || keys[KeyEvent.VK_A];
        boolean right = keys[KeyEvent.VK_RIGHT]  || keys[KeyEvent.VK_D];
        game.update(left, right);
        if (game.isOver() && !resultSent){ // 게임이 끝났고, 아직 플래그를 안보냈으면
            net.send("/result lose dead " + game.getScore());
            System.out.println("result 전송완료"); //확인용
            resultSent = true; // 다음 틱부터는 조건이 false
        }
        sendState();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g); // 이전 그림 지우기
        g.drawImage(background, 0, 0, this); // 배경그리기
        game.gameDraw(g); // 플레이어, 장애물, 점수
    }

    // ---- 서버와 주고받기 관련 메서드 ----
    private void sendState() {
        tick++;
        int x = game.getPlayerX();
        if (tick % POS_SEND_INTERVAL == 0 && x != lastSentX) {
            net.send("/pos " + x);
            lastSentX = x;
        }
        int hp = game.getHp();
        if (hp != lastSentHp) {
            net.send("/hp " + hp);
            lastSentHp = hp;
        }
    }

    // 상대가 보낸 게임 메시지 (MainPanel이 Swing 스레드에서 넘겨줌)
    public void onMessage(String msg) {
        String[] p = msg.split(" ", 2);
        String arg = p.length > 1 ? p[1].trim() : "";
        try {
            switch (p[0]) {
                case "/pos":
                    game.setOpponentX(Integer.parseInt(arg));
                    break;
                case "/hp":
                    game.setOpponentHp(Integer.parseInt(arg));
                    break;
                case "/stop":
                    if(!resultSent){
                        timer.stop();
                        net.send("/result win " + game.getScore()); // 결과 전송
                        System.out.println("보냄: /result win");
                        resultSent = true;
                    }
                    break;
                case "/gameover":
                    timer.stop();
                    System.out.println("결과 = " + arg);
                    main.showLobby();
                    break;
                case "/emote":
                    game.showOppoEmote(Integer.parseInt(arg));
                    break;
                default:
            }
        } catch (NumberFormatException ignored) {
        }
        repaint();
    }

    // 1번 자리 = 하얀 캐릭터, 2번 자리 = 아이보리. 상대는 반대 캐릭터
    public void setMySlot(int slot) {
        game.setMySlot(slot);
    }

    public void onUsers(String msg) {
        String[] p = msg.split(" ", 2);
        if (p.length > 1) game.updateOpponentName(p[1].trim());
    }

    // ---- 키 입력 관련 메서드 ----
    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_H && keys[code]) return; // 길게 눌러도 한 번만 전환
        if (code < keys.length) // 어떤 키든 기록
            keys[code] = true;
        switch(code) { // 한 번만 할 동작
            case KeyEvent.VK_ESCAPE: // 대기실로
                int answer = JOptionPane.showConfirmDialog(
                        this,
                        "지금 나가면 기권입니다. 나갈까요?",
                        "게임 포기", //
                        JOptionPane.YES_NO_OPTION
                );
                Arrays.fill(keys, false); // 확인창이 키 떼는 신호를 가져가서 비움.

                if(answer == JOptionPane.YES_OPTION){
                    if(!resultSent){
                        net.send("/result lose quit " + game.getScore());
                        resultSent = true;
                    }
                    main.showLobby();
                }
                else {
                    requestFocusInWindow(); // 항복 안하면 다시 이 패널에 포커스.
                } break;
            case KeyEvent.VK_H:
                game.toggleHitbox();
                repaint();
                break;
            case KeyEvent.VK_1:
                if (game.showMyEmote(0)) net.send("/emote 0");
                break;
            case KeyEvent.VK_2:
                if (game.showMyEmote(1)) net.send("/emote 1");
                break;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (code < keys.length) keys[code] = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {

    }
}
