package avoid.server;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Random;

public class GameServer {

    public static final int DEFAULT_PORT = 30000;
    private static final int MAX_PLAYERS = 2;

    private final UserService[] slots = new UserService[MAX_PLAYERS]; // 0 = 1번 자리, 1 = 2번 자리
    private final Random random = new Random();

    private boolean playing = false;
    private int winner = -1;                                  // 이긴 자리 (-1 = 아직 모름, 먼저 진 사람이 생기면 정해짐)
    private String winReason = "";                            // 진 사람이 진 이유 (dead / quit / left)
    private final String[] results = new String[MAX_PLAYERS]; // 자리별 /result 내용
    private final String[] votes = new String[MAX_PLAYERS];   // 자리별 투표 ("again" / "lobby")
    static final int STICKER_COUNT = 6;                       // 대기실 채팅 이모트 개수

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        new GameServer().run(port);
    }

    public void run(int port) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            log("Game Server Running.. port " + port);
            while (true) { // AcceptServer
                Socket s = serverSocket.accept(); // 접속 대기
                s.setTcpNoDelay(true); // 서버가 이 클라이언트에게 보내는 메시지를 모으지 않음.
                log("새로운 접속 " + s.getRemoteSocketAddress());
                new UserService(s).start(); // 사용자별 스레드
            }
        }
    }

    private static void log(String msg) {
        System.out.println("[server] " + msg);
    }

    // 방(2인) 상태 관리

    private synchronized boolean login(UserService u) {
        for (int i = 0; i < MAX_PLAYERS; i++) {
            if (slots[i] == null) { // 비어 있는 앞자리부터
                slots[i] = u;
                u.slot = i + 1;
                u.WriteOne("/you " + u.slot + " " + u.name);
                WriteAll("/sys [" + u.name + "]님이 입장 하였습니다.");
                WriteUsers();
                log(u.name + " 입장 (" + u.slot + "번 자리). 현재 참가자 수 " + count());
                return true;
            }
        }
        return false;
    }

    private synchronized void logout(UserService u) {
        if (u.slot == 0 || slots[u.slot - 1] != u) return;
        int i = u.slot - 1, o = 1 - i;
        slots[i] = null;
        u.ready = false;
        UserService other = slots[o];
        if (playing && results[i] == null) { // 플레이 중에 나감 → 나간 사람 패배
            results[i] = "lose left -1";
            if (winner == -1) {
                winner = o + 1;
                winReason = "left";
            }
            if (other != null && results[o] == null) { // 남은 사람은 혼자 남았으니 바로 결과 화면
                results[o] = "win -1";
                other.WriteOne(gameoverMsg());
            }
            finishIfDone();
        }
        if (other != null && results[i] != null) other.WriteOne("/vote " + (i + 1) + " lobby"); // 다시 하기 불가 표시
        votes[i] = "lobby";
        WriteAll("/sys [" + u.name + "]님이 퇴장 하였습니다.");
        WriteUsers();
        log(u.name + " 퇴장. 현재 참가자 수 " + count());
    }

    private synchronized void ready(UserService u) {
        if (u.ready) return;
        u.ready = true;
        WriteAll("/sys [" + u.name + "] 준비 완료");
        WriteUsers();
        if (count() == MAX_PLAYERS && slots[0].ready && slots[1].ready) {
            startRound();
        }
    }

    // 새 판 시작: 준비·결과·투표를 비우고 같은 시드를 둘에게 보냄
    private synchronized void startRound() {
        slots[0].ready = false;
        slots[1].ready = false;
        results[0] = results[1] = null;
        votes[0] = votes[1] = null;
        winner = -1;
        winReason = "";
        playing = true;
        long seed = random.nextLong(); // 두 사람이 같은 장애물을 보도록 같은 시드 전달
        WriteAll("/start " + seed);
        WriteUsers();
        log("게임 시작 seed=" + seed);
    }

    // ---- 승패 판정 ----
    private synchronized void result(UserService u, String arg) {
        int i = u.slot - 1, o = 1 - i;
        if (!playing || results[i] != null) return;
        String[] p = arg.trim().split(" ");
        if (p.length < 2 || !(p[0].equals("win") || p[0].equals("lose"))) return;
        results[i] = arg.trim();
        if (winner == -1) { // 이번 판에서 처음 끝난 사람
            boolean lose = p[0].equals("lose");
            winner = lose ? o + 1 : i + 1;
            winReason = lose ? p[1] : "dead";
            log(u.name + (lose ? " 탈락 (" + winReason + ")" : " 승리") + ", 점수 " + score(results[i]));
        }
        u.WriteOne(gameoverMsg());
        if ("lobby".equals(votes[o]) || slots[o] == null) u.WriteOne("/vote " + (o + 1) + " lobby"); // 상대는 이미 떠남
        finishIfDone();
    }

    private String gameoverMsg() {
        return "/gameover " + winner + " " + winReason + " " + score(results[0]) + " " + score(results[1]);
    }

    // 둘 다 끝났으면 판 종료: 최종 점수를 둘에게
    private synchronized void finishIfDone() {
        if (!playing) return;
        for (int k = 0; k < MAX_PLAYERS; k++) if (slots[k] != null && results[k] == null) return; // 아직 플레이 중
        playing = false;
        WriteAll("/scores " + score(results[0]) + " " + score(results[1]));
        log("게임 끝: " + winner + "번 승리 (" + winReason + ") " + score(results[0]) + " / " + score(results[1]));
    }

    // "lose dead 123" 이나 "win 456" 에서 마지막 숫자(점수)
    private static int score(String r) {
        if (r == null) return -1;
        String[] p = r.trim().split(" ");
        try {
            return Integer.parseInt(p[p.length - 1]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---- 결과 화면 투표 ----
    private synchronized void vote(UserService u, String choice) {
        int i = u.slot - 1, o = 1 - i;
        if (results[i] == null || "lobby".equals(votes[i])) return; // 아직 플레이 중이거나 이미 나감
        if (!(choice.equals("again") || choice.equals("lobby"))) return;
        votes[i] = choice;
        WriteAll("/vote " + u.slot + " " + choice); // 상대 투표 결과 보여주기용
        if (choice.equals("lobby")) {
            u.WriteOne("/voteresult lobby");
            WriteOthers(u, "/sys [" + u.name + "]님이 대기실로 돌아갔어요.");
            return;
        }
        if (!playing && slots[o] != null && "again".equals(votes[o])) {
            WriteAll("/voteresult again");
            startRound();
        }
    }

    private synchronized int count() {
        int n = 0;
        for (UserService u : slots) if (u != null) n++;
        return n;
    }

    // 둘 다에게
    private synchronized void WriteAll(String msg) {
        for (UserService u : slots) if (u != null) u.WriteOne(msg);
    }

    // 상대에게만
    private synchronized void WriteOthers(UserService from, String msg) {
        for (UserService u : slots) if (u != null && u != from) u.WriteOne(msg);
    }

    // 대기실 자리 표시용: "/users 시은:1,-"
    private synchronized void WriteUsers() {
        StringBuilder sb = new StringBuilder("/users ");
        for (int i = 0; i < MAX_PLAYERS; i++) {
            if (i > 0) sb.append(',');
            UserService u = slots[i];
            sb.append(u == null ? "-" : u.name + ":" + (u.ready ? 1 : 0));
        }
        WriteAll(sb.toString());
    }

    // ---- 클라이언트 1명당 1개 스레드 ----
    class UserService extends Thread {
        private final Socket socket;
        private DataInputStream dis;
        private DataOutputStream dos;
        private String name = "";
        private int slot = 0; // 1 또는 2, 0 = 아직 자리 없음
        private boolean ready = false;

        UserService(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                dis = new DataInputStream(socket.getInputStream());
                dos = new DataOutputStream(socket.getOutputStream());

                // 첫 메시지는 "/login 이름"
                String[] args = dis.readUTF().trim().split(" ", 2);
                if (!args[0].equals("/login") || args.length < 2) return;
                name = args[1].trim().replaceAll("[ ,:]", "_");

                if (!login(this)) {
                    WriteOne("/full");
                    return;
                }
                WriteOne("/sys " + name + "님 환영합니다. 두 명 모두 준비를 누르면 시작합니다.");

                while (true) {
                    String msg = dis.readUTF().trim();
                    args = msg.split(" ", 2); // 명령어와 내용 분리
                    String arg = args.length > 1 ? args[1] : "";
                    switch (args[0]) {
                        case "/chat":
                            if (!arg.isEmpty()) WriteAll("/chat " + name + " " + arg);
                            break;
                        case "/ready":
                            ready(this);
                            break;
                        case "/result":
                            result(this, arg);
                            break;
                        case "/vote":
                            vote(this, arg.trim());
                            break;
                        case "/sticker": // 대기실 채팅 이모트: 번호만 받아 이름을 붙여 둘 다에게
                            try {
                                int k = Integer.parseInt(arg.trim());
                                if (k >= 0 && k < STICKER_COUNT) WriteAll("/sticker " + name + " " + k);
                            } catch (NumberFormatException ignored) { }
                            break;
                        case "/emote":
                        case "/pos":
                        case "/hp":
                            WriteOthers(this, args[0] + " " + arg); // 상대에게만 그대로 전달
                            break;
                        case "/exit":
                            return;
                        default:
                            WriteOne("/sys 알 수 없는 명령: " + args[0]);
                    }
                }
            } catch (IOException e) {
                // 연결 끊김
            } finally {
                logout(this);
                try { socket.close(); } catch (IOException ignored) { }
            }
        }

        void WriteOne(String msg) {
            try {
                synchronized (this) {
                    dos.writeUTF(msg);
                    dos.flush();
                }
            } catch (IOException e) {
                try { socket.close(); } catch (IOException ignored) { } // 수신 쪽 예외로 정리됨
            }
        }
    }
}
