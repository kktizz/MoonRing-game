package com.scene;

import com.battle.Battle;
import java.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/** Checks timing and moving scenery without a sound card or an open game window. */
public final class EffectsTest {
    private static void require(boolean test,String reason) {
        if (!test) throw new AssertionError(reason);
    }
    private static void cues(DuelAnimation animation,int opponent,Battle.Card card,boolean win) {
        var b=new Battle("绯月",5,13,2);
        b.start(opponent);
        b.skill=false;
        b.enemy=win ? 8 : 38;
        b.hand=java.util.List.of(new Battle.Choice(card,16,card.effect,1,false));
        var move=b.turn(0);
        for (int interval:new int[]{16,193,3000}) {
            var sounds=new ArrayList<String>();
            int previous=-1;
            for (int now=0;previous<animation.duration(move);now+=interval) {
                animation.cues(sounds::add,move,previous,now,true);
                previous=now;
            }
            var voices=sounds.stream().filter(name->name.startsWith("down") || name.startsWith("voice/")).toList();
            String line="voice/lose"+opponent;
            require(voices.equals(win ? java.util.List.of(line) : java.util.List.of()),
                    "wrong voice or event count "+sounds);
            if (win) {
                require(sounds.get(sounds.size()-1).equals(line),"voice before last contact");
                if (card==Battle.Card.DOUBLE)
                    require(Collections.frequency(sounds,"steel")==2,"missing second strike");
            }
        }
    }
    private static int layer(Weather weather,int index,boolean front,double time) {
        var frame=new BufferedImage(640,360,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=frame.createGraphics();
        g.scale(.5,.5);
        if (front) weather.foreground(g,index,time);
        else weather.behind(g,index,time,0);
        g.dispose();
        return Arrays.hashCode(frame.getRGB(0,0,640,360,null,0,640));
    }
    public static void main(String[] args) {
        var animation=new DuelAnimation(new Cast());
        var weather=new Weather();
        for (int i=0;i<4;i++) {
            for (Battle.Card card:Battle.Card.values()) {
                cues(animation,i,card,true);
                cues(animation,i,card,false);
            }
            for (boolean front:new boolean[]{false,true}) {
                int a=layer(weather,i+1,front,2.8);
                require(a!=layer(weather,i+1,front,3.17),"static weather "+i);
                require(a==layer(weather,i+1,front,2.8),"nondeterministic layer "+i);
            }
        }
        System.out.println("PASS 288 cue timelines and 8 dynamic layers");
    }
}
