package com.grandregent.nuitnoire;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;

/** Soif et froid (0-100). Appelé une fois par seconde. Jamais létal : les dégâts s'arrêtent à 1 coeur. */
public final class Needs {
    private Needs() {}

    public static void tick(ServerPlayer p, ServerLevel lvl) {
        BlockPos pos = p.blockPosition();
        int sec = p.tickCount / 20;
        boolean sky = lvl.canSeeSky(pos);
        long t = lvl.getDayTime() % 24000L;
        boolean night = t > 13000L && t < 23000L;
        float temp = lvl.getBiome(pos).value().getBaseTemperature();

        // ---------------- soif : ~40 min de 100 à 0 au repos
        double before = FearData.thirst(p);
        double rate = 0.04;
        if (p.isSprinting()) rate += 0.04;
        if (temp >= 1.0F) rate += 0.03;
        FearData.setThirst(p, before - rate);
        double thirst = FearData.thirst(p);
        if (before >= 30 && thirst < 30) p.displayClientMessage(Component.translatable("message.nuitnoire.thirsty"), true);
        if (thirst < 20) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, true, false));
            FearData.addSanity(p, -0.1);
        }
        if (thirst <= 0 && sec % 4 == 0 && p.getHealth() > 2.0F) p.hurt(p.damageSources().generic(), 1.0F);

        // ---------------- froid
        double wBefore = FearData.warmth(p);
        boolean rain = lvl.isRainingAt(pos);
        double delta = 0.0;
        if (temp < 0.2F) delta -= 0.15;
        else if (temp < 0.5F) delta -= 0.04;
        if (night && sky) delta -= 0.05;
        if (!sky && p.getY() < lvl.getSeaLevel() - 10) delta -= 0.03;
        if (rain) delta -= 0.12;
        if (p.isInWater()) delta -= 0.25;
        int leather = 0;
        for (ItemStack s : p.getArmorSlots()) {
            if (s.getItem() instanceof ArmorItem a && a.getMaterial() == ArmorMaterials.LEATHER) leather++;
        }
        if (delta < 0) delta *= 1.0 - 0.2 * leather; // le cuir protège du froid
        if (!night && sky && temp >= 0.5F && !rain) delta += 0.2;
        if (nearHeat(lvl, pos)) delta += 0.6;
        FearData.setWarmth(p, wBefore + delta);
        double w = FearData.warmth(p);

        if (wBefore >= 40 && w < 40) p.displayClientMessage(Component.translatable("message.nuitnoire.cold"), true);
        if (w < 30) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, true, false));
            FearData.addSanity(p, -0.1);
        }
        if (w < 15) p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0, true, false));
        if (w <= 0 && sec % 3 == 0 && p.getHealth() > 2.0F) p.hurt(p.damageSources().freeze(), 1.0F);
    }

    private static boolean nearHeat(ServerLevel lvl, BlockPos c) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -3; x <= 3; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -3; z <= 3; z++) {
                    m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                    BlockState s = lvl.getBlockState(m);
                    if (s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE) || s.is(Blocks.LAVA)) return true;
                    if (s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT)
                            && (s.is(BlockTags.CAMPFIRES) || s.is(Blocks.FURNACE) || s.is(Blocks.BLAST_FURNACE) || s.is(Blocks.SMOKER))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static void onFinish(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ItemStack s = e.getItem();
        double gain = 0.0;
        if (s.is(Items.POTION) && PotionUtils.getPotion(s) == Potions.WATER) gain = 35.0;
        else if (s.is(Items.MILK_BUCKET)) gain = 25.0;
        else if (s.is(Items.MELON_SLICE)) gain = 8.0;
        else if (s.is(Items.APPLE)) gain = 4.0;
        else if (s.is(Items.SWEET_BERRIES)) gain = 3.0;
        if (gain > 0) FearData.setThirst(p, FearData.thirst(p) + gain);
    }
}
