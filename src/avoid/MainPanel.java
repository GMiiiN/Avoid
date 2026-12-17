package avoid;

import javax.swing.*;
import java.awt.*;

// 화면 전환 담당: 서버 접속 → 대기실 → 인게임 → 결과 화면을 교체

public class MainPanel extends JPanel {

    private static final String CONNECT = "connect", LOBBY = "lobby", GAME = "game", RESULT = "result";

    private final CardLayout cards = new CardLayout();
    private final NetClient net = new NetClient();
    private final ConnectPanel connectPanel;
    private final LobbyPanel lobbyPanel;
    private final GamePanel gamePanel;
    private final ResultPanel resultPanel;
    private String current = CONNECT;
    private int mySlot = 1;
    private final String[] names = new String[2]; // 자리별 이름 (결과 화면용, /users에서 갱신)

    public MainPanel() {
        setLayout(cards);
        setPreferredSize(new Dimension(Main.SCREEN_WIDTH, Main.SCREEN_HEIGHT));

        connectPanel = new ConnectPanel(this, net);
        lobbyPanel = new LobbyPanel(this, net);
        gamePanel = new GamePanel(new Game(), this, net);
        resultPanel = new ResultPanel(this, net);
        add(connectPanel, CONNECT);
        add(lobbyPanel, LOBBY);
        add(gamePanel, GAME);
        add(resultPanel, RESULT);
        SoundManager.preload();
        net.setListener(this::route);
        showConnect();
    }

    // 서버 메시지 분배
    private void route(String msg) {
        String cmd = msg.split(" ", 2)[0];
        switch (cmd) {
            case "/you": { // "/you 자리번호 이름" → 1번 하얀 캐릭터, 2번 아이보리
                String[] args = msg.split(" ", 3);
                int slot = Integer.parseInt(args[1]);
                mySlot = slot;
                lobbyPanel.setMySlot(slot, args.length > 2 ? args[2] : "");
                gamePanel.setMySlot(slot);
                break;
            }
            case "/users":
                rememberNames(msg);
                gamePanel.onUsers(msg); // 게임 화면도 상대 이름을 알게 함.
                lobbyPanel.onMessage(msg);
                break;
            case "/chat":
            case "/sys":
            case "/sticker":
                lobbyPanel.onMessage(msg);
                break;
            case "/gameover": // 승패가 정해짐 → 결과 화면 (기권한 사람도 같은 화면)
                showResult(msg.split(" ", 2).length > 1 ? msg.split(" ", 2)[1] : "");
                break;
            case "/vote":
            case "/voteresult":
            case "/scores":
                resultPanel.onMessage(msg);
                break;
            case NetClient.DISCONNECTED:
            case "/full":
                gamePanel.stop();
                showConnect();
                connectPanel.onMessage(msg);
                break;
            default:
                if (GAME.equals(current)) gamePanel.onMessage(msg);
                else lobbyPanel.onMessage(msg);
        }
    }

    public void showConnect() {
        current = CONNECT;
        SoundManager.stopBgm(); // 접속 화면은 소리 없음
        cards.show(this, CONNECT);
        connectPanel.focus();
    }

    public void showLobby() {
        gamePanel.stop();
        current = LOBBY;
        SoundManager.playBgm(SoundManager.Bgm.LOBBY);
        cards.show(this, LOBBY);
        lobbyPanel.enter();
    }

    public void showResult(String gameoverArg) {
        gamePanel.stop();
        current = RESULT;
        resultPanel.show(gameoverArg, mySlot, names);
        boolean lose = resultPanel.getResultTitle().equals("패배");
        SoundManager.playBgm(lose ? SoundManager.Bgm.LOSE : SoundManager.Bgm.WIN); // 무승부는 승리 브금
        cards.show(this, RESULT);
    }

    // "/users 시은:1,지민:0" → names = {시은, 지민}
    private void rememberNames(String msg) {
        String[] p = msg.split(" ", 2);
        String[] u = p.length > 1 ? p[1].split(",", -1) : new String[0];
        for (int i = 0; i < 2; i++) {
            String s = i < u.length ? u[i].trim() : "-";
            if (!s.isEmpty() && !s.equals("-")) names[i] = s.split(":")[0];
        }
    }

    public void showGame(long seed) {
        current = GAME;
        SoundManager.playBgm(SoundManager.Bgm.GAME); // 판마다 처음부터
        cards.show(this, GAME);
        gamePanel.start(seed);
        gamePanel.requestFocusInWindow(); // 안 하면 키 입력이 안 먹힘
    }

    // 대기실 나가기
    public void exitRoom() {
        net.send("/exit");
        net.close();
        lobbyPanel.clearChat();
        showConnect();
    }

    public void shutdown() {
        SoundManager.stopBgm();
        net.send("/exit");
        net.close();
    }
}
