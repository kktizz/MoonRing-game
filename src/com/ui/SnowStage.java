package com.ui;

import com.audio.Soundtrack;
import com.battle.Battle;
import com.battle.Boss;
import com.domain.Consumable;
import com.scene.Ascension;
import com.scene.Cast;
import com.scene.DuelAnimation;
import com.scene.Scenery;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.swing.*;

public final class SnowStage extends JPanel {
    public static final int W=1280, H=720, FLOOR=544;
    public static final Color PAPER=new Color(0xfff5dd), GOLD=new Color(0xffcf86);
    static final Color INK=new Color(0x0c1627);
    private final Cast cast = new Cast();
    private final DuelAnimation action = new DuelAnimation(cast);
    private final Timer timer = new Timer(16,e -> tick());
    private final Font brush = new Font("KaiTi",Font.BOLD,32);
    private Battle.State state;
    private List<Battle.Choice> hand=List.of();
    // The game thread waits on choice while the event thread handles the player's input.
    private Battle choosing;
    private BagView bag;
    private CompletableFuture<Integer> choice;
    private CompletableFuture<Void> finished;
    private Battle.Play play;
    private final long epoch=System.nanoTime();
    private long start;
    private final HandView view=new HandView(cast);
    private final HeroSelect heroes=new HeroSelect(cast.heroes);
    private CompletableFuture<Integer> heroChoice;
    private final Scenery scene=new Scenery(cast);
    private final Soundtrack sound=new Soundtrack();
    private final java.util.Set<Integer> heldKeys=new java.util.HashSet<>();
    private int lastTime=-1,hot=-1,ordinaryScene;
    private Rectangle restored;
    private boolean manual;

    SnowStage() {
        setBackground(Color.BLACK);
        MouseAdapter mouse = new MouseAdapter() {
            public void mouseExited(MouseEvent e) { highlight(-1,-1); }
            public void mouseMoved(MouseEvent e) { locateMouse(e,false); }
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) locateMouse(e,true);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        for (int i=0;i<Consumable.ALL.size();i++) {
            int slot=i;
            bind(KeyEvent.VK_1+i,"slot"+i,() -> pick(slot));
            bind(KeyEvent.VK_NUMPAD1+i,"pad"+i,() -> pick(slot));
        }
        bind(KeyEvent.VK_B,"bag",this::toggleBag);
        bind(KeyEvent.VK_F11,"fullscreen",this::fullscreen);
        bind(KeyEvent.VK_ESCAPE,"window",() -> {
            if (bag!=null) toggleBag();
            else if (restored!=null) fullscreen();
        });
        bind(KeyEvent.VK_M,"sound",sound::toggle);
        bind(KeyEvent.VK_SPACE,"skip",this::skip);
        bind(KeyEvent.VK_S,"scene",this::cycle);
    }
    private void bind(int key,String name,Runnable task) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0),name);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0,true),name+"Up");
        getActionMap().put(name,new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                Component focus=KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                if (focus instanceof JTextField && key!=KeyEvent.VK_F11 && key!=KeyEvent.VK_ESCAPE) return;
                if (!heldKeys.add(key)) return;
                task.run();
            }
        });
        getActionMap().put(name+"Up",new AbstractAction() {
            public void actionPerformed(ActionEvent e) { heldKeys.remove(key); }
        });
    }
    private void fullscreen() {
        if (!(SwingUtilities.getWindowAncestor(this) instanceof JFrame frame)) return;
        Component focus=frame.getFocusOwner();
        GraphicsDevice screen=frame.getGraphicsConfiguration().getDevice();
        if (restored==null) {
            restored=frame.getBounds();
            frame.dispose();
            frame.setUndecorated(true);
            frame.setBounds(screen.getDefaultConfiguration().getBounds());
        } else {
            frame.dispose();
            frame.setUndecorated(false);
            frame.setBounds(restored);
            restored=null;
        }
        frame.setVisible(true);
        if (focus!=null) SwingUtilities.invokeLater(focus::requestFocusInWindow);
    }
    private void cycle() {
        if (scene.index>=Scenery.NORMAL) return;
        manual=true;
        ordinaryScene=scene.index=(scene.index+1)%Scenery.NORMAL;
        sound.scene(state!=null,scene.index==0);
    }
    void stop() { timer.stop(); sound.close(); }
    void releaseKeys() { heldKeys.clear(); }
    public static Font sans(int px) { return new Font("Microsoft YaHei",Font.PLAIN,px); }
    @Override public void addNotify() { super.addNotify(); timer.start(); }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }
    double scale() { return Math.min(getWidth()/(double)W,getHeight()/(double)H); }
    @Override public void doLayout() {
        if (getComponentCount()==0) return;
        double k=scale();
        JPanel menu=(JPanel)getComponent(0);
        int w=(int)(1020*k), h=Math.max(94,(int)(120*k));
        menu.setBounds((getWidth()-w)/2,(int)((getHeight()+H*k)/2)-h-10,w,h);
        Component buttons=menu.getComponent(2);
        Dimension size=new Dimension(w,Math.max(34,(int)(48*k)));
        if (!size.equals(buttons.getPreferredSize())) buttons.setPreferredSize(size);
        menu.doLayout();
        ((Container)buttons).doLayout();
    }
    private boolean drafting() { return state!=null && state.enemy()==0 && play==null && !hand.isEmpty(); }
    private boolean canOpenBag() { return choosing!=null && choosing.enemy>0 && choosing.hp>0 && !choosing.bagLocked(); }
    private void toggleBag() {
        if (!canOpenBag()) return;
        bag=bag==null ? new BagView(choosing) : null;
        highlight(-1,-1);
    }
    private void pick(int slot) {
        if (heroChoice!=null) {
            if (slot<0 || slot>1) return;
            var result=heroChoice;
            heroChoice=null;
            highlight(-1,-1);
            result.complete(slot);
        } else if (bag!=null) {
            bag.use(slot);
            state=choosing.state();
            highlight(-1,-1);
        } else if (slot<hand.size()) select(slot);
    }
    private void locateMouse(MouseEvent e,boolean pressed) {
        int x=(int)((e.getX()-getWidth()*.5)/scale()+W*.5);
        int y=(int)((e.getY()-getHeight()*.5)/scale()+H*.5);
        if (heroChoice!=null) {
            int hero=heroes.hit(x,y);
            highlight(hero,-1);
            if (pressed) pick(hero);
            return;
        }
        if (bag!=null) {
            int target=bag.hit(x,y);
            highlight(-1,target);
            if (pressed) {
                if (target==BagView.CLOSE || !BagView.PANEL.contains(x,y)) toggleBag();
                else if (target>=0) pick(target);
            }
            return;
        }
        int slot=choice==null?-1:view.hit(x,y,drafting());
        int button=-1;
        for (int i=0;i<3;i++) {
            if (i==0 && scene.index>=Scenery.NORMAL) continue;
            if (control(i).contains(x,y)) button=i;
        }
        if (canOpenBag() && BagView.BUTTON.contains(x,y)) button=3;
        highlight(slot,button);
        if (!pressed) return;
        switch (button) {
            case 0 -> cycle();
            case 1 -> sound.toggle();
            case 2 -> fullscreen();
            case 3 -> toggleBag();
            default -> {
                if (play!=null && x>=1055 && y>=619) skip();
                else select(slot);
            }
        }
    }
    private void highlight(int slot,int button) {
        if (view.hover==slot && hot==button) return;
        view.hover=slot;
        hot=button;
        setCursor(Cursor.getPredefinedCursor(slot<0 && button<0 ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
    }
    private void select(int slot) {
        if (slot<0 || choice==null || elapsed()<315 || !drafting() && slot==state.sealed()) return;
        view.chosen=slot;
        highlight(-1,-1);
        CompletableFuture<Integer> ready=choice;
        choice=null;
        choosing=null;
        ready.complete(slot);
    }
    void lobby() {
        sound.silenceVoice();
        state=null;
        hand=List.of();
        scene.index=manual?ordinaryScene:0;
        sound.scene(false,true);
    }
    void chooseHero(CompletableFuture<Integer> ready) {
        lobby();
        highlight(-1,-1);
        heroChoice=ready;
    }
    void result(Battle.State current) { state=current; hand=List.of(); }
    void deal(Battle current,List<Battle.Choice> cards,CompletableFuture<Integer> ready) {
        choosing=current;
        state=current.state();
        hand=cards;
        choice=ready;
        view.reset(state);
        if (state.boss()!=null) scene.index=state.type()==Boss.SAINT?5:6;
        else if (state.round()==1 && state.enemy()>0) {
            if (!manual) ordinaryScene=state.wins()<4 ? state.wins() :
                    java.util.concurrent.ThreadLocalRandom.current().nextInt(Scenery.NORMAL);
            scene.index=ordinaryScene;
        }
        sound.scene(true,scene.index==0);
        start=System.nanoTime();
    }
    void animate(Battle.Play move,CompletableFuture<Void> completion) {
        play=move;
        finished=completion;
        lastTime=-1;
        start=System.nanoTime();
    }
    private int elapsed() { return (int)((System.nanoTime()-start)/1_000_000); }
    private boolean skippable(int time) {
        return play!=null && (play.transition() && action.change(play,time)!=null || time>=action.endingAt(play));
    }
    private void skip() {
        if (!skippable(elapsed())) return;
        sound.silenceVoice();
        finishMove();
    }
    private void finishMove() {
        state=play.after();
        play=null;
        hand=List.of();
        finished.complete(null);
    }
    private void tick() {
        if (play!=null) {
            int t=elapsed();
            action.cues(sound::cue,play,lastTime,t,scene.index==0);
            int dash=action.dashAt(play);
            if (scene.index==0 && lastTime<dash && t>=dash) scene.dash();
            lastTime=t;
            if (t>=action.duration(play)) finishMove();
        }
        view.tick();
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        drawFrame(graphics,(System.nanoTime()-epoch)/1e9,elapsed());
    }
    private Rectangle control(int slot) {
        if (scene.index>=Scenery.NORMAL) return new Rectangle(30,577+42*slot,99,34);
        return new Rectangle((state==null?963:495)+97*slot,state==null?25:62,91,31);
    }
    // The background clock runs continuously, while action time resets for each hand.
    void drawFrame(Graphics graphics,double clock,int t) {
        Graphics2D g=(Graphics2D)graphics.create();
        double k=scale();
        g.translate((getWidth()-W*k)/2,(getHeight()-H*k)/2);
        g.scale(k,k);
        g.clipRect(0,0,W,H);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (state==null) {
            if (heroChoice==null) scene.menu(g,clock);
            else {
                g.drawImage(cast.sky,0,0,W,H,null);
                heroes.paint(g,view.hover);
                g.dispose();
                return;
            }
        } else {
            Graphics2D world=(Graphics2D)g.create();
            Battle.State shown=play==null ? state : action.snapshot(play,t);
            double shake=play==null ? 0 : action.shake(play,t);
            if (shown.boss()!=null && shown.boss().move()==Boss.Move.FALL && shown.enemy()>0)
                shake+=(4-shown.boss().remaining())*1.35*Math.sin(clock*35);
            world.translate(shake,shake*.48);
            if (play!=null) action.track(world,play,t);
            if (state.boss()==null) scene.back(world,clock,shake);
            else scene.boss.back(world,clock,state,play,t,action);
            if (play==null) action.still(world,state,clock);
            else action.paint(world,play,t,scene.index==0);
            if (state.boss()==null) scene.front(world,clock,shake);
            else scene.boss.front(world,clock,shown,play,t,action);
            world.dispose();
            if (play!=null && (play.card()==Battle.Card.FLASH || play.card()==Battle.Card.DIVINE)) action.ink(g,t,play);
            g.setPaint(new GradientPaint(0,524,new Color(6,14,30,0),0,716,new Color(4,11,25,232)));
            g.fillRect(0,524,W,196);
            Ascension change=play==null?null:action.change(play,t);
            hud(g,shown,change);
            if (change!=null) change.caption(g,play);
            if (skippable(t)) {
                String line=change==null?shown.line():change.speech().text();
                if (change==null || change.age()>=Ascension.TALK) {
                    g.setColor(new Color(5,10,21,218));
                    g.fillRoundRect(216,600,848,75,10,10);
                    text(g,shown.rival(),640,622,sans(17),change==null?GOLD:new Color(change.rgb()));
                    text(g,"「"+line+"」",640,658,new Font(Font.DIALOG,Font.PLAIN,26),PAPER);
                }
                text(g,"空格  ·  跳过",1160,659,sans(17),PAPER);
            }
            if (!hand.isEmpty()) view.paint(g,hand,t,drafting(),play!=null);
            else if (play==null && (shown.enemy()==0 || shown.hp()==0)) {
                text(g,shown.enemy()==0 ? "胜  利" : "惜  败",640,341,brush.deriveFont(44f),PAPER);
            }
            if (play==null && (shown.enemy()==0 || shown.hp()==0)) {
                int y=drafting()?691:400;
                String line=shown.rival()+"「"+shown.line()+"」";
                g.setColor(new Color(6,14,28,210));
                g.fillRoundRect(285,y-28,710,39,10,10);
                text(g,line,640,y,new Font(Font.DIALOG,Font.PLAIN,21),PAPER);
            }
        }
        if (getComponentCount()>0 && getComponent(0).isVisible()) {
            g.setPaint(new GradientPaint(0,state==null?565:525,new Color(6,14,28,0),
                    0,state==null?661:602,new Color(6,14,28,state==null?162:213)));
            g.fillRect(0,525,W,H-525);
        }
        String[] labels={(scene.index<Scenery.NORMAL?"S  ":"")+Scenery.NAMES[scene.index],
                "M  "+sound.label(),restored==null?"F11 全屏":"Esc 窗口"};
        for (int i=0;i<3;i++) {
            Rectangle r=control(i);
            g.setColor(bag==null && hot==i?new Color(0xa8322a):new Color(6,14,28,195));
            g.fillRoundRect(r.x,r.y,r.width,r.height,11,11);
            text(g,labels[i],r.x+r.width/2,r.y+r.height/2+6,sans(16),i==0 && state!=null && state.boss()!=null?GOLD:PAPER);
        }
        if (canOpenBag()) BagView.button(g,choosing.bagSize(),bag==null && hot==3);
        else if (choosing!=null && choosing.enemy>0 && choosing.bagLocked())
            text(g,"月蚀 · 背包封禁",115,126,sans(18),GOLD);
        if (bag!=null) bag.paint(g,hot);
        if (choosing!=null && drafting() && !choosing.dropMessage().isEmpty())
            BagView.reward(g,choosing.dropMessage());
        g.dispose();
    }
    public static void glow(Graphics2D g,int x,int y,int r,int rgb,int a) {
        g.setPaint(new RadialGradientPaint(x,y,r,new float[]{0,1},new Color[]{
                new Color((a<<24)|rgb,true),new Color(rgb,true)}));
        g.fillOval(x-r,y-r,r*2,r*2);
    }
    public static void text(Graphics2D g,String value,int x,int y,Font font,Color color) {
        g.setFont(font);
        int left=x-g.getFontMetrics().stringWidth(value)/2;
        g.setColor(new Color(5,12,25,174));
        g.drawString(value,left+1,y+2);
        g.setColor(color);
        g.drawString(value,left,y);
    }
    private static void bar(Graphics2D g,int x,int y,int w,int h,int n,int max,Color color,boolean rtl) {
        int amount=w*n/max;
        g.setColor(new Color(0x091323));g.fillRect(x-2,y-2,w+4,h+4);
        g.setColor(new Color(0x34415a));g.fillRect(x,y,w,h);
        g.setColor(color);g.fillRect(rtl?x+w-amount:x,y,amount,h);
    }
    private void hud(Graphics2D g,Battle.State b,Ascension change) {
        g.setPaint(new GradientPaint(0,0,new Color(4,10,25,212),0,121,new Color(4,10,25,0)));
        g.fillRect(0,0,W,121);
        g.setFont(sans(23).deriveFont(Font.BOLD));
        g.setColor(PAPER);
        g.drawString(b.name(),44,42);
        String rival=b.boss()==null?b.rival():b.rival()+" · "+
                (change==null?b.boss().title():Boss.title(b.type(),change.shownPhase()));
        g.drawString(rival,1236-g.getFontMetrics().stringWidth(rival),42);
        g.setFont(sans(18));
        String health=b.hp()+" / "+b.maxHP();
        g.drawString(health,462-g.getFontMetrics().stringWidth(health),42);
        int shownHP=change==null ? b.enemy() : change.barHealth(b.enemyMax());
        g.drawString(shownHP+" / "+b.enemyMax(),818,42);
        bar(g,44,55,418,11,b.hp(),b.maxHP(),new Color(0xec5944),false);
        bar(g,818,55,418,11,shownHP,b.enemyMax(),new Color(0xf2b563),true);
        if (b.boss()!=null) {
            int total=Boss.phaseCount(b.type()), left=b.barsLeft();
            g.setColor(new Color(8,17,34,194));
            g.fillRoundRect(812,73,118,28,8,8);
            for (int i=0;i<total;i++) {
                int x=826+15*i;
                Polygon gem=new Polygon(new int[]{x,x+5,x,x-5},new int[]{79,87,95,87},4);
                g.setColor(i<left?GOLD:new Color(0x807665));
                if (i<left) g.fill(gem); else g.draw(gem);
            }
            text(g,"余 "+left+" 条",895,93,sans(16),PAPER);
        }
        bar(g,44,78,204,6,b.mp(),100,new Color(0x71dbeb),false);
        g.setFont(sans(16));
        g.setColor(Color.WHITE);g.drawString("气 "+b.mp()+"    ·    牌组 "+b.deckSize(),260,87);
        if (!b.chain().isEmpty() && play==null && b.enemy()>0 && b.hp()>0) {
            g.setColor(new Color(8,17,34,192));g.fillRoundRect(200,104,262,30,9,9);
            g.setColor(new Color(0x9affc5));g.drawString(b.chain(),212,125);
        }
        text(g,"第 "+(b.enemy()==0 && play==null ? b.wins() : b.wins()+1)+" 场   ·   "+(play==null ? b.round() : play.before().round())+" 回合",640,47,sans(20),PAPER);
        if (b.enemy()>0 && b.hp()>0 && play==null) {
            String intent=b.forecast();
            if (b.boss()!=null) g.setFont(sans(18));
            int width=g.getFontMetrics().stringWidth(intent);
            g.setColor(new Color(8,17,34,184));g.fillRoundRect(1216-width,73,width+20,28,8,8);
            g.setColor(GOLD);g.drawString(intent,1226-width,93);
            if (b.boss()!=null) {
                if (!b.boss().detail().isEmpty()) {
                    int w=g.getFontMetrics().stringWidth(b.boss().detail());
                    g.setColor(new Color(8,17,34,215));g.fillRoundRect(1216-w,107,w+20,29,8,8);
                    g.setColor(PAPER);g.drawString(b.boss().detail(),1226-w,128);
                }
                if (!b.boss().effects().isEmpty()) {
                    int w=g.getFontMetrics().stringWidth(b.boss().effects());
                    g.setColor(new Color(30,12,37,220));g.fillRoundRect(44,146,w+20,30,8,8);
                    text(g,b.boss().effects(),54+w/2,167,sans(16),new Color(0xffbbda));
                }
            }
        }
    }
}
