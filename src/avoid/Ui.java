package avoid;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;

// 대기실 디자인에 쓰는 공통 색, 글꼴, 둥근 컴포넌트
public final class Ui {

    public static final Color PINK = new Color(0xF48FB1);
    public static final Color PINK_HOVER = new Color(0xEC7AA2);
    public static final Color PINK_DARK = new Color(0xC2185B);
    public static final Color PINK_SOFT = new Color(0xFCE4EC);
    public static final Color BLUE_SOFT = new Color(0xE3F2FD);
    public static final Color BLUE_LINE = new Color(0x90CAF9);
    public static final Color IVORY_SOFT = new Color(0xFFF8E1);
    public static final Color IVORY_LINE = new Color(0xFFD180);
    public static final Color IVORY_DARK = new Color(0xB26A00);
    public static final Color INK = new Color(0x3E3A4A);
    public static final Color MUTED = new Color(0x8A8698);
    public static final Color SOFT_GRAY = new Color(0xF1EEF5);
    public static final Color LINE = new Color(0xEEEAF2);
    public static final Color GREEN = new Color(0x43A047);
    public static final Color GREEN_SOFT = new Color(0xE8F5E9);

    private static final String FONT_NAME = pickFont();

    private Ui() {
    }

    // 윈도우의 맑은 고딕이 있으면 쓰고, 없으면 기본 글꼴
    private static String pickFont() {
        String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        return Arrays.asList(names).contains("Malgun Gothic") ? "Malgun Gothic"
                : Arrays.asList(names).contains("맑은 고딕") ? "맑은 고딕" : Font.DIALOG;
    }

    public static Font font(int style, float size) {
        return new Font(FONT_NAME, style, 1).deriveFont(size);
    }

    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    public static JLabel label(String text, int style, float size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);
        return l;
    }

    // 작은 알약 모양 글씨 (예: "대기실", "1P")
    public static void pill(Graphics2D g, int x, int y, String text, Color bg, Color fg, float size) {
        g.setFont(font(Font.BOLD, size));
        int tw = g.getFontMetrics().stringWidth(text);
        g.setColor(bg);
        g.fill(new RoundRectangle2D.Float(x, y, tw + 24, 30, 30, 30));
        g.setColor(fg);
        g.drawString(text, x + 12, y + 20);
    }

    public static int pillWidth(Graphics2D g, String text, float size) {
        g.setFont(font(Font.BOLD, size));
        return g.getFontMetrics().stringWidth(text) + 24;
    }

    // 그림을 비율 지켜 가운데 맞춰 그림
    public static void drawFit(Graphics g, Image img, int x, int y, int size, java.awt.image.ImageObserver obs) {
        int iw = img.getWidth(obs), ih = img.getHeight(obs);
        if (iw <= 0 || ih <= 0) {
            g.drawImage(img, x, y, size, size, obs);
            return;
        }
        double s = Math.min(size / (double) iw, size / (double) ih);
        int w = (int) Math.round(iw * s), h = (int) Math.round(ih * s);
        g.drawImage(img, x + (size - w) / 2, y + (size - h) / 2, w, h, obs);
    }

    public static void centerText(Graphics2D g, String text, int cx, int baseline) {
        g.drawString(text, cx - g.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    // 둥근 반투명 카드 (아래쪽에 옅은 그림자)
    public static class RoundPanel extends JPanel {
        private final Color bg;
        private final int radius;
        private final boolean shadow;

        public RoundPanel(Color bg, int radius, boolean shadow) {
            super(null);
            this.bg = bg;
            this.radius = radius;
            this.shadow = shadow;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight() - (shadow ? 4 : 0);
            if (shadow) {
                g.setColor(new Color(0, 0, 0, 18));
                g.fill(new RoundRectangle2D.Float(0, 4, w, h, radius, radius));
            }
            g.setColor(bg);
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, radius, radius));
            g.dispose();
        }
    }

    // 카드 안의 가는 구분선
    public static JComponent divider() {
        JComponent c = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(LINE);
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        return c;
    }

    // 둥근 버튼: FILL(분홍 채움), OUTLINE(흰 바탕 + 테두리), ROUND(동그란 보내기 버튼), TOGGLE(ON/OFF 알약)
    public static class PillButton extends JButton {
        public enum Style { FILL, OUTLINE, ROUND, TOGGLE }

        private final Style style;
        private boolean hover;
        private boolean on = true; // TOGGLE 전용

        public PillButton(String text, Style style) {
            super(text);
            this.style = style;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setBorder(new EmptyBorder(0, 0, 0, 0));
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(font(Font.BOLD, style == Style.FILL ? 21f : style == Style.TOGGLE ? 13f : 17f));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }

                @Override
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        public void setOn(boolean on) {
            this.on = on;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h, h);
            Color text;
            switch (style) {
                case FILL:
                case ROUND:
                    g.setColor(!isEnabled() ? PINK_SOFT : hover ? PINK_HOVER : PINK);
                    g.fill(shape);
                    text = isEnabled() ? Color.WHITE : PINK_DARK;
                    break;
                case TOGGLE:
                    g.setColor(on ? PINK_SOFT : SOFT_GRAY);
                    g.fill(shape);
                    if (hover) {
                        g.setColor(on ? PINK : new Color(0xD9D4E0));
                        g.setStroke(new BasicStroke(1.5f));
                        g.draw(shape);
                    }
                    text = on ? PINK_DARK : MUTED;
                    break;
                default: // OUTLINE
                    g.setColor(hover ? new Color(0xFAF8FC) : Color.WHITE);
                    g.fill(shape);
                    g.setColor(new Color(0xD9D4E0));
                    g.setStroke(new BasicStroke(1.5f));
                    g.draw(shape);
                    text = MUTED;
            }
            if (style == Style.ROUND) { // 오른쪽 화살표
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = w / 2, cy = h / 2;
                g.drawLine(cx - 9, cy, cx + 9, cy);
                g.drawLine(cx + 2, cy - 7, cx + 9, cy);
                g.drawLine(cx + 2, cy + 7, cx + 9, cy);
            } else {
                g.setFont(getFont());
                g.setColor(text);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            }
            g.dispose();
        }
    }

    // 화살표 없는 얇은 스크롤바 (채팅창용)
    public static class ThinScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int o) { return zero(); }

        @Override
        protected JButton createIncreaseButton(int o) { return zero(); }

        private static JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }

        @Override
        protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty()) return;
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setColor(isDragging ? PINK : new Color(0xF4C0D1));
            g.fill(new RoundRectangle2D.Float(r.x + 1, r.y + 2, r.width - 2, r.height - 4, r.width - 2, r.width - 2));
            g.dispose();
        }
    }

    // 둥근 입력칸 + 안내 문구
    public static class RoundTextField extends JTextField {
        private final String placeholder;

        public RoundTextField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setBorder(new EmptyBorder(0, 24, 0, 20));
            setFont(font(Font.PLAIN, 15f));
            setForeground(INK);
            setCaretColor(PINK_DARK);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setColor(new Color(0xF6F3F8));
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g.dispose();
            super.paintComponent(g0);
            if (getText().isEmpty()) {
                Graphics2D p = (Graphics2D) g0.create();
                smooth(p);
                p.setFont(getFont());
                p.setColor(new Color(0xB9B4C4));
                FontMetrics fm = p.getFontMetrics();
                p.drawString(placeholder, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                p.dispose();
            }
        }
    }
}
