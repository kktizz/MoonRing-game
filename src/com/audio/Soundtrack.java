package com.audio;

import javax.sound.sampled.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class Soundtrack implements AutoCloseable {
    private final ScheduledExecutorService audio=Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread=new Thread(r,"MoonRing audio");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<String,Clip> clips=new HashMap<>();
    private volatile boolean enabled=true, unavailable, closed;
    private volatile String requested;
    private volatile boolean wind;
    // Only the audio thread mutates the playing track and transition.
    private Clip music,voice;
    private ScheduledFuture<?> transition,unduck;

    public Soundtrack() {
        audio.execute(() -> {
            for (String name:List.of("lobby","steel","draw","step","wind","score",
                    "down0","down1","down2","down3","mask","cloth")) {
                try (var wav=BattleSpeech.open(name)) {
                    Clip clip=AudioSystem.getClip();
                    try {
                        clip.open(wav);
                        clips.put(name,clip);
                    } finally {
                        if (!clip.isOpen()) clip.close();
                    }
                } catch (Exception e) {
                    System.err.println("音频未启用 "+name+" "+e.getMessage());
                }
            }
            unavailable=clips.isEmpty();
        });
    }
    public String label() { return unavailable ? "无声" : enabled ? "音开" : "音关"; }
    public void toggle() { enabled=!enabled; sync(); }
    public void scene(boolean battle,boolean snow) {
        requested=battle ? "score" : "lobby";
        wind=battle && snow;
        sync();
    }
    private void sync() { if (!closed) audio.execute(this::update); }
    private void update() {
        if (closed) return;
        if (!enabled) {
            cancelTransition();
            endVoice();
            clips.values().forEach(Clip::stop);
            return;
        }
        Clip air=clips.get("wind");
        if (air!=null) {
            if (!wind) air.stop();
            else if (!air.isRunning()) air.loop(Clip.LOOP_CONTINUOUSLY);
        }
        Clip next=requested==null ? null : clips.get(requested);
        if (next==music) {
            cancelTransition();
            if (music!=null && !music.isRunning()) music.loop(Clip.LOOP_CONTINUOUSLY);
            return;
        }
        if (transition!=null) return;
        if (music==null || !music.isRunning() || !music.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            switchMusic(next);
            return;
        }
        // Fade the outgoing piece on the audio thread, never overlap the two loops.
        FloatControl gain=(FloatControl)music.getControl(FloatControl.Type.MASTER_GAIN);
        long start=System.nanoTime();
        transition=audio.scheduleAtFixedRate(() -> {
            double fraction=(System.nanoTime()-start)/240_000_000.0;
            if (fraction>=1) switchMusic(next);
            else gain.setValue(Math.max(gain.getMinimum(),(float)(-48*fraction*fraction)));
        },0,16,TimeUnit.MILLISECONDS);
    }
    private void cancelTransition() {
        if (transition==null) return;
        transition.cancel(false);
        transition=null;
        mix();
    }
    private void switchMusic(Clip next) {
        if (music!=null) music.stop();
        cancelTransition();
        music=next;
        if (music!=null && enabled && !closed) {
            mix();
            music.setFramePosition(0);
            music.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }
    private void mix() {
        if (music==null || transition!=null || !music.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain=(FloatControl)music.getControl(FloatControl.Type.MASTER_GAIN);
        gain.setValue(Math.max(gain.getMinimum(),Math.min(voice==null?0f:-11f,gain.getMaximum())));
    }
    private void endVoice() {
        if (unduck!=null) unduck.cancel(false);
        unduck=null;
        if (voice!=null) {
            voice.stop();
            voice.close();
            voice=null;
            mix();
        }
    }
    public void silenceVoice() { if (!closed) audio.execute(this::endVoice); }
    private void speak(String name) {
        endVoice();
        try (var wav=BattleSpeech.open(name)) {
            voice=AudioSystem.getClip();
            voice.open(wav);
            if (closed || !enabled) { endVoice(); return; }
            mix();
            voice.start();
            unduck=audio.schedule(this::endVoice,voice.getMicrosecondLength()/1000+80,TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            endVoice();
            System.err.println("无法播放 "+name+" "+e.getMessage());
        }
    }
    public void cue(String name) {
        if (!closed && enabled) audio.execute(() -> {
            if (name.startsWith("voice/")) {
                if (enabled && !closed) speak(name);
                return;
            }
            Clip clip=clips.get(name);
            if (clip!=null && enabled && !closed) {
                clip.stop();
                clip.setFramePosition(0);
                clip.start();
            }
        });
    }
    @Override public void close() {
        if (closed) return;
        closed=true;
        audio.execute(() -> {
            cancelTransition();
            endVoice();
            clips.values().forEach(Clip::close);
        });
        audio.shutdown();
    }
}
