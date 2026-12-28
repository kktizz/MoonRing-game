package com.scene;

import com.audio.BattleSpeech;
import com.battle.Battle;
import com.battle.Boss;
import com.ui.SnowStage;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.function.Consumer;
import static java.lang.Math.*;

/** One costume change and one voice cue for each depleted, nonfinal life bar. */
public record Ascension(int type,int phase,int age,int length,BattleSpeech speech) {
    public static final int LEAD=440, TALK=305, BREAK=1240;
    private static int length(BattleSpeech line) { return max(3530,line.millis()+TALK+275); }
    private static BattleSpeech line(Battle.Play play) {
        return BattleSpeech.change(play.after().type(),play.after().boss().phase());
    }
    static int duration(Battle.Play play) { return LEAD+length(line(play)); }
    static Ascension at(Battle.Play play,int sinceHit) {
        if (play==null || !play.transition() || sinceHit<LEAD) return null;
        BattleSpeech speech=line(play);
        return new Ascension(play.after().type(),play.after().boss().phase(),sinceHit-LEAD,length(speech),speech);
    }
    static void cues(Battle.Play play,int previous,int now,Consumer<String> sound) {
        if (previous<LEAD+TALK && now>=LEAD+TALK) {
            BattleSpeech speech=line(play);
            if (speech.millis()>0) sound.accept(speech.key());
        }
        if (previous<LEAD+BREAK && now>=LEAD+BREAK)
            sound.accept(play.after().type()==Boss.EMPEROR && play.after().boss().phase()==2 ? "cloth" : "mask");
    }
    public int shownPhase() { return age<BREAK ? phase-1 : phase; }
    public int barHealth(int maximum) {
        return (int)round(maximum*ramp(BREAK,BREAK+980));
    }
    private double ramp(int from,int to) {
        double t=max(0,min(1,(age-from)/(double)(to-from)));
        return t*t*(3-2*t);
    }
    double mix() { return ramp(800,2050); }
    double focus() { return ramp(0,900)-ramp(length-830,length); }
    public int rgb() { return type==Boss.SAINT ? 0xff7760 : phase==2 ? 0x93d7cb : 0xffd285; }
    int pose() {
        if (type==Boss.SAINT)
            return age<355?0:age<755?1:age<BREAK?2:age<1550?3:age<2000?4:age<2470?5:-1;
        if (phase==3) return age<BREAK?0:age<1690?1:age<2380?2:-1;
        return age<650?0:age<BREAK?1:age<1830?2:-1;
    }
    void behind(Graphics2D g) {
        g.setColor(new Color(7,9,20,(int)(117*focus())));
        g.fillRect(-50,-50,1380,820);
        SnowStage.glow(g,958,341,280,rgb(),(int)(140*focus()));
        double wave=ramp(BREAK,BREAK+880);
        if (wave<=0 || wave>=1) return;
        int r=(int)(370*sqrt(wave));
        g.setColor(new Color((int)(178*(1-wave))<<24|rgb(),true));
        Stroke old=g.getStroke();
        g.setStroke(new BasicStroke((float)(3*(1-wave)+1)));
        g.drawOval(960-r,536-r/6,2*r,r/3);
        g.setStroke(old);
    }
    // Lacquer pieces fall from the face, silk is carried back by the wind.
    void fragments(Graphics2D g) {
        boolean silk=type==Boss.EMPEROR && phase==2;
        int elapsed=age-BREAK;
        if (elapsed<0 || elapsed>1350) return;
        int y0=type==Boss.SAINT?229:213;
        SnowStage.glow(g,924,y0+8,145,rgb(),(int)(215*max(0,1-elapsed/220.)));
        for (int i=0;i<(silk?7:16);i++) {
            double t=(elapsed-i*5)/1000.;
            if (t<0) continue;
            int x=(int)(silk ? 1060+t*(305+i*27) : 911+t*((i*137)%434-259));
            double y=silk ? 258+i*9+43*sin(8*t+i*.28)-60*t : y0-(73+i*41%210)*t+740*t*t;
            if (y>542 || x>1300) continue;
            Graphics2D chip=(Graphics2D)g.create();
            chip.translate(x,y);
            chip.rotate(silk ? .22*sin(i+6*t) : i+t*(7+i%7));
            chip.setComposite(AlphaComposite.SrcOver.derive((float)(1-ramp(640+BREAK,1250+BREAK))));
            if (silk) {
                Path2D.Double ribbon=new Path2D.Double();
                ribbon.moveTo(0,0);ribbon.quadTo(42,-23,78+i*2,5);ribbon.quadTo(43,-12,0,6);
                chip.setColor(new Color(190,214,195,88));chip.fill(ribbon);
            } else {
                int size=2+i%6;
                chip.setStroke(new BasicStroke(1.1f));
                chip.setColor(new Color(0x211c24));
                chip.fillPolygon(new int[]{-size,size,size/2,-size},new int[]{0,-size,size/2,size},4);
                chip.setColor(new Color(rgb()));chip.drawLine(-size,0,size,-size);
            }
            chip.dispose();
        }
    }
    public void caption(Graphics2D g,Battle.Play play) {
        Graphics2D pen=(Graphics2D)g.create();
        pen.setComposite(AlphaComposite.SrcOver.derive((float)(ramp(0,TALK)-ramp(length-225,length))));
        int x=555,y=300;
        pen.setPaint(new GradientPaint(168,0,new Color(8,13,26,0),455,0,new Color(8,13,26,214)));
        pen.fillRect(168,220,287,155);
        pen.setPaint(new GradientPaint(455,0,new Color(8,13,26,214),835,0,new Color(8,13,26,0)));
        pen.fillRect(455,220,380,155);
        Color accent=new Color(rgb());
        SnowStage.text(pen,play.before().rival()+"   /   "+(phase==2?"贰":"叁"),x,y-45,SnowStage.sans(19),accent);
        SnowStage.text(pen,Boss.title(type,phase),x,y+18,new Font("KaiTi",Font.BOLD,57),SnowStage.PAPER);
        pen.setColor(accent);
        pen.drawLine(x-123,y+36,x+123,y+36);
        int gain=play.after().mp()-play.impact().mp();
        String detail=(gain==0?"气已满":"气 +"+gain)+"    ·    首招  "+play.after().intent();
        SnowStage.text(pen,detail,x,y+65,SnowStage.sans(18),SnowStage.PAPER);
        pen.dispose();
    }
}
