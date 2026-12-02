package com.grandregent.nuitnoire;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Sanité (0-100) et saignement (secondes restantes), stockés dans les données persistantes du joueur. */
public final class FearData {
    private static final String SANITY = "nn_sanity";
    private static final String BLEED = "nn_bleed";

    private FearData() {}

    public static double sanity(Player p) {
        CompoundTag t = p.getPersistentData();
        return t.contains(SANITY) ? t.getDouble(SANITY) : 100.0;
    }

    public static void setSanity(Player p, double v) {
        p.getPersistentData().putDouble(SANITY, Mth.clamp(v, 0.0, 100.0));
    }

    public static void addSanity(Player p, double d) {
        setSanity(p, sanity(p) + d);
    }

    public static int bleed(Player p) {
        return p.getPersistentData().getInt(BLEED);
    }

    public static void setBleed(Player p, int seconds) {
        p.getPersistentData().putInt(BLEED, Math.max(0, seconds));
    }

    public static double thirst(Player p) {
        CompoundTag t = p.getPersistentData();
        return t.contains("nn_thirst") ? t.getDouble("nn_thirst") : 100.0;
    }

    public static void setThirst(Player p, double v) {
        p.getPersistentData().putDouble("nn_thirst", Mth.clamp(v, 0.0, 100.0));
    }

    public static double warmth(Player p) {
        CompoundTag t = p.getPersistentData();
        return t.contains("nn_warmth") ? t.getDouble("nn_warmth") : 100.0;
    }

    public static void setWarmth(Player p, double v) {
        p.getPersistentData().putDouble("nn_warmth", Mth.clamp(v, 0.0, 100.0));
    }
}
