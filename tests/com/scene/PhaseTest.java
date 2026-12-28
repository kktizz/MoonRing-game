package com.scene;

import com.audio.BattleSpeech;
import com.battle.Battle;
import com.battle.Boss;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;

/** Timeline checks use the same art, move snapshots and WAV assets as the desktop client. */
public class PhaseTest {
    private static final DuelAnimation animation=new DuelAnimation(new Cast());
    private static final BufferedImage canvas=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
    private static void check(boolean ok,String what) {
        if (!ok) throw new AssertionError(what);
    }
    static Battle fight(int type) {
        Battle b=new Battle("绯月",15,13,2);
        b.random.setSeed(38);
        b.start(type);
        return b;
    }
    static Battle.Play play(Battle b,Battle.Card card,int damage) {
        b.hand=List.of(new Battle.Choice(card,damage,"",1,false));
        return b.turn(0);
    }
    static List<String> cues(Battle.Play p,int interval) {
        List<String> sounds=new ArrayList<>();
        for(int t=-1;t<animation.duration(p);t+=interval) animation.cues(sounds::add,p,t,t+interval,false);
        return sounds;
    }
    private static void render(Battle.Play p,int time) {
        Graphics2D g=canvas.createGraphics();
        animation.paint(g,p,time,false);
        g.dispose();
    }
    static void change(Battle.Play p,List<String> expected) {
        check(p.transition() && p.hits()==0 && p.suffered()==0,"transition should cancel retaliation");
        check(p.impact().enemy()==0 && p.after().enemy()==p.after().enemyMax(),"empty then full");
        check(p.after().barsLeft()==p.before().barsLeft()-1,"exactly one life");
        check(animation.endingAt(p)==Integer.MAX_VALUE,"premature victory");
        for(int hop:new int[]{16,131,20000}) {
            var voices=cues(p,hop).stream().filter(v->v.startsWith("voice/")).toList();
            check(voices.equals(expected),"transition speech "+voices);
        }
        var phases=new LinkedHashSet<Integer>();
        int last=0,health=0;
        boolean refilling=false;
        for (int t=0;t<animation.duration(p);t+=71) {
            var a=animation.change(p,t);
            if (a!=null) {
                phases.add(a.shownPhase());
                check(a.shownPhase()>=last,"out of order");
                check(a.speech().millis()>1000,"missing transition recording "+a.speech().key());
                check(a.length()>=a.speech().millis()+Ascension.TALK,"truncated line");
                int shown=a.barHealth(p.after().enemyMax());
                check(shown>=health && shown<=p.after().enemyMax(),"bar range");
                if (shown>0 && shown<p.after().enemyMax()) refilling=true;
                health=shown;
                last=a.shownPhase();
            }
            render(p,t);
        }
        check(phases.size()==expected.size()+1,"skipped costume");
        check(refilling && health==p.after().enemyMax(),"bar did not refill");
        check(last==p.after().boss().phase(),"last pose");
        check(animation.snapshot(p,animation.duration(p)-1).equals(p.after()),"end snapshot");
    }
    public static void main(String[] args) {
        Battle b=fight(Boss.SAINT);
        change(play(b,Battle.Card.DOUBLE,160),List.of("voice/saint2"));
        var finish=play(b,Battle.Card.DRAW,80);
        check(!finish.transition() && b.boss.phase==2 && b.boss.move==Boss.Move.FINISH,"third Saint phase");
        check(cues(finish,3000).stream().noneMatch(s->s.startsWith("voice/")),"repeated change");
        b=fight(Boss.EMPEROR);
        change(play(b,Battle.Card.SLASH,999),List.of("voice/emperor2"));
        check(b.enemy==200 && b.boss.phase==2,"overkill skipped a bar");
        b.hand=List.of(new Battle.Choice(Battle.Card.DOUBLE,450,"",1,false,225));
        var cut=b.turn(0);
        change(cut,List.of("voice/emperor3"));
        check(Collections.frequency(cues(cut,16),"steel")==1,"extra cut after bar break");
        for (int type=0;type<=Boss.EMPEROR;type++) {
            for (boolean lose:new boolean[]{true,false}) {
                b=fight(type);
                while(lose && b.boss!=null && b.state().barsLeft()>1) play(b,Battle.Card.DRAW,b.enemy);
                if (b.boss!=null) b.boss.begin(type==Boss.SAINT?Boss.Move.CUT:Boss.Move.LUNAR);
                b.skill=false;
                if (!lose) b.hp=1;
                var end=play(b,Battle.Card.DRAW,lose?b.enemy:1);
                var speech=BattleSpeech.ending(end.after());
                check(speech.key().equals("voice/"+(lose?"lose":"win")+type),"outcome mapping");
                check(!end.transition() && animation.endingAt(end)>animation.lastHit(end),"fatal blow timing");
                check(speech.millis()>1000,"missing recording "+speech.key());
                check(animation.duration(end)>animation.endingAt(end)+speech.millis(),"short end");
                for(int hop:new int[]{16,371,9000})
                    check(Collections.frequency(cues(end,hop),speech.key())==1,"replayed line");
                render(end,animation.duration(end)-1);
            }
        }
        for (Boss.Move move:Boss.Move.values()) {
            int type=move.ordinal()<=Boss.Move.FINISH.ordinal()?Boss.SAINT:Boss.EMPEROR;
            b=fight(type);
            if (type==Boss.SAINT && move.ordinal()>=Boss.Move.TRIPLE.ordinal())
                play(b,Battle.Card.DRAW,b.enemy);
            if (type==Boss.EMPEROR && move.ordinal()>=Boss.Move.DARK.ordinal())
                play(b,Battle.Card.DRAW,b.enemy);
            if (type==Boss.EMPEROR && move.ordinal()>=Boss.Move.JUDGMENT.ordinal())
                play(b,Battle.Card.DRAW,b.enemy);
            b.boss.begin(move);
            while(b.boss.view().remaining()>1) play(b,Battle.Card.DRAW,1);
            var attack=play(b,Battle.Card.DRAW,1);
            if (move==Boss.Move.ARRAY) check(attack.hits()==6,"sword count");
            for (int t=animation.reply(attack)-330;t<animation.duration(attack);t+=89) render(attack,t);
        }
        System.out.println("PASS three changes, threshold crossing, twelve outcomes and all boss moves");
    }
}
