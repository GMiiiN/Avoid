package avoid;

import javax.swing.*;
import java.awt.*;

// 자리 번호별 캐릭터: 1번(먼저 들어온 사람) = 치이카와, 2번 = 우사기
public enum CharacterType {
    CHIIKAWA("src/images/chiikawa.png", "src/images/white-in-place.gif",
            "src/images/chiikawa-laugh.png", "src/images/chiikawa-cry-fixed.png"),
    USAGI("src/images/usagi.png", "src/images/usagi_move.gif",
            "src/images/usagi-laugh.png", "src/images/usagi-cry.png");

    final Image standImg; // 가만히 있을 때
    final Image moveImg;  // 움직일 때 / 대기실
    final String movePath;
    final Image[] emotes; // 캐릭터별 이모트 그림

    CharacterType(String standPath, String movePath, String... emotePaths) {
        this.standImg = new ImageIcon(standPath).getImage();
        this.moveImg = new ImageIcon(movePath).getImage();
        this.movePath = movePath;
        this.emotes = new Image[emotePaths.length];                    // 추가
        for (int i = 0; i < emotePaths.length; i++) {                  // 추가
            emotes[i] = new ImageIcon(emotePaths[i]).getImage();       // 추가
        }
    }

    public static CharacterType ofSlot(int slot) {
        return slot == 2 ? USAGI : CHIIKAWA;
    }

    // 대기실 자리에 띄울 움직이는 그림
    public Image lobbyImage() {
        return new ImageIcon(movePath).getImage();
    }

    // 대기실 채팅에서 쓰는 이모트(스티커) 6개: 0 치이카와 웃음, 1 치이카와 울음, 2 우사기 웃음, 3 우사기 울음,
    // 4 치이카와 하트, 5 우사기 하트. 서버는 번호만 주고받는다 ("/sticker 번호")
    private static final Image[] HEARTS = {
            new ImageIcon("src/images/chiikawa-heart.png").getImage(),
            new ImageIcon("src/images/usagi-heart.png").getImage()
    };

    public static Image sticker(int k) {
        if (k >= 4) return HEARTS[k - 4];
        CharacterType t = k < 2 ? CHIIKAWA : USAGI;
        return t.emotes[k % 2];
    }

    public static final int STICKER_COUNT = 6;
}
