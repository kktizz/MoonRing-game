package com.battle;

import com.domain.Consumable;
import java.util.*;

public final class Battle {
    public record Foe(String name, int hp, int atk, int def, String skill) {}
    static final Foe[] TYPES = {
        new Foe("沧浪刀客", 80, 15, 10, "浪斩"),
        new Foe("紫影双刃", 60, 20, 5, "连刺"),
        new Foe("铁面鬼将", 120, 10, 20, "铁壁"),
        new Foe("白狐阴阳师", 70, 25, 8, "狐火")
    };
    public enum Hero {
        HIYUKI("绯月"), SOSUKE("苍介");
        public final String name;
        Hero(String name) { this.name=name; }
    }
    private static final String[][] LINES={
        {"その太刀筋じゃ、さざ波も斬れねえぞ。","ぐっ……この俺が、波にのまれるとは……"},
        {"遅いな。影すら踏めなかったか。","うっ……いつ、背後に……？"},
        {"その刃で、我が鎧を砕けると思ったか！","ぐああっ……鎧ごと、断ち切ったか……"},
        {"ふふっ、狐に化かされた気分はいかが？","ああっ……結界が、砕ける……！"},
        {"月を斬るには、まだ迷いが多すぎる。","ぐうっ……見事だ。我が剣を、越えたな……"},
        {"ひれ伏せ。お前に夜明けは来ぬ。","ぐああっ……我が永遠の夜が、明けるのか……"}
    };

    public enum Rarity {
        COMMON("普通",0xc6d4de), RARE("稀有",0x73dcff),
        EPIC("史诗",0xd8a0ff), LEGEND("传说",0xffcc63), MYTH("神话",0xff9480);
        public final String name;
        public final int color;
        Rarity(String name,int color) {
            this.name = name;
            this.color = color;
        }
    }

    // Declaration order matches the four columns of art.png.
    public enum Card {
        DRAW("居合斩",100,0,0,Rarity.COMMON,"快斩 · 架势后增强"),
        PARRY("架势",75,0,0,Rarity.COMMON,"减伤 70% · 蓄势"),
        BREATH("调息",85,0,0,Rarity.COMMON,"回气 20 · 强化断月"),
        BREAK("破甲",95,10,0,Rarity.RARE,"无视防御与铁壁"),
        SLASH("断月",180,10,10,Rarity.EPIC,"调息后增强"),
        LEECH("回春",105,10,10,Rarity.RARE,"命中回复 28 生命"),
        DOUBLE("燕返",85,15,0,Rarity.RARE,"连斩两次 · 总伤害"),
        COUNTER("见切",125,15,0,Rarity.EPIC,"格挡来袭并反击"),
        STEP("踏雪",50,10,0,Rarity.RARE,"闪避 · 下击 +50%"),
        BLOOD("血刃",215,0,18,Rarity.EPIC,"以血换取重击"),
        MOON("残月",105,10,0,Rarity.EPIC,"敌人血越少越强"),
        FLASH("一闪",285,30,0,Rarity.LEGEND,"无视护甲与铁壁"),
        BURIAL("葬月",320,25,15,Rarity.LEGEND,"无视 50% 防御"),
        DIVINE("月神一闪",400,40,0,Rarity.MYTH,"无视减伤 · 吸血 20%");

        public final String name, effect;
        public final int power, mana, blood;
        public final Rarity rarity;
        Card(String name,int power,int mana,int blood,Rarity rarity,String effect) {
            this.name=name;
            this.power=power;
            this.mana=mana;
            this.blood=blood;
            this.rarity=rarity;
            this.effect=effect;
        }
        public String cost() {
            if (blood==0 && mana==0) return "无消耗";
            if (mana==0) return "生命 "+blood;
            return (blood>0 ? "生命 "+blood+"  ·  " : "")+"气 "+mana;
        }
        public boolean highDamage() {
            return switch (this) {
                case SLASH,BLOOD,MOON,FLASH,BURIAL,DIVINE -> true;
                default -> false;
            };
        }
        boolean free() { return mana==0 && blood==0; }
    }

    public record Choice(Card card,int damage,String effect,int level,boolean combo,int firstHit) {
        public Choice(Card card,int damage,String effect,int level,boolean combo) {
            this(card,damage,effect,level,combo,damage/2);
        }
        public String name() { return card.name+(level>1 ? "+"+(level-1) : ""); }
        public String toString() {
            return card.rarity.name+(card.highDamage()?" · 高伤":"")+"  "+name()+"  "+(damage>=0 ? damage+" 伤害  " : "")
                    +effect+"  "+card.cost();
        }
    }
    public record State(String name,int hp,int maxHP,int mp,int type,String rival,int enemy,
                 int enemyMax,int wins,int round,boolean guard,String intent,int threat,String chain,int deckSize,
                 Hero hero,Boss.View boss,int sealed) {
        public String line() { return LINES[type][enemy==0?1:0]; }
        public int barsLeft() {
            return boss==null ? 0 : Boss.phaseCount(type)-boss.phase()+(enemy>0?1:0);
        }
        public String forecast() {
            String hint=threat>0 ? "   "+threat+" 伤害" : boss==null ? "   下回合减伤" : "";
            return (guard && boss==null ? "铁壁中   " : "")+"预判  ·  "+intent+hint;
        }
    }
    public record Play(State before,State impact,State after,Card card,int dealt,int suffered,int healed,
                int firstDamage,int hits,String message) {
        public State firstStrike() {
            State s=impact;
            return new State(s.name,s.hp,s.maxHP,s.mp,s.type,s.rival,before.enemy-firstDamage(),
                    s.enemyMax,s.wins,s.round,s.guard,s.intent,s.threat,s.chain,s.deckSize,s.hero,s.boss,s.sealed);
        }
        // A killing or phase-breaking counter still parried the announced attack.
        public boolean counter() { return card==Card.COUNTER && dealt>0 && !moonfall(); }
        public boolean transition() { return before.boss!=null && before.boss.phase()!=after.boss.phase(); }
        public boolean moonfall() { return hits>0 && before.boss!=null && before.boss.move()==Boss.Move.FALL; }
    }

    public final Random random=new Random();
    public final String name;
    public final Hero hero;
    public Boss boss;
    public int sealed=-1;
    private boolean divineUsed;
    public int hp,maxHP,mp=100,atk,def,wins,round,type,enemy;
    public Foe foe;
    public boolean guard,skill;
    public List<Choice> hand=List.of();
    private final EnumMap<Card,Integer> deck=new EnumMap<>(Card.class);
    private final ArrayList<Consumable> packageList=new ArrayList<>();
    private String dropMessage="";
    private List<Card> rewards=List.of();
    private Card previous, opening;
    private boolean settled;

    public Battle(String name,int h,int a,int d) {
        this(name,h,a,d,Hero.HIYUKI);
    }
    public Battle(String name,int h,int a,int d,Hero hero) {
        this.name=name;
        this.hero=hero;
        hp=maxHP=100+10*h;
        atk=10+a+Math.min(a,12);
        def=d;
        for (Card card:EnumSet.range(Card.DRAW,Card.DOUBLE)) deck.put(card,1);
    }
    public void startNext(boolean trial) {
        int number=wins+1;
        if (number%10==0) start(Boss.EMPEROR);
        else if (number%10==5) start(Boss.SAINT);
        else start(trial && wins<4 ? wins : random.nextInt(TYPES.length));
    }
    public void start(int index) {
        if (hp<=0) throw new IllegalStateException("本次挑战已经结束");
        type=index;
        boss=type>=Boss.SAINT ? new Boss(type,wins) : null;
        if (boss!=null) foe=boss.foe();
        else {
            Foe base=TYPES[type];
            foe=new Foe(base.name,base.hp+10*wins,base.atk+3*wins,base.def+2*wins,base.skill);
        }
        enemy=foe.hp;
        round=1;
        guard=false;
        divineUsed=false;
        previous=null;
        settled=false;
        dropMessage="";
        rewards=List.of();
        deal();
    }
    private int threat() {
        if (boss!=null) return boss.threat(foe.atk,def);
        if (!skill) return Math.max(1,foe.atk-def);
        return switch (type) {
            case 0 -> Math.max(1,foe.atk*15/10-def);
            case 1 -> 2*Math.max(1,foe.atk/2-def);
            case 2 -> 0;
            default -> Math.max(1,foe.atk*18/10-def);
        };
    }
    private String chain() {
        if (previous==Card.STEP) return "踏雪 · 下击 +50%";
        if (previous==Card.PARRY) return "蓄势 · 居合斩或燕返 +40%";
        if (previous==Card.BREATH) return "凝气 · 断月 +35%";
        return "";
    }
    public State state() {
        String intent=boss!=null ? boss.move.name : skill ? foe.skill : "普攻";
        return new State(name,hp,maxHP,mp,type,foe.name,enemy,foe.hp,wins,round,
                boss!=null ? boss.guarding() : guard,intent,threat(),chain(),deck.size(),hero,
                boss==null ? null : boss.view(),sealed);
    }
    private int multiplier(Card card) {
        if (previous==Card.STEP) return 150;
        if (previous==Card.PARRY && (card==Card.DRAW || card==Card.DOUBLE)) return 140;
        if (previous==Card.BREATH && card==Card.SLASH) return 135;
        return 100;
    }
    public Choice preview(Card card) {
        boolean pierce=card==Card.BREAK || card==Card.FLASH || card==Card.DIVINE;
        int power=card.power;
        if (card==Card.MOON) power+=(foe.hp-enemy)*180/foe.hp;
        int level=deck.get(card);
        int multiplier=multiplier(card);
        long scaled=(long)atk*power*(100+20*(level-1))*multiplier;
        int armor=pierce ? 0 : card==Card.BURIAL ? foe.def/2 : foe.def;
        int raw=Math.max(1,(int)(scaled/1_000_000)-armor);
        int first=boss==null ? Math.max(1,guard && !pierce ? raw/2 : raw) : boss.reduce(raw,true,card);
        int damage=first;
        if (card==Card.DOUBLE) damage+=boss==null ? first : boss.reduce(raw,false,card);
        String effect=card.effect;
        if (card==Card.COUNTER && (threat()==0 || boss!=null && boss.move==Boss.Move.FALL)) {
            damage=0;
            effect="本回合无法反击";
        }
        return new Choice(card,damage,effect,level,multiplier>100 && damage>0,first);
    }
    static int highChance(int eligible) {
        return switch (eligible) { case 0 -> 0; case 1 -> 30; case 2 -> 45; default -> 55; };
    }
    private void deal() {
        skill=boss==null && random.nextBoolean();
        sealed=-1;
        List<Card> pool=new ArrayList<>(deck.keySet());
        pool.removeIf(c -> hp<=c.blood || mp<c.mana || c==Card.DIVINE && divineUsed
                || c==previous && c.highDamage());
        Collections.shuffle(pool,random);
        List<Card> draw=new ArrayList<>(3);
        Card priority=opening;
        opening=null;
        if (priority!=null && !priority.highDamage() && pool.remove(priority)) draw.add(priority);
        if (previous==Card.PARRY) {
            Card follow=pool.stream().filter(c -> multiplier(c)>100).findFirst().orElseThrow();
            pool.remove(follow);
            draw.add(follow);
        }
        // One roll per hand. The first eligible card in the shuffled pool is uniform.
        List<Card> high=pool.stream().filter(Card::highDamage).toList();
        if (previous==Card.BREATH && high.contains(Card.SLASH)) {
            draw.add(Card.SLASH);
        } else if (!high.isEmpty() && random.nextInt(100)<highChance(high.size())) {
            draw.add(priority!=null && high.contains(priority) ? priority : high.get(0));
        }
        pool.removeIf(Card::highDamage);
        draw.addAll(pool.subList(0,3-draw.size()));
        if (draw.stream().noneMatch(Card::free))
            draw.set(2,pool.stream().filter(Card::free).findFirst().orElseThrow());
        Collections.shuffle(draw,random);
        hand=draw.stream().map(this::preview).toList();
        if (boss!=null && boss.sealCard) {
            List<Integer> candidates=new ArrayList<>();
            for (int i=0;i<3;i++) {
                Card other=draw.get((i+1)%3),last=draw.get((i+2)%3);
                if (other.free() || last.free()) candidates.add(i);
            }
            sealed=candidates.get(random.nextInt(candidates.size()));
        }
    }
    static int mitigate(Card card,int incoming) {
        return switch (card) {
            case PARRY -> (incoming*3+9)/10;
            case STEP,COUNTER -> 0;
            default -> incoming;
        };
    }
    public Play turn(int index) {
        if (index==sealed) throw new IllegalArgumentException("该牌已被封禁");
        State before=state();
        Choice choice=hand.get(index);
        Card card=choice.card;
        hp-=card.blood;
        mp-=card.mana;
        if (card==Card.BREATH) mp=Math.min(100,mp+20);
        int dealt=Math.min(enemy,choice.damage);
        if (card==Card.DIVINE) divineUsed=true;
        int recovery=card==Card.LEECH ? 28 : card==Card.DIVINE ? dealt/5 : 0;
        int healed=Math.min(maxHP-hp,recovery);
        hp+=healed;
        enemy-=dealt;
        guard=false;
        State impact=state();
        int suffered=0,hits=0;
        String message="";
        previous=card;
        if (enemy==0 && boss!=null && boss.hasNext()) {
            message=boss.advance(this);
        } else if (enemy>0) {
            if (boss!=null) {
                var reply=boss.respond(this,card,dealt);
                suffered=reply.damage();
                hits=reply.hits();
                message=reply.message();
            } else {
                guard=skill && type==2;
                hits=guard ? 0 : skill && type==1 ? 2 : 1;
                suffered=Math.min(hp,mitigate(card,threat()));
            }
            hp-=suffered;
        }
        if (hp==0 || enemy==0) hand=List.of();
        else {
            round++;
            deal();
        }
        int first=boss==null ? dealt/2 : Math.min(dealt,choice.firstHit);
        return new Play(before,impact,state(),card,dealt,suffered,healed,first,hits,message);
    }
    public String stats() {
        return name+"  HP "+hp+"/"+maxHP+"  气 "+mp+"/100  攻 "+atk+"  防 "+def;
    }
    public String status() {
        State s=state();
        return stats()+"\n"+foe.name+"  HP "+enemy+"/"+foe.hp+"  攻 "+foe.atk+"  防 "+foe.def
                +"  "+s.forecast()+"  "+chain()+(boss==null?"":"\n"+s.boss.title()+"  剩余 "+s.barsLeft()
                +" 条生命  "+s.boss.detail()+"  "+s.boss.effects());
    }
    public boolean bagLocked() { return boss!=null && boss.bagLocked; }
    public int bagSize() { return packageList.size(); }
    public int count(Consumable item) { return Collections.frequency(packageList,item); }
    public int healing(Consumable item) {
        if (hp<=0 || enemy<=0 || hand.isEmpty() || bagLocked() || !packageList.contains(item)) return 0;
        int amount=boss!=null && boss.domain() ? item.num*70/100 : item.num;
        return Math.min(amount,maxHP-hp);
    }
    public int use(Consumable item) {
        int restored=healing(item);
        if (restored>0) {
            packageList.remove(item);
            hp+=restored;
        }
        return restored;
    }
    public String dropMessage() { return dropMessage; }
    public String reward() {
        if (foe==null || enemy>0 || hp<=0 || settled || boss!=null && boss.hasNext())
            throw new IllegalStateException("当前无法结算");
        settled=true;
        wins++;
        String bonus="";
        if (wins%3==0) {
            maxHP+=25;
            hp+=25;
            atk+=4;
            def+=2;
            bonus="   晋级  生命 +25  攻 +4  防 +2";
        }
        int old=mp;
        mp=Math.min(100,mp+(boss==null ? 30 : type==Boss.SAINT ? 50 : 100));
        int recovery=boss==null ? 20+random.nextInt(21) : type==Boss.SAINT ? 50 : maxHP;
        int restore=Math.min(maxHP-hp,recovery);
        hp+=restore;
        if (boss!=null) {
            int soups=type==Boss.SAINT ? 1 : 2;
            packageList.addAll(Collections.nCopies(soups,Consumable.SOUP));
            dropMessage="白玉汤 ×"+soups+" 已放入背包";
            Card special=type==Boss.SAINT ? Card.BURIAL : Card.DIVINE;
            if (deck.putIfAbsent(special,1)==null)
                dropMessage+="   ·   "+special.rarity.name+"「"+special.name+"」已入组";
        } else if (random.nextInt(10)<3) {
            Consumable drop=Consumable.ALL.get(random.nextInt(Consumable.ALL.size()));
            packageList.add(drop);
            dropMessage=drop.name+" ×1 已放入背包   ·   使用可恢复 "+drop.num+" 生命";
        }
        rewards=rollOffers();
        return wins+" 连胜   生命 +"+restore+"   气 +"+(mp-old)+bonus;
    }
    private List<Card> rollOffers() {
        List<Card> ordinary=new ArrayList<>(),high=new ArrayList<>();
        for (Card card:Card.values()) {
            if ((card==Card.BURIAL || card==Card.DIVINE) && !deck.containsKey(card)) continue;
            if (!card.highDamage()) ordinary.add(card);
            else if (card!=Card.FLASH) high.add(card);
        }
        List<Card> offered=new ArrayList<>(3);
        int roll=random.nextInt(100);
        if (roll<5) offered.add(Card.FLASH);
        else if (roll<40) offered.add(high.get(random.nextInt(high.size())));
        Collections.shuffle(ordinary,random);
        if (type==Boss.SAINT && offered.stream().noneMatch(Battle::premium)) {
            ordinary.remove(Card.COUNTER);
            offered.add(Card.COUNTER);
        }
        offered.addAll(ordinary.subList(0,3-offered.size()));
        return List.copyOf(offered);
    }
    private static boolean premium(Card c) { return c.rarity==Rarity.EPIC || c.rarity==Rarity.LEGEND; }
    public List<Choice> offers() {
        return rewards.stream().map(c -> new Choice(c,-1,c.effect,deck.getOrDefault(c,0)+1,false)).toList();
    }
    public void learn(int slot) {
        opening=rewards.get(slot);
        deck.merge(opening,1,Integer::sum);
        rewards=List.of();
    }
}
