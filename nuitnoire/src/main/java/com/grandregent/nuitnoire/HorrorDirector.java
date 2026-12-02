package com.grandregent.nuitnoire;

import com.grandregent.nuitnoire.entity.ModEntities;
import com.grandregent.nuitnoire.entity.StalkerEntity;
import com.grandregent.nuitnoire.item.FlashlightItem;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Le « réalisateur » de l'horreur : sanité, hallucinations sonores, événements paranormaux,
 * apparition (rare) du Stalker, saignement et faisceau de la lampe torche.
 */
public class HorrorDirector {
    private record Task(long due, Runnable run) {}
    private record Beam(ResourceKey<Level> dim, BlockPos pos) {}

    private final List<Task> tasks = new ArrayList<>();
    private final Map<UUID, Beam> beams = new HashMap<>();

    private static final String[] HALLUCINATIONS = {
            "entity.creeper.primed", "entity.zombie.ambient", "block.wooden_door.open",
            "block.chest.open", "entity.skeleton.ambient", "entity.villager.ambient", "entity.enderman.stare"
    };

    // ------------------------------------------------------------------ scheduler

    private void later(ServerPlayer p, int delay, Runnable r) {
        tasks.add(new Task(p.server.getTickCount() + delay, r));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        long now = e.getServer().getTickCount();
        List<Task> due = new ArrayList<>();
        tasks.removeIf(t -> {
            if (t.due() <= now) { due.add(t); return true; }
            return false;
        });
        due.forEach(t -> t.run().run());
    }

    // ------------------------------------------------------------------ player tick

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 4 == 0) updateFlashlight(p);
        if (p.tickCount % 20 != 0 || p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        ServerLevel lvl = p.serverLevel();
        if (lvl.dimension() != Level.OVERWORLD) return;
        tickSanity(p, lvl);
        Needs.tick(p, lvl);
        tickBleeding(p, lvl);
        tickEvents(p, lvl);
        tickSpawn(p, lvl);
    }

    // ------------------------------------------------------------------ sanity

    private void tickSanity(ServerPlayer p, ServerLevel lvl) {
        int light = lvl.getMaxLocalRawBrightness(p.blockPosition());
        double s = FearData.sanity(p);
        if (light <= 3) s -= 0.2;
        else if (light >= 10) s += 0.25;
        FearData.setSanity(p, s);
        s = FearData.sanity(p);

        int sec = p.tickCount / 20;
        if (s < 60) { // battement de coeur
            int period = s < 25 ? 1 : s < 40 ? 2 : 3;
            if (sec % period == 0) playAt(p, "entity.warden.heartbeat", p.position(), (float) (0.4 + (60 - s) / 60.0), 1.0F);
        }
        if (s < 50 && p.getRandom().nextDouble() < (50 - s) / 50.0 * 0.06) hallucinate(p);
        if (s < 25) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, true, false));
        if (s < 12) p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0, true, false));
    }

    private void hallucinate(ServerPlayer p) {
        String id = HALLUCINATIONS[p.getRandom().nextInt(HALLUCINATIONS.length)];
        float pitch = id.contains("villager") ? 0.6F : 0.9F + p.getRandom().nextFloat() * 0.2F;
        playAt(p, id, behind(p, 8 + p.getRandom().nextInt(8), 2.0), 0.9F, pitch);
    }

    // ------------------------------------------------------------------ paranormal events

    private void tickEvents(ServerPlayer p, ServerLevel lvl) {
        long now = lvl.getGameTime();
        var data = p.getPersistentData();
        if (now < data.getLong("nn_next_event")) return;
        long t = lvl.getDayTime() % 24000L;
        boolean night = t > 13000L && t < 23000L;
        boolean covered = !lvl.canSeeSky(p.blockPosition());
        if (!night && !covered) return;
        double chance = (1.0 / 90.0) * (1.0 + (100.0 - FearData.sanity(p)) / 50.0);
        if (p.getRandom().nextDouble() > chance) return;
        data.putLong("nn_next_event", now + 1200 + p.getRandom().nextInt(2400));

        switch (p.getRandom().nextInt(5)) {
            case 0 -> knock(p, lvl);
            case 1 -> footsteps(p);
            case 2 -> doorOpens(p, lvl);
            case 3 -> imitate(p);
            default -> {
                if (covered) imitate(p);
                else playAt(p, "entity.fox.screech", behind(p, 30, 6.0), 2.0F, 0.6F); // cri lointain
            }
        }
    }

    private void knock(ServerPlayer p, ServerLevel lvl) {
        BlockPos door = findDoor(p, lvl, 14);
        Vec3 at = door != null ? Vec3.atCenterOf(door) : behind(p, 6, 1.5);
        int d = 0;
        for (int i = 0; i < 3; i++) {
            later(p, d, () -> playAt(p, "entity.zombie.attack_wooden_door", at, 1.2F, 0.7F));
            d += 10 + p.getRandom().nextInt(6);
        }
    }

    private void doorOpens(ServerPlayer p, ServerLevel lvl) {
        BlockPos door = findDoor(p, lvl, 12);
        if (door == null) { imitate(p); return; }
        BlockState st = lvl.getBlockState(door);
        if (st.getBlock() instanceof DoorBlock db) {
            db.setOpen(null, lvl, st, door, !st.getValue(DoorBlock.OPEN));
        }
    }

    private void footsteps(ServerPlayer p) {
        SoundType st = p.level().getBlockState(p.blockPosition().below()).getSoundType();
        SoundEvent step = st.getStepSound();
        Vec3 dir = behind(p, 1.0, 2.0).subtract(p.position()).normalize();
        for (int i = 0; i < 8; i++) {
            double dist = 14.0 - i * 1.6; // il se rapproche... puis plus rien
            later(p, i * 12, () -> playAt(p, step, p.position().add(dir.scale(dist)), 1.0F, 0.85F));
        }
    }

    private void imitate(ServerPlayer p) {
        String[] pool = {"entity.creeper.primed", "entity.villager.ambient", "block.chest.open",
                "block.wooden_door.open", "entity.zombie.ambient"};
        String id = pool[p.getRandom().nextInt(pool.length)];
        playAt(p, id, behind(p, 8 + p.getRandom().nextInt(7), 1.5), 0.9F, id.contains("villager") ? 0.65F : 1.0F);
    }

    private BlockPos findDoor(ServerPlayer p, ServerLevel lvl, int r) {
        BlockPos c = p.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 250; i++) {
            m.set(c.getX() + p.getRandom().nextInt(2 * r + 1) - r,
                  c.getY() + p.getRandom().nextInt(7) - 3,
                  c.getZ() + p.getRandom().nextInt(2 * r + 1) - r);
            if (lvl.getBlockState(m).is(BlockTags.WOODEN_DOORS)) return m.immutable();
        }
        return null;
    }

    // ------------------------------------------------------------------ stalker spawning

    private void tickSpawn(ServerPlayer p, ServerLevel lvl) {
        long now = lvl.getGameTime();
        var data = p.getPersistentData();
        if (now < data.getLong("nn_next_stalker")) return;

        long t = lvl.getDayTime() % 24000L;
        boolean night = t > 13000L && t < 23000L;
        boolean sky = lvl.canSeeSky(p.blockPosition());
        boolean underground = !sky && p.getY() < lvl.getSeaLevel() - 10;
        if (!(night && sky) && !underground) return;
        if (!lvl.getEntitiesOfClass(StalkerEntity.class, p.getBoundingBox().inflate(100)).isEmpty()) return;

        double chance = 1.0 / 420.0; // ~ une fois toutes les 7 min de nuit en moyenne
        if (underground) chance *= 1.5;
        else if (lvl.getBiome(p.blockPosition()).is(BiomeTags.IS_FOREST)) chance *= 2.0;
        if (p.getRandom().nextDouble() > chance) return;

        BlockPos spot = underground ? findCaveSpot(p, lvl) : findSurfaceSpot(p, lvl);
        if (spot == null) return;
        StalkerEntity s = ModEntities.STALKER.get().create(lvl);
        if (s == null) return;
        s.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, p.getRandom().nextFloat() * 360F, 0F);
        s.setHunter(underground);
        lvl.addFreshEntity(s);
        data.putLong("nn_next_stalker", now + 6000 + p.getRandom().nextInt(6000));
    }

    private BlockPos findSurfaceSpot(ServerPlayer p, ServerLevel lvl) {
        for (int i = 0; i < 12; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            double d = 24 + p.getRandom().nextDouble() * 10;
            int x = (int) (p.getX() + Math.cos(a) * d);
            int z = (int) (p.getZ() + Math.sin(a) * d);
            if (!lvl.hasChunkAt(new BlockPos(x, 64, z))) continue;
            int y = lvl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (lvl.getMaxLocalRawBrightness(pos) > 6) continue;
            if (!lvl.getFluidState(pos).isEmpty()) continue;
            if (!lvl.getBlockState(pos.below()).isFaceSturdy(lvl, pos.below(), Direction.UP)) continue;
            if (!lvl.noCollision(ModEntities.STALKER.get().getAABB(x + 0.5, y, z + 0.5))) continue;
            return pos;
        }
        return null;
    }

    private BlockPos findCaveSpot(ServerPlayer p, ServerLevel lvl) {
        for (int i = 0; i < 40; i++) {
            int dx = p.getRandom().nextInt(45) - 22;
            int dz = p.getRandom().nextInt(45) - 22;
            if (dx * dx + dz * dz < 14 * 14) continue;
            BlockPos pos = new BlockPos(p.getBlockX() + dx, p.getBlockY() + p.getRandom().nextInt(13) - 6, p.getBlockZ() + dz);
            if (!lvl.hasChunkAt(pos)) continue;
            if (!lvl.getBlockState(pos).isAir() || !lvl.getBlockState(pos.above()).isAir()) continue;
            if (!lvl.getBlockState(pos.below()).isFaceSturdy(lvl, pos.below(), Direction.UP)) continue;
            if (lvl.canSeeSky(pos) || lvl.getBrightness(LightLayer.BLOCK, pos) > 3) continue;
            if (!lvl.noCollision(ModEntities.STALKER.get().getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) continue;
            return pos;
        }
        return null;
    }

    // ------------------------------------------------------------------ bleeding

    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getAmount() >= 4.0F
                && e.getSource().getEntity() instanceof LivingEntity && FearData.bleed(p) == 0) {
            FearData.setBleed(p, 30);
            p.displayClientMessage(Component.translatable("message.nuitnoire.bleeding"), true);
        }
    }

    private void tickBleeding(ServerPlayer p, ServerLevel lvl) {
        int b = FearData.bleed(p);
        if (b <= 0) return;
        FearData.setBleed(p, b - 1);
        lvl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                p.getX(), p.getY() + 1.0, p.getZ(), 5, 0.2, 0.3, 0.2, 0.02);
        if (b % 2 == 0 && p.getHealth() > 2.0F) p.hurt(p.damageSources().generic(), 1.0F); // non létal
        if (b == 1) p.displayClientMessage(Component.translatable("message.nuitnoire.bleed_stopped"), true);
    }

    // ------------------------------------------------------------------ flashlight

    private void updateFlashlight(ServerPlayer p) {
        ItemStack held = FlashlightItem.isOn(p.getMainHandItem()) ? p.getMainHandItem()
                : FlashlightItem.isOn(p.getOffhandItem()) ? p.getOffhandItem() : ItemStack.EMPTY;
        if (held.isEmpty() || p.isSpectator()) { clearBeam(p); return; }

        int max = held.getMaxDamage() - 1;
        if (p.tickCount % 20 == 0) {
            int dmg = held.getDamageValue() + 1;
            held.setDamageValue(Math.min(dmg, max));
            if (dmg >= max) { // batterie vide
                held.getOrCreateTag().putBoolean("on", false);
                playAt(p, "block.lever.click", p.position(), 0.8F, 0.7F);
                clearBeam(p);
                return;
            }
        }
        if (max - held.getDamageValue() < 120 && p.getRandom().nextInt(5) == 0) { // scintille quand la batterie faiblit
            clearBeam(p);
            return;
        }

        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(14.0));
        BlockHitResult hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        BlockPos target = hit.getType() == HitResult.Type.BLOCK
                ? hit.getBlockPos().relative(hit.getDirection())
                : BlockPos.containing(end);

        ServerLevel lvl = p.serverLevel();
        BlockState st = lvl.getBlockState(target);
        if (!(st.isAir() || st.is(Blocks.LIGHT))) { clearBeam(p); return; }
        Beam old = beams.get(p.getUUID());
        if (old != null && old.dim() == lvl.dimension() && old.pos().equals(target)) return;
        clearBeam(p);
        lvl.setBlock(target, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13), 2);
        beams.put(p.getUUID(), new Beam(lvl.dimension(), target));
    }

    private void clearBeam(ServerPlayer p) {
        Beam b = beams.remove(p.getUUID());
        if (b == null) return;
        ServerLevel l = p.server.getLevel(b.dim());
        if (l != null && l.getBlockState(b.pos()).is(Blocks.LIGHT)) l.setBlock(b.pos(), Blocks.AIR.defaultBlockState(), 2);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) clearBeam(p);
    }

    @SubscribeEvent
    public void onStopping(ServerStoppingEvent e) {
        for (Beam b : beams.values()) {
            ServerLevel l = e.getServer().getLevel(b.dim());
            if (l != null && l.getBlockState(b.pos()).is(Blocks.LIGHT)) l.setBlock(b.pos(), Blocks.AIR.defaultBlockState(), 2);
        }
        beams.clear();
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        FearData.setSanity(e.getEntity(), e.isWasDeath() ? 100.0 : FearData.sanity(e.getOriginal()));
        FearData.setBleed(e.getEntity(), 0);
        FearData.setThirst(e.getEntity(), e.isWasDeath() ? 100.0 : FearData.thirst(e.getOriginal()));
        FearData.setWarmth(e.getEntity(), e.isWasDeath() ? 100.0 : FearData.warmth(e.getOriginal()));
    }

    @SubscribeEvent
    public void onUseFinish(LivingEntityUseItemEvent.Finish e) {
        Needs.onFinish(e);
    }

    // ------------------------------------------------------------------ commands (tests)

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        var root = Commands.literal("nuitnoire").requires(src -> src.hasPermission(2));
        for (String stat : new String[]{"sanity", "thirst", "warmth"}) {
            root.then(Commands.literal(stat)
                    .then(Commands.argument("value", IntegerArgumentType.integer(0, 100))
                            .executes(ctx -> {
                                ServerPlayer p = ctx.getSource().getPlayerOrException();
                                int v = IntegerArgumentType.getInteger(ctx, "value");
                                switch (stat) {
                                    case "sanity" -> FearData.setSanity(p, v);
                                    case "thirst" -> FearData.setThirst(p, v);
                                    default -> FearData.setWarmth(p, v);
                                }
                                ctx.getSource().sendSuccess(() -> Component.literal(stat + " : " + v), false);
                                return 1;
                            })));
        }
        e.getDispatcher().register(root);
    }

    // ------------------------------------------------------------------ helpers

    private Vec3 behind(ServerPlayer p, double dist, double spread) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        double ang = (p.getRandom().nextDouble() - 0.5) * spread;
        double c = Math.cos(ang), s = Math.sin(ang);
        Vec3 dir = new Vec3(-(flat.x * c - flat.z * s), 0, -(flat.x * s + flat.z * c));
        return p.position().add(dir.scale(dist));
    }

    private void playAt(ServerPlayer p, String id, Vec3 pos, float vol, float pitch) {
        SoundEvent ev = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
        if (ev != null) playAt(p, ev, pos, vol, pitch);
    }

    /** Son 3D envoyé uniquement à ce joueur (personne d'autre n'entend les hallucinations). */
    private void playAt(ServerPlayer p, SoundEvent ev, Vec3 pos, float vol, float pitch) {
        p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ev),
                SoundSource.AMBIENT, pos.x, pos.y, pos.z, vol, pitch, p.getRandom().nextLong()));
    }
}
