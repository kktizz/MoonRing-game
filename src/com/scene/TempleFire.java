package com.scene;

import com.ui.SnowStage;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static java.lang.Math.*;

public final class TempleFire {
    // Anchor points on the balustrades and roof ridges of the temple painting.
    private static final int[][] SOURCES={
        {138,441,128,74},{710,469,76,52},{842,349,101,61},
        {1048,407,85,81},{1199,402,110,106},{944,161,58,47},{1100,85,78,53}
    };
    private final BufferedImage[] smoke=new BufferedImage[4], flames=new BufferedImage[44];

    TempleFire() {
        Random r=new Random(381);
        for (int i=0;i<smoke.length;i++) smoke[i]=cloud(r,i);
        for (int i=0;i<flames.length;i++) flames[i]=flame(i*2*PI/flames.length);
    }
    // Build soft lobed edges at several scales once. Only their transport runs per frame.
    private static BufferedImage cloud(Random r,int id) {
        int size=144;
        BufferedImage texture=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB_PRE);
        double[] density=new double[size*size];
        for (int level=0;level<5;level++) {
            int n=3<<level;
            double[][] grid=new double[n+1][n+1];
            for (double[] row:grid) for (int i=0;i<=n;i++) row[i]=r.nextDouble()-.5;
            for (int y=0;y<size;y++) {
                double v=y*(double)n/size;
                int j=(int)v;
                double fy=ease(v-j);
                for (int x=0;x<size;x++) {
                    double u=x*(double)n/size;
                    int i=(int)u;
                    double fx=ease(u-i);
                    double top=(1-fx)*grid[j][i]+fx*grid[j][i+1];
                    double bottom=(1-fx)*grid[j+1][i]+fx*grid[j+1][i+1];
                    density[y*size+x]+=((1-fy)*top+fy*bottom)*(.72/(level+1));
                }
            }
        }
        for (int y=0;y<size;y++) for (int x=0;x<size;x++) {
            double radius=hypot(x-72,y-72)/72;
            double d=density[y*size+x];
            double a=min(1,max(0,(1-radius)*1.7+d-.12))*min(1,max(0,5*(1-radius)));
            int shade=(int)(8*d+5*id);
            Color color=new Color(38+shade,26+shade,40+shade,(int)(213*a*a));
            texture.setRGB(x,y,color.getRGB());
        }
        return texture;
    }
    private static double ease(double x) { return x*x*(3-2*x); }

    void paint(Graphics2D g,double t) {
        Composite original=g.getComposite();
        for (int i=0;i<SOURCES.length;i++) {
            int[] source=SOURCES[i];
            int x=source[0],y=source[1],width=source[2],h=source[3];
            for (int j=0;j<9;j++) {
                double u=(t*(.19+.014*i)+j/9.+i*.275)%1;
                double drift=sin(t*1.4+5*u+i); 
                double cx=x+u*(84+36*drift)+width*.28*sin(t+u*8+j);
                double cy=y-h*.64-u*(227+1.75*h);
                int size=(int)(width*(1.03+1.65*u));
                if (cy+size*.55<0) continue;
                g.setComposite(AlphaComposite.SrcOver.derive((float)(.78*sin(PI*u))));
                g.drawImage(smoke[(i+j)%4],(int)cx-size/2,(int)cy-size/2,size,size,null);
            }
            g.setComposite(original);
            double pulse=sin(6*t+i)+.63*sin(13*t-4*i)+.29*sin(21*t+i);
            SnowStage.glow(g,x,y-h/2,width+28,0xff5518,(int)(98+23*pulse));
            int frame=Math.floorMod((long)(t*(24+i%3*2)+i*13),flames.length);
            AffineTransform old=g.getTransform();
            g.translate(x,y);
            if (i>=5) g.rotate(-.39);
            g.drawImage(flames[frame],-width*2/3,-h*5/4,width*4/3,h*3/2,null);
            g.setTransform(old);
            if (i==0 || i==3 || i==4) {
                Graphics2D glow=(Graphics2D)g.create();
                glow.translate(x,542);
                glow.scale(1,.3);
                SnowStage.glow(glow,0,0,142,0xff7524,(int)(76+18*pulse));
                glow.dispose();
            }
        }
        cinders(g,t,false);
    }
    // Advect a periodic, multi-scale field upward and vary hue with its density.
    private static BufferedImage flame(double time) {
        int w=108,h=86;
        BufferedImage tile=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        for (int y=0;y<h;y++) {
            double v=1-y/(double)(h-1);
            double offset=.036*sin(10*v-3*time)+.018*cos(17*v-4*time);
            for (int x=0;x<w;x++) {
                double u=x/(double)(w-1);
                double p=u+offset*v+.021*sin(u*30-2*time+v*12);
                double n=.142*sin(p*28+v*3-time)+.092*sin(p*68+v*8-time*3)
                        +.108*sin(p*55-v*15+time*4)+.054*cos(p*129+v*31-time*5)
                        +.029*sin(p*173+v*54-time*7);
                double heat=.55+n-v-.25*abs(.5-u)+.045*sin(9*p+v*14-2*time);
                if (heat<-.14) continue;
                double edge=min(1,5*min(u,1-u))*min(1,v*5)*min(1,(1-v)*8);
                int a=(int)(edge*min(196,max(0,(heat+.14)*560)));
                int green=(int)min(241,86+max(0,heat)*444);
                int blue=(int)min(158,21+max(0,heat-.22)*472);
                tile.setRGB(x,y,a<<24 | 0xff0000 | green<<8 | blue);
            }
        }
        return tile;
    }
    void cinders(Graphics2D g,double t,boolean near) {
        for (int i=0;i<(near?38:118);i++) {
            int[] source=SOURCES[i%5];
            double u=(i*.618+t*(.21+.03*(i%8)))%1;
            double drift=sin(i*9+t*2.4+u*3);
            double x=source[0]+95*cos(i*4)+(near?342:134)*u+22*drift;
            double y=source[1]+(near?176:0)-u*(460+i%13*19);
            if (x<0 || x>1290 || y<0) continue;
            double size=(near?3.4:1.8)+.72*drift;
            int alpha=(int)(235*sin(PI*u));
            if (near && i%3==0) SnowStage.glow(g,(int)x,(int)y,12,0xff6119,alpha/2);
            g.setColor(new Color(255,121+i%126,54,alpha));
            g.fill(new Ellipse2D.Double(x,y,size,size*1.63));
        }
    }
}
