package avoid;

import java.awt.*;

// 플레이어 한명
public class Player {
    // ---- 캐릭터 그림 관련 변수 ----
    private Image walkImg = CharacterType.USAGI.moveImg;
    private Image standImg = CharacterType.USAGI.standImg;

    // ---- 위치·이동 관련 변수 ----
    static final int SIZE = 100;
    private int x, y;
    private final int pWidth = SIZE;
    private final int pHeight = SIZE;
    private int pSpeed = 8;
    private boolean moving = false, facingRight = true; // 원본 그림이 왼쪽을 보고 있음.

    // ---- 상대 캐릭터 이동(보간) 관련 변수 ----
    private int targetX;

    // ---- 피격·체력 관련 변수 ----
    static final int HIT_LEFT = 25, HIT_TOP = 10, HIT_WIDTH = 50, HIT_HEIGHT = 80;
    static final int MAX_HP = 3; // 최대체력
    static final int INVINCIBLE_TICKS = 50;
    private int hp;
    private int invincibleTicks;

    // ---- 이모트 관련 변수 ----
    static final int EMOTE_TICKS = 100, EMOTE_SIZE = 140;
    Image[] emotes;
    int emote = -1;
    int emoteTicks;

    // ---- 초기화·캐릭터 설정 관련 메서드 ----
    public void reset(){
        x = (Main.SCREEN_WIDTH - pWidth) / 2;
        y = (Main.SCREEN_HEIGHT - pHeight) - 10;
        targetX = x;
        hp = MAX_HP;
        invincibleTicks = 0;
        emote = -1;
        emoteTicks = 0;
    }

    // 자리 번호에 맞는 캐릭터로 바꾸기 (1번 하얀색, 2번 아이보리)
    public void setCharacter(CharacterType type){
        walkImg = type.moveImg;
        standImg = type.standImg;
        emotes = type.emotes;
    }

    // ---- 내 캐릭터 이동·그리기 관련 메서드 ----
    public void move(boolean left, boolean right){
        moving = left != right;
        if (right && !left) facingRight = true;
        if (left && !right) facingRight = false;

        if (left && x - pSpeed > 0)
            x -= pSpeed;
        if (right && x + pWidth + pSpeed < Main.SCREEN_WIDTH)
            x += pSpeed;
        if(invincibleTicks > 0){
            invincibleTicks--;
        }
    }

    public void draw(Graphics g){
        if (isInvincible() && (invincibleTicks / 5) % 2 == 0) return;
        Image img = moving ? walkImg : standImg;
        if (facingRight)
            g.drawImage(img, x + SIZE, y, -SIZE, SIZE, null);
        else
            g.drawImage(img, x, y, SIZE, SIZE, null);
    }

    // ---- 상대 캐릭터 이동(보간) 관련 메서드 ----
    // 상대 캐릭터: 받은 x는 목표로만 저장. 실제 이동은 updateRemote()가 함.
    public void setRemoteX(int nx){
        targetX = nx;
    }

    // 처음 받은 위치는 미끄러지지 않고 바로 맞춤
    public void snapRemoteX(int nx){
        x = nx;
        targetX = nx;
    }

    public void updateRemote() {
        int diff = targetX - x; // 상대 캐릭터가 지금 있는 곳에서 가야할 곳까지의 남은 거리.
        if (diff == 0) {
            moving = false;
            return;
        }
        int step = (int) Math.round(diff * 0.3); // 남은 거리의 30%씩
        if (step == 0) step = Integer.signum(diff); // 0으로 잘리면 최소 1px
        x += step;
        moving = true;
        facingRight = diff > 0;
    }

    // ---- 피격·체력 관련 메서드 ----
    public void healFull() { // 황금사과: 체력 전부 회복
        hp = MAX_HP;
    }

    // 피격 범위 판정
    public Rectangle getBounds(){
        return new Rectangle(x + HIT_LEFT, y + HIT_TOP, HIT_WIDTH, HIT_HEIGHT);
    }

    public void hit(){ // 피격
        if(hp > 0){
            hp--;
            invincibleTicks = INVINCIBLE_TICKS;
        }
    }

    public boolean isInvincible(){ //무적판정 틱 / true면 무적, false면 무적 끝
        return invincibleTicks > 0;
    }

    public boolean isDead(){ //사망판정
        return hp <= 0;
    }

    // ---- 이모트 관련 메서드 ----
    // 이모트 보이기
    public boolean showEmote(int n){
        if (emotes == null) return false; // 종류가 안정해졌을 경우
        if (emoteTicks > 0) return false; // 이모트가 보이는 중이면 무시
        if (n < 0 || n >= emotes.length) return false; // 없는 번호 누르면 무시
        emote = n;
        emoteTicks = EMOTE_TICKS;
        return true; // 실제로 띄우면 true, 무시된 경우 false;
    }

    // 이모트 업데이트
    public void updateEmote(){
        if (emoteTicks > 0){
            emoteTicks--;
            if (emoteTicks == 0) emote = -1;
        }
    }

    //이모트 그리기
    public void drawEmote(Graphics g, int x, int y){
        if (emote < 0) return;
        g.drawImage(emotes[emote], x, y,EMOTE_SIZE, EMOTE_SIZE, null);
    }

    // ---- getter·setter ----
    public int getHp() {
        return hp;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getpWidth() {
        return pWidth;
    }

    public int getpHeight() {
        return pHeight;
    }

    public int getpSpeed() {
        return pSpeed;
    }

    public void setpSpeed(int pSpeed) {
        this.pSpeed = pSpeed;
    }

}
