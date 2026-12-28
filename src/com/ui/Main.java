package com.ui;

import com.audio.BattleSpeech;
import com.battle.Battle;
import com.domain.Accounts;
import com.domain.Consumable;
import java.util.*;
import java.io.*;

public class Main {
    final Scanner input=new Scanner(System.in);
    final Accounts db=new Accounts();
    Arena ui;
    Main() throws Exception {}
    public static void main(String[] args) throws Exception { new Main().run(); }
    void say(String s){ if(ui==null) System.out.println(s); else ui.log(s); }
    String ask(String title,String... choices){
        if(ui!=null) return ui.read(title,choices);
        System.out.print(title+" ");
        for(int i=0;i<choices.length;i++) System.out.print((i+1)+"."+choices[i]+"  ");
        if(title.contains("密码") && choices.length==0 && System.console()!=null)
            return new String(System.console().readPassword());
        return input.nextLine();
    }
    int number(String title,int min,int max,String... choices){
        while(true){
            try{
                int n=Integer.parseInt(ask(title,choices));
                if(n>=min && n<=max) return n;
            }catch(NumberFormatException ignored){}
            say("请输入 "+min+" 至 "+max+" 的整数");
        }
    }
    void run() throws Exception {
        try{
            while(true){
                if(ui!=null) ui.lobby();
                int op=ui==null ? number("月下擂台 · 文字格斗游戏",1,4,"登录","注册","忘记密码","退出")
                        : number("月下擂台 · 雪夜牌决",1,5,"登录","注册","忘记密码","退出","快速试玩");
                if(op==5){play(null);continue;}
                if(op==4) break;
                String name=ask("用户名（3–16 位字母或数字，至少一个字母）");
                var u=db.get(name);
                if(op==2){
                    if(u!=null){say("用户名已存在");continue;}
                    if(!name.matches("(?=.*[A-Za-z])[A-Za-z0-9]{3,16}")){say("用户名格式错误");continue;}
                }else if(u==null){say("用户名未注册，请先注册");continue;}
                if(op!=1){
                    String phone=ask("手机号（1 开头的 11 位数字）");
                    if(!phone.matches("1[0-9]{10}") || (u!=null && !db.hash(phone,"tel"+u.id()).equals(u.phone()))){
                        say("手机号错误");continue;
                    }
                    String pass=ask("新密码（3–8 位，须含字母和数字）");
                    if(!pass.matches("(?=.*[A-Za-z])(?=.*[0-9])[A-Za-z0-9]{3,8}")){say("密码格式错误");continue;}
                    if(!pass.equals(ask("再次输入密码"))){say("两次密码不一致");continue;}
                    String id=u==null?db.id():u.id();
                    db.save(new Accounts.User(id,name,db.hash(pass,id),db.hash(phone,"tel"+id),0,u==null?0:u.best()));
                    say((u==null?"注册成功":"密码已重置，账户可用")+" · "+id);
                    continue;
                }
                while(true){
                    if(!u.state()){say("用户"+name+"已经锁定，请联系黑马程序员官方客服：XXX-XXXXX 或使用忘记密码");break;}
                    String pass=ask("登录密码（留空返回）");
                    if(pass.isEmpty()) break;
                    String code=db.code();
                    while(!code.equals(ask("输入验证码（区分大小写）  "+code))){
                        say("验证码输入错误，请重新输入");code=db.code();
                    }
                    if(db.hash(pass,u.id()).equals(u.password())){
                        db.save(u.update(0,0));
                        play(db.get(name));break;
                    }
                    u=u.update(u.errors()+1,0);db.save(u);
                    say("密码错误，剩余机会 "+(3-u.errors()));
                }
            }
        }catch(NoSuchElementException end){say("输入已结束");}
        if(ui!=null) javax.swing.SwingUtilities.invokeLater(ui::shutdown);
    }

    private int chooseCard(Battle b) {
        while (true) {
            say("第 "+(b.wins+1)+" 场 · 第 "+b.round+" 回合");
            say(b.status());
            for (int i=0; i<b.hand.size(); i++) say((i+1)+". "+(b.sealed==i?"【封禁】":"")+b.hand.get(i));
            String key=ask("出牌 1–3  /  B 背包（"+b.bagSize()+"）").trim();
            if (key.matches("[1-3]")) {
                int index=Integer.parseInt(key)-1;
                if (index!=b.sealed) return index;
                say("虚空封禁，请选另一张牌");
            } else if (key.equalsIgnoreCase("b")) openBag(b);
            else say("请输入 1、2、3 出牌，或输入 B 打开背包");
        }
    }
    private void openBag(Battle b) {
        if (b.bagLocked()) {
            say("月蚀 · 本回合背包已封禁");
            return;
        }
        if (b.bagSize()==0) {
            say("背包为空。每场胜利有 30% 概率获得一份食物。");
            return;
        }
        while (true) {
            say("背包  ·  生命 "+b.hp+"/"+b.maxHP+"  ·  使用食物不消耗回合");
            for (int i=0;i<Consumable.ALL.size();i++) {
                Consumable item=Consumable.ALL.get(i);
                int count=b.count(item);
                if (count==0) continue;
                say((i+1)+". "+item.name+" ×"+count+"  生命 +"+item.num+"  本次 +"+b.healing(item));
            }
            if (b.hp==b.maxHP) {
                say("生命已满，食物已保留。");
                return;
            }
            int key=number("输入道具编号使用，0 返回出牌",0,Consumable.ALL.size());
            if (key==0) return;
            Consumable item=Consumable.ALL.get(key-1);
            int healed=b.use(item);
            if (healed==0) say("背包中没有"+item.name);
            else say("使用"+item.name+"，生命 +"+healed+"，剩余 "+b.count(item)+" 份");
            if (b.bagSize()==0 || b.hp==b.maxHP) return;
        }
    }

    void play(Accounts.User user) throws Exception {
        int choice=ui==null ? number("选择剑士",1,2,"绯月","苍介")-1 : ui.chooseHero();
        play(user,Battle.Hero.values()[choice]);
    }
    void play(Accounts.User user,Battle.Hero hero) throws Exception {
        boolean trial = user == null;
        int best = trial ? 0 : user.best();
        Battle b;
        if (trial) {
            b = new Battle(hero.name,5,13,2,hero);
        } else {
            say("欢迎 "+user.username()+"  ·  最高连胜 "+best+"  ·  分配 20 点，推荐 5 / 13 / 2");
            int h = number("生命 +10 / 点（0–20）",0,20);
            int a = number("攻击前 12 点每点 +2，之后每点 +1（剩余 "+(20-h)+"）",0,20-h);
            int d = 20-h-a;
            number("防御 +1 / 点，请输入剩余点数 "+d,d,d);
            b = new Battle(user.username(),h,a,d,hero);
        }
        if (ui == null) say(b.stats());
        while (true) {
            b.startNext(trial);
            while (b.hp > 0 && b.enemy > 0) {
                int slot = ui==null ? chooseCard(b) : ui.choose(b,b.hand);
                Battle.Play play = b.turn(slot);
                if (ui != null) ui.animate(play);
                else {
                    say(play.card().name+" 命中 "+play.dealt()+"  ·  回血 "+play.healed());
                    if (play.transition()) {
                        BattleSpeech.change(b.type,b.boss.phase).speak(b.foe.name()+" · "+play.after().boss().title());
                    }
                    if (!play.message().isEmpty()) say(play.message());
                    if (play.hits()>0) say(play.before().intent()+"  ·  受到 "+play.suffered()+" 伤害");
                }
            }
            if (ui==null) BattleSpeech.ending(b.state()).speak(b.foe.name());
            if (b.hp <= 0) break;
            String bonus = b.reward();
            if (!trial && b.wins > best) db.save(user.update(0,b.wins));
            var rewards = b.offers();
            int selected;
            if (ui == null) {
                if (!b.dropMessage().isEmpty()) say(b.dropMessage());
                say("胜利 · 强化每级增加 20% 基础威力。高伤牌每手至多一张，抽到高伤名额时才优先起手。");
                for (int i=0; i<rewards.size(); i++) say((i+1)+". "+rewards.get(i));
                selected = number("选择奖励（1–3）",1,3)-1;
            } else {
                selected = ui.choose(b,rewards);
                ui.result(b.state());
            }
            b.learn(selected);
            say(bonus+"   ·   已选 "+rewards.get(selected).name());
            String answer;
            do { answer = ask("继续下一场？（y/n）"); } while (!answer.matches("[yYnN]"));
            if (answer.equalsIgnoreCase("n")) break;
        }
        String score = "本次连胜 "+b.wins+(trial ? "  ·  试玩" : "  ·  最高连胜 "+Math.max(best,b.wins));
        if (ui == null) say(score+"  ·  "+b.stats());
        else ask(score,"返回大厅");
    }
}
