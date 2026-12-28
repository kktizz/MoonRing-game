package com.scene;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;

public final class Cast {
    public final BufferedImage sky = load("night"), rail = load("rail");
    final BufferedImage[] idle = new BufferedImage[5];
    final BossArt bosses=new BossArt();
    final BufferedImage[] moves = new BufferedImage[6];
    final BufferedImage[] wind = new BufferedImage[4], strike = new BufferedImage[4];

    public final BufferedImage title=load("title"), art=load("art"), places=load("places");
    final BufferedImage[] motion=new BufferedImage[24];
    final BufferedImage[] hurt=new BufferedImage[4], down=new BufferedImage[4];
    final BufferedImage[] ronin=new BufferedImage[30];
    public final BufferedImage heroes=load("heroes"),roninArt=load("ronin-art"),relics=load("relics");

    public Cast() {
        BufferedImage sheet = load("lineup");
        idle[0] = frame(sheet,0,58,405,742);
        idle[1] = frame(sheet,407,0,804,742,
                407,0,804,0,804,429,777,448,777,742,407,742);
        idle[2] = frame(sheet,780,150,1246,742,
                809,150,1235,150,1235,405,1246,555,1216,741,780,741,780,442,809,439);
        idle[3] = frame(sheet,1220,0,1716,742,
                1236,0,1716,0,1716,410,1680,523,1692,742,1220,742,1252,558,1236,371);
        idle[4] = frame(sheet,1698,40,2116,742,
                1718,40,2116,40,2116,742,1698,742,1698,455,1718,399);
        sheet = load("reaction");
        int[] edges={0,450,887,1333,1774};
        for (int i=0;i<4;i++) {
            hurt[i]=frame(sheet,edges[i],25,edges[i+1],460);
            down[i]=frame(sheet,edges[i],550,edges[i+1],857);
        }
        sheet = load("motion");
        for (int i=0;i<4;i++) motion[i]=frame(sheet,i*362,0,(i+1)*362,351);
        motion[4]=frame(sheet,0,363,362,714);
        motion[5]=frame(sheet,362,450,724,704);
        motion[6]=frame(sheet,724,368,1086,711);
        motion[7]=frame(sheet,1086,362,1448,714);
        motion[8]=frame(sheet,0,716,362,1086);
        motion[9]=frame(sheet,362,736,724,1060);
        motion[10]=frame(sheet,724,813,1112,1079);
        motion[11]=frame(sheet,1114,723,1448,1086);
        sheet = load("stances");
        for (int i=0;i<8;i++) {
            int top=i<4 ? 0 : (i==4 ? 450 : 362);
            motion[i+12]=frame(sheet,i%4*362,top,(i%4+1)*362,i<4 ? 358 : 716);
        }
        motion[20]=frame(sheet,0,722,362,1074);
        motion[21]=frame(sheet,362,722,711,1068,362,722,711,722,711,974,684,1068,362,1068);
        motion[22]=frame(sheet,696,769,1106,1062,721,769,1106,769,1106,926,1060,926,1060,1062,696,1062,696,953,721,932);
        motion[23]=frame(sheet,1089,793,1448,1063,1112,793,1448,793,1448,1063,1089,1063,1089,938,1112,915);
        sheet = load("forms");
        moves[0] = frame(sheet,9,156,462,487);
        moves[1] = frame(sheet,511,81,998,487);
        moves[2] = frame(sheet,1065,8,1504,487);
        moves[3] = frame(sheet,0,603,615,997,
                0,603,615,603,615,739,503,755,503,997,0,997);
        moves[4] = frame(sheet,515,600,1022,997,
                620,600,1022,600,1022,997,515,997,515,750,620,742);
        moves[5] = frame(sheet,1050,525,1504,997);
        sheet = load("rivals");
        wind[0] = frame(sheet,45,0,394,472);
        wind[1] = frame(sheet,475,195,864,472);
        wind[2] = frame(sheet,925,0,1310,472);
        wind[3] = frame(sheet,1416,0,1746,472);
        strike[0] = frame(sheet,4,549,477,881,
                4,549,446,549,446,714,477,741,477,881,4,881);
        strike[1] = frame(sheet,448,546,868,842,
                448,546,868,546,868,842,477,842,448,708);
        strike[2] = frame(sheet,883,540,1357,881,
                883,540,1327,540,1327,763,1357,855,1357,881,883,881);
        strike[3] = frame(sheet,1333,535,1774,887,
                1333,535,1774,535,1774,887,1360,887,1333,739);
        sheet=load("ronin");
        for (int i=0;i<4;i++) ronin[i]=frame(sheet,i*362,0,i*362+362,359);
        ronin[4]=frame(sheet,18,368,322,715);
        ronin[5]=frame(sheet,367,467,684,710);
        ronin[6]=frame(sheet,736,371,1074,715);
        ronin[7]=frame(sheet,1118,369,1386,715);
        ronin[8]=frame(sheet,22,718,321,1086);
        ronin[9]=frame(sheet,348,760,706,1068);
        ronin[10]=frame(sheet,712,840,1106,1086);
        ronin[11]=frame(sheet,1110,719,1430,1086);
        roninAttacks();
    }

    private void roninAttacks() {
        BufferedImage sheet=load("ronin-stances");
        for (int i=0;i<8;i++) {
            int x=i%4*362,y=i/4*362;
            ronin[12+i]=frame(sheet,x,i==4?448:y,x+362,y+358);
        }
        ronin[20]=frame(sheet,13,722,338,1074);
        ronin[21]=frame(sheet,345,733,710,1070,345,733,710,733,710,849,663,849,663,1070,345,1070);
        ronin[22]=frame(sheet,692,770,1101,1062,720,770,1101,770,1101,884,1051,884,1051,1062,692,1062,692,857,720,857);
        ronin[23]=frame(sheet,1083,799,1421,1069,1104,799,1421,799,1421,1069,1083,1069,1083,935,1104,935);
        sheet=load("ronin-forms");
        ronin[24]=frame(sheet,12,145,435,488);
        ronin[25]=frame(sheet,504,87,970,488);
        ronin[26]=frame(sheet,1048,6,1511,488);
        ronin[27]=frame(sheet,6,601,606,1001,6,601,606,601,606,749,506,749,506,1001,6,1001);
        ronin[28]=frame(sheet,514,616,1023,1001,613,616,1023,616,1023,1001,514,1001,514,752,613,752);
        ronin[29]=frame(sheet,1057,523,1504,1002);
    }

    // Keep extended sword tips and trailing sleeves on their own side of the atlas boundary.
    private BufferedImage frame(BufferedImage atlas, int x, int y, int endX, int endY, int... outline) {
        BufferedImage sprite = new BufferedImage(endX-x, endY-y, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = sprite.createGraphics();
        g.translate(-x,-y);
        if (outline.length > 0) {
            Polygon shape = new Polygon();
            for (int i=0; i<outline.length; i+=2) shape.addPoint(outline[i],outline[i+1]);
            g.clip(shape);
        }
        g.drawImage(atlas,0,0,null);
        g.dispose();
        return sprite;
    }
    static BufferedImage load(String name) {
        String path = "assets/"+name+".png";
        try (InputStream stream = Cast.class.getResourceAsStream("/"+path)) {
            return stream == null ? ImageIO.read(new File(path)) : ImageIO.read(stream);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
