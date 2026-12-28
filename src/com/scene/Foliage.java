package com.scene;

import com.ui.SnowStage;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static java.lang.Math.*;

/** Wind moves through the grove and meadow with a delay along the direction of travel. */
public final class Foliage {
    private final BufferedImage[] leaves=new BufferedImage[4], tufts=new BufferedImage[4];
    private final double[] x=new double[140], y=new double[140], seed=new double[140];

    Foliage() {
        Random random=new Random(2601);
        for (int i=0;i<x.length;i++) {
            x[i]=random.nextDouble();
            y[i]=random.nextDouble();
            seed[i]=random.nextDouble()*2*PI;
        }
        for (int i=0;i<4;i++) {
            leaves[i]=leaf(i);
            tufts[i]=tuft(random,i);
        }
    }
    private static double breeze(double t,double x) {
        return .56*sin(1.65*t-x*.005)+.30*sin(2.52*t-x*.009)+.14*cos(4.7*t-x*.016);
    }
    private static BufferedImage leaf(int i) {
        int[] light={0x567349,0x879d44,0xbdc958,0x405c39};
        int[] dark={0x1e432d,0x405d25,0x74932b,0x133327};
        BufferedImage img=new BufferedImage(100,28,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        Path2D p=new Path2D.Double();
        p.moveTo(0,19);
        p.quadTo(26,-14,99,7);
        p.quadTo(28,33,0,19);
        g.setPaint(new GradientPaint(44,4,new Color(light[i]),48,21,new Color(dark[i])));
        g.fill(p);
        g.setColor(new Color(light[i]));
        g.draw(new QuadCurve2D.Double(0,19,38,10,95,7));
        g.dispose();
        return img;
    }
    private void blade(Graphics2D g,int shade,double px,double py,double angle,double length,double twist) {
        AffineTransform old=g.getTransform();
        g.translate(px,py);
        g.rotate(angle);
        g.scale(length/100,length/100*twist);
        g.drawImage(leaves[shade],0,-19,null);
        g.setTransform(old);
    }
    void bamboo(Graphics2D g,double t,boolean near) {
        if (!near) {
            g.setColor(new Color(255,247,182,139));
            for (int i=0;i<42;i++) {
                double px=(x[i]*1360+t*(6+8*seed[i]))%1360-40;
                double py=105+y[i]*387+16*sin(seed[i]+t*1.5);
                g.fill(new Ellipse2D.Double(px,py,2.4,2.4));
            }
        } else {
            branch(g,t,-15,79,1);
            branch(g,t+1.2,1298,56,-1);
        }
        for (int i=near?34:0;i<(near?49:34);i++) {
            double pace=(near?235:128)+seed[i]*20;
            double travel=t*pace+54*sin(t*1.32)+21*sin(t*2.37);
            double px=(x[i]*1530+travel)%1530-125;
            double flutter=t*(1.74+x[i]*2)+seed[i];
            double py=(y[i]*612+48*t+43*sin(flutter)+21*cos(px*.009)+100)%612-76;
            double angle=.52*sin(flutter)+.2*cos(2*flutter)+.11;
            double twist=cos(1.6*flutter);
            int shade=twist>.4 ? 2 : (i%2==0?1:0);
            double length=(near?32:13)+x[i]*(near?34:20);
            blade(g,shade,px,py,angle,length,.22+.95*abs(twist));
        }
    }
    private void branch(Graphics2D g,double t,int px,int py,int direction) {
        AffineTransform old=g.getTransform();
        g.translate(px,py);
        g.scale(direction,1);
        g.rotate(.075*breeze(t,px));
        g.setColor(new Color(0x263e27));g.setStroke(new BasicStroke(1.7f));
        g.draw(new QuadCurve2D.Double(0,0,128,47,215,9));
        for (int i=0;i<5;i++) {
            double u=.105+i*.19, ox=256*u-41*u*u, oy=94*u-85*u*u;
            double sway=breeze(t,ox)*.2;
            double dx=ox+28+17*cos(i),dy=oy+29*sin(2.65*i)+sway*24;
            g.draw(new QuadCurve2D.Double(ox,oy,ox+17,oy-3,dx,dy));
            double angle=.74+.48*cos(i*1.7)+sway;
            for (int j=-1;j<=1;j++) {
                int n=i*3+j+1+(direction>0?0:16);
                blade(g,n%3==0?1:3,dx,dy,angle+j*.56+x[n]*.3,43+49*y[n],.61+x[n]*.25);
            }
        }
        g.setTransform(old);
    }

    // Render the fine filaments once, then orient each head along its moving stalk.
    private static BufferedImage tuft(Random random,int variant) {
        BufferedImage im=new BufferedImage(161,92,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xffcf80));
        g.setStroke(new BasicStroke(1.65f));
        g.draw(new QuadCurve2D.Double(1,78,64,7,145,24));
        for (int j=0;j<106;j++) {
            double u=random.nextDouble()*.91;
            double baseX=1+126*u+18*u*u, baseY=78-142*u+88*u*u;
            double length=(.51+random.nextDouble()*.65)*(57-34*u);
            double spread=(random.nextDouble()-.52)*(31-10*u);
            double endY=baseY+length*(u*.85-.6)+spread;
            int a=80+random.nextInt(141);
            g.setColor(j%3==0?new Color(240,149+variant*8,67,a):new Color(255,222+variant*7,147+variant*12,a));
            g.setStroke(new BasicStroke(.7f+(float)random.nextDouble()*1.1f));
            g.draw(new QuadCurve2D.Double(baseX,baseY,baseX+length*.45,
                    (baseY+endY)/2-5-random.nextDouble()*6,baseX+length,endY));
        }
        g.dispose();
        return im;
    }
    void grass(Graphics2D g,double t,boolean near) {
        if (!near) SnowStage.glow(g,650,266,145,0xffc049,(int)(29+9*sin(t)));
        for (int i=near?57:0;i<(near?75:57);i++) {
            boolean right=(i&1)==1;
            double limit=near?121:510;
            double edge=x[i]*limit;
            double root=right?1289-edge:edge-9;
            double floor=near?729+seed[i]*6:503+y[i]*12;
            double length=(near?204:101)+(near?140:164)*y[i];
            if (!near) length*=1-.81*edge/limit;
            double wind=breeze(t,root);
            double lean=near ? .03+.077*sin(seed[i])+.14*wind :
                    (right?.13:.24)+.15*sin(seed[i])+.21*wind;
            double tipX=root+length*lean;
            if (near && !right) tipX=min(tipX,103+16*wind);
            double tipY=floor-length*(1-.38*lean*lean);
            g.setStroke(new BasicStroke(near?2.2f:1.4f));
            g.setColor(new Color(near?0x6c381c:0xa35829));
            g.draw(new QuadCurve2D.Double(root,floor,root-6,floor-length*.53,tipX,tipY));
            g.setStroke(new BasicStroke(.82f));
            g.setColor(new Color(0xffcd79));
            g.draw(new QuadCurve2D.Double(root+1,floor,root-5,floor-length*.53,tipX+1,tipY));
            for (int j=0;j<3;j++) {
                double bend=length*((j==1?-.40:.36)+.14*wind+.12*sin(seed[i]+j));
                double h=length*(.27+.11*j);
                var leaf=new Path2D.Double();
                leaf.moveTo(root,floor);
                leaf.quadTo(root+bend*.34,floor-h,root+bend,floor-h*.84);
                leaf.quadTo(root+bend*.37+5,floor-h*.92,root+3,floor);
                g.setPaint(new GradientPaint((int)root,(int)floor,new Color(0x49281c),
                        (int)(root+bend),(int)(floor-h),new Color(j==2?0xffc672:0xa35f28)));
                g.fill(leaf);
            }
            AffineTransform old=g.getTransform();
            g.translate(tipX,tipY);
            g.rotate(-.53+lean*.8+.07*sin(3*t+seed[i]));
            double size=length*(near?.0028:.00335);
            g.scale(size,size);
            g.drawImage(tufts[i%4],-1,-78,null);
            g.setTransform(old);
        }
        g.setColor(new Color(255,237,177,near?193:138));
        g.setStroke(new BasicStroke(near?2:1));
        for (int i=near?33:0;i<(near?46:33);i++) {
            int px=(int)((x[i]*1360+(near?146:79)*t+24*sin(t*2))%1360)-40;
            int py=(int)(106+y[i]*442+29*sin(seed[i]+2.3*t));
            g.drawLine(px,py,px+(near?10:5),py+(int)(4*cos(t*3+i)));
        }
    }
}
