package com.lostale.hylostale.ui;

import com.lostale.hylostale.store.PersistantRpgStore;

import java.util.UUID;

public final class LostaleHudService {

    public record RpgState(int level, int xp, int maxHp, int hp, int maxSta, int sta) {}

    private final PersistantRpgStore store;

    public LostaleHudService(PersistantRpgStore store) {
        this.store = store;
    }

    public RpgState ensure(UUID uuid) {
        RpgState st = store.get(uuid);

        if (st == null) {
            int level = 1;
            int maxHp = computeMaxHp(level);
            int maxSta = computeMaxSta(level);
            st = new RpgState(level, 0, maxHp, maxHp, maxSta, maxSta);
            store.put(uuid, st);
            return st;
        }

        int expectedMaxHp = computeMaxHp(st.level());
        int expectedMaxSta = computeMaxSta(st.level());

        int hp = Math.min(st.hp(), expectedMaxHp);
        int sta = Math.min(st.sta(), expectedMaxSta);

        if (st.maxHp() != expectedMaxHp || st.hp() != hp || st.maxSta() != expectedMaxSta || st.sta() != sta) {
            st = new RpgState(st.level(), st.xp(), expectedMaxHp, hp, expectedMaxSta, sta);
            store.put(uuid, st);
        }
        return st;
    }

    public int nextThreshold(int level) {
        return Math.max(1, level * 100);
    }

    public int computeMaxHp(int level) {
        return 100 + (level - 1) * 10;
    }

    public int computeMaxSta(int level) {
        return 100 + (level - 1) * 10;
    }

    public RpgState addXp(UUID uuid, int delta) {
        RpgState cur = ensure(uuid);

        int level = cur.level();
        int xp = Math.max(0, cur.xp() + delta);

        while (xp >= nextThreshold(level)) {
            xp -= nextThreshold(level);
            level++;
        }

        int newMax = computeMaxHp(level);
        int newHp = Math.min(cur.hp(), newMax);

        int newMaxSta = computeMaxSta(level);
        int newSta = Math.min(cur.sta(), newMaxSta);


        RpgState next = new RpgState(level, xp, newMax, newHp, newMaxSta, newSta);
        store.put(uuid, next);
        return next;
    }

    //HEALTH

    public RpgState damage(UUID uuid, int amount) {
        RpgState st = ensure(uuid);
        int hp = Math.max(0, st.hp() - Math.max(0, amount));
        RpgState next = new RpgState(st.level(), st.xp(), st.maxHp(), hp, st.maxSta(), st.sta());
        store.put(uuid, next);
        return next;
    }

    public RpgState heal(UUID uuid, int amount) {
        RpgState st = ensure(uuid);
        int hp = Math.min(st.maxHp(), st.hp() + Math.max(0, amount));
        RpgState next = new RpgState(st.level(), st.xp(), st.maxHp(), hp, st.maxSta(), st.sta());
        store.put(uuid, next);
        return next;
    }

    public RpgState setHp(UUID uuid, int hp) {
        RpgState st = ensure(uuid);
        int v = Math.max(0, Math.min(st.maxHp(), hp));
        RpgState next = new RpgState(st.level(), st.xp(), st.maxHp(), v, st.maxSta(), st.sta());
        store.put(uuid, next);
        return next;
    }

    //STAMINA

    public RpgState decrease(UUID uuid, int amount) {
        RpgState st = ensure(uuid);
        int sta = Math.max(0, st.sta() - Math.max(0, amount));
        RpgState next = new RpgState(st.level(), st.xp(), st.maxHp(), st.hp(), st.maxSta(), sta);
        store.put(uuid, next);
        return next;
    }

    public RpgState regen(UUID uuid, int amount) {
        RpgState st = ensure(uuid);
        int sta = Math.min(st.maxSta(), st.sta() + Math.max(0, amount));
        RpgState next = new RpgState(st.level(), st.xp(), st.maxHp(), st.hp(), st.maxSta(), sta);
        store.put(uuid, next);
        return next;
    }

    public RpgState setSta(UUID uuid, int sta) {
        RpgState st = ensure(uuid);
        int v = Math.max(0, Math.min(st.maxSta(), sta));
        RpgState next = new RpgState(st.level(), st.xp(), st.maxHp(), st.hp(), st.maxSta(), v);
        store.put(uuid, next);
        return next;
    }


    //LEVEL

    public RpgState setLevel(UUID uuid, int level) {
        RpgState st = ensure(uuid);
        int lvl = Math.max(1, level);
        int max = computeMaxHp(lvl);
        int hp = Math.min(st.hp(), max);
        int maxSta = computeMaxSta(lvl);
        int sta = Math.min(st.sta(), maxSta);

        RpgState next = new RpgState(lvl, st.xp(), max, hp, maxSta, sta);
        store.put(uuid, next);
        return next;
    }

    public boolean isDead(RpgState st) {
        return st.hp() <= 0;
    }

    public boolean isTire(RpgState st) {
        return st.sta() <= st.maxSta();
    }

    public String formatXp(RpgState st) {
        return "Niveau: " + st.level() + " | XP: " + st.xp() + "/" + nextThreshold(st.level());
    }
}
