package com.grandregent.nuitnoire.entity;

import com.grandregent.nuitnoire.FearData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Le Stalker. Trois phases :
 *  OBSERVE : immobile, regarde le joueur pendant 3 à 6 minutes. Disparaît si on s'approche ou si on le fixe trop longtemps.
 *  STALK   : se rapproche seulement quand le joueur ne le regarde pas, reste à ~14 blocs.
 *  CHASE   : course + attaque (uniquement si le joueur est déjà sous tension, ou si c'est la variante des grottes).
 */
public class StalkerEntity extends Monster {
    public static final int OBSERVE = 0, STALK = 1, CHASE = 2;

    private int phase = OBSERVE;
    private int phaseTicks = 0;
    private int observeDuration;
    private final int stalkDuration;
    private int stare = 0;
    private int attackCooldown = 0;
    private int lonely = 0;
    private boolean hunter = false;

    public StalkerEntity(EntityType<? extends StalkerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.observeDuration = 3600 + this.random.nextInt(3601); // 3 à 6 min
        this.stalkDuration = 2400 + this.random.nextInt(2401);   // 2 à 4 min
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    /** Variante « profondeurs » : observe peu de temps puis chasse. */
    public void setHunter(boolean h) {
        this.hunter = h;
        if (h) this.observeDuration = 400 + this.random.nextInt(800);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Player target = this.level().getNearestPlayer(this, 80.0);
        if (target == null || target.isSpectator() || target.isCreative()) {
            if (++lonely > 600) vanish();
            return;
        }
        lonely = 0;
        phaseTicks++;
        boolean seen = isBeingLookedAt(target);
        double dist = this.distanceTo(target);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (phase != CHASE) {
            if (dist < 8.0) { vanish(); return; }              // on s'approche : il disparaît
            stare = seen ? stare + 1 : Math.max(0, stare - 2);
            if (stare > 80) { vanish(); return; }              // fixé 4 s : il disparaît
            if (seen && this.tickCount % 20 == 0) {
                FearData.addSanity(target, phase == STALK ? -1.5 : -0.7);
            }
        }

        switch (phase) {
            case OBSERVE -> {
                this.getNavigation().stop();
                if (phaseTicks > observeDuration) startPhase(STALK);
            }
            case STALK -> {
                if (seen || dist <= 14.0) this.getNavigation().stop();
                else this.getNavigation().moveTo(target, 0.9);
                if (phaseTicks > stalkDuration) {
                    if (hunter || FearData.sanity(target) < 55.0) startPhase(CHASE);
                    else vanish();
                }
            }
            case CHASE -> {
                this.getNavigation().moveTo(target, 1.35);
                if (attackCooldown > 0) attackCooldown--;
                if (dist < 2.2 && attackCooldown <= 0 && this.hasLineOfSight(target)) {
                    this.doHurtTarget(target);
                    FearData.addSanity(target, -15.0);
                    attackCooldown = 30;
                }
                if (phaseTicks > 900) vanish(); // 45 s de poursuite max
            }
            default -> { }
        }
    }

    private void startPhase(int p) {
        this.phase = p;
        this.phaseTicks = 0;
        this.stare = 0;
        if (p == CHASE) this.playSound(SoundEvents.ENDERMAN_SCREAM, 1.6F, 0.5F);
    }

    private boolean isBeingLookedAt(Player p) {
        Vec3 view = p.getViewVector(1.0F).normalize();
        Vec3 to = new Vec3(getX() - p.getX(), getEyeY() - p.getEyeY(), getZ() - p.getZ());
        double d = to.length();
        if (d < 1.0E-4) return true;
        return view.dot(to.scale(1.0 / d)) > 0.96 && p.hasLineOfSight(this);
    }

    private void vanish() {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.0, getZ(), 12, 0.3, 0.8, 0.3, 0.01);
        }
        this.discard();
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        boolean r = super.hurt(src, amount);
        if (r && phase != CHASE && src.getEntity() instanceof Player) startPhase(CHASE);
        return r;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.ENDERMAN_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENDERMAN_DEATH; }
}
