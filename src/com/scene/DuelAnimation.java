package com.scene;

import com.audio.BattleSpeech;
import com.battle.Battle;
import com.ui.SnowStage;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import static java.lang.Math.*;

public final class DuelAnimation {
    private final Cast cast;
    private static final int HOME=316, AWAY=960;
    private static final int[] HEIGHT={335,359,300,374,348};
    private static final int[] PREP={399,203,401,388};
    private static final int[] ATTACK={244,220,281,276};
    private static final int[] SIZE={340,340,340,340,330,242,326,334,348,277,244,338,
            318,327,316,310,227,310,332,309,337,310,275,243,226,264,366,248,255,333};
    private static final Color ICE=new Color(0x9ceaff), SUN=new Color(0xffbd61);
    private static final Font DAMAGE=new Font("Serif",Font.BOLD|Font.ITALIC,50);

    // The first six poses lead into contact. Follow-through uses a separate clock.
    // 0–11 motion, 12–23 stances, 24–29 forms. Shared poses keep the silhouette consistent.
    private record Move(int contact,int hold,int reach,int arc,int color,int... poses) {}
    private static Move move(Battle.Card card) {
        return switch (card) {
            case DRAW -> new Move(320,62,493,16,0xc3f4ff, 0,7,12,16,24,25,22,27,10,23,28,12,7,0);
            case PARRY -> new Move(440,52,452,9,0x9ceaff, 0,12,13,29,15,25,21,15,13,6,29,13,7,0);
            case BREATH -> new Move(472,45,45,0,0x85e6ff, 0,7,18,14,17,19,19,17,14,18,7,0);
            case BREAK -> new Move(495,90,479,91,0xffda8d, 0,12,16,25,8,26,9,27,10,23,28,11,7,0);
            case SLASH -> new Move(520,94,478,107,0xffc066, 0,7,12,20,8,26,27,9,10,23,28,21,13,7,0);
            case LEECH -> new Move(490,48,52,0,0x9affc5, 0,12,14,18,17,14,19,17,18,14,13,7,0);
            case DOUBLE -> new Move(396,52,479,37,0xc5efff, 0,12,24,25,20,26,27,10,20,21,11,15,13,7,0);
            case COUNTER -> new Move(745,82,448,24,0x7efbff, 0,12,13,6,29,15,22,21,10,23,15,13,7,0);
            case STEP -> new Move(413,45,460,127,0x8ae5ff, 0,12,16,25,8,26,9,10,23,28,25,12,7,0);
            case BLOOD -> new Move(505,96,473,34,0xff5348, 0,7,18,12,25,20,21,27,10,23,28,12,7,0);
            case MOON -> new Move(460,78,470,55,0xccabff, 0,7,12,16,24,25,10,21,11,20,13,7,0);
            case FLASH -> new Move(930,135,499,9,0xffdf93, 0,7,12,16,24,25,22,27,10,23,28,12,7,0);
            case BURIAL -> new Move(592,110,488,95,0xff4d57, 0,7,12,20,8,26,9,27,10,23,28,11,7,0);
            case DIVINE -> new Move(944,152,510,30,0xffeab0, 0,7,12,16,24,25,22,27,10,23,28,11,7,0);
        };
    }
    private static final Move[] CHART=java.util.Arrays.stream(Battle.Card.values())
            .map(DuelAnimation::move).toArray(Move[]::new);
    private Move move(Battle.Play p) { return CHART[p.card().ordinal()]; }
    public DuelAnimation(Cast cast) { this.cast=cast; }

    private boolean twice(Battle.Play p) {
        return p.card()==Battle.Card.DOUBLE && p.firstDamage()<p.dealt();
    }
    int lastHit(Battle.Play p) { return move(p).contact+(twice(p)?226:0); }
    int reply(Battle.Play p) { return lastHit(p)+move(p).hold+715; }
    private boolean replyExpected(Battle.Play p) {
        return p.impact().enemy()>0 && !p.counter() && (p.before().boss()==null || p.hits()>0);
    }
    public Ascension change(Battle.Play p,int t) { return Ascension.at(p,t-lastHit(p)); }
    public int dashAt(Battle.Play p) {
        return move(p).reach>100 && p.dealt()>0 ? move(p).contact-100 : Integer.MAX_VALUE;
    }
    // Wait for the final blade strike, including the second cut of 燕返.
    private int defeatAt(Battle.Play p) { return lastHit(p)+move(p).hold+64; }
    public int endingAt(Battle.Play p) {
        if (p.after().enemy()==0) return defeatAt(p)+170;
        if (p.after().hp()==0) return reply(p)+(p.moonfall()?680:385)+tail(p);
        return Integer.MAX_VALUE;
    }
    public int duration(Battle.Play p) {
        int end=endingAt(p);
        if (end<Integer.MAX_VALUE) return end+max(1400,BattleSpeech.ending(p.after()).millis()+170);
        if (p.transition()) return lastHit(p)+Ascension.duration(p);
        if (p.moonfall()) return reply(p)+850;
        if (p.before().boss()!=null) return reply(p)+455+tail(p);
        return reply(p)+(replyExpected(p) ? 485 : -23);
    }
    public Battle.State snapshot(Battle.Play p,int time) {
        if (time<move(p).contact) return p.before();
        if (twice(p) && time<lastHit(p)) return p.firstStrike();
        if (p.transition()) {
            Ascension a=change(p,time);
            return a!=null && a.shownPhase()==p.after().boss().phase()?p.after():p.impact();
        }
        return time<reply(p)+(p.moonfall()?145:0) ? p.impact() : p.after();
    }
    public void cues(java.util.function.Consumer<String> playSound,Battle.Play p,int previous,int now,boolean snow) {
        int hit=move(p).contact;
        if (previous<hit-300 && now>=hit-300) playSound.accept("draw");
        if (snow && previous<hit-192 && now>=hit-192 && move(p).reach>100) playSound.accept("step");
        if (p.counter() && previous<400 && now>=400) playSound.accept("steel");
        if (p.dealt()>0 && previous<hit && now>=hit) playSound.accept("steel");
        if (twice(p) && previous<lastHit(p) && now>=lastHit(p)) playSound.accept("steel");
        if (p.transition()) Ascension.cues(p,previous-lastHit(p),now-lastHit(p),playSound);
        if (replyExpected(p) && p.before().threat()>0) {
            int strikes=p.before().boss()==null ? 1 : p.hits();
            for(int i=0;i<strikes;i++) {
                int at=reply(p)+i*BossMotion.GAP;
                if (previous<at && now>=at) {
                    if (p.card()!=Battle.Card.STEP) playSound.accept("steel");
                    else if (snow) playSound.accept("step");
                }
            }
        }
        if (endingAt(p)!=Integer.MAX_VALUE && previous<endingAt(p) && now>=endingAt(p)) {
            BattleSpeech line=BattleSpeech.ending(p.after());
            if (line.millis()>0) playSound.accept(line.key());
            else if (p.impact().enemy()==0 && p.before().boss()==null) playSound.accept("down"+p.before().type());
        }
    }
    private int tail(Battle.Play p) { return p.before().boss()==null ? 0 : BossMotion.tail(p); }
    public void track(Graphics2D g,Battle.Play p,int t) {
        int dt=t-move(p).contact;
        double heroPush=smooth(dt,-295,0)-smooth(t-lastHit(p),175,570);
        double counterPush=replyExpected(p) ? smooth(t-reply(p),-295,0)-smooth(t-reply(p)-tail(p),125,432) : 0;
        double amount=(p.card()==Battle.Card.FLASH || p.card()==Battle.Card.DIVINE ? .154:.087)*heroPush+.065*counterPush;
        Ascension a=change(p,t);
        if (a!=null) amount+=.155*a.focus();
        double focus=a!=null ? 865 : heroPush>0 ? 840 : 435;
        g.translate(-focus*amount,-455*amount);
        g.scale(1+amount,1+amount);
    }
    public double shake(Battle.Play p,int time) {
        double effect=p.dealt()==0?0:shock(time-move(p).contact);
        if (p.suffered()>0) for (int i=0;i<=tail(p);i+=BossMotion.GAP) effect+=shock(time-reply(p)-i);
        if (twice(p)) effect+=shock(time-lastHit(p));
        if (p.counter()) effect+=shock(time-400);
        Ascension a=change(p,time);
        if (a!=null) effect+=1.2*shock(a.age()-Ascension.BREAK);
        return (p.moonfall()?17:8)*effect*cos(time*.19);
    }
    private double shock(int t) { return t<0 ? 0 : pow(max(0,1-t/145.0),2); }
    private double smooth(int time,int start,int end) {
        double t=max(0,min(1,(time-start)/(double)(end-start)));
        return t*t*(3-2*t);
    }
    private BufferedImage pose(Battle.State state,int id) {
        if (state.hero()==Battle.Hero.SOSUKE) return cast.ronin[id];
        return id>=24 ? cast.moves[id-24] : cast.motion[id];
    }
    public void still(Graphics2D g,Battle.State state,double clock) {
        int type=state.type();
        int frame=Math.floorMod((long)(clock*6),6);
        int id=state.hp()==0?5:(frame>3 ? 6-frame : frame);
        render(g,pose(state,id),HOME,SIZE[id]+(int)(3*sin(clock*2.5)),0,1);
        if (state.boss()!=null) {
            boolean fallen=state.enemy()==0;
            var sprite=cast.bosses.frame(type,state.boss().phase(),fallen?5:0);
            BossMotion.draw(g,sprite,AWAY+(fallen?35:0),0);
        } else if (state.enemy()>0) render(g,cast.idle[type+1],AWAY,HEIGHT[type+1]+(int)(3*cos(clock*2.3)),0,1);
        else render(g,cast.down[type],AWAY+35,HEIGHT[type+1]*62/100,0,1);
        if (state.guard() && state.enemy()>0) shield(g,AWAY);
    }
    private void render(Graphics2D graphics, BufferedImage image, int x, int height, int jump, double opacity) {
        if (opacity<=0) return;
        Graphics2D g=(Graphics2D)graphics.create();
        g.setComposite(AlphaComposite.SrcOver.derive((float)min(1,opacity)));
        int width=(int)round((double)image.getWidth()*height/image.getHeight());
        for (int i=0;i<4;i++) {
            g.setColor(new Color(17,29,63,48));
            g.fillOval(x-120+i*13,SnowStage.FLOOR-11+i*2,240-i*26,22-i*4);
        }
        g.drawImage(image,x-width/2,SnowStage.FLOOR-height-jump,width,height,null);
        g.dispose();
    }
    public void paint(Graphics2D g,Battle.Play p,int t,boolean snow) {
        Move m=move(p);
        int type=p.before().type();
        boolean kill=p.after().enemy()==0, block=p.before().threat()==0;
        boolean boss=p.before().boss()!=null;
        boolean far=type==3 || boss && BossMotion.ranged(p.before().boss().move());
        boolean flash=p.card()==Battle.Card.FLASH || p.card()==Battle.Card.DIVINE, magic=m.reach<100;
        boolean dodge=p.card()==Battle.Card.STEP && !p.moonfall(), defend=p.card()==Battle.Card.PARRY && !p.moonfall();
        boolean heavy=m.hold>=75, miss=p.dealt()==0;
        int dt=t-m.contact, end=t-lastHit(p);
        int back=t-(p.counter()?400:reply(p));
        int tail=p.counter()?0:tail(p);
        int recover=back-tail;
        // Stop both bodies at contact, let light, sparks and camera impulse run on real time.
        int actionTime=dt-max(0,min(m.hold,dt));
        if (twice(p)) actionTime-=max(0,min(m.hold,end));
        int release=actionTime-(twice(p)?226-m.hold:0);
        int step=dt<0 ? min(5,6*t/m.contact) :
                min(m.poses.length-1,6+actionTime*(m.poses.length-6)/(twice(p)?580:492));
        int id=m.poses[step];
        int run=flash?104:230; 
        double dash=miss ? 0 : smooth(actionTime,-run,0)-smooth(release,149,432);
        double enemyDash=(!replyExpected(p) && !p.counter()) || block || far ? 0 :
                smooth(back,-210,0)-smooth(recover,96,315);
        int x=HOME+(int)(dash*m.reach)-(int)(15*(smooth(dt,-320,-240)-smooth(dt,-240,-120)));
        int jump=(int)(m.arc*sin(PI*smooth(actionTime,-run,58)));
        int target=AWAY-(int)(enemyDash*463);
        if (dt>=0 && !miss) target+=(int)(55*(smooth(release,0,96)-smooth(release,147,354)*(kill?.35:1)));
        if (miss) id=t<182?12:t<840?6:7;
        if (replyExpected(p) && !block) {
            if (dodge && back>=-156 && recover<346) {
                jump=(int)(145*sin(PI*smooth(back,-156,346+tail)));
                x-=jump;
                id=back<68 ? 8 : 9;
            } else if (defend && back> -197 && recover<197 && (p.after().hp()>0 || recover<70)) id=6;
            else if (back>=0 && p.suffered()>0) {
                x-=(int)(61*(smooth(back,39,119)-smooth(recover,156,415)));
                id=recover<185 ? 4 : p.after().hp()==0 ? 5 : recover<325 ? 12 : 0;
            }
        }
        if (p.counter() && abs(back)<127) id=6; 
        if (release>=484 && !replyExpected(p)) id=0;
        Color color=new Color(m.color);
        if (dt<0 && dt>=-run && !miss) {
            if (!magic) {
                if (snow) spray(g,HOME,1,dt+run,Color.WHITE);
                for (int i=3;i>0;i--) render(g,pose(p.before(),id),x-(int)(dash*i*63),SIZE[id],jump,.1*(4-i));
            } else {
                int pulse=x+128+(int)(smooth(dt,-196,0)*466);
                for(int i=0;i<9;i++) SnowStage.glow(g,pulse-i*24,380+(int)(11*sin(i+t*.024)),65-i*4,m.color,178);
            }
        }
        if (p.card()==Battle.Card.BLOOD && dt<80) SnowStage.glow(g,x,402,220,0xed1220,130);
        if (snow && !block && !far && (p.counter() || replyExpected(p)) && back>=-186 && back<114)
            spray(g,AWAY,-1,back+186,Color.WHITE);
        if (release>=370) render(g,pose(p.before(),id),x,SIZE[id],jump,1);
        boolean reacting=replyExpected(p) || p.counter();
        if (boss) BossMotion.paint(g,cast.bosses,p,change(p,t),dt,release,back,target,reacting);
        else {
            BufferedImage rival=cast.idle[type+1];
            int rivalHeight=HEIGHT[type+1], rivalJump=0;
            if (reacting && back>=-300 && back<282) {
                boolean prep=back< -76 || block;
                rival=prep ? cast.wind[type] : cast.strike[type];
                rivalHeight=prep? PREP[type] : ATTACK[type];
                if (!prep && type==1) rivalJump=(int)(63*sin(PI*(back+76)/358));
            } else if (dt>=0 && !miss && (kill || release<246)) {
                boolean down=kill && release>=216;
                rival=down ? cast.down[type] : cast.hurt[type];
                rivalHeight=down ? HEIGHT[type+1]*62/100 : HEIGHT[type+1];
                rivalJump=down?0:(int)(45*sin(PI*smooth(release,0,223)));
            }
            render(g,rival,target,rivalHeight,rivalJump,1);
        }
        if (release<370) render(g,pose(p.before(),id),x,SIZE[id],jump,1);
        if (p.before().guard() && dt<0) shield(g,target);
        if (!flash && dt<170) tag(g,p.card().name,640,203,t);
        if (!miss) {
            cut(g,AWAY,385,dt,color,p.card()==Battle.Card.MOON?-1:1,heavy);
            if (twice(p)) {
                cut(g,AWAY,423,end,ICE,-1,false);
                if (p.firstDamage()>0) damage(g,target-54,255,dt,p.firstDamage(),SUN);
                damage(g,target+40,220,end,p.dealt()-p.firstDamage(),SUN);
            } else damage(g,target,250,dt,p.dealt(),SUN);
        } else if (dt>=0 && dt<515) tag(g,"未触发",640,245,dt);
        if (p.healed()>0 && dt>=0 && dt<421) {
            SnowStage.glow(g,x,405,142,0x21ffad,102);
            SnowStage.text(g,"+"+p.healed(),x,245,DAMAGE,new Color(0x9affc5));
        }
        if (p.transition()) return;
        if (boss && !p.message().isEmpty() && back>=-355 && back<520) {
            SnowStage.text(g,p.message(),640,348,SnowStage.sans(26).deriveFont(Font.BOLD),SnowStage.GOLD);
        }
        if (p.before().boss()!=null && p.hits()==0 && !kill && p.message().isEmpty()) {
            tag(g,p.before().intent(),640,203,back+325);
            if (p.after().guard() && back>=-80) shield(g,AWAY);
        }
        if (!(replyExpected(p) || p.counter())) return;
        if (!p.counter()) tag(g,p.before().intent(),640,203,back+325);
        if (block) {
            if (back>=-80) shield(g,AWAY);
            return;
        }
        if (far && !boss && back>=-212 && back<0) {
            int fireX=AWAY-90-(int)(smooth(back,-212,0)*551);
            for (int i=7;i>=0;i--)
                SnowStage.glow(g,fireX+i*21,382+(int)(sin(i+t*.03)*14),62-i*4,0x2cd8ff,190);
            g.setColor(Color.WHITE);g.fillOval(fireX-13,369,28,28);
        }
        if ((defend || p.counter()) && back> -176 && recover<176) shield(g,x);
        cut(g,HOME,390,back,far?ICE:SUN,-1,type==2);
        for (int i=1;i<p.hits();i++) cut(g,HOME,362+i*12,back-i*(boss?BossMotion.GAP:86),ICE,i%2==1?1:-1,false);
        if (p.suffered()>0) damage(g,x,246,recover,p.suffered(),new Color(0xff9c88));
        else if (back>=0 && back<285) SnowStage.text(g,dodge?"闪避":"见切",HOME,234,
                new Font("KaiTi",Font.BOLD,38),ICE);
    }

    public void ink(Graphics2D g,int time,Battle.Play play) {
        if (time<80 || time>889) return;
        double a=smooth(time,80,279)-smooth(time,654,889);
        Graphics2D fx=(Graphics2D)g.create();
        fx.setComposite(AlphaComposite.SrcOver.derive((float)a));
        fx.setColor(new Color(10,9,16,220));
        fx.fillRect(0,0,1280,720);
        fx.rotate(-.065,640,360);
        int width=(int)(1530*a);
        for (int i=0;i<62;i++) {
            fx.setColor(new Color(7,7,12,170+i%8*10));
            fx.fillRect(-39,193+i*5,width-(i*67)%213,5+i%15);
        }
        fx.clipRect(-40,222,width,237);
        int pan=(int)(time*.21);
        BufferedImage art=play.before().hero()==Battle.Hero.SOSUKE?cast.roninArt:cast.art;
        int w=art.getWidth(),h=art.getHeight();
        fx.drawImage(art,-210+pan,222,1370+pan,459,w*3/4+3,h*77/100,w-4,h*85/100,null);
        SnowStage.text(fx,play.card().name,1040,420,new Font("KaiTi",Font.BOLD,80),SnowStage.PAPER);
        fx.dispose();
    }
    private void shield(Graphics2D g,int x) {
        SnowStage.glow(g,x,385,164,0x43d3ee,114);
        g.setColor(new Color(170,247,255,215));
        g.setStroke(new BasicStroke(3));g.drawOval(x-121,237,242,300);
    }
    private void tag(Graphics2D g,String text,int x,int y,int age) {
        if (age<0 || age>604) return;
        Graphics2D stamp=(Graphics2D)g.create();
        stamp.setComposite(AlphaComposite.SrcOver.derive((float)(1-smooth(age,377,604))));
        stamp.translate(x,y-(int)(12*smooth(age,0,169)));
        stamp.rotate(-.066);
        stamp.setColor(new Color(19,21,32,196));
        stamp.fillPolygon(new int[]{-92,-65,95,68},new int[]{17,-43,-43,17},4);
        SnowStage.text(stamp,text,0,0,new Font("KaiTi",Font.BOLD,38),SnowStage.PAPER);
        stamp.dispose();
    }
    private void cut(Graphics2D g,int x,int y,int age,Color color,int direction,boolean heavy) {
        if (age<0 || age>=303) return;
        Graphics2D fx=(Graphics2D)g.create();
        double life=1-age/303.0;
        fx.setComposite(AlphaComposite.SrcOver.derive((float)life));
        if (age<67) {
            fx.setColor(new Color(255,240,202,heavy?88:48));
            fx.fillRect(-14,-14,1308,748);
        }
        SnowStage.glow(fx,x,y,heavy?174:102,color.getRGB()&0xffffff,193);
        double length=128+130*smooth(age,0,116);
        fx.translate(x,y);
        fx.rotate(direction*(heavy?.82:.41));
        for (int i=0;i<2;i++) {
            Path2D.Double arc=new Path2D.Double();
            arc.moveTo(-length,-33);
            arc.quadTo(0,24,length,-49);
            arc.quadTo(0,(i==0?90:53)*life,-length,-33);
            fx.setColor(i==0?color:Color.WHITE);fx.fill(arc);
        }
        fx.setStroke(new BasicStroke(2.4f));
        for (int i=0;i<27;i++) {
            double a=i*2.4, r=(35+(i*61)%161)*sqrt(1-life);
            fx.setColor(i%2==0?color:Color.WHITE);
            fx.drawLine((int)(r*.69*cos(a)),(int)(r*.69*sin(a)),(int)(r*cos(a)),(int)(r*sin(a)));
        }
        fx.dispose();
        spray(g,x,-direction,age,Color.WHITE);
    }
    private void spray(Graphics2D g,int x,int dir,int age,Color color) {
        double t=age/305.0;
        g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),(int)(230*(1-t))));
        for (int i=0;i<26;i++) {
            int px=x-dir*(int)(t*(56+i*9));
            int py=SnowStage.FLOOR-(int)((i%9+2)*32*t*(1-t));
            g.fillOval(px,py,5+i%6,4+i%5);
        }
    }
    private void damage(Graphics2D g,int x,int y,int age,int amount,Color color) {
        if (age<0 || age>=435) return;
        Graphics2D fx=(Graphics2D)g.create();
        fx.setComposite(AlphaComposite.SrcOver.derive((float)(1-smooth(age,283,435))));
        SnowStage.text(fx,"−"+amount,x,y-(int)(58*smooth(age,0,402)),DAMAGE,color);
        fx.dispose();
    }
}
