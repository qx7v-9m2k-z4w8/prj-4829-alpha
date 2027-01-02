package com.povrax.aicompanion.core;
import com.mojang.authlib.GameProfile;
import com.povrax.aicompanion.combat.CombatModule;
import com.povrax.aicompanion.combat.CombatItemReleasePolicy;
import com.povrax.aicompanion.inventory.CompanionGearManager;
import com.povrax.aicompanion.inventory.CompanionSurvivalModule;
import com.povrax.aicompanion.navigation.aquatic.AquaticTravelController;
import com.povrax.aicompanion.navigation.FollowModule;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import com.povrax.aicompanion.spawn.CompanionEquipment; import net.minecraft.world.entity.EquipmentSlot; import java.util.Map;
/** A real ServerPlayer whose AI pipeline is driven by the independent companion ticker. */
public class CompanionPlayer extends ServerPlayer {
    private static final byte ALL_SKIN_LAYERS = 0x7F;
    private final CompanionBlackboard blackboard = new CompanionBlackboard();
    private final CompanionLifeCycle lifeCycle = new CompanionLifeCycle(this);
    private final CompanionDamageController damage = new CompanionDamageController(this);
    private final CompanionFallController fall = new CompanionFallController();
    private final AquaticTravelController aquaticTravel = new AquaticTravelController();
    final CombatItemReleasePolicy itemRelease = new CombatItemReleasePolicy();
    private final List<CompanionModule> modules = new ArrayList<>();
    private UUID ownerUuid;
    private boolean knockbackRestorePending;
    public CompanionPlayer(MinecraftServer server, ServerLevel level, GameProfile profile, ClientInformation clientInfo) {
        super(server, level, profile, clientInfo);
        this.invulnerableTime = 0;
        this.getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, ALL_SKIN_LAYERS);
        registerDefaultModules();
    }
    private void registerDefaultModules() { addModule(new CombatModule()); addModule(new FollowModule()); addModule(new CompanionSurvivalModule()); addModule(new CompanionGearManager()); }
    public void addModule(CompanionModule module) {
        modules.add(module);
        modules.sort(Comparator.comparingInt(CompanionModule::priority));
    }
    public CompanionBlackboard getBlackboard() { return blackboard; }
    public void setOwner(UUID owner) { ownerUuid = owner; blackboard.ownerUuid = owner; }
    public UUID getOwner() { return ownerUuid; }
    public void companionTick() {
        if (!blackboard.alive || lifeCycle.isLocked() || !isAlive() || isRemoved() || hasDisconnected()) return;
        restoreKnockback(); itemRelease.tick(this);
        blackboard.tickAttitude();
        CompanionStance.sync(blackboard, this);
        for (CompanionModule module : modules) if (!blackboard.busyWithCombat || !(module instanceof FollowModule)) CompanionSystemLog.moduleTick(module, blackboard, this);
        blackboard.tickKnockback();
    }
    public void tickCompanionDeath() { lifeCycle.tick(); }
    public boolean isDying() { return lifeCycle.isDying(); }
    public boolean companionJumping() { return jumping; }
    public void markCompanionHurt() { CompanionDebugEvents.log("CompanionPlayer", "hurt marked"); markHurt(); }
    @Override protected void markHurt() { if (damage.allowEffects()) super.markHurt(); }
    void afterHurt(boolean hurt) { lifeCycle.afterHurt(hurt); }
    boolean vanillaHurt(DamageSource source, float amount) { return super.hurt(source, amount); }
    public void stopCompanionMotion() { FollowModule.clearInputs(this); setDeltaMovement(Vec3.ZERO); itemRelease.stop(this); }
    void recordKnockback() {
        blackboard.recordKnockback(getDeltaMovement());
        knockbackRestorePending = true;
        FollowModule.clearInputs(this);
    }
    private void restoreKnockback() {
        if (knockbackRestorePending && !hurtMarked) {
            setDeltaMovement(blackboard.knockbackVelocity);
            knockbackRestorePending = false;
        }
    }
    @Override public boolean hurt(DamageSource source, float amount) {
        itemRelease.beforeHurt(this, source); boolean hurt = !lifeCycle.isLocked() && damage.hurt(source, amount, () -> vanillaHurt(source, amount));
        if (source.getEntity() != null) syncEquipment(); itemRelease.afterHurt(this, hurt);
        if (hurt) CompanionSystemLog.hurt(this, source, amount);
        return hurt;
    }
    private void syncEquipment() { CompanionEquipment.broadcast(this, Map.of(EquipmentSlot.FEET, getItemBySlot(EquipmentSlot.FEET), EquipmentSlot.LEGS, getItemBySlot(EquipmentSlot.LEGS), EquipmentSlot.CHEST, getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.HEAD, getItemBySlot(EquipmentSlot.HEAD), EquipmentSlot.OFFHAND, getItemBySlot(EquipmentSlot.OFFHAND))); }
    @Override public void knockback(double strength, double x, double z) {
        if (lifeCycle.isLocked() || !damage.allowEffects()) return;
        super.knockback(strength, x, z);
        recordKnockback();
        lifeCycle.afterKnockback();
    }
    @Override public void attack(Entity target) {
        if (isDying() || !damage.allowAttack(target)) return;
        try {
            super.attack(target);
            swing(InteractionHand.MAIN_HAND);
        } finally {
            damage.endAttack();
        }
    }
    @Override public void swing(InteractionHand hand) {
        if (!damage.allowSwing(hand)) return;
        super.swing(hand);
    }
    @Override public InteractionResult interactOn(Entity target, InteractionHand hand) {
        if (isDying() || !damage.allowSwing(target)) return InteractionResult.PASS;
        try {
            InteractionResult result = super.interactOn(target, hand);
            swing(hand);
            return result;
        } finally {
            damage.endAttack();
        }
    }
    @Override public void die(DamageSource source) {
        if (lifeCycle.beginDeath()) {
            CompanionDeathHandler.onDeath(this);
            super.die(source);
        }
    }
    @Override public void aiStep() {
        if (lifeCycle.isLocked()) { lifeCycle.stop(); return; }
        restoreKnockback();
        if (blackboard.isKnockbackActive()) FollowModule.yieldInputs(this);
        super.aiStep();
    }
    @Override public void updateSwimming() {
        if (blackboard.sitting || blackboard.standingHold || blackboard.combatStand) {
            CompanionStance.sync(blackboard, this);
            return;
        }
        if (CompanionSwimmingPose.updateSwimming(this, blackboard.aiSwimming)) return;
        super.updateSwimming();
    }
    @Override public boolean isControlledByLocalInstance() { return true; }
    private void travelVanilla(Vec3 movement) {
        fall.beforeTravel(this);
        aquaticTravel.beforeTravel(this);
        try { super.travel(movement); } finally { aquaticTravel.afterTravel(this); fall.afterTravel(this); }
    }
    @Override public void travel(Vec3 movement) {
        if (lifeCycle.isLocked()) { lifeCycle.stop(); return; }
        if (blackboard.isKnockbackActive()) {
            FollowModule.yieldInputs(this);
            travelVanilla(Vec3.ZERO);
            FollowModule.afterTravel(this, jumping, true);
            return;
        }
        travelVanilla(movement);
        FollowModule.afterTravel(this, jumping, false);
    }
}
