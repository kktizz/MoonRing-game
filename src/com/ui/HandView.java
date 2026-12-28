package com.ui;

import com.battle.Battle;
import com.scene.Cast;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;
import static java.lang.Math.*;

final class HandView {
    private static final int W=310, Y=573, DRAFT=238;
    private static final Font BRUSH=new Font("KaiTi",Font.BOLD,29);
    private final Cast cast;
    private BufferedImage art;
    private int sealed=-1;
    private final double[] lift=new double[3];
    int hover=-1, chosen=-1;

    HandView(Cast cast) { this.cast=cast; }
    void reset(Battle.State state) {
        hover=chosen=-1;
        java.util.Arrays.fill(lift,0);
        sealed=state.enemy()==0 ? -1 : state.sealed();
        art=state.hero()==Battle.Hero.SOSUKE?cast.roninArt:cast.art;
    }
    void tick() {
        for (int i=0;i<3;i++) lift[i]+=((hover==i?1:0)-lift[i])*.28;
    }
    private int left(int slot) { return 157+slot*328; }
    int hit(int x,int y,boolean draft) {
        int top=draft?DRAFT:Y, h=draft?337:125;
        for (int i=0;i<3;i++)
            if (i!=sealed && x>=left(i) && x<left(i)+W && y>=top-lift[i]*21 && y<top+h) return i;
        return -1;
    }
    void paint(Graphics2D g,List<Battle.Choice> hand,int time,boolean draft,boolean playing) {
        if (draft) {
            g.setColor(new Color(2,10,21,176));
            g.fillRect(0,0,1280,720);
            SnowStage.text(g,"胜 利   ·   择 一 入 组",640,146,BRUSH.deriveFont(45f),SnowStage.PAPER);
            SnowStage.text(g,"所选招式优先起手，高伤牌需先抽中高伤名额     ·     强化每级增加 20% 基础威力",640,190,SnowStage.sans(18),SnowStage.GOLD);
        }
        int height=draft?337:125;
        for (int i=0;i<hand.size();i++) {
            double progress=max(0,min(1,(time-47*i)/235.0));
            double out=playing?min(1,time/257.0):0;
            if (playing) progress=1;
            if (progress<=0 || out>=1) continue;
            boolean selected=chosen==i;
            double flip=-cos(PI*progress), zoom=1+lift[i]*.043;
            Graphics2D c=(Graphics2D)g.create();
            int y=draft?DRAFT:Y;
            c.translate(left(i)+W/2.,y+height/2.+(1-progress)*55-15*lift[i]+(selected?-74:88)*out);
            c.scale(zoom*max(.006,abs(flip)),zoom);
            c.translate(-W/2.,-height/2.);
            if (out>0) c.setComposite(AlphaComposite.SrcOver.derive((float)(1-out)));
            if (selected && playing) {
                Polygon edge=new Polygon();
                edge.addPoint(0,height);edge.addPoint(W,height);
                for (int k=W;k>=0;k-=5) edge.addPoint(k,(int)(out*(height+64))-(k*73)%61);
                c.clip(edge);
            }
            if (flip<0) {
                c.setColor(SnowStage.INK);c.fillRect(0,0,W,height);
                c.setColor(SnowStage.GOLD);c.drawRect(5,5,W-10,height-10);
                SnowStage.text(c,"月",155,height/2+16,BRUSH.deriveFont(50f),SnowStage.GOLD);
            } else card(c,hand.get(i),i,hover==i || selected,draft);
            c.dispose();
            if (selected && playing) {
                g.setColor(new Color(250,206,113,(int)(235*(1-out))));
                for (int k=0;k<54;k++)
                    g.fillRect(left(i)+(k*79)%305+(int)(out*38),y+k%27-(int)(out*(34+k*3)),3+k%5,3);
            }
        }
    }
    private void card(Graphics2D g,Battle.Choice pick,int slot,boolean active,boolean draft) {
        Battle.Card value=pick.card();
        int h=draft?337:125;
        Color accent=new Color(value.rarity.color);
        Polygon border=new Polygon(new int[]{0,12,W,W,W-12,0},new int[]{12,0,0,h-12,h,h},6);
        g.setColor(new Color(0,0,0,128));g.translate(0,5);g.fill(border);g.translate(0,-5);
        g.setPaint(new GradientPaint(0,0,active?new Color(0x284462):new Color(0x192b41),W,h,new Color(0x081327)));
        g.fill(border);
        boolean special=value==Battle.Card.BURIAL || value==Battle.Card.DIVINE;
        BufferedImage sheet=special ? cast.relics : art;
        int columns=special?2:4,rows=special?1:3;
        int i=special ? value.ordinal()-Battle.Card.BURIAL.ordinal() : value.ordinal();
        int w=sheet.getWidth()/columns,hArt=sheet.getHeight()/rows;
        int u=i%columns*w+2,v=i/columns*hArt+2;
        Graphics2D crop=(Graphics2D)g.create();
        crop.clip(border);
        if (draft) {
            crop.drawImage(sheet,0,0,W,183,u,v+hArt/7,u+w-4,v+hArt*73/100,null);
            crop.setPaint(new GradientPaint(0,126,new Color(8,18,33,0),0,184,new Color(8,18,33,250)));
            crop.fillRect(0,126,W,59);
        } else {
            crop.clip(new Polygon(new int[]{0,124,92,0},new int[]{0,0,h,h},4));
            crop.drawImage(sheet,-6,0,119,h,u,v,u+w-4,v+hArt-4,null);
        }
        crop.dispose();
        g.setColor(active?SnowStage.GOLD:accent);
        g.setStroke(new BasicStroke(active?3:1.6f));g.draw(border);
        g.setColor(SnowStage.INK);g.fillRoundRect(9,9,28,28,6,6);
        SnowStage.text(g,String.valueOf(slot+1),23,30,SnowStage.sans(18),SnowStage.PAPER);
        if (value.highDamage()) {
            g.setColor(new Color(58,16,18,225));
            g.fillRoundRect(42,9,48,28,6,6);
            SnowStage.text(g,"高伤",66,29,SnowStage.sans(15),new Color(0xffc195));
        }
        if (draft) {
            SnowStage.text(g,pick.name(),155,207,BRUSH.deriveFont(32f),SnowStage.PAPER);
            SnowStage.text(g,value.rarity.name+"   ·   "+(pick.level()==1?"新招式":"强化")+"   ·   "+value.cost(),
                    155,242,SnowStage.sans(17),accent);
            SnowStage.text(g,pick.effect(),155,280,SnowStage.sans(19),Color.WHITE);
            SnowStage.text(g,"基础威力  "+value.power+"%"+(value==Battle.Card.DOUBLE?" × 2":""),
                    155,312,SnowStage.sans(16),SnowStage.GOLD);
        } else {
            g.setColor(accent);g.drawLine(124,0,92,h);
            g.setColor(SnowStage.INK);g.fillRect(8,91,49,26);
            SnowStage.text(g,value.rarity.name,32,110,SnowStage.sans(15),accent);
            g.setFont(BRUSH.deriveFont(Math.min(28f,86f/pick.name().length())));
            g.setColor(SnowStage.PAPER);g.drawString(pick.name(),127,37);
            g.setColor(pick.combo()?new Color(0x93ffcc):SnowStage.GOLD);
            g.setFont(SnowStage.sans(18).deriveFont(Font.BOLD));
            String damage=pick.damage()+" 伤害";
            g.drawString(damage,298-g.getFontMetrics().stringWidth(damage),36);
            g.setFont(SnowStage.sans(17));g.setColor(Color.WHITE);g.drawString(pick.effect(),117,72);
            String cost=value==Battle.Card.DIVINE ? "气 40 · 每场限一次" : value.cost();
            g.setFont(SnowStage.sans(16));g.setColor(new Color(0xaad8eb));g.drawString(cost,111,105);
            if (pick.combo()) SnowStage.text(g,"连携",273,105,SnowStage.sans(16),new Color(0x93ffcc));
            if (slot==sealed) {
                g.setColor(new Color(10,6,23,207));
                g.fill(border);
                SnowStage.text(g,"虚空封禁",155,61,BRUSH,new Color(0xdcb3ff));
                SnowStage.text(g,"剩余 1 回合",155,93,SnowStage.sans(17),SnowStage.PAPER);
            }
        }
    }
}
