package com.scene;

import com.battle.Battle;
import com.battle.Boss;
import com.ui.SnowStage;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;

public final class BossScenery {
    private final BufferedImage[] cliff={Cast.load("cliff"),Cast.load("bloodmoon")};
    private final BufferedImage[] palace={Cast.load("palace"),Cast.load("eclipse"),Cast.load("apocalypse")};
    private final BufferedImage fog=mist(0xd0dcff),cloud=mist(0x0e1229);

    private static BufferedImage mist(int color) {
        BufferedImage layer=new BufferedImage(500,90,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=layer.createGraphics();
        g.scale(1,.19);
        for (int i=0;i<14;i++) SnowStage.glow(g,86+i*25,230+(int)(38*cos(i*7)),80+i%4*9,color,54);
        g.dispose();
        return layer;
    }
    public void back(Graphics2D g,double clock,Battle.State state,Battle.Play play,int t,DuelAnimation animation) {
        boolean mountain=state.type()==Boss.SAINT;
        BufferedImage[] images=mountain ? cliff : palace;
        Boss.View stage=state.boss();
        Ascension change=play==null?null:animation.change(play,t);
        int phase=change==null ? stage.phase() : change.shownPhase();
        int count=stage.move()==Boss.Move.FALL && state.enemy()>0 ? stage.remaining() : 0;
        if (play!=null && play.impact().enemy()==0 && t>=animation.lastHit(play)) count=0;
        int impact=play!=null && play.moonfall()?t-animation.reply(play):Integer.MIN_VALUE;
        g.drawImage(images[change==null?phase-1:change.phase()-2],-23,-14,1326,748,null);
        if (change!=null) {
            g.setComposite(AlphaComposite.SrcOver.derive((float)change.mix()));
            g.drawImage(images[change.phase()-1],-23,-14,1326,748,null);
            g.setComposite(AlphaComposite.SrcOver);
            count=0;
        }
        if (count>0 && impact<0) approachingMoon(g,count,impact);
        for (int i=0;i<5;i++) {
            int x=(int)((i*375+clock*(12+i*3))%1850)-500;
            g.drawImage(fog,x,360+i%3*36,690,96,null);
            if (mountain) g.drawImage(cloud,1130-x,116+i%3*51,664,54,null);
        }
        if (mountain) {
            wind(g,clock,phase==2);
        } else {
            if (phase>1) debris(g,clock,count);
            g.setColor(new Color(255,223,153,90+(int)(75*sin(clock*2))));
            g.drawOval(201,526,878,91);
            g.drawOval(196,523,888,97);
            for (int x:new int[]{44,1236}) SnowStage.glow(g,x,469,67,0xffb549,104+(int)(27*cos(clock*4+x)));
            if (change==null && stage.move()==Boss.Move.ARRAY && state.enemy()>0) {
                int swords=stage.swords();
                if (play!=null && t>=animation.lastHit(play)) swords=max(0,6-(stage.progress()+play.dealt())/20);
                blades(g,clock,swords);
            }
        }
        if (change!=null) change.behind(g);
    }
    private void wind(Graphics2D graphics,double clock,boolean storm) {
        double t=clock*(storm?8:4);
        Graphics2D g=(Graphics2D)graphics.create();
        for (int side=0;side<2;side++) {
            if (side==1) { g.translate(1280,0);g.scale(-1,1); }
            for (int i=0;i<62;i++) {
                int x=i*73%198,y=488+i%11;
                int reach=(int)((storm?38:23)*sin(t+i*.12)+i%18);
                int h=18+i*29%70;
                g.setColor(i%3==0 ? new Color(0xc8a475) : new Color(0x463544));
                g.setStroke(new BasicStroke(1.3f));
                g.draw(new java.awt.geom.QuadCurve2D.Double(x,y,x+5,y-h*.7,x+reach,y-h));
            }
        }
        g.dispose();
        for (int strip=0;strip<3;strip++) {
            Path2D.Double cloth=new Path2D.Double();
            int length=182+strip*29;
            for (int i=0;i<=length;i++) {
                double y=99+strip*19+i*.37+i*.08*sin(i*.049-t);
                if (i==0) cloth.moveTo(1245,y);
                else cloth.lineTo(1245-i,y);
            }
            for (int i=length;i>=0;i--)
                cloth.lineTo(1245-i,122+strip*19+i*.37+i*.08*sin(i*.049-t)-21.*i/length);
            g.setColor(new Color(strip==1?0x671c2f:0x42162c));
            g.fill(cloth);
        }
    }
    private void blades(Graphics2D g,double clock,int swords) {
        Graphics2D ring=(Graphics2D)g.create();
        ring.translate(640,230);
        ring.setColor(new Color(237,205,255,178));
        ring.setStroke(new BasicStroke(1.6f));
        ring.drawOval(-108,-108,216,216);
        ring.drawOval(-102,-102,204,204);
        ring.rotate(.23*clock);
        for (int i=0;i<6;i++) {
            ring.rotate(PI/3);
            if (i>=swords) continue;
            SnowStage.glow(ring,0,74,57,0xa55cff,203);
            ring.setColor(new Color(0xfaf1ff));
            ring.fillPolygon(new int[]{0,-6,-4,4,6},new int[]{25,46,95,95,46},5);
            ring.setColor(new Color(0xefbe76));
            ring.fillRect(-15,94,30,4);
            ring.fillRect(-2,95,4,18);
        }
        ring.dispose();
    }
    private void debris(Graphics2D g,double time,int count) {
        int rocks=count==1 || count==2 ? 76:27;
        for (int i=0;i<rocks;i++) {
            int x=(53+i*157)%1280;
            int y=(int)(494-(i*91+time*(15+i%24))%432);
            int r=3+i*17%13;
            g.setColor(new Color(39,26,51,213));
            g.fillPolygon(new int[]{x-r,x,x+r,x+r/2,x-r/2},new int[]{y,y-r,y-r/3,y+r/2,y+r},5);
            g.setColor(new Color(255,191,162,146));
            g.drawLine(x-r,y,x,y-r);
        }
    }
    private void approachingMoon(Graphics2D g,int remaining,int age) {
        double zoom=switch (remaining) { case 3 -> 1.23; case 2 -> 1.68; default -> 2.65; };
        int drop=age< -390 ? 0 : (int)(355*pow(min(1,(age+390)/390.),2));
        Graphics2D sky=(Graphics2D)g.create();
        sky.clipRect(-24,-20,1328,539);
        sky.translate(640,105+drop+(3-remaining)*55);
        sky.scale(zoom,zoom);
        // Extend the moon's leading edge into a light trail as it descends.
        sky.drawImage(palace[2],-663,-260,663,-105,0,0,palace[2].getWidth(),3,null);
        sky.drawImage(palace[2],-663,-105,1326,748,null);
        sky.dispose();
        if (remaining<3) fractures(g,640,140,remaining==1?190:135);
        if (remaining==1) SnowStage.glow(g,640,208,750,0xff781e,86);
    }
    private void fractures(Graphics2D g,int x,int y,int alpha) {
        g.setColor(new Color(255,236,191,alpha));
        for (int i=0;i<10;i++) {
            double angle=i*.628+.19;
            Path2D.Double seam=new Path2D.Double();
            seam.moveTo(x+87*cos(angle),y+87*sin(angle));
            for (int n=0;n<9;n++) {
                double r=114+n*49,offset=sin(i*31+n*4)*19;
                seam.lineTo(x+r*cos(angle)+offset,y+r*sin(angle)+offset);
            }
            g.draw(seam);
        }
    }
    public void front(Graphics2D g,double time,Battle.State state,Battle.Play play,int t,DuelAnimation animation) {
        boolean mountain=state.type()==Boss.SAINT;
        Ascension change=play==null?null:animation.change(play,t);
        int phase=change==null ? state.boss().phase() : change.shownPhase();
        for (int i=0;i<86;i++) {
            int x=(int)((i*173+time*(mountain?134*phase+i:11+i%14))%1340)-30;
            int y=(int)((i*101+time*(mountain?12:34+i%19))%638+12*sin(i+time*3));
            if (phase>1) y=644-y;
            if (mountain) g.setColor(phase==1 ? new Color(226,188,124,165) : new Color(255,133,72,210));
            else g.setColor(phase==1 ? new Color(255,248,254,198) :
                    phase==2 ? new Color(208,156,255,214) : new Color(255,215,106,207));
            if (phase==3 && i%6==0) {
                g.drawPolygon(new int[]{x-4,x,x+4,x},new int[]{y,y-7,y,y+7},4);
            } else g.fillOval(x,y,2+i%7,1+(int)(abs(sin(time*2+i))*4));
        }
        if (play==null) return;
        if (change!=null) change.fragments(g);
        int strike=t-animation.lastHit(play),reply=t-animation.reply(play);
        if (play.dealt()>=40) impact(g,960,strike,phase==3);
        if (play.suffered()>=35) impact(g,316,reply,phase==3);
        if (play.moonfall() && reply>=0 && reply<720) {
            double f=reply/720.;
            int radius=(int)(900*sqrt(f));
            g.setColor(new Color(255,228,136,(int)(230*(1-f))));
            g.setStroke(new BasicStroke((float)(29*(1-f))));
            g.drawOval(640-radius,520-radius/3,radius*2,radius*2/3);
            g.setColor(new Color(255,248,225,(int)(250*max(0,1-reply/325.))));
            g.fillRect(-40,-40,1360,800);
        }
    }
    private void impact(Graphics2D g,int x,int age,boolean shatter) {
        if (age<0 || age>=445) return;
        double f=age/445.;
        if (shatter) fractures(g,x,352,(int)(240*(1-f)));
        for (int i=0;i<34;i++) {
            int u=x+(int)((i*107%463-230)*f),v=542-(int)(4*f*(1-f)*(28+i*61%136));
            g.setColor(new Color(51,37,42,(int)(238*(1-f))));
            g.fillPolygon(new int[]{u,u+i%9+4,u+3},new int[]{v,v+5,v-4-i%7},3);
            g.setColor(new Color(239,201,164,(int)(78*(1-f))));
            g.fillOval(u-17,v+12,36,11);
        }
    }
}
