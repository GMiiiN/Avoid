package avoid;
//장애물 클래스
import java.awt.*;
import javax.swing.ImageIcon;

public class Obstacle {
    enum Kind {APPLE, GOLDEN_APPLE, CLOCK} // 장애물, 체력회복, 시간정지

    public static final int SIZE = 60;
    private static final int HIT_MARGIN = 16;
    static final Image image = new ImageIcon("src/images/apple.png").getImage();
    static final Image goldenImage = new ImageIcon("src/images/golden-apple.png").getImage();
    static final Image clockImage = new ImageIcon("src/images/clock.png").getImage();

    int x,y;
    int width=SIZE;
    int height=SIZE;
    int speed; // 장애물 속도
    Kind kind;

    public Obstacle(int x, int y, int speed, Kind kind) {
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.kind = kind;
    }
    public Rectangle getBounds(){
        return new Rectangle(x + HIT_MARGIN, y + HIT_MARGIN,
                SIZE - HIT_MARGIN * 2, SIZE - HIT_MARGIN * 2);
    }
    public void move() {
        this.y+=speed;	//똥이 떨어지는 속도 조절
    }
    public Image getImage() { // 종류별 그림
        switch (kind){
            case GOLDEN_APPLE: return goldenImage;
            case CLOCK: return clockImage;
            default: return image;
        }
    }
}