package com.grandregent.nuitnoire.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Lampe torche : clic droit pour allumer/éteindre. 1 durabilité = 1 seconde de batterie (20 min). Recharge à l'enclume avec de la redstone. */
public class FlashlightItem extends Item {
    public FlashlightItem(Properties props) { super(props); }

    public static boolean isOn(ItemStack s) {
        return s.getItem() instanceof FlashlightItem && s.hasTag() && s.getTag().getBoolean("on");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        boolean on = !isOn(s);
        if (on && s.getDamageValue() >= s.getMaxDamage() - 1) return InteractionResultHolder.fail(s); // batterie vide
        s.getOrCreateTag().putBoolean("on", on);
        level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.6F, on ? 1.4F : 0.9F);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Items.REDSTONE);
    }
}
