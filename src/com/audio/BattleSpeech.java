package com.audio;

import com.battle.Battle;
import com.battle.Boss;
import javax.sound.sampled.*;
import java.io.*;
import java.util.concurrent.ConcurrentHashMap;

/** Japanese dialogue. Keys are named from the opponent's perspective. */
public record BattleSpeech(String key, String text) {
    private static final ConcurrentHashMap<String,Integer> lengths=new ConcurrentHashMap<>();

    public static BattleSpeech ending(Battle.State s) {
        return new BattleSpeech("voice/"+(s.enemy()==0?"lose":"win")+s.type(),s.line());
    }
    public static BattleSpeech change(int type,int next) {
        if (type==Boss.SAINT && next==2)
            return new BattleSpeech("voice/saint2","面を割るとは……やるな。");
        if (type==Boss.EMPEROR && next==2)
            return new BattleSpeech("voice/emperor2","光よ、闇に沈め。");
        if (type==Boss.EMPEROR && next==3)
            return new BattleSpeech("voice/emperor3","仮面を砕いた代償だ！");
        throw new IllegalArgumentException("Unknown phase "+type+"/"+next);
    }

    static AudioInputStream open(String name) throws IOException, UnsupportedAudioFileException {
        String path="assets/"+name+".wav";
        InputStream in=BattleSpeech.class.getResourceAsStream("/"+path);
        if (in==null) in=new FileInputStream(path);
        BufferedInputStream buf=new BufferedInputStream(in);
        try { return AudioSystem.getAudioInputStream(buf); }
        catch (IOException | UnsupportedAudioFileException e) { buf.close(); throw e; }
    }
    public int millis() {
        return lengths.computeIfAbsent(key,k -> {
            try (var in=open(k)) {
                return Math.round(1000f*in.getFrameLength()/in.getFormat().getFrameRate());
            } catch (IOException | UnsupportedAudioFileException unavailable) { return 0; }
        });
    }

    // Text mode has no battle clock. Wait only when there is a playable line.
    public void speak(String name) {
        System.out.println(name+"「"+text+"」");
        if (millis()<=0) return;
        try (var input=open(key); SourceDataLine line=AudioSystem.getSourceDataLine(input.getFormat())) {
            line.open(input.getFormat());
            line.start();
            byte[] data=new byte[4096];
            for (int read;(read=input.read(data))!=-1;) line.write(data,0,read);
            line.drain();
        } catch (Exception e) {
            System.err.println("无法播放 "+key+" "+e.getMessage());
        }
    }
}
