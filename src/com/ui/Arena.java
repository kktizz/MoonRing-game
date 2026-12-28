package com.ui;

import com.battle.Battle;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Arrays;
import java.util.concurrent.*;
import javax.swing.*;

public class Arena extends JFrame {
    final SnowStage art = new SnowStage();
    final JLabel prompt = new JLabel("", SwingConstants.CENTER);
    final JLabel notice = new JLabel("", SwingConstants.CENTER);
    final JPanel options = new JPanel(new GridLayout(1,0,10,0));
    final JPanel menu = new JPanel(new BorderLayout(0,4));
    final BlockingQueue<String> replies = new LinkedBlockingQueue<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Arena window = new Arena();
            new Thread(() -> {
                try {
                    Main game = new Main();
                    game.ui = window;
                    if (Arrays.asList(args).contains("--trial")) game.play(null,Battle.Hero.HIYUKI);
                    game.run();
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(window,e.toString(),"运行错误",JOptionPane.ERROR_MESSAGE);
                        window.shutdown();
                    });
                }
            },"MoonRing").start();
        });
    }
    Arena() {
        super("月下擂台   ·   雪夜牌决");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent e) { art.releaseKeys(); }
        });
        setContentPane(art);
        art.setLayout(null);
        menu.setOpaque(false);
        options.setOpaque(false);
        notice.setForeground(new Color(0xffdfab));
        notice.setFont(SnowStage.sans(15));
        prompt.setForeground(Color.WHITE);
        prompt.setFont(SnowStage.sans(18));
        menu.add(notice,BorderLayout.NORTH);
        menu.add(prompt,BorderLayout.CENTER);
        menu.add(options,BorderLayout.SOUTH);
        menu.setVisible(false);
        art.add(menu);
        Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1280,Math.min(desktop.width-38,(desktop.height-74)*16/9));
        art.setPreferredSize(new Dimension(width,width*9/16));
        pack();
        setMinimumSize(new Dimension(Math.min(width,840),Math.min(width*9/16,472)));
        setLocationRelativeTo(null);
        setVisible(true);
    }
    void shutdown() {
        art.stop();
        dispose();
    }
    void lobby() {
        SwingUtilities.invokeLater(art::lobby);
    }
    void log(String text) {
        SwingUtilities.invokeLater(() -> notice.setText(text));
    }
    void result(Battle.State state) {
        SwingUtilities.invokeLater(() -> art.result(state));
    }
    int chooseHero() throws Exception {
        CompletableFuture<Integer> chosen=new CompletableFuture<>();
        SwingUtilities.invokeLater(() -> {
            notice.setText("");
            menu.setVisible(false);
            art.chooseHero(chosen);
        });
        return chosen.get();
    }
    int choose(Battle battle, List<Battle.Choice> hand) throws Exception {
        CompletableFuture<Integer> chosen = new CompletableFuture<>();
        SwingUtilities.invokeLater(() -> {
            notice.setText("");
            menu.setVisible(false);
            art.deal(battle,hand,chosen);
        });
        return chosen.get();
    }
    void animate(Battle.Play move) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        SwingUtilities.invokeLater(() -> art.animate(move,done));
        done.get();
    }
    private JButton button(String text,boolean highlight) {
        JButton btn = new JButton(text);
        btn.setFont(SnowStage.sans(17));
        btn.setBackground(new Color(highlight ? 0xa8322a : 0x192940));
        btn.setForeground(new Color(0xffedcf));
        btn.setBorder(BorderFactory.createLineBorder(new Color(highlight ? 0xf1b87a : 0x697790)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFocusPainted(false);
        return btn;
    }
    void submit(Component source,String value) {
        if (source.getParent()!=options || !source.isEnabled()) return;
        for (Component c:options.getComponents()) c.setEnabled(false);
        notice.setText("");
        replies.offer(value);
    }
    String read(String title,String[] choices) {
        SwingUtilities.invokeLater(() -> {
            options.removeAll();
            prompt.setText(title.contains("y/n") ? "继续下一场？" :
                    choices.length==5 ? "雪 夜 牌 决     ·     选取招式，连胜构筑牌组" : title);
            boolean next = title.contains("y/n");
            String[] labels = next ? new String[]{"继续挑战","结束结算"} : choices;
            for (int i=0;i<labels.length;i++) {
                JButton btn = button(labels[i],labels.length==5 ? i==4 : i==0);
                String value = next ? (i==0?"y":"n") : String.valueOf(i+1);
                btn.addActionListener(e -> submit(btn,value));
                options.add(btn);
            }
            if (labels.length == 0) {
                JTextField field = title.contains("密码") ? new JPasswordField() : new JTextField();
                field.setFont(SnowStage.sans(18));
                field.addActionListener(e -> submit(field,field.getText()));
                options.add(field);
                JButton ok = button("确认",true);
                ok.addActionListener(e -> submit(field,field.getText()));
                options.add(ok);
                SwingUtilities.invokeLater(field::requestFocusInWindow);
            }
            menu.setVisible(true);
            art.doLayout();
            art.revalidate();
            art.repaint();
        });
        try { return replies.take(); }
        catch (InterruptedException e) { throw new IllegalStateException(e); }
    }
}
