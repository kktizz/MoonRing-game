package com.scene;

import com.ui.SnowStage;
import java.awt.*;
import java.awt.geom.*;
import java.util.Random;
import static java.lang.Math.*;

/** Distant effects share the background camera. Near effects cross in front of the actors. */
public final class Weather {
    private final Foliage foliage=new Foliage();
    private final TempleFire fire=new TempleFire();
    private final double[] dropX=new double[460], phase=new double[460], depth=new double[460];

    Weather() {
        Random r=new Random(813);
        for (int i=0;i<phase.length;i++) {
            dropX[i]=r.nextDouble()*1420-70;
            phase[i]=r.nextDouble();
            depth[i]=r.nextDouble();
        }
    }
    void behind(Graphics2D parent,int index,double t,int offset) {
        Graphics2D g=(Graphics2D)parent.create();
        g.translate(offset,0);
        switch (index) {
            case 1 -> foliage.bamboo(g,t,false);
            case 2 -> {
                reflections(g,t);
                rain(g,t,false);
            }
            case 3 -> foliage.grass(g,t,false);
            case 4 -> fire.paint(g,t);
        }
        g.dispose();
    }
    void foreground(Graphics2D parent,int index,double t) {
        Graphics2D g=(Graphics2D)parent.create();
        switch (index) {
            case 1 -> foliage.bamboo(g,t,true);
            case 2 -> rain(g,t,true);
            case 3 -> foliage.grass(g,t,true);
            case 4 -> fire.cinders(g,t,true);
        }
        g.dispose();
    }
    private void reflections(Graphics2D g,double t) {
        // Reflections sit under the five painted lanterns.
        for (int x:new int[]{51,241,986,1093,1170}) {
            int y=x==51?230:x==241?309:x==986?342:x==1093?289:248;
            SnowStage.glow(g,x,y,x==51?73:48,0xff6729,(int)(53+14*sin(x+3*t)));
            for (int j=0;j<14;j++) {
                double u=phase[j]*6+4*t+x;
                int px=(int)(x+sin(u)*11-16);
                int py=(int)(523+j*11+3*cos(u));
                g.setColor(new Color(255,166,91,(int)(35+25*cos(1.23*u))));
                g.fillOval(px,py,(int)(32+21*sin(.8*u)),2);
            }
        }
        for (int i=0;i<8;i++) {
            int x=(int)((t*25+215*i)%1720)-220;
            Graphics2D mist=(Graphics2D)g.create();
            mist.translate(x,498+9*sin(t+i));
            mist.scale(1,.18);
            SnowStage.glow(mist,0,0,214,0xacd9ee,48);
            mist.dispose();
        }
    }
    private void rain(Graphics2D g,double t,boolean near) {
        // Each drop follows a single flight into an expanding, fading impact ring.
        int from=near?340:0, to=near?phase.length:340;
        double tilt=.115+.039*sin(.85*t)+.014*cos(t*2.8);
        BasicStroke streak=new BasicStroke(near?1.45f:.85f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND);
        BasicStroke ripple=new BasicStroke(near?1.6f:1f);
        for (int i=from;i<to;i++) {
            double z=depth[i];
            double ground=near?531+z*z*134:521+z*30;
            double velocity=(near?1090:714)+z*365;
            double flight=(ground+80)/velocity, splash=.21+z*.14;
            double period=flight+splash+.06;
            long cycle=(long)floor(t/period+phase[i]);
            double age=(t/period+phase[i]-cycle)*period;
            // Deterministic per-drop variation prevents repeated splashes at fixed points.
            double x=(dropX[i]+70+Math.floorMod(cycle*193,1420))%1420-70;
            if (age<flight) {
                double y=ground-(flight-age)*velocity, px=x-(ground-y)*tilt;
                if (y<0 || px< -12 || px>1290) continue;
                double length=min((near?24:11)+z*15,y+40);
                g.setColor(new Color(194,225,255,(near?75:38)+(int)(z*45)));
                g.setStroke(streak);
                g.draw(new Line2D.Double(px-length*tilt,y-length,px,y));
            } else if (age<flight+splash && (near || i%3==0)) {
                double u=(age-flight)/splash;
                double r=(near?18:10)*(1-sq(1-u))*(.9+.54*z);
                g.setColor(new Color(196,230,255,(int)((near?171:121)*(1-u))));
                g.setStroke(ripple);
                g.draw(new Ellipse2D.Double(x-r,ground-r*.21,r*2,r*.42));
                if (u<.58) {
                    double v=u/.58;
                    double h=(near?14:7)*v*(1-v)*4;
                    g.fill(new Ellipse2D.Double(x+v*9,ground-h,2,2.6));
                    g.fill(new Ellipse2D.Double(x-v*6,ground-h*.65,1.6,2));
                }
            }
        }
    }
    private static double sq(double x) { return x*x; }
}
