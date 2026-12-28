package com.scene;

import com.battle.Battle;
import com.battle.Boss;
import com.ui.SnowStage;
import java.awt.*;
import java.awt.geom.Path2D;
import static java.lang.Math.*;

/** Enemy motion measured from the first actual contact, independent of the hero's hit stop. */
public final class BossMotion {
    static final int GAP=146;
    private static final int FLOOR=SnowStage.FLOOR;
    private static double ease(int age,int a,int b) {
        double t=max(0,min(1,(age-a)/(double)(b-a)));
        return t*t*(3-2*t);
    }
    static boolean ranged(Boss.Move m) {
        return switch(m) {
            case RAIN,ARRAY,SOUL,HIDE,FALL,COLLAPSE -> true;
            default -> false;
        };
    }
    static int tail(Battle.Play play) { return max(0,play.hits()-1)*GAP; }
    static void draw(Graphics2D g,BossArt.Frame f,int x,int jump) {
        g.setColor(new Color(9,13,26,70));
        g.fillOval(x-106,FLOOR-10,212,21);
        g.fillOval(x-80,FLOOR-6,160,12);
        f.draw(g,x,jump);
    }
    static void paint(Graphics2D g,BossArt art,Battle.Play p,Ascension change,int elapsed,
                      int release,int back,int target,boolean reacting) {
        int type=p.before().type(),phase=p.before().boss().phase();
        Boss.Move m=p.before().boss().move();
        boolean saint=type==Boss.SAINT;
        if (change!=null) {
            draw(g,art.change(change),960,0);
            art.toss(g,change,960);
            return;
        }
        boolean killed=p.after().enemy()==0;
        if (elapsed>=0 && p.dealt()>0 && (killed || p.transition() || release<246)) {
            boolean down=killed && release>=216;
            draw(g,art.frame(type,phase,down?5:4),target,down?0:(int)(39*sin(PI*ease(release,0,223))));
            return;
        }
        int finish=back-tail(p);
        int pose=0,jump=0;
        boolean far=ranged(m);
        boolean charge=!reacting && !p.transition() && !killed && m!=Boss.Move.STUN &&
                p.after().boss().move()!=Boss.Move.STUN;
        int color=saint?(phase==1?0xffac74:0xff463a):(phase==1?0xbbecff:phase==2?0x9cedd6:0xffcf61);
        if (charge && back>=-300 && back<295) {
            pose=far&&!saint?3:1;
            if (m==Boss.Move.FALL) pose=1;
            if (m==Boss.Move.ARRAY) jump=(int)(33*sin(PI*ease(back,-300,295)));
            SnowStage.glow(g,target,356,195,color,(int)(110*sin(PI*ease(back,-300,295))));
        } else if (reacting && back>=-345 && finish<324) {
            int beat=max(0,min(p.hits()-1,(back+48)/GAP));
            boolean leap=saint && phase==2 || !saint && phase==3 && !far;
            int wind=leap?-193:-83;
            if (far) {
                pose=back< -175 || saint?1:3;
                if (m==Boss.Move.ARRAY) jump=(int)(46*(ease(back,-335,-130)-ease(finish,60,300)));
                if (m==Boss.Move.COLLAPSE || m==Boss.Move.FALL) pose=back< -38?1:3;
            } else if (back<wind) pose=1;
            else if (saint && phase==2) {
                // First cut rises, second dives, third reverses. A finisher strikes on landing.
                boolean slam=m==Boss.Move.FINISH || m==Boss.Move.DRAW;
                int land=slam ? -18 : p.hits()==1 ? 75 : 101;
                pose=back<land || beat==2 && finish<50 ? 2:3;
                jump=(int)((slam?91:68)*sin(PI*ease(back,-207,land+15)));
                if (beat==2) jump+=(int)(45*sin(PI*ease(finish,-48,85)));
            } else if (saint) {
                pose=beat%2==1 || finish>88 ? 3:2;
            } else if (phase==3) {
                pose=finish<65 ? 2:3;
                jump=(int)(86*sin(PI*ease(back,-200,74)));
            } else if (phase==2) {
                pose=beat==1 || finish>95 ? 3:2;
                jump=(int)(54*sin(PI*ease(back,-176,tail(p)+149)));
            } else pose=2;
            if (!far && back<0 && back> -155) {
                for (int i=3;i>0;i--) {
                    Graphics2D trace=(Graphics2D)g.create();
                    trace.setComposite(AlphaComposite.SrcOver.derive((4-i)*.073f));
                    art.frame(type,phase,pose).draw(trace,target+49*i,jump);
                    trace.dispose();
                }
            }
        }
        draw(g,art.frame(type,phase,pose),target,jump);
        if (!reacting || back< -340 || finish>=318) return;
        if (far && m!=Boss.Move.FALL) {
            for(int i=0;i<p.hits();i++) blade(g,m,back-i*GAP,i,p.hits(),color);
        } else if (!far) {
            for(int i=0;i<p.hits();i++) sweep(g,back-i*GAP,i,color,m,phase);
        }
    }
    private static void sweep(Graphics2D g,int age,int index,int color,Boss.Move move,int phase) {
        if (age< -68 || age>187) return;
        double t=(age+68)/255.;
        Graphics2D a=(Graphics2D)g.create();
        a.translate(393,373);
        boolean slam=move==Boss.Move.FINISH || move==Boss.Move.JUDGMENT;
        a.rotate(slam?1.35:(index%2==0?1:-1)*(phase==2?-.84:.18));
        a.scale(1,index%2==0?1:-1);
        a.setComposite(AlphaComposite.SrcOver.derive((float)(.88*sin(PI*sqrt(t)))));
        int span=(int)(240*min(1,t*3.5));
        for (int j=0;j<2;j++) {
            Path2D.Double arc=new Path2D.Double();
            arc.moveTo(-span,-66);
            arc.quadTo(0,104-j*18,span,-53);
            arc.quadTo(-10,43,-span,-66);
            a.setColor(j==0?new Color(color):Color.WHITE);
            a.fill(arc);
        }
        a.dispose();
    }
    private static void blade(Graphics2D g,Boss.Move m,int age,int index,int hits,int color) {
        if (age< -260 || age>87) return;
        double t=pow(ease(age,-270,15),1.35);
        boolean rain=m==Boss.Move.RAIN || m==Boss.Move.ARRAY || m==Boss.Move.COLLAPSE;
        int fromX=rain?500+index*82:810,fromY=rain?68+index%2*57:312;
        int hitY=384+(index-(hits-1)/2)*23;
        int x=(int)(fromX+t*(310-fromX)),y=(int)(fromY+t*(hitY-fromY));
        Graphics2D f=(Graphics2D)g.create();
        f.translate(x,y);
        f.rotate(atan2(hitY-fromY,310-fromX));
        f.setComposite(AlphaComposite.SrcOver.derive((float)(ease(age,-260,-168)-ease(age,2,87))));
        SnowStage.glow(f,0,0,88,color,213);
        f.setColor(new Color(color));
        f.fillPolygon(new int[]{-222,-33,73,-33},new int[]{0,-10,0,10},4);
        f.setColor(Color.WHITE);
        f.fillPolygon(new int[]{-75,0,73,0},new int[]{0,-5,0,5},4);
        f.setStroke(new BasicStroke(4));
        f.drawLine(-45,-13,-45,13);
        f.dispose();
    }
}
