package com.battle;

import com.domain.Consumable;
import java.util.*;
import static com.battle.Boss.Move.*;
import static com.battle.Battle.Card;

/** Deterministic checks of each independent life, forecast, reward and turn boundary. */
public final class BossTest {
    private static void check(boolean passed,String reason) {
        if (!passed) throw new AssertionError(reason);
    }
    private static Battle encounter(int number) {
        Battle b=new Battle("苍介",5,13,2,Battle.Hero.SOSUKE);
        b.wins=number-1;
        b.random.setSeed(number);
        b.startNext(true);
        return b;
    }
    private static Battle.Play play(Battle b,Card card,int damage) {
        var choice=new Battle.Choice(card,damage,"",1,false);
        b.hand=List.of(choice,choice,choice);
        return b.turn(b.sealed==0?1:0);
    }
    private static Battle.Play strike(Battle b,int damage) { return play(b,Card.DRAW,damage); }
    private static void schedule() {
        for(int n=1;n<=40;n++) {
            Battle b=encounter(n);
            if(n%5!=0) {
                check(b.type<4 && b.boss==null,"unexpected boss");
                if(n<5) check(b.type==n-1,"trial order");
                continue;
            }
            boolean saint=n%10==5;
            check(b.type==(saint?4:5),"boss order");
            int cycle=(n-1)/10;
            int[] attacks=saint?new int[]{32,40}:new int[]{36,43,50};
            int[] defense=saint?new int[]{16,10}:new int[]{20,16,10};
            Boss.Move[] first=saint?new Boss.Move[]{CUT,TRIPLE}:new Boss.Move[]{LUNAR,DARK,JUDGMENT};
            for(int i=0;i<first.length;i++){
                int max=(saint || i==0 ?160:200)+cycle*60;
                check(b.enemy==max && b.foe.hp()==max && b.state().barsLeft()==first.length-i,"life scaling");
                check(b.foe.atk()==attacks[i]+cycle*(saint?12:15)
                        && b.foe.def()==defense[i]+cycle*(saint?5:6),"stat scaling");
                check(b.boss.move==first[i],"opener");
                var p=strike(b,5000);
                check(p.dealt()==max && p.suffered()==0 && p.impact().enemy()==0,"capped damage");
                check(p.transition()==(i<first.length-1),"wrong ending");
                if(p.transition()) {
                    try {b.reward();throw new AssertionError("early reward");}
                    catch(IllegalStateException expected) {}
                    check(b.wins==n-1 && b.bagSize()==0 && b.hand.size()==3,"early settlement");
                }
            }
            check(b.enemy==0 && b.state().barsLeft()==0 && b.hand.isEmpty(),"last bar");
        }
    }
    private static void weights(Battle b,Map<Boss.Move,Integer> expected) {
        Map<Boss.Move,Integer> actual=new EnumMap<>(Boss.Move.class);
        for(int i=0;i<100;i++)actual.merge(b.boss.nextMove(i),1,Integer::sum);
        check(actual.equals(expected),"move weights "+actual);
    }
    private static void plans() {
        Battle b=encounter(5);
        weights(b,Map.of(CUT,40,REVERSE,35,DRAW,15,WALL,10));
        b.boss.begin(WALL);
        weights(b,Map.of(CUT,65,REVERSE,35));
        strike(b,b.enemy);
        weights(b,Map.of(TRIPLE,35,REVERSE,25,DRAIN,25,ECLIPSE,15));
        b.boss.begin(ECLIPSE);
        check(b.boss.nextMove(99)==TRIPLE,"repeated eclipse");
        b=encounter(10);
        weights(b,Map.of(LUNAR,35,MIRROR,25,RAIN,30,HIDE,10));
        b.boss.begin(HIDE);
        check(b.boss.nextMove(99)==LUNAR,"repeated hide");
        strike(b,b.enemy);
        weights(b,Map.of(DARK,45,SOUL,35,MARK,10,LOCK,10));
        b.boss.begin(LOCK);
        check(b.boss.nextMove(80)==DARK && b.boss.nextMove(99)==DARK,"repeated control");
        strike(b,b.enemy);
        weights(b,Map.of(JUDGMENT,60,COLLAPSE,40));
    }
    private static void saint() {
        Battle b=encounter(5);
        b.boss.begin(DRAW);
        check(strike(b,29).suffered()==0 && b.state().threat()==62,"two chances");
        check(strike(b,31).suffered()==0 && b.boss.move==STUN,"break at 60");
        check(strike(b,1).hits()==0,"one stun");
        b.boss.begin(DRAW);
        strike(b,10);
        check(strike(b,10).suffered()==62 && b.boss.phase==1,"first bar must reach zero");
        b.boss.begin(WALL);
        strike(b,1);
        check(b.preview(Card.DRAW).damage()==7,"60% guard");
        b.boss.begin(DRAW);
        b.mp=71;
        int hp=b.hp;
        var p=play(b,Card.FLASH,111);
        check(p.transition() && b.hp==hp && b.mp==61 && !b.boss.guarding(),"phase recovery");
        check(b.hand.stream().noneMatch(c->c.card()==Card.FLASH),"immediate flash");
        b.hp=b.maxHP;
        b.boss.begin(ECLIPSE);
        check(strike(b,1).suffered()==22 && b.bagLocked(),"eclipse slash");
        b.boss.begin(DRAIN);
        check(strike(b,1).suffered()==38 && b.enemy==160 && !b.bagLocked(),"drain cap");
        b.boss.begin(DRAIN);
        check(strike(b,80).suffered()==38 && b.enemy==95 && b.boss.move==FINISH,"announce after drain");
        check(b.boss.view().remaining()==2 && strike(b,1).suffered()==0 && b.state().threat()==98,"finisher charge");
        b.hp=150;
        check(strike(b,1).suffered()==98 && b.boss.move!=FINISH,"one finisher");
        b=encounter(5);
        strike(b,160);
        check(strike(b,80).hits()==3 && b.boss.move==FINISH,"must resolve opening triple");
        strike(b,25);strike(b,35);
        check(b.boss.move==STUN && strike(b,1).hits()==0 && b.boss.move!=FINISH,"finisher stun");
    }
    private static void emperor() {
        Battle b=encounter(10);
        b.boss.begin(HIDE);
        strike(b,1);
        b.boss.begin(LUNAR);
        var twice=b.preview(Card.DOUBLE);
        check(twice.firstHit()==1 && twice.damage()==10,"first strike only");
        b.boss.begin(MIRROR);
        check(b.preview(Card.DOUBLE).damage()==5,"mirror and hide");
        b.mp=30;
        check(play(b,Card.PARRY,159).transition() && b.enemy==200 && b.mp==50,"new life");
        check(!b.boss.guarding() && b.hand.stream().anyMatch(Battle.Choice::combo),"clear hide, retain chain");
        b.boss.begin(LOCK);
        check(strike(b,1).suffered()==23 && b.sealed>=0,"seal slash");
        var sealed=b.hand.get(b.sealed);
        check(b.hand.stream().anyMatch(c->c!=sealed && c.card().free()),"free card");
        try { b.turn(b.sealed); throw new AssertionError("sealed card"); }
        catch (IllegalArgumentException expected) { }
        b.boss.begin(SOUL);
        strike(b,1);
        check(b.mp==35 && b.sealed==-1 && b.boss.move==ARRAY,"third turn array");
        b.hp=b.maxHP;
        strike(b,19);
        var attack=strike(b,22);
        check(attack.hits()==4 && attack.suffered()==60,"cumulative sword destruction");
        b.hp=b.maxHP;
        strike(b,1);
        check(b.boss.move==ARRAY,"sixth turn array");
        strike(b,65);strike(b,55);
        check(b.boss.move==STUN && strike(b,1).hits()==0 && b.boss.move==ARRAY,"stun then ninth turn");
        check(play(b,Card.BREATH,999).transition() && b.enemy==200 && b.mp==75,"cancel array, no +40");
        check(b.hand.stream().anyMatch(c->c.card()==Card.SLASH && c.combo()),"breath across phase");
        b.hp=b.maxHP;
        check(strike(b,120).suffered()==64 && b.boss.move==FALL,"judgment before moonfall");
        for (int n=3;n>=2;n--)
            check(b.state().boss().remaining()==n && strike(b,1).suffered()==0,"countdown");
        b.hp=b.maxHP=400;
        check(play(b,Card.PARRY,1).suffered()==300 && b.hp==100,"true damage");
        strike(b,1);
        check(b.boss.move!=FALL && b.boss.phase==3,"no repeat");
        b=encounter(10);
        strike(b,160);
        b.boss.begin(MARK);
        check(strike(b,1).suffered()==23,"brand slash");
        b.boss.begin(LOCK);
        check(strike(b,1).suffered()==27 && b.sealed>=0,"brand amplifier");
        strike(b,999);
        check(b.sealed==-1 && b.state().threat()==64 && b.boss.view().remaining()==0,"clear control");
    }
    private static void rewards() {
        Battle b=encounter(5);
        strike(b,160);strike(b,160);
        b.hp=b.mp=10;
        b.reward();
        check(b.count(Consumable.SOUP)==1 && b.hp==60 && b.mp==60,"saint supplies");
        check(b.offers().stream().anyMatch(c->c.card().rarity.ordinal()>=2),"premium");
        b.learn(0);
        b.wins=9;
        b.startNext(false);
        check(b.preview(Card.BURIAL).damage()>=102,"half defense");
        strike(b,160);strike(b,200);
        check(b.boss.domain() && b.use(Consumable.SOUP)==35,"domain");
        strike(b,200);
        b.reward();
        check(b.hp==b.maxHP && b.mp==100 && b.count(Consumable.SOUP)==2,"full restore");
        b.learn(0);
        b.start(Boss.EMPEROR);
        b.hp=70;
        b.boss.begin(MIRROR);
        var divine=b.preview(Card.DIVINE);
        check(divine.damage()>=140,"ignore mitigation");
        b.enemy=23;
        b.hand=List.of(divine);
        var life=b.turn(0);
        check(life.transition() && life.healed()==4 && b.hp==74 && b.mp==80,"actual mythic drain");
        strike(b,b.enemy);
        check(b.mp==100 && b.count(Consumable.SOUP)==2,"keep supplies");
        for(int i=0;i<20;i++) {
            check(b.hand.stream().noneMatch(c->c.card()==Card.DIVINE),"mythic twice");
            b.boss.begin(STUN);strike(b,1);
        }
    }
    public static void main(String[] args) {
        schedule();plans();saint();emperor();rewards();
        System.out.println("PASS boss bars, weights, finishers, interruptions, control, rewards, mythic");
    }
}
