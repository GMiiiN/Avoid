package avoid;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

// 게임 규칙
public class Game {
    // ---- 게임 진행 관련 변수 ----
    static final int TICKS_PER_SECOND = 50; // 20ms 타이머 기준
    private int cnt;
    private int score;
    private boolean isOver;
    private boolean showHitbox;

    // ---- 장애물 관련 변수 ----
    static final long TEST_SEED = 12345L;
    static final int BASE_SPEED = 7;
    static final int MAX_SPEED = 15;
    static final int SPEED_UP_TICKS = 300;
    private ArrayList<Obstacle> enemyList=new ArrayList<Obstacle>();
    private Obstacle enemy;
    private Random random;

    // ---- 내 캐릭터 관련 변수 ----
    private Player player = new Player();
    private int mySlot; // 내 자리 번호

    // ---- 상대 정보(네트워크) 관련 변수 ----
    // 상대 플레이어 (서버에서 받은 위치·체력만 저장, 화면에는 안 그림)
    private Player opponent = new Player();
    private boolean hasOpponentPos;
    private int opponentHp;
    private String opponentName = "상대"; // 아직 모를 때 보일 기본 값

    // ---- 생성·초기화 관련 메서드 ----
    public Game(){
        reset(TEST_SEED);
    }

    public void reset(long seed) {	//다시하기 기능
        random = new Random(seed);
        isOver=false;
        cnt = 0;
        score=0;
        player.reset();
        enemyList.clear();
        opponent.reset();
        hasOpponentPos = false;
        opponentHp = Player.MAX_HP;

    }

    // ---- 게임 진행 관련 메서드 ----
    public void update(boolean left, boolean right){
        opponent.updateRemote(); // 내가 죽어도 상대는 계속 움직임
        player.updateEmote();
        opponent.updateEmote();
        if(isOver){             // 이후 내 게임은 죽으면 멈춤.
            return;
        }
        enemyAppearProcess();
        enemyMoveProcess();
        player.move(left, right);
        cnt++;
        score++;
    }

    private void enemyAppearProcess() {
        if(cnt%7==0) {
            int speed = Math.min(MAX_SPEED, BASE_SPEED + cnt / SPEED_UP_TICKS); // 틱당 장애물 낙하속도 증가.
            enemy=new Obstacle(0, 0, speed);
            int maxX = Main.SCREEN_WIDTH - enemy.width;
            enemy.x = random.nextInt(maxX + 1);
            enemyList.add(enemy);
        }
    }

    private void enemyMoveProcess() {
        for(Iterator<Obstacle> it = enemyList.iterator(); it.hasNext();){
            Obstacle enemy = it.next();
            enemy.move();

            if (enemy.y > Main.SCREEN_HEIGHT) {
                it.remove();
                continue;
            }
            if(!player.isInvincible() && enemy.getBounds().intersects(player.getBounds())){
                it.remove();
                player.hit();
                SoundManager.play(SoundManager.Sfx.HIT);
                if(player.isDead()){
                    isOver = true;
                }
            }
        }
    }

    // ---- 그리기 관련 메서드 ----
    public void gameDraw(Graphics g) { // 화면에 나와 상대방(흐리게) 그림.
        drawOpponent(g);
        player.draw(g);
        enemyDraw(g);
        if (showHitbox) drawHitbox(g);
        infoDraw(g);
        player.drawEmote(g, 30, 80);
        opponent.drawEmote(g, Main.SCREEN_WIDTH - 30 - Player.EMOTE_SIZE, 80);
    }

    public void toggleHitbox() {
        showHitbox = !showHitbox;
    }

    private void drawHitbox(Graphics g) {
        g.setColor(Color.GREEN);
        Rectangle bounds = player.getBounds();
        g.drawRect(bounds.x, bounds.y, bounds.width, bounds.height);
        for (Obstacle obstacle : enemyList) {
            bounds = obstacle.getBounds();
            g.drawRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }
    }

    private void drawOpponent(Graphics g){ // 상대 그리기.
        if(!hasOpponentPos)
            return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
        opponent.draw(g2);
        g2.dispose();
    }

    public void enemyDraw(Graphics g) {
        for(int i=0;i<enemyList.size();i++) {
            enemy=enemyList.get(i);
            g.drawImage(Obstacle.image,enemy.x,enemy.y,enemy.width, enemy.height,null);
        }
    }

    public void infoDraw(Graphics g) {	//생존 시간과 게임이 끝났을때 안내표
        g.setColor(Color.RED);
        g.setFont(new Font("Arial",Font.BOLD,20));
        double seconds = score / (double) TICKS_PER_SECOND;
        drawCentered(g, String.format("TIME : %.1fs", seconds), 60);
        g.setFont((new Font("Dialog", Font.BOLD, 26))); // 체력을 그릴 폰트로 전환
        String mine = "HP : " + hpHeart(player.getHp(), Player.MAX_HP);
        g.drawString(mine, 30, 60); // 본인 HP

        String rival = opponentName + " HP : " + hpHeart(opponentHp, Player.MAX_HP);
        int w = g.getFontMetrics().stringWidth(rival);
        g.drawString(rival, Main.SCREEN_WIDTH - w - 30, 60); // 상대방 HP
        if(isOver) { // 목숨 3개를 다 잃으면 끝
            g.setColor(Color.BLACK);
            g.setFont(new Font("Arial",Font.BOLD,40));
            FontMetrics fm = g.getFontMetrics(); // 40 폰트 기준 치수
            int centerY = (Main.SCREEN_HEIGHT - fm.getHeight()) / 2 + fm.getAscent();
            drawCentered(g, "GAME OVER", centerY);
        }
    }

    private void drawCentered(Graphics g, String text, int y) { // 가로 가운데 정렬
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (Main.SCREEN_WIDTH - fm.stringWidth(text)) / 2, y);
    }

    private String hpHeart(int now, int max){
        return "\u2665".repeat(now)          // ♥ 남은 체력
                + "\u2661".repeat(max - now);   // ♡ 잃은 체력
    }//hp를 하트로 표현

    // ---- 상대 정보(네트워크) 관련 메서드 ----
    public void setMySlot(int slot) {
        mySlot = slot;
        player.setCharacter(CharacterType.ofSlot(slot));
        opponent.setCharacter(CharacterType.ofSlot(slot == 1 ? 2 : 1));
    }

    public void setOpponentX(int x) {
        if (!hasOpponentPos) opponent.snapRemoteX(x);// 처음 한번은 바로 이동.
        else opponent.setRemoteX(x);
        hasOpponentPos = true;
    }

    public void setOpponentHp(int hp) {
        opponentHp = hp;
    }

    // users = "A:0,B:1" 형태. 상대 자리의 이름만 꺼내 저장.
    public void updateOpponentName(String users){
        String[] entries = users.split(",");
        int idx = (mySlot == 1) ? 1 : 0; // 내가 1번이면 상대는 [1], 2번이면 [0]
        if (idx >= entries.length) return;
        String other = entries[idx].trim();
        if (other.isEmpty() || other.equals("-")) return;
        opponentName = other.split(":")[0]; // B:0 에서 B만.
    }

    // ---- 이모트 관련 메서드 ----
    public boolean showMyEmote(int n){
        return player.showEmote(n);
    }

    public void showOppoEmote(int n){
        opponent.showEmote(n);
    }

    // ---- 상태 조회 관련 메서드 ----
    public int getPlayerX() {
        return player.getX();
    }

    public int getHp() {
        return player.getHp();
    }

    public int getScore() {
        return score;
    }

    public boolean isOver() {
        return isOver;
    }
}
