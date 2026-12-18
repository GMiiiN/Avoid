package avoid;

import avoid.Ui.PillButton;
import avoid.Ui.RoundPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

// 결과 화면
public class ResultPanel extends JPanel {

    private final MainPanel main;
    private final NetClient net;
    private final Image background = new ImageIcon("src/images/background.jpg").getImage();

    private final JLabel lblTitle = new JLabel(); // 승리!/패배/무승부 배너 이미지
    private final ImageIcon winBanner = new ImageIcon("src/images/result-win.png");
    private final ImageIcon loseBanner = new ImageIcon("src/images/result-lose.png");
    private final ImageIcon drawBanner = new ImageIcon("src/images/result-draw.png");
    private String resultTitle = ""; // 배너가 뜻하는 글 ("승리!", "패배", "무승부")
    private final Image winArt = new ImageIcon("src/images/result-win-art.jpg").getImage();   // 승리(무승부) 그림
    private final Image loseArt = new ImageIcon("src/images/result-lose-art.jpg").getImage(); // 패배 그림
    private final ArtView art = new ArtView();
    private final JLabel lblAsk = Ui.label("한 판 더 할까요?", Font.BOLD, 17f, Ui.INK);
    private final JLabel lblStatus = Ui.label(" ", Font.PLAIN, 14f, Ui.MUTED);
    private final PillButton btnAgain = new PillButton("다시 하기", PillButton.Style.FILL);
    private final PillButton btnLobby = new PillButton("대기실로", PillButton.Style.OUTLINE);
    private final ResultCard[] cards = {
            new ResultCard(1, CharacterType.CHIIKAWA, Ui.BLUE_SOFT, Ui.BLUE_LINE),
            new ResultCard(2, CharacterType.USAGI, Ui.IVORY_SOFT, Ui.IVORY_LINE)
    };

    private int mySlot;
    private boolean voted;
    private boolean opponentLeft;   // 상대가 대기실로 갔거나 나감 → 다시 하기 불가
    private String otherName = "";

    public ResultPanel(MainPanel main, NetClient net) {
        this.main = main;
        this.net = net;
        setLayout(null);

        RoundPanel card = new RoundPanel(new Color(255, 255, 255, 240), 32, true);
        card.setBounds(140, 34, 800, 672);
        add(card);

        lblTitle.setHorizontalAlignment(SwingConstants.CENTER);
        lblTitle.setBounds(0, -10, 800, 150);
        card.add(lblTitle); // 배너가 그림 위에 겹쳐 보이도록 그림보다 먼저 추가

        art.setBounds(110, 146, 580, 304);
        card.add(art);

        cards[0].setBounds(110, 462, 285, 64);
        cards[1].setBounds(405, 462, 285, 64);
        card.add(cards[0]);
        card.add(cards[1]);

        JComponent line = Ui.divider();
        line.setBounds(60, 540, 680, 1);
        card.add(line);
        lblAsk.setHorizontalAlignment(SwingConstants.CENTER);
        lblAsk.setBounds(0, 548, 800, 28);
        card.add(lblAsk);
        btnAgain.setBounds(150, 580, 240, 52);
        btnLobby.setBounds(410, 580, 240, 52);
        card.add(btnAgain);
        card.add(btnLobby);
        lblStatus.setHorizontalAlignment(SwingConstants.CENTER);
        lblStatus.setBounds(0, 636, 800, 26);
        card.add(lblStatus);

        btnAgain.addActionListener(e -> vote("again"));
        btnLobby.addActionListener(e -> vote("lobby"));
    }

    private void vote(String choice) {
        if (voted && !choice.equals("lobby")) return;
        voted = true;
        SoundManager.play(choice.equals("again") ? SoundManager.Sfx.READY : SoundManager.Sfx.CLICK);
        net.send("/vote " + choice);
        btnAgain.setEnabled(false);
        btnLobby.setEnabled(false);
        if (choice.equals("again")) {
            btnAgain.setText("다시 하기 선택!");
            btnLobby.setEnabled(true); // 기다리다가 대기실로 갈 수도 있게
            lblStatus.setText(otherScore() < 0 ? otherName + "님이 끝나길 기다리는 중..." : "상대의 선택을 기다리는 중...");
        }
    }

    // "/gameover 이긴자리 이유 1번점수 2번점수" 를 받아 화면 채우기
    public void show(String arg, int mySlot, String[] names) {
        this.mySlot = mySlot;
        voted = false;
        String[] p = arg.trim().split(" ");
        int winner = parse(p, 0, 0);
        String reason = p.length > 1 ? p[1] : "";
        int[] scores = {parse(p, 2, -1), parse(p, 3, -1)};
        opponentLeft = reason.equals("left");

        int opp = mySlot == 1 ? 2 : 1;
        String other = name(names, opp);
        otherName = other;
        if (winner == 0) {
            setTitle("무승부", drawBanner);
            art.show(winArt);
        } else if (winner == mySlot) {
            setTitle("승리!", winBanner);
            art.show(winArt);
        } else {
            setTitle("패배", loseBanner);
            art.show(loseArt);
        }
        for (int i = 0; i < 2; i++) {
            int slot = i + 1;
            String state = winner == 0 ? "DRAW" : winner == slot ? "WIN" : "LOSE";
            cards[i].set(name(names, slot), slot == mySlot, state, scores[i]);
        }

        btnAgain.setText("다시 하기");
        btnAgain.setEnabled(!opponentLeft);
        btnLobby.setEnabled(true);
        if (opponentLeft) lblStatus.setText("상대가 나가서 다시 할 수 없어요");
        else if (scores[opp - 1] < 0) lblStatus.setText(other + "님이 아직 버티는 중...");
        else lblStatus.setText(other + "님: 고민 중...");
    }

    private int otherScore() {
        return (int) cards[mySlot == 1 ? 1 : 0].score;
    }

    public void onMessage(String msg) {
        String[] p = msg.trim().split(" ");
        switch (p[0]) {
            case "/vote": { // "/vote 자리 선택" → 상대가 고른 것 보여주기
                if (p.length < 3 || parse(p, 1, 0) == mySlot) break;
                if (p[2].equals("again")) {
                    lblStatus.setText(voted ? "둘 다 다시 하기! 곧 시작해요" : "상대가 다시 하기를 골랐어요");
                } else if (p[2].equals("lobby")) { // 상대만 대기실로 감 → 나는 남아 있고 다시 하기만 막음
                    opponentLeft = true;
                    btnAgain.setText("다시 하기");
                    btnAgain.setEnabled(false);
                    btnLobby.setEnabled(true);
                    voted = false;
                    lblStatus.setText("상대가 대기실로 갔어요");
                }
                break;
            }
            case "/scores": { // "/scores 1번점수 2번점수" → 살아남은 사람까지 끝나서 최종 버틴 시간
                for (int i = 0; i < 2; i++) {
                    ResultCard c = cards[i];
                    c.set(c.name, c.me, c.state, parse(p, i + 1, -1));
                }
                if (!opponentLeft && !voted) lblStatus.setText(otherName + "님: 고민 중...");
                else if (!opponentLeft) lblStatus.setText("상대의 선택을 기다리는 중...");
                break;
            }
            case "/voteresult": // lobby → 둘 다 대기실, again → 곧 /start가 와서 새 판
                if (p.length > 1 && p[1].equals("lobby")) main.showLobby();
                else lblStatus.setText("새 판을 시작해요!");
                break;
            default:
        }
    }

    private void setTitle(String text, ImageIcon banner) {
        resultTitle = text;
        lblTitle.setIcon(banner);
        lblTitle.getAccessibleContext().setAccessibleName(text);
    }

    public String getResultTitle() {
        return resultTitle;
    }

    private static int parse(String[] p, int i, int def) {
        try {
            return Integer.parseInt(p[i]);
        } catch (Exception e) {
            return def;
        }
    }

    private static String name(String[] names, int slot) {
        String n = names[slot - 1];
        return n == null || n.isEmpty() ? slot + "P" : n;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        g.setColor(new Color(255, 255, 255, 170));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    // 승리/패배 그림
    private static class ArtView extends JComponent {
        private Image img;

        void show(Image img) {
            this.img = img;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            if (img == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            Ui.smooth(g);
            int w = getWidth(), h = getHeight();
            int iw = img.getWidth(this), ih = img.getHeight(this);
            if (iw <= 0 || ih <= 0) { g.dispose(); return; }
            double scale = Math.max(w / (double) iw, h / (double) ih); // 빈틈 없이 채우기
            int dw = (int) Math.round(iw * scale), dh = (int) Math.round(ih * scale);
            g.setClip(new RoundRectangle2D.Float(0, 0, w, h, 28, 28));
            g.drawImage(img, (w - dw) / 2, (h - dh) / 2, dw, dh, this);
            g.setClip(null);
            g.setColor(Ui.LINE);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(new RoundRectangle2D.Float(0.75f, 0.75f, w - 1.5f, h - 1.5f, 28, 28));
            g.dispose();
        }
    }

    // 플레이어 한 명의 결과 줄
    private static class ResultCard extends JComponent {
        private final int slot;
        private final CharacterType type;
        private final Color soft, line;
        private String name = "";
        private boolean me;
        private String state = "DRAW";
        private int score = -1;

        ResultCard(int slot, CharacterType type, Color soft, Color line) {
            this.slot = slot;
            this.type = type;
            this.soft = soft;
            this.line = line;
        }

        void set(String name, boolean me, String state, int score) {
            this.name = name;
            this.me = me;
            this.state = state;
            this.score = score;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.smooth(g);
            int w = getWidth(), h = getHeight();
            boolean win = state.equals("WIN"), lose = state.equals("LOSE");
            RoundRectangle2D box = new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 22, 22);
            g.setColor(soft);
            g.fill(box);
            g.setColor(win ? Ui.PINK : line);
            g.setStroke(new BasicStroke(win ? 2.5f : 1.5f));
            g.draw(box);

            int d = h - 16;
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Float(10, 8, d, d));
            Image face = type.emotes[lose ? 1 : 0]; // 0 웃음, 1 울음
            g.drawImage(face, 14, 12, d - 8, d - 8, this);

            int tx = 10 + d + 12;
            g.setColor(Ui.INK);
            g.setFont(Ui.font(Font.BOLD, 16f));
            g.drawString(name, tx, 28);
            if (me) {
                int nw = g.getFontMetrics().stringWidth(name);
                g.setFont(Ui.font(Font.BOLD, 13f));
                g.setColor(Ui.PINK_DARK);
                g.drawString("(나)", tx + nw + 6, 28);
            }
            g.setColor(Ui.MUTED);
            g.setFont(Ui.font(Font.PLAIN, 13f));
            g.drawString(score < 0 ? "버틴 시간  -" : String.format("버틴 시간  %.1f초", score / (double) Game.TICKS_PER_SECOND), tx, 49);

            String tag = win ? "WIN" : lose ? "LOSE" : "DRAW";
            int pw = Ui.pillWidth(g, tag, 14f);
            Ui.pill(g, w - 14 - pw, (h - 30) / 2, tag,
                    win ? Ui.PINK : lose ? Ui.SOFT_GRAY : Ui.IVORY_SOFT,
                    win ? Color.WHITE : lose ? Ui.MUTED : Ui.IVORY_DARK, 14f);
            g.dispose();
        }
    }
}
