package com.ui;

import com.battle.Battle;
import java.awt.*;
import java.awt.image.BufferedImage;

final class HeroSelect {
    private static final int W=396,H=528,Y=115;
    private static final Font BRUSH=new Font("KaiTi",Font.BOLD,42);
    private final BufferedImage portraits;

    HeroSelect(BufferedImage portraits) { this.portraits=portraits; }
    private int left(int i) { return i==0 ? 231 : 653; }
    int hit(int x,int y) {
        if (y>=Y && y<Y+H) {
            for (int i=0;i<2;i++) if (x>=left(i) && x<left(i)+W) return i;
        }
        return -1;
    }
    void paint(Graphics2D g,int hover) {
        g.setColor(new Color(3,10,23,194));
        g.fillRect(0,0,1280,720);
        SnowStage.text(g,"选择剑士",640,79,BRUSH,SnowStage.PAPER);
        int half=portraits.getWidth()/2;
        for (int i=0;i<2;i++) {
            boolean active=hover==i;
            int x=left(i),y=Y-(active?6:0);
            g.setColor(new Color(4,10,23,180));
            g.fillRect(x-6,y-6,W+12,H+15);
            g.drawImage(portraits,x,y,x+W,y+H,half*i,0,half*(i+1),portraits.getHeight(),null);
            g.setPaint(new GradientPaint(0,y+H-155,new Color(4,10,20,0),0,y+H,new Color(4,10,20,244)));
            g.fillRect(x,y+H-155,W,155);
            g.setColor(active?SnowStage.GOLD:new Color(0xb8aa8b));
            g.setStroke(new BasicStroke(active?3:1));
            g.drawRect(x,y,W,H);
            g.drawRect(x+127,y+H-65,32,32);
            SnowStage.text(g,String.valueOf(i+1),x+143,y+H-41,SnowStage.sans(21),SnowStage.GOLD);
            SnowStage.text(g,Battle.Hero.values()[i].name,x+220,y+H-34,BRUSH,active?SnowStage.GOLD:SnowStage.PAPER);
        }
    }
}
