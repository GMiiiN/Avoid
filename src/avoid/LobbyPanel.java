package avoid;

import avoid.Ui.PillButton;
import avoid.Ui.RoundPanel;
import avoid.Ui.RoundTextField;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// 대기실: 위쪽 제목 바(BGM·효과음 ON/OFF), 왼쪽 채팅 카드, 오른쪽 플레이어 카드 2개 + 준비/나가기
// 창 크기(1080x740)가 고정이라 위치를 직접 지정(null 레이아웃)
public class LobbyPanel extends JPanel {

    private final MainPanel main;
    private final NetClient net;
    private final Image background = new ImageIcon("src/images/background.jpg").getImage();

    private final ChatView chat = new ChatView();
    private final JScrollPane chatScroll = new JScrollPane(chat);
    private final RoundTextField txtInput = new RoundTextField("메시지를 입력하세요");
    private final PillButton btnSend = new PillButton("", PillButton.Style.ROUND);
    private final StickerButton btnSticker = new StickerButton(CharacterType.sticker(0), 34); // 이모트 고르기
    private final JPopupMenu stickerPopup = new JPopupMenu();
    private final PillButton btnReady = new PillButton("준비하기", PillButton.Style.FILL);
    private final PillButton btnExit = new PillButton("나가기", PillButton.Style.OUTLINE);
    private final PillButton btnBgm = new PillButton("BGM ON", PillButton.Style.TOGGLE);
    private final PillButton btnSfx = new PillButton("효과음 ON", PillButton.Style.TOGGLE);
    private final JLabel lblCount = Ui.label("참가자 0 / 2", Font.BOLD, 16f, Ui.MUTED);
    private final PlayerCard[] cards = {
            new PlayerCard(1, CharacterType.CHIIKAWA.lobbyImage(), Ui.BLUE_SOFT, Ui.BLUE_LINE, Ui.PINK_DARK),
            new PlayerCard(2, CharacterType.USAGI.lobbyImage(), Ui.IVORY_SOFT, Ui.IVORY_LINE, Ui.IVORY_DARK)
    };

    private int mySlot = 0;
    private String myName = "";

    public LobbyPanel(MainPanel main, NetClient net) {
        this.main = main;
        this.net = net;
        setLayout(null);
        add(buildHeader());
        add(buildChat());
        add(buildRoom());

        btnSend.addActionListener(e -> sendChat());
        btnSticker.addActionListener(e -> { // 입력칸 위로 이모트 고르는 창 띄우기
            SoundManager.play(SoundManager.Sfx.CLICK);
            stickerPopup.show(btnSticker, 0, -stickerPopup.getPreferredSize().height - 8);
        });
        txtInput.addActionListener(e -> sendChat());
        btnReady.addActionListener(e -> {
            SoundManager.play(SoundManager.Sfx.READY);
            net.send("/ready");
            btnReady.setEnabled(false);
            btnReady.setText("준비 완료!");
            txtInput.requestFocusInWindow();
        });
        btnExit.addActionListener(e -> {
            SoundManager.play(SoundManager.Sfx.CLICK);
            main.exitRoom();
        });
        btnBgm.addActionListener(e -> {
            boolean on = SoundManager.toggleBgm();
            btnBgm.setOn(on);
            btnBgm.setText(on ? "BGM ON" : "BGM OFF");
            SoundManager.play(SoundManager.Sfx.CLICK);
        });
        btnSfx.addActionListener(e -> {
            boolean on = SoundManager.toggleSfx();
            btnSfx.setOn(on);
            btnSfx.setText(on ? "효과음 ON" : "효과음 OFF");
            SoundManager.play(SoundManager.Sfx.CLICK); // 켤 때만 소리 남
        });
    }

    // 위쪽 제목 바
    private JPanel buildHeader() {
        RoundPanel p = new RoundPanel(new Color(255, 255, 255, 235), 32, false);
        p.setBounds(24, 20, 1032, 64);
        JLabel title = Ui.label("치이카와의 장애물 피하기", Font.BOLD, 24f, Ui.INK);
        title.setBounds(28, 12, 300, 40);
        p.add(title);
        JComponent tag = new JComponent() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Ui.smooth(g);
                Ui.pill(g, 0, 0, "대기실", Ui.PINK_SOFT, Ui.PINK_DARK, 14f);
                g.dispose();
            }
        };
        tag.setBounds(316, 17, 80, 30);
        p.add(tag);
        btnSfx.setBounds(1032 - 24 - 104, 15, 104, 34);
        btnBgm.setBounds(1032 - 24 - 104 - 10 - 96, 15, 96, 34);
        lblCount.setHorizontalAlignment(SwingConstants.RIGHT);
        lblCount.setBounds(btnBgm.getX() - 24 - 140, 12, 140, 40);
        p.add(btnBgm);
        p.add(btnSfx);
        p.add(lblCount);
        btnBgm.setOn(SoundManager.isBgmOn());
        btnSfx.setOn(SoundManager.isSfxOn());
        return p;
    }

    // 왼쪽 채팅 카드
    private JPanel buildChat() {
        RoundPanel p = new RoundPanel(new Color(255, 255, 255, 240), 28, true);
        p.setBounds(24, 104, 470, 616);
        JLabel t = Ui.label("채팅", Font.BOLD, 17f, Ui.INK);
        t.setBounds(24, 18, 200, 28);
        p.add(t);
        JComponent line = Ui.divider();
        line.setBounds(20, 54, 430, 1);
        p.add(line);

        chatScroll.setBounds(8, 62, 454, 470);
        chatScroll.setBorder(BorderFactory.createEmptyBorder());
        chatScroll.setOpaque(false);
        chatScroll.getViewport().setOpaque(false);
        chatScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        chatScroll.getVerticalScrollBar().setUnitIncrement(16);
        chatScroll.getVerticalScrollBar().setUI(new Ui.ThinScrollBarUI()); // 얇은 분홍 스크롤바
        chatScroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        chatScroll.getVerticalScrollBar().setOpaque(false);
        p.add(chatScroll);

        btnSticker.setBounds(20, 542, 48, 48);
        txtInput.setBounds(76, 542, 306, 48);
        btnSend.setBounds(398, 542, 48, 48);
        p.add(btnSticker);
        p.add(txtInput);
        p.add(btnSend);
        buildStickerPopup();
        return p;
    }

    // 오른쪽 플레이어 카드
    private JPanel buildRoom() {
        RoundPanel p = new RoundPanel(new Color(255, 255, 255, 240), 28, true);
        p.setBounds(518, 104, 538, 616);
        JLabel t = Ui.label("플레이어", Font.BOLD, 17f, Ui.INK);
        t.setBounds(24, 18, 200, 28);
        p.add(t);
        JComponent line = Ui.divider();
        line.setBounds(20, 54, 498, 1);
        p.add(line);

        cards[0].setBounds(24, 84, 220, 330);
        cards[1].setBounds(294, 84, 220, 330);
        JComponent vs = new JComponent() { // 두 카드 사이 VS
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Ui.smooth(g);
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Float(2, 2, 52, 52));
                g.setColor(Ui.PINK);
                g.setStroke(new BasicStroke(2.5f));
                g.draw(new Ellipse2D.Float(2, 2, 52, 52));
                g.setFont(Ui.font(Font.BOLD, 18f));
                g.setColor(Ui.PINK_DARK);
                Ui.centerText(g, "VS", 28, 35);
                g.dispose();
            }
        };
        vs.setBounds(241, 221, 56, 56);
        p.add(vs); // 카드보다 먼저 추가해야 위에 그려짐
        p.add(cards[0]);
        p.add(cards[1]);

        btnReady.setBounds(24, 442, 490, 60);
        btnExit.setBounds(24, 516, 490, 50);
        p.add(btnReady);
        p.add(btnExit);
        return p;
    }

    // 배경: 게임 배경 그림 위에 흰색을 반투명하게 덮음
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        g.setColor(new Color(255, 255, 255, 170));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    // 이모트 고르는 작은 창 (누르면 "/sticker 번호" 전송)
    private void buildStickerPopup() {
        JPanel grid = new JPanel(new GridLayout(2, 3, 8, 8)); // 6개를 3개씩 두 줄로
        grid.setBackground(Color.WHITE);
        grid.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        for (int k = 0; k < CharacterType.STICKER_COUNT; k++) {
            int n = k;
            StickerButton b = new StickerButton(CharacterType.sticker(k), 64);
            b.setPreferredSize(new Dimension(76, 76));
            b.addActionListener(e -> {
                stickerPopup.setVisible(false);
                net.send("/sticker " + n);
                SoundManager.play(SoundManager.Sfx.CLICK);
                txtInput.requestFocusInWindow();
            });
            grid.add(b);
        }
        stickerPopup.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        stickerPopup.add(grid);
    }

    // 동그란 회색 바탕 위에 이모트 그림을 올린 버튼
    private static class StickerButton extends JButton {
        private final Image img;
        private final int size;
        private boolean hover;

        StickerButton(Image img, int size) {
            this.img = img;
            this.size = size;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.smooth(g);
            int w = getWidth(), h = getHeight();
            g.setColor(hover ? Ui.PINK_SOFT : new Color(0xF6F3F8));
            g.fill(new Ellipse2D.Float(0, 0, w - 1, h - 1));
            Ui.drawFit(g, img, (w - size) / 2, (h - size) / 2, size, this);
            g.dispose();
        }
    }

    private void sendChat() {
        String text = txtInput.getText().trim();
        if (!text.isEmpty()) {
            net.send("/chat " + text);
            SoundManager.play(SoundManager.Sfx.CLICK);
        }
        txtInput.setText("");
        txtInput.requestFocusInWindow();
    }

    // 접속 직후, 게임 끝난 뒤 대기실로 올 때마다
    public void enter() {
        btnReady.setEnabled(true);
        btnReady.setText("준비하기");
        txtInput.requestFocusInWindow();
    }

    public void setMySlot(int slot, String name) {
        mySlot = slot;
        myName = name;
    }

    public void clearChat() {
        chat.clear();
    }

    public void onMessage(String msg) {
        String[] args = msg.split(" ", 2);
        String arg = args.length > 1 ? args[1] : "";
        switch (args[0]) {
            case "/chat": { // "/chat 이름 내용"
                String[] c = arg.split(" ", 2);
                String text = c.length > 1 ? c[1] : "";
                if (c[0].equals(myName)) chat.addMine(text);
                else chat.addOther(c[0], text);
                break;
            }
            case "/sticker": { // "/sticker 이름 번호" → 이모트 그림을 말풍선 대신 띄움
                String[] c = arg.trim().split(" ");
                if (c.length < 2) break;
                try {
                    int k = Integer.parseInt(c[1]);
                    if (k < 0 || k >= CharacterType.STICKER_COUNT) break;
                    if (c[0].equals(myName)) chat.addMineSticker(CharacterType.sticker(k));
                    else chat.addOtherSticker(c[0], CharacterType.sticker(k));
                } catch (NumberFormatException ignored) { }
                break;
            }
            case "/sys":
                chat.addSystem(arg);
                break;
            case "/users": // "/users 시은:1,-"
                showSlots(arg.split(",", -1));
                break;
            case "/start":
                chat.addSystem("게임을 시작합니다.");
                main.showGame(Long.parseLong(arg.trim()));
                break;
            default:
                // 대기실에서 필요 없는 게임 메시지(/pos 등)는 무시
        }
        SwingUtilities.invokeLater(() -> { // 새 메시지가 보이도록 맨 아래로 (크기를 다시 잰 다음)
            chatScroll.validate();
            JScrollBar bar = chatScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    // 자리마다 이름·준비 여부 표시
    private void showSlots(String[] users) {
        int count = 0;
        for (int i = 0; i < 2; i++) {
            String u = i < users.length ? users[i].trim() : "-";
            if (u.isEmpty() || u.equals("-")) {
                cards[i].set(null, false, false);
            } else {
                String[] nr = u.split(":");
                cards[i].set(nr[0], nr.length > 1 && nr[1].equals("1"), i + 1 == mySlot);
                count++;
            }
        }
        lblCount.setText("참가자 " + count + " / 2");
    }

    // ---- 플레이어 카드 1장: 캐릭터(gif), 1P/2P, "나" 표시, 이름, 준비 상태 ----
    private static class PlayerCard extends JComponent {
        private final int slot;
        private final Image img;
        private final Color soft, line, tagColor;
        private String name;
        private boolean ready, me;

        PlayerCard(int slot, Image img, Color soft, Color line, Color tagColor) {
            this.slot = slot;
            this.img = img;
            this.soft = soft;
            this.line = line;
            this.tagColor = tagColor;
        }

        void set(String name, boolean ready, boolean me) {
            this.name = name;
            this.ready = ready;
            this.me = me;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.smooth(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D box = new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 28, 28);
            boolean empty = name == null;
            g.setColor(empty ? new Color(0xF7F6FA) : soft);
            g.fill(box);
            if (empty) {
                g.setColor(new Color(0xD9D4E0));
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{6, 6}, 0));
            } else {
                g.setColor(me ? Ui.PINK : line);
                g.setStroke(new BasicStroke(me ? 3f : 1.5f));
            }
            g.draw(box);

            Ui.pill(g, 14, 14, slot + "P", Color.WHITE, empty ? Ui.MUTED : tagColor, 13f);
            if (me) Ui.pill(g, w - 14 - Ui.pillWidth(g, "나", 13f), 14, "나", Ui.PINK, Color.WHITE, 13f);

            int d = 170, ox = (w - d) / 2, oy = 46;
            g.setColor(empty ? new Color(0xEFEDF3) : Color.WHITE);
            g.fill(new Ellipse2D.Float(ox, oy, d, d));
            if (empty) {
                g.setColor(Ui.MUTED);
                g.setFont(Ui.font(Font.BOLD, 16f));
                Ui.centerText(g, "대기 중...", w / 2, oy + d / 2 + 6);
                g.setFont(Ui.font(Font.PLAIN, 13f));
                Ui.centerText(g, "상대를 기다리고 있어요", w / 2, oy + d + 46);
                g.dispose();
                return;
            }
            g.drawImage(img, ox + 10, oy + 10, d - 20, d - 20, this); // this = gif 프레임마다 다시 그림

            g.setColor(Ui.INK);
            g.setFont(Ui.font(Font.BOLD, 20f));
            Ui.centerText(g, name, w / 2, oy + d + 42);

            String st = ready ? "준비 완료" : "준비 중";
            g.setFont(Ui.font(Font.BOLD, 14f));
            int tw = g.getFontMetrics().stringWidth(st) + (ready ? 22 : 0);
            int px = (w - tw - 28) / 2, py = oy + d + 58;
            g.setColor(ready ? Ui.GREEN_SOFT : Color.WHITE);
            g.fill(new RoundRectangle2D.Float(px, py, tw + 28, 30, 30, 30));
            g.setColor(ready ? Ui.GREEN : Ui.MUTED);
            if (ready) { // 체크 표시
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(px + 13, py + 15, px + 18, py + 20));
                g.draw(new Line2D.Float(px + 18, py + 20, px + 27, py + 10));
                g.drawString(st, px + 36, py + 20);
            } else {
                g.drawString(st, px + 14, py + 20);
            }
            g.dispose();
        }
    }

    // ---- 채팅 목록: 안내(가운데 회색), 상대(왼쪽 회색 말풍선 + 이름), 나(오른쪽 분홍 말풍선) ----
    private static class ChatView extends JComponent implements Scrollable {
        private static final int SYS = 0, OTHER = 1, MINE = 2;
        private static final int MAX_BUBBLE = 300;

        private static class Entry {
            final int kind;
            final String name, text;
            final Image img; // 이모트(스티커)면 그림, 글이면 null

            Entry(int kind, String name, String text, Image img) {
                this.kind = kind;
                this.name = name;
                this.text = text;
                this.img = img;
            }
        }

        private final List<Entry> entries = new ArrayList<>();

        ChatView() {
            setOpaque(false);
        }

        private static final int STICKER = 110; // 채팅 속 이모트 크기

        void addSystem(String t) { add(new Entry(SYS, null, t, null)); }
        void addOther(String name, String t) { add(new Entry(OTHER, name, t, null)); }
        void addMine(String t) { add(new Entry(MINE, null, t, null)); }
        void addOtherSticker(String name, Image img) { add(new Entry(OTHER, name, "", img)); }
        void addMineSticker(Image img) { add(new Entry(MINE, null, "", img)); }

        void clear() {
            entries.clear();
            revalidate();
            repaint();
        }

        private void add(Entry e) {
            entries.add(e);
            revalidate();
            repaint();
        }

        // 말풍선 폭에 맞춰 글자 단위로 줄바꿈
        private static List<String> wrap(String text, FontMetrics fm, int max) {
            List<String> lines = new ArrayList<>();
            StringBuilder cur = new StringBuilder();
            for (char ch : text.toCharArray()) {
                if (fm.stringWidth(cur.toString() + ch) > max && cur.length() > 0) {
                    lines.add(cur.toString());
                    cur.setLength(0);
                }
                cur.append(ch);
            }
            lines.add(cur.toString());
            return lines;
        }

        // 그리기와 높이 계산을 같은 코드로 (g가 null이면 높이만 셈)
        private int layout(Graphics2D g, int width) {
            Font sysF = Ui.font(Font.PLAIN, 13f), nameF = Ui.font(Font.BOLD, 13f), msgF = Ui.font(Font.PLAIN, 15f);
            FontMetrics sysM = getFontMetrics(sysF), msgM = getFontMetrics(msgF);
            int y = 18;
            for (Entry e : entries) {
                if (e.kind == SYS) {
                    List<String> lines = wrap(e.text, sysM, width - 80);
                    for (String line : lines) {
                        int tw = sysM.stringWidth(line), x = (width - tw - 28) / 2;
                        if (g != null) {
                            g.setColor(Ui.SOFT_GRAY);
                            g.fill(new RoundRectangle2D.Float(x, y, tw + 28, 28, 28, 28));
                            g.setFont(sysF);
                            g.setColor(Ui.MUTED);
                            g.drawString(line, x + 14, y + 19);
                        }
                        y += 34;
                    }
                    y += 10;
                } else {
                    boolean mine = e.kind == MINE;
                    if (!mine) {
                        if (g != null) {
                            g.setFont(nameF);
                            g.setColor(Ui.MUTED);
                            g.drawString(e.name, 22, y + 12);
                        }
                        y += 20;
                    }
                    if (e.img != null) { // 이모트는 말풍선 없이 그림만
                        int x = mine ? width - 16 - STICKER : 16;
                        if (g != null) Ui.drawFit(g, e.img, x, y, STICKER, this);
                        y += STICKER + 14;
                        continue;
                    }
                    List<String> lines = wrap(e.text, msgM, MAX_BUBBLE);
                    int tw = 0;
                    for (String l : lines) tw = Math.max(tw, msgM.stringWidth(l));
                    int bw = tw + 32, bh = 20 + lines.size() * 22;
                    int x = mine ? width - 16 - bw : 16;
                    if (g != null) {
                        g.setColor(mine ? Ui.PINK : Ui.SOFT_GRAY);
                        g.fill(new RoundRectangle2D.Float(x, y, bw, bh, 22, 22));
                        g.setFont(msgF);
                        g.setColor(mine ? Color.WHITE : Ui.INK);
                        for (int i = 0; i < lines.size(); i++) g.drawString(lines.get(i), x + 16, y + 26 + i * 22);
                    }
                    y += bh + 14;
                }
            }
            return y + 8;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Ui.smooth(g);
            layout(g, getWidth());
            g.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            int w = getParent() != null ? getParent().getWidth() : 440;
            return new Dimension(w, layout(null, w));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }

        @Override
        public boolean getScrollableTracksViewportWidth() { return true; }

        @Override
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
