package com.grandregent.nuitnoire;

import com.grandregent.nuitnoire.entity.ModEntities;
import com.grandregent.nuitnoire.entity.StalkerEntity;
import com.grandregent.nuitnoire.item.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(NuitNoire.MODID)
public class NuitNoire {
    public static final String MODID = "nuitnoire";

    public NuitNoire() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        bus.addListener(this::onAttributes);
        bus.addListener(this::onTab);
        MinecraftForge.EVENT_BUS.register(new HorrorDirector());
    }

    private void onAttributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.STALKER.get(), StalkerEntity.createAttributes().build());
    }

    private void onTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(ModItems.FLASHLIGHT);
            e.accept(ModItems.BANDAGE);
        }
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            e.accept(ModItems.STALKER_SPAWN_EGG);
        }
    }
}
