package com.battle;

import java.util.Random;

/** One encounter, including its telegraphed move and effects lasting across hands. */
public final class Boss {
    public static final int SAINT=4, EMPEROR=5;

    public enum Move {
        CUT("沉月斩",100), REVERSE("逆袈裟",65,2), WALL("不动如山",0), DRAW("葬月一刀",200),
        TRIPLE("血月三连斩",50,3), DRAIN("饮血",100), ECLIPSE("月蚀",60), FINISH("终式·斩月",250),
        LUNAR("月华斩",100), MIRROR("镜花水月",70), RAIN("流光剑雨",45,3), HIDE("神隐",0),
        DARK("黑月连斩",80,2), ARRAY("六道剑阵",40,6), SOUL("噬魂",100), MARK("月蚀印记",60),
        LOCK("虚空封禁",60), JUDGMENT("神罚",130), COLLAPSE("天崩",160), FALL("终式·月陨",0),
        STUN("硬直",0);

        final String name;
        final int power,hits;
        Move(String name,int power) { this(name,power,1); }
        Move(String name,int power,int hits) { this.name=name; this.power=power; this.hits=hits; }
    }
    private record Option(Move move,int weight) {}
    private record Stage(String title,int hp,int attack,int defense,Move first,Option... choices) {
        Move roll(int value) {
            for (Option choice:choices) {
                value-=choice.weight;
                if (value<0) return choice.move;
            }
            throw new IllegalStateException("权重不足 100 " + title);
        }
    }
    private static final Stage[] SAINT_STAGES={
        new Stage("沉月",160,32,16,Move.CUT,
                new Option(Move.CUT,40),new Option(Move.REVERSE,35),new Option(Move.DRAW,15),new Option(Move.WALL,10)),
        new Stage("血月",160,40,10,Move.TRIPLE,
                new Option(Move.REVERSE,25),new Option(Move.TRIPLE,35),new Option(Move.DRAIN,25),new Option(Move.ECLIPSE,15))
    };
    private static final Stage[] EMPEROR_STAGES={
        new Stage("白月神君",160,36,20,Move.LUNAR,
                new Option(Move.LUNAR,35),new Option(Move.MIRROR,25),new Option(Move.RAIN,30),new Option(Move.HIDE,10)),
        new Stage("黑月魔君",200,43,16,Move.DARK,
                new Option(Move.DARK,45),new Option(Move.SOUL,35),new Option(Move.MARK,10),new Option(Move.LOCK,10)),
        new Stage("终焉月神",200,50,10,Move.JUDGMENT,
                new Option(Move.JUDGMENT,60),new Option(Move.COLLAPSE,40))
    };

    public record View(int phase,String title,Move move,int remaining,int progress,int swords,String detail,String effects) {}
    public record Reply(int damage,int hits,String message) {}
    private final boolean emperor;
    private final int cycle;
    private final Stage[] stages;
    public int phase=1;
    public Move move;
    private int remaining,progress;
    boolean bagLocked,sealCard;
    private int phaseTurn=1,marked;
    private boolean finisherUsed,wall,hidden;

    Boss(int type,int wins) {
        emperor=type==EMPEROR;
        cycle=wins/10;
        stages=stages(type);
        begin(stage().first);
    }
    private static Stage[] stages(int type) { return type==EMPEROR ? EMPEROR_STAGES : SAINT_STAGES; }
    private Stage stage() { return stages[phase-1]; }
    public static int phaseCount(int type) { return stages(type).length; }
    boolean hasNext() { return phase<stages.length; }
    Battle.Foe foe() {
        Stage s=stage();
        return new Battle.Foe(emperor?"永夜天尊":"葬月剑圣",s.hp+60*cycle,
                s.attack+(emperor?15:12)*cycle,s.defense+(emperor?6:5)*cycle,emperor?"终式·月陨":"葬月一刀");
    }
    boolean domain() { return emperor && phase==3; }
    boolean guarding() { return wall || hidden || move==Move.MIRROR; }
    private int swords() { return Math.max(0,6-progress/20); }
    public static String title(int type,int phase) {
        return stages(type)[phase-1].title;
    }
    public View view() {
        String detail=switch (move) {
            case DRAW,FINISH -> "余 "+remaining+" 次出牌  ·  打断 "+progress+"/60";
            case ARRAY -> "余 "+remaining+" 次出牌  ·  飞剑 "+swords()+"/6  ·  再伤 "+(20-progress%20)+" 破一剑";
            case FALL -> "余 "+remaining+" 次出牌  ·  月陨 300 真实伤害";
            case WALL -> "下回合减伤 60%";
            case HIDE -> "下次首段减伤 80%";
            case MIRROR -> "本回合减伤 50% 后反击";
            case SOUL -> "吸取 15 气";
            case ECLIPSE -> "下回合禁用背包";
            case MARK -> "接下来两回合承伤 +20%";
            case LOCK -> "下回合封锁一张牌";
            case DRAIN -> "按实际伤害回复 40% 生命";
            case JUDGMENT -> "无视一半防御";
            case STUN -> "本回合无法行动";
            default -> move.hits>1 ? "连击 "+move.hits+" 段" : "";
        };
        String effects=(bagLocked?"背包封禁 1 回合  ":"")+(marked>0?"承伤 +20% · "+marked+" 回合  ":"")
                +(domain()?"无月领域 · 道具回复 −30%  ":"")+(wall?"减伤 60%  ":"")+(hidden?"首段减伤 80%":"");
        return new View(phase,stage().title,move,remaining,progress,swords(),detail,effects.trim());
    }
    public void begin(Move next) {
        move=next;
        remaining=switch (next) {
            case DRAW,FINISH,ARRAY -> 2;
            case FALL -> 3;
            default -> 0;
        };
        progress=0;
    }
    private static boolean defensiveOrControl(Move m) {
        return switch (m) {
            case WALL,HIDE,STUN,ECLIPSE,MARK,LOCK -> true;
            default -> false;
        };
    }
    Move nextMove(int roll) {
        Move next=stage().roll(roll);
        if (defensiveOrControl(move) && (defensiveOrControl(next) || next==Move.DRAW)) return stage().first;
        return next;
    }
    private void plan(Random random) {
        if (emperor && phase==2 && phaseTurn%3==0) {
            begin(Move.ARRAY);
            return;
        }
        begin(nextMove(random.nextInt(100)));
    }
    int reduce(int raw,boolean first,Battle.Card card) {
        if (card==Battle.Card.DIVINE) return raw;
        int percent=100;
        if (wall) percent=percent*40/100;
        if (hidden && first) percent=percent*20/100;
        if (move==Move.MIRROR) percent/=2;
        return Math.max(1,raw*percent/100);
    }
    private int strikes() { return move==Move.ARRAY ? swords() : move.hits; }
    int threat(int attack,int defense) {
        if (remaining>1) return 0;
        if (move==Move.FALL) return 300;
        if (move.power==0) return 0;
        int armor=move==Move.JUDGMENT ? defense/2 : defense;
        int damage=strikes()*Math.max(1,attack*move.power/100-armor);
        return marked>0 ? damage*120/100 : damage;
    }
    // Called only when the current bar is empty. A single card ends at most one stage.
    String advance(Battle b) {
        if (b.enemy!=0 || !hasNext()) throw new IllegalStateException("当前无法进阶");
        phase++;
        phaseTurn=1;
        marked=0;
        wall=hidden=bagLocked=sealCard=false;
        begin(stage().first);
        b.foe=foe();
        b.enemy=b.foe.hp();
        int gain=Math.min(100-b.mp,20);
        b.mp+=gain;
        return stage().title+"  ·  "+(gain==0?"气已满":"气 +"+gain);
    }
    Reply respond(Battle b,Battle.Card card,int dealt) {
        bagLocked=sealCard=wall=false;
        if (dealt>0) hidden=false;
        if (remaining>0) progress+=dealt;
        boolean broken=move==Move.ARRAY ? swords()==0 :
                (move==Move.DRAW || move==Move.FINISH) && progress>=60;
        // Latch the crossing before 饮血 heals, but always resolve the telegraphed move first.
        boolean finish=!hasNext() && !finisherUsed && 100L*b.enemy<=(emperor?40L:50L)*b.foe.hp();
        phaseTurn++;
        if (remaining>0) {
            if (broken || remaining>1) {
                if (marked>0) marked--;
                if (broken) {
                    begin(Move.STUN);
                    return new Reply(0,0,"打断成功 · 硬直 1 回合");
                }
                remaining--;
                return new Reply(0,0,move.name+" · 剩余 "+remaining+" 次出牌");
            }
        }
        int incoming=threat(b.foe.atk(),b.def);
        int damage=Math.min(b.hp,move==Move.FALL?incoming:Battle.mitigate(card,incoming));
        int hits=incoming==0 ? 0 : strikes();
        if (marked>0) marked--;
        String message="";
        switch (move) {
            case WALL -> wall=true;
            case HIDE -> hidden=true;
            case DRAIN -> {
                int heal=Math.min(b.foe.hp()-b.enemy,damage*40/100);
                b.enemy+=heal;
                message="饮血 · 敌方生命 +"+heal;
            }
            case ECLIPSE -> bagLocked=true;
            case LOCK -> sealCard=true;
            case MARK -> marked=2;
            case SOUL -> b.mp=Math.max(0,b.mp-15);
            default -> { }
        }
        if (finish && damage<b.hp) {
            finisherUsed=true;
            begin(emperor?Move.FALL:Move.FINISH);
            message+=(message.isEmpty()?"":"  ·  ")+move.name+"蓄力";
        } else plan(b.random);
        return new Reply(damage,hits,message);
    }
}
