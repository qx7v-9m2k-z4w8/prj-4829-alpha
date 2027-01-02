package com.povrax.aicompanion.core;

import com.povrax.aicompanion.combat.CombatDefenseAndWeapon;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** Applies companion-only projectile hit gates without changing vanilla non-projectile cooldowns. */
final class CompanionDamageController {
    static final int PROJECTILE_IFRAME_TICKS = 20;
    private static final int HURT_DURATION_TICKS = 10;
    private final CompanionPlayer player;
    private boolean suppressProjectileEffects;
    private Entity attackTarget;

    CompanionDamageController(CompanionPlayer player) {
        this.player = player;
    }

    /** Outgoing attack gate used by CompanionPlayer.attack. */
    boolean allowAttack(Entity target) {
        if (!attackAllowed(CombatDefenseAndWeapon.isConsumingFood(player))) {
            attackTarget = null;
            return false;
        }
        if (target == player || !allowSwing(target)) return false;
        if (target instanceof Player other && other != player && friendlyFire(other)) {
            attackTarget = null;
            return false;
        }
        return true;
    }

    static boolean attackAllowed(boolean consumingFood) {
        return CombatDefenseAndWeapon.meleeAllowed(consumingFood);
    }

    /** Facing and LOS are required before either attack or interaction swing. */
    boolean allowSwing(Entity target) {
        if (!(target instanceof LivingEntity living)
                || !CombatDefenseAndWeapon.facingAndLineOfSight(player, living)) return false;
        attackTarget = target;
        return true;
    }

    boolean allowSwing(InteractionHand hand) {
        return attackTarget instanceof LivingEntity living
                && CombatDefenseAndWeapon.facingAndLineOfSight(player, living);
    }

    void endAttack() {
        attackTarget = null;
    }

    private boolean friendlyFire(Player attacker) {
        if (attacker == player) return false;
        CompanionBlackboard board = player.getBlackboard();
        return !board.friendlyFireAllowed(attacker.getUUID(), board.isForcedAttackTarget(attacker));
    }

    boolean hurt(DamageSource source, float amount, Supplier<Boolean> vanillaHurt) {
        Entity attacker = source.getEntity();
        if (!(attacker instanceof Player)) attacker = source.getDirectEntity();
        if (attacker instanceof Player other && friendlyFire(other)) return false;
        ThrowableItemProjectile projectile = source.getDirectEntity()
                instanceof ThrowableItemProjectile thrown ? thrown : null;
        int previousInvulnerableTime = player.invulnerableTime;
        if (projectile != null && rejectProjectile(previousInvulnerableTime)) {
            return false;
        }
        if (projectile != null && amount == 0.0F) {
            return applyZeroDamageProjectile(source, projectile);
        }
        suppressProjectileEffects = projectile != null;
        try {
            boolean hurt = vanillaHurt.get();
            if (projectile != null) {
                finishProjectile(source, previousInvulnerableTime, hurt);
            } else {
                finishOther(source, hurt);
            }
            if (shouldCancelShield(hurt, attacker != null)) CombatDefenseAndWeapon.cancelShieldHold(player);
            return hurt;
        } finally {
            suppressProjectileEffects = false;
        }
    }

    boolean allowEffects() {
        return !suppressProjectileEffects;
    }

    static boolean rejectProjectile(int previousInvulnerableTime) {
        return previousInvulnerableTime > 10;
    }

    static boolean isRealProjectileHit(int previousInvulnerableTime, boolean hurt) {
        return previousInvulnerableTime <= 10 && hurt;
    }

    /** Player.hurt rejects zero damage before LivingEntity.hurt, so apply only its visual/knockback effects. */
    private boolean applyZeroDamageProjectile(DamageSource source, ThrowableItemProjectile projectile) {
        if (player.isDying() || player.isInvulnerableTo(source)) {
            return false;
        }
        player.invulnerableTime = PROJECTILE_IFRAME_TICKS;
        player.hurtDuration = HURT_DURATION_TICKS;
        player.hurtTime = HURT_DURATION_TICKS;
        Vec3 velocity = projectile.getDeltaMovement();
        float yaw = (float) (Mth.atan2(-velocity.z, -velocity.x) * 180.0D / Math.PI - player.getYRot());
        player.animateHurt(yaw);
        player.markCompanionHurt();
        player.serverLevel().getChunkSource().broadcastAndSend(player,
                new ClientboundHurtAnimationPacket(player));
        player.serverLevel().playSound((Entity) null, player.blockPosition(), SoundEvents.PLAYER_HURT,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        player.knockback(0.4D, -velocity.x, -velocity.z);
        player.getBlackboard().recordKnockback(player.getDeltaMovement());
        return true;
    }

    private void finishProjectile(DamageSource source, int previousInvulnerableTime, boolean hurt) {
        if (!isRealProjectileHit(previousInvulnerableTime, hurt)) {
            return;
        }
        player.invulnerableTime = PROJECTILE_IFRAME_TICKS;
        if (player.isDying()) {
            return;
        }
        suppressProjectileEffects = false;
        player.markCompanionHurt();
        Entity attacker = source.getEntity() == null ? source.getDirectEntity() : source.getEntity();
        if (attacker == null) {
            player.recordKnockback();
        } else {
            player.knockback(0.4D, attacker.getX() - player.getX(), attacker.getZ() - player.getZ());
        }
    }

    static boolean isEnvironmentalDamage(boolean attackerNull, boolean drown, boolean hotFloor) {
        return attackerNull || drown || hotFloor;
    }

    static boolean shouldCancelShield(boolean hurt, boolean attackerPresent) {
        return hurt && attackerPresent;
    }

    private void finishOther(DamageSource source, boolean hurt) {
        Entity attacker = source.getEntity();
        boolean environmental = isEnvironmentalDamage(attacker == null,
                source.is(DamageTypes.DROWN), source.is(DamageTypes.HOT_FLOOR));
        if (!environmental && hurt) {
            if (!player.isDying() && attacker != null) {
                player.knockback(0.4D, attacker.getX() - player.getX(), attacker.getZ() - player.getZ());
                player.getBlackboard().recordKnockback(player.getDeltaMovement());
            } else {
                player.recordKnockback();
            }
        }
        player.afterHurt(hurt);
    }
}
