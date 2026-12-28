package com.ui;

import com.battle.Battle;
import com.domain.Consumable;
import java.awt.*;

final class BagView {
    static final Rectangle BUTTON=new Rectangle(44,100,142,38);
    static final Rectangle PANEL=new Rectangle(328,96,624,528);
    static final int CLOSE=Consumable.ALL.size();
    private static final Rectangle BACK=new Rectangle(802,122,122,40);
    private static final Rectangle[] ROWS=new Rectangle[Consumable.ALL.size()];
    private static final Color JADE=new Color(0x9affc5), MUTED=new Color(0x9caec2);
    private static final Color GOLD=SnowStage.GOLD, PAPER=SnowStage.PAPER;
    private static final Font BRUSH=new Font("KaiTi",Font.BOLD,25);
    private final Battle battle;
    private String feedback="";

    static {
        for (int i=0;i<ROWS.length;i++) ROWS[i]=new Rectangle(354,188+71*i,572,62);
    }
    BagView(Battle battle) { this.battle=battle; }

    int hit(int x,int y) {
        if (BACK.contains(x,y)) return CLOSE;
        for (int i=0;i<ROWS.length;i++) {
            if (ROWS[i].contains(x,y) && battle.healing(Consumable.ALL.get(i))>0) return i;
        }
        return -1;
    }
    void use(int slot) {
        Consumable item=Consumable.ALL.get(slot);
        int healed=battle.use(item);
        if (healed>0) feedback="使用"+item.name+"   ·   生命 +"+healed+"   ·   剩余 "+battle.count(item)+" 份";
        else feedback=battle.hp==battle.maxHP ? "生命已满，无法使用" : "背包中没有"+item.name;
    }
    private static void box(Graphics2D g,Rectangle r,Color fill,Color edge) {
        g.setColor(fill);
        g.fillRoundRect(r.x,r.y,r.width,r.height,10,10);
        g.setColor(edge);
        g.drawRoundRect(r.x,r.y,r.width,r.height,10,10);
    }
    static void button(Graphics2D g,int count,boolean hot) {
        box(g,BUTTON,hot ? new Color(0xa8322a) : new Color(8,17,34,225),count>0 || hot ? GOLD : MUTED);
        SnowStage.text(g,"B",64,126,SnowStage.sans(18).deriveFont(Font.BOLD),GOLD);
        g.setColor(new Color(0x64738b));
        g.drawLine(82,109,82,129);
        SnowStage.text(g,"背包",112,126,SnowStage.sans(18),PAPER);
        SnowStage.text(g,"×"+count,161,126,SnowStage.sans(16),count>0 ? JADE : MUTED);
    }
    static void reward(Graphics2D g,String message) {
        Font font=SnowStage.sans(21);
        int width=g.getFontMetrics(font).stringWidth(message)+52;
        box(g,new Rectangle((SnowStage.W-width)/2,608,width,48),new Color(0x122c31),new Color(0x709888));
        SnowStage.text(g,message,640,640,font,JADE);
    }
    void paint(Graphics2D g,int hot) {
        g.setColor(new Color(1,7,19,171));
        g.fillRect(0,0,SnowStage.W,SnowStage.H);
        box(g,PANEL,new Color(0x0b1729),new Color(0xb29c71));
        g.setPaint(new GradientPaint(328,96,new Color(0x263c54),852,185,SnowStage.INK));
        g.fillRect(334,102,612,78);
        SnowStage.text(g,"背 包",423,155,BRUSH.deriveFont(36f),PAPER);
        SnowStage.text(g,"生命   "+battle.hp+" / "+battle.maxHP,640,140,SnowStage.sans(20),PAPER);
        g.setColor(new Color(0x354661));
        g.fillRect(530,150,220,6);
        g.setColor(new Color(0xec5944));
        g.fillRect(530,150,220*battle.hp/battle.maxHP,6);
        box(g,BACK,hot==CLOSE ? new Color(0xa8322a) : SnowStage.INK,hot==CLOSE ? GOLD : MUTED);
        SnowStage.text(g,"返回  Esc",863,149,SnowStage.sans(18),PAPER);
        for (int i=0;i<ROWS.length;i++) row(g,i,hot==i);
        String hint="点击食物或按 1–5 使用   ·   不消耗回合";
        if (battle.bagSize()==0) hint="背包为空   ·   每场胜利有 30% 概率获得食物";
        else if (battle.hp==battle.maxHP) hint="生命已满   ·   受伤后可使用食物";
        if (!feedback.isEmpty()) {
            SnowStage.text(g,feedback,640,568,SnowStage.sans(20),JADE);
        }
        SnowStage.text(g,hint,640,feedback.isEmpty()?585:601,SnowStage.sans(18),GOLD);
    }
    private void row(Graphics2D g,int slot,boolean hot) {
        Consumable item=Consumable.ALL.get(slot);
        int count=battle.count(item), heal=battle.healing(item);
        Rectangle row=ROWS[slot];
        int y=row.y+row.height/2;
        box(g,row,hot ? new Color(0x29445e) : new Color(0x15263b),hot ? GOLD : new Color(0x304258));
        Color ink=count>0 ? PAPER : MUTED;
        g.setColor(SnowStage.INK);
        g.fillRoundRect(369,y-15,30,30,6,6);
        SnowStage.text(g,Integer.toString(slot+1),384,y+7,SnowStage.sans(19),heal>0 ? GOLD : MUTED);
        food(g,item,436,y,count>0);
        g.setFont(BRUSH);
        g.setColor(ink);
        g.drawString(item.name,476,y+9);
        SnowStage.text(g,"×"+count,609,y+7,SnowStage.sans(19),ink);
        SnowStage.text(g,"生命 +"+item.num,708,y+7,SnowStage.sans(18),ink);
        g.setColor(heal>0 ? new Color(hot ? 0xb43f31 : 0x23544c) : new Color(0x101e31));
        g.fillRoundRect(791,y-20,120,40,8,8);
        String action=count==0 ? "暂无" : heal==0 ? "已满血" : "使用 +"+heal;
        SnowStage.text(g,action,851,y+7,SnowStage.sans(18),heal>0 ? PAPER : MUTED);
    }
    private static void food(Graphics2D graphics,Consumable item,int x,int y,boolean owned) {
        Graphics2D g=(Graphics2D)graphics.create();
        g.translate(x,y);
        if (!owned) g.setComposite(AlphaComposite.SrcOver.derive(.45f));
        g.setColor(new Color(0x091426));
        g.fillOval(-23,10,46,8);
        switch (item) {
            case PEACH -> {
                g.setColor(new Color(0x7ab985));
                g.fillOval(0,-19,18,8);
                g.setPaint(new GradientPaint(0,-14,new Color(0xffc2a5),0,15,new Color(0xe85a65)));
                g.fillOval(-17,-12,22,26);
                g.fillOval(-6,-12,22,26);
                g.fillPolygon(new int[]{-13,0,13},new int[]{10,18,10},3);
            }
            case EGG -> {
                g.setColor(PAPER);
                g.fillOval(-20,-10,34,25);
                g.fillOval(-6,-14,26,25);
                g.setColor(new Color(0xffad32));
                g.fillOval(-9,-9,19,18);
                g.setColor(PAPER);
                g.fillOval(-5,-6,6,4);
            }
            case CHICKEN -> {
                g.rotate(-.65);
                g.setColor(PAPER);
                g.fillRect(6,-3,15,6);
                g.fillOval(17,-7,8,8);
                g.fillOval(17,-1,8,8);
                g.setPaint(new GradientPaint(0,-12,new Color(0xffcd76),0,12,new Color(0xb1502e)));
                g.fillOval(-21,-14,29,28);
                g.fillOval(-12,-9,26,18);
            }
            case BASS -> {
                g.setColor(new Color(0x85c7ce));
                g.fillPolygon(new int[]{10,22,22},new int[]{0,-10,10},3);
                g.setPaint(new GradientPaint(0,-10,new Color(0x5795b4),0,9,PAPER));
                g.fillOval(-21,-11,37,22);
                g.setColor(SnowStage.INK);
                g.fillOval(-14,-5,5,5);
            }
            case SOUP -> {
                g.setColor(new Color(0x9ddbcf));
                g.fillArc(-20,-23,40,38,180,180);
                g.fillRect(-8,12,16,5);
                g.setColor(PAPER);
                g.fillOval(-20,-9,40,10);
                g.drawArc(-7,-20,6,11,-75,145);
                g.drawArc(1,-22,6,12,-75,145);
            }
        }
        g.dispose();
    }
}
