package com.battle;

import com.domain.Consumable;
import java.util.*;

// Standalone rules regression test. No GUI, account files or external libraries required.
public final class BattleTest {
    static void require(boolean condition,String message) {
        if (!condition) throw new AssertionError(message);
    }
    static int slot(List<Battle.Choice> cards,Battle.Card card) {
        for (int i=0;i<cards.size();i++) if (cards.get(i).card()==card) return i;
        return -1;
    }
    static void hand(Battle b) {
        require(b.hand.size()==3,"hand size");
        require(b.hand.stream().map(Battle.Choice::card).distinct().count()==3,"duplicate");
        require(b.hand.stream().filter(c->c.card().highDamage()).count()<=1,"multiple burst cards");
        require(b.hand.stream().anyMatch(c -> c.card().mana+c.card().blood==0),"no free choice");
        for (var c:b.hand) require(b.hp>c.card().blood && b.mp>=c.card().mana,"unaffordable");
    }
    static void sample(int seed,Set<Battle.Card> seen) {
        Battle b=new Battle("test",5,13,2);
        b.random.setSeed(seed);
        b.start(seed%4);
        for (int fight=0;fight<10;fight++) {
            while (b.hp>0 && b.enemy>0) {
                hand(b);
                int n=b.random.nextInt(3);
                var choice=b.hand.get(n);
                var card=choice.card();
                seen.add(card);
                int hp=b.hp,mp=b.mp,enemy=b.enemy;
                var p=b.turn(n);
                require(p.dealt()==Math.min(enemy,choice.damage()),"preview");
                require(b.enemy+p.dealt()==enemy,"hit");
                require(hp-card.blood+p.healed()-p.suffered()==b.hp,"hp");
                require(b.hp>=0 && b.hp<=b.maxHP && b.mp>=0 && b.mp<=100,"bounds");
                require(b.mp==Math.min(100,mp-card.mana+(card==Battle.Card.BREATH ? 20 : 0)),"mp");
                int incoming=p.before().threat();
                if (card==Battle.Card.PARRY) incoming=(incoming*3+9)/10;
                if (card==Battle.Card.STEP || card==Battle.Card.COUNTER || b.enemy==0) incoming=0;
                require(p.suffered()==Math.min(incoming,p.impact().hp()),"retaliation");
                if (card==Battle.Card.COUNTER) require((choice.damage()>0)==p.counter(),"counter");
                if (card==Battle.Card.DOUBLE)
                    require(p.firstStrike().enemy()==enemy-p.dealt()/2,"second cut");
                if (b.hp>0 && b.enemy>0) {
                    if (card.highDamage()) require(slot(b.hand,card)<0,"consecutive burst");
                    if (card==Battle.Card.PARRY || (card==Battle.Card.BREATH && b.hp>10))
                        require(b.hand.stream().anyMatch(Battle.Choice::combo),"combo priority");
                    if (card==Battle.Card.STEP)
                        require(b.hand.stream().allMatch(c -> c.combo() || c.damage()==0),"step bonus");
                }
            }
            require(b.hand.isEmpty(),"hand after duel");
            if (b.hp==0) break;
            int size=b.state().deckSize();
            b.reward();
            var offers=b.offers();
            require(offers.size()==3 && offers.stream().map(Battle.Choice::card).distinct().count()==3,"draft");
            require(offers.stream().filter(c->c.card().highDamage()).count()<=1,"multiple high damage offers");
            int n=b.random.nextInt(3);
            var pick=offers.get(n);
            b.learn(n);
            require(b.offers().isEmpty() && b.state().deckSize()==size+(pick.level()==1?1:0),"learn");
            try { b.reward(); throw new AssertionError("double reward"); }
            catch (IllegalStateException expected) { /* once per win */ }
            b.start((seed+fight+1)%4);
            int index=slot(b.hand,pick.card());
            if (!pick.card().highDamage() || b.hand.stream().anyMatch(c->c.card().highDamage()))
                require(index>=0 && b.hand.get(index).level()==pick.level(),"opening");
        }
    }
    static void rare() {
        Battle b=new Battle("test",5,13,2);
        require(b.hp==150 && b.atk==35 && b.def==2 && b.mp==100,"default build");
        require(new Battle("test",0,20,0).atk==42 && new Battle("test",8,12,0).atk==34,"attack curve");
        b.random.setSeed(18);
        int trials=12000,flash=0,burst=0;
        for(int i=0;i<trials;i++) {
            b.wins=3;
            b.start(0);
            b.enemy=0;
            b.reward();
            if (slot(b.offers(),Battle.Card.FLASH)>=0) flash++;
            if (b.offers().stream().anyMatch(c->c.card().highDamage())) burst++;
        }
        require(Math.abs(flash/(double)trials-.05)<.01 && Math.abs(burst/(double)trials-.4)<.02,"reward rates");
        for (int kinds=1;kinds<=4;kinds++) {
            int n=0;
            for (int i=0;i<trials;i++) {
                b.start(2);
                if(b.hand.stream().anyMatch(c->c.card().highDamage()))n++;
            }
            double expected=kinds==1?.30:kinds==2?.45:.55;
            require(Math.abs(n/(double)trials-expected)<.02,"hand rate for "+kinds);
            if(kinds==4) break;
            Battle.Card next=List.of(Battle.Card.FLASH,Battle.Card.BLOOD,Battle.Card.MOON).get(kinds-1);
            int index=-1;
            for(int attempt=0;attempt<1000 && index<0;attempt++) {
                b.wins=0;
                b.start(0);
                b.enemy=0;
                b.reward();
                index=slot(b.offers(),next);
            }
            require(index>=0,"missing reward "+next);
            b.learn(index);
        }
        b.start(2);
        require(b.preview(Battle.Card.FLASH).damage()==99,"legendary pierces");
        b.wins=2;
        b.enemy=0;
        b.reward();
        require(b.hp==175 && b.maxHP==175 && b.atk==39 && b.def==4,"growth");
        b.mp=0;
        b.hp=1;
        b.start(0);
        hand(b);
        require(b.hand.stream().allMatch(c->c.card().mana+c.card().blood==0),"emergency hand");
    }
    static void bag() {
        Battle b=new Battle("test",5,13,2);
        b.random.setSeed(71);
        b.start(0);
        b.hp-=60;
        require(b.use(Consumable.PEACH)==0 && b.hp==90,"empty bag");
        for (int i=0;i<200;i++) {
            int before=b.bagSize();
            b.enemy=0;
            b.reward();
            require(b.bagSize()==before+(b.dropMessage().isEmpty()?0:1),"drop notification");
            b.learn(0);
            b.start(0);
            require(b.dropMessage().isEmpty(),"stale drop");
        }
        require(b.bagSize()>40 && b.bagSize()<80,"drop frequency");
        b.hp-=60;
        b.enemy=0;
        int size=b.bagSize();
        require(b.use(Consumable.PEACH)==0 && b.bagSize()==size,"no items between fights");
        b.hp=b.maxHP;
        b.start(0);
        var hand=b.hand;
        var full=b.state();
        int slot=0;
        for (Consumable item:Consumable.ALL) {
            int count=b.count(item);
            require(count>=2,"stack "+item);
            require(b.use(item)==0 && b.count(item)==count,"full health");
            int amount=10*(++slot);
            b.hp-=amount;
            require(b.use(item)==amount && b.count(item)==count-1,"healing "+item);
            b.hp-=3;
            require(b.healing(item)==3 && b.use(item)==3 && b.count(item)==count-2,"cap "+item);
            require(b.state().equals(full) && b.hand==hand,"item changed turn");
        }
        b.hp=0;
        require(b.use(Consumable.SOUP)==0 && b.hp==0,"revival");
        require(new Battle("test",5,13,2).bagSize()==0,"bag leaked across runs");
    }
    public static void main(String[] args) {
        Set<Battle.Card> seen=EnumSet.noneOf(Battle.Card.class);
        for (int seed=0;seed<1000;seed++) sample(seed,seen);
        require(seen.equals(EnumSet.range(Battle.Card.DRAW,Battle.Card.FLASH)),"ordinary rewards "+seen);
        rare();
        bag();
        System.out.println("PASS 1000 seeds, "+seen.size()+" cards");
    }
}
