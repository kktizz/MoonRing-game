package com.scene;

import com.ui.SnowStage;
import java.awt.*;
import java.util.Random;
import static java.lang.Math.*;

public final class Scenery {
    public static final int NORMAL=5;
    public static final String[] NAMES={"雪夜","竹林","雨街","芒原","焚寺","血月断崖","天穹月宫"};
    public final BossScenery boss=new BossScenery();
    private final Cast cast;
    private final int[] px=new int[204], py=new int[204];
    private final Weather weather=new Weather();
    private long trail;
    public int index;
    public Scenery(Cast cast) {
        this.cast=cast;
        Random random=new Random(73);
        for (int i=0;i<px.length;i++) {
            px[i]=random.nextInt(1340);
            py[i]=random.nextInt(770);
        }
    }
    public void dash() { trail=System.nanoTime(); }
    public void menu(Graphics2D graphics,double clock) {
        Graphics2D g=(Graphics2D)graphics.create();
        double k=1.008+.007*sin(clock*.21);
        g.translate(640*(1-k),360*(1-k));
        g.scale(k,k);
        g.drawImage(cast.title,0,0,1280,720,null);
        SnowStage.glow(g,454,174,148,0xd0edff,22+(int)(9*sin(clock*.8)));
        for (int x:new int[]{73,269,1199}) {
            int y=x==73 ? 421 : x==269 ? 511 : 341;
            int light=(int)(71+9*sin(3*clock+x)+8*cos(5.7*clock+x));
            SnowStage.glow(g,x,y,x==269?40:74,0xffb046,light);
        }
        snow(g,clock*.58,0,154);
        g.dispose();
    }
    public void back(Graphics2D g,double clock,double shake) {
        double drift=sin(clock*.34);
        int x=(int)(drift*3-shake*.5);
        if (index==0) {
            g.drawImage(cast.sky,x-12,-9,1304,738,null);
            for (int light:new int[]{93,170,1234})
                SnowStage.glow(g,light+x,light==93?270:light==170?335:485,72,0xff842c,65+(int)(13*sin(clock*4+light)));
            double age=(System.nanoTime()-trail)/1e9;
            if (age<5) {
                for (int i=0;i<7;i++) {
                    if (age<i*.045) continue;
                    g.setColor(new Color(48,73,110,(int)((1-age/5)*115)));
                    g.fillOval(304+i*78,537+i%2*8,36,7);
                }
            }
        } else {
            int u=(index-1)%2*836+2, v=(index-1)/2*470+2;
            // Anchor the arena floor to the same baseline in all four paintings.
            int lift=switch (index) { case 1 -> 49; case 2 -> 40; default -> 10; };
            int seam=642-lift;
            g.drawImage(cast.places,x-14,-33-lift,x+1294,seam,u,v,u+832,v+410,null);
            g.drawImage(cast.places,x-14,seam,x+1294,734,u,v+410,u+832,v+466,null);
        }
        if (index==0) snow(g,clock,0,135);
        else weather.behind(g,index,clock,x);
    }
    public void front(Graphics2D g,double clock,double shake) {
        int drift=(int)(sin(clock*.34)*6+shake*.42);
        if (index==0) {
            g.drawImage(cast.rail,-18+drift,-6,1316,732,null);
            for (int x:new int[]{36,1244}) SnowStage.glow(g,x+drift,546,79,0xff9134,111+(int)(16*cos(clock*3)));
            Graphics2D layer=(Graphics2D)g.create();
            layer.translate(1298+drift,107);
            layer.rotate(.031*sin(clock*1.35));
            layer.setColor(new Color(0x101c26));
            layer.fillPolygon(new int[]{0,-59,-110,-165,-202,-170,-105,-59,0},
                    new int[]{-21,0,34,36,58,43,42,13,1},9);
            for (int i=0;i<6;i++) {
                Graphics2D twig=(Graphics2D)layer.create();
                twig.translate(-36-i*27,4+i*8);
                twig.rotate(.18*sin(i+clock*1.9)+i*.7);
                for (int j=-2;j<=2;j++) {
                    twig.rotate(.46);
                    twig.fillOval(-4,-4,8,26+j*4);
                }
                twig.dispose();
            }
            lantern(layer,clock);
            layer.dispose();
        }
        if (index==0) snow(g,clock,135,px.length);
        else weather.foreground(g,index,clock);
    }
    private void lantern(Graphics2D g,double clock) {
        g.translate(-83,22);
        g.rotate(.127*sin(1.4*clock));
        g.setStroke(new BasicStroke(3));
        g.drawLine(0,0,0,45);
        g.drawLine(0,113,0,138);
        SnowStage.glow(g,0,80,93,0xff892d,120);
        g.setColor(new Color(0xb4391d));
        g.fillRoundRect(-24,46,48,66,34,34);
        SnowStage.glow(g,0,78,34,0xffcb65,225);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(83,27,22,110));
        for (int i=0;i<7;i++) g.drawLine(-22,57+i*7,22,57+i*7);
        g.setColor(new Color(0x241f22));
        g.fillRect(-16,42,32,7);
        g.fillRect(-16,109,32,7);
    }
    private void snow(Graphics2D g,double time,int from,int to) {
        for (int i=from;i<to;i++) {
            boolean near=i>=135;
            double speed=near ? 61+i%32 : 21+i%27;
            int x=(int)((px[i]+time*speed*.54+17*cos(i+time))%1340)-30;
            int y=(int)((py[i]+time*speed)%770)-25;
            int size=near ? 3+i%4 : 2+i%2;
            int shimmer=(int)(32*sin(time*2+i));
            g.setColor(new Color(243,249,255,(near?112:161)+shimmer));
            g.fillOval(x,y,size,size);
        }
    }
}
