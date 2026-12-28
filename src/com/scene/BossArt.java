package com.scene;

import com.battle.Boss;
import com.ui.SnowStage;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Atlas order: ready, windup, contact, follow-through, hit, defeat. */
public final class BossArt {
    record Frame(BufferedImage image,int pivot,int floor,double scale) {
        void draw(Graphics2D g,int x,int jump) {
            int y=SnowStage.FLOOR-jump;
            g.drawImage(image,x-(int)Math.round(pivot*scale),y-(int)Math.round(floor*scale),
                    (int)Math.round(image.getWidth()*scale),(int)Math.round(image.getHeight()*scale),null);
        }
    }
    // Row break and two gutters per row. Each pose has its own planted foot origin.
    private static Frame[] read(String file,int split,int a,int b,int c,int d,int... anchors) {
        BufferedImage sheet=Cast.load("boss/"+file);
        if (file.equals("emperor-2")) brokenMask(sheet);
        int w=sheet.getWidth(),h=sheet.getHeight();
        int[] cuts={0,a,b,w,0,c,d,w};
        Frame[] frames=new Frame[6];
        for (int n=0;n<6;n++) {
            int i=n+n/3,x=cuts[i],y=n<3?0:split,right=cuts[i+1],bottom=n<3?split:h;
            BufferedImage tile=new BufferedImage(right-x,bottom-y,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g=tile.createGraphics();
            g.drawImage(sheet,-x,-y,null);
            g.dispose();
            frames[n]=new Frame(tile,anchors[n*3]-x,anchors[n*3+1]-y,anchors[n*3+2]/1000.);
        }
        return frames;
    }
    // Reveal the exposed eye along a jagged break, keeping the nose guard and brow.
    private static void brokenMask(BufferedImage sheet) {
        BufferedImage open=Cast.load("boss/emperor-open");
        Graphics2D g=sheet.createGraphics();
        int[][] openings={
                {219,62,229,52,232,55,244,43,245,57,238,65,236,61,225,72},
                {625,108,633,98,634,101,647,85,650,101,643,110,640,107,632,117},
                {1148,217,1158,206,1161,209,1175,195,1173,213,1167,220,1164,217,1156,226},
                {225,541,234,531,238,534,252,520,251,539,242,544,240,541,233,551},
                {782,545,786,539,798,543,799,540,814,545,806,553,796,551,794,554},
                {1201,771,1208,756,1212,757,1220,740,1229,747,1224,762,1220,760,1213,774}
        };
        for (int[] edges:openings) {
            Polygon edge=new Polygon();
            for(int i=0;i<edges.length;i+=2) edge.addPoint(edges[i],edges[i+1]);
            g.setClip(edge);
            g.drawImage(open,0,0,null);
        }
        g.dispose();
    }
    private final Frame[][] saint={
        read("saint-1",510,481,937,522,969,
                272,495,750, 753,495,769, 1270,491,765, 290,994,749, 758,991,775, 1315,988,755),
        read("saint-2",516,475,992,520,969,
                287,510,735, 733,506,783, 1274,498,737, 327,999,729, 767,998,768, 1276,991,787)
    };
    private final Frame[][] emperor={
        read("emperor-1",485,493,953,488,952,
                255,473,805, 712,470,824, 1287,465,822, 252,1002,788, 708,1002,822, 1285,990,852),
        read("emperor-2",477,505,1010,484,1001,
                254,470,804, 717,457,807, 1283,457,808, 260,1000,763, 719,985,828, 1309,979,852),
        read("emperor-3",567,547,993,541,1012,
                258,555,861, 748,556,812, 1280,508,853, 269,995,858, 762,993,888, 1289,979,893)
    };
    private final Frame[] unmask=read("saint-change",509,490,976,490,976,
            271,498,738, 761,498,738, 1251,498,738, 271,1012,738, 761,1012,738, 1251,1012,738);
    private final Frame[] disrobe=read("emperor-change",508,490,978,490,978,
            252,500,762, 730,500,762, 1222,500,762, 254,1015,762, 732,1015,762, 1220,1015,762);

    // The detached objects share an atlas cell with their release pose.
    // Keep moving them after the body settles into the next drawing.
    private record Prop(BufferedImage image,double x,double y,double scale) {}
    private static Prop detach(Frame f,int left,int top,int w,int h,int... contour) {
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        Polygon region=new Polygon();
        for(int i=0;i<contour.length;i+=2) region.addPoint(contour[i],contour[i+1]);
        Graphics2D g=image.createGraphics();
        g.translate(-left,-top);
        g.clip(region);
        g.drawImage(f.image(),0,0,null);
        g.dispose();
        Graphics2D source=f.image().createGraphics();
        source.setComposite(AlphaComposite.Clear);
        source.fill(region);
        source.dispose();
        return new Prop(image,(left+w*.5-f.pivot())*f.scale(),(top+h*.5-f.floor())*f.scale(),f.scale());
    }
    private final Prop mask=detach(unmask[3],142,8,60,69,142,8,202,8,202,54,172,77,142,77);
    private final Prop coat=detach(disrobe[2],327,148,230,222,
            429,152,557,148,557,370,337,370,327,254,406,226,439,220,426,182);
    private final Prop pin=detach(disrobe[4],331,14,56,34,331,14,387,14,387,48,356,45,331,34);

    void toss(Graphics2D g,Ascension change,int x) {
        double t=(change.age()-Ascension.BREAK)/1000.;
        if (t<0 || t>=1.25) return;
        Prop item=change.type()==Boss.SAINT?mask:change.phase()==2?coat:pin;
        boolean silk=item==coat;
        double drift=silk ? 265 : item==mask ? -225:175;
        double dy=silk ? 55*t*t-103*t : 790*t*t-148*t;
        double y=SnowStage.FLOOR+item.y()+dy;
        if (y>SnowStage.FLOOR-6) return;
        Graphics2D piece=(Graphics2D)g.create();
        piece.translate(x+item.x()+drift*t,y);
        piece.rotate(t*(silk?-.85:item==mask?-6:11));
        piece.scale(item.scale(),item.scale());
        piece.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1,(1.25-t)*3)));
        piece.drawImage(item.image(),-item.image().getWidth()/2,-item.image().getHeight()/2,null);
        piece.dispose();
    }
    Frame frame(int type,int phase,int pose) {
        return (type==Boss.SAINT?saint:emperor)[phase-1][pose];
    }
    Frame change(Ascension a) {
        int pose=a.pose();
        if (pose<0) return frame(a.type(),a.phase(),0);
        return a.type()==Boss.SAINT ? unmask[pose] : disrobe[(a.phase()-2)*3+pose];
    }
}
