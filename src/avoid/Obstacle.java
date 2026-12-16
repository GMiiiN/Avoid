package avoid;
//장애물 클래스
import java.awt.*;
import javax.swing.ImageIcon;

public class Obstacle {
    public static final int SIZE = 60;
    private static final int HIT_MARGIN = 16;
    static final Image image = new ImageIcon("src/images/apple.png").getImage();
    int x,y;
    int width=SIZE;
    int height=SIZE;
    int speed; // 장애물 속도

    public Obstacle(int x, int y, int speed) {
        this.x = x;
        this.y = y;
        this.speed = speed;
    }
    public Rectangle getBounds(){
        return new Rectangle(x + HIT_MARGIN, y + HIT_MARGIN,
                SIZE - HIT_MARGIN * 2, SIZE - HIT_MARGIN * 2);
    }
    public void move() {
        this.y+=speed;	//똥이 떨어지는 속도 조절
    }
}