package com.domain;

import java.util.List;

public enum Consumable {
    PEACH("桃子",10),
    EGG("煎蛋",20),
    CHICKEN("花酿鸡",30),
    BASS("黑背鲈鱼",40),
    SOUP("白玉汤",50);

    public static final List<Consumable> ALL=List.of(values());
    public final String name;
    public final int num;

    Consumable(String name,int num) {
        this.name=name;
        this.num=num;
    }
}
