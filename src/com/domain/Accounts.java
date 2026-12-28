package com.domain;

import java.nio.file.*;
import java.util.*;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class Accounts {
    public record User(String id,String username,String password,String phone,int errors,int best) {
        public boolean state(){ return errors<3; }
        public User update(int mistakes,int score){
            return new User(id,username,password,phone,mistakes,Math.max(best,score));
        }
    }
    final Properties db=new Properties();
    final Path file=Path.of(System.getProperty("user.home"),".moonring","users.properties");
    final SecureRandom rng=new SecureRandom();

    public Accounts() throws Exception {
        Files.createDirectories(file.getParent());
        if(Files.exists(file)) try(var in=Files.newInputStream(file)){ db.load(in); }
    }
    public User get(String name){
        if(!db.containsKey(name)) return null;
        String[] a=db.getProperty(name).split(",");
        return new User(a[0],name,a[1],a[2],Integer.parseInt(a[3]),Integer.parseInt(a[4]));
    }
    public void save(User u) throws Exception {
        db.setProperty(u.username,String.join(",",u.id,u.password,u.phone,""+u.errors,""+u.best));
        Path tmp=Files.createTempFile(file.getParent(),"save",".tmp");
        try(var out=Files.newOutputStream(tmp)){ db.store(out,"Moon Ring"); }
        Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
    }
    public String hash(String s,String salt) throws Exception {
        var spec=new PBEKeySpec(s.toCharArray(),salt.getBytes(java.nio.charset.StandardCharsets.UTF_8),120000,256);
        return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
    }
    public String code(){
        String letters="abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
        StringBuilder b=new StringBuilder();
        for(int i=0;i<4;i++) b.append(letters.charAt(rng.nextInt(52)));
        return b.insert(rng.nextInt(5),rng.nextInt(10)).toString();
    }
    public String id(){
        if(db.size()>=100000) throw new IllegalStateException("账号已满");
        while(true){
            String id="snownight"+String.format(Locale.ROOT,"%05d",rng.nextInt(100000));
            if(db.values().stream().noneMatch(v->v.toString().startsWith(id+","))) return id;
        }
    }
}