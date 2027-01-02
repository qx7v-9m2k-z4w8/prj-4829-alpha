package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.UUID;

/** Universal weapon timing and shield defense; no item IDs are used. */
public final class CombatDefenseAndWeapon {
    public static final double SHIELD_STRIKE_RANGE = 1.65;
    public static final int SHIELD_COOLDOWN_TICKS = 20;
    public static final int SHIELD_MIN_HOLD_TICKS = 10;
    private UUID trackedAttacker;
    private boolean trackedReady;
    private int counterTicks;
    private int shieldHoldTicks;
    private boolean shieldRaised;
    private final CombatShieldPolicy shieldPolicy = new CombatShieldPolicy();

    public record WeaponStats(double damage, double speed, double reach) {
    }

    /** Entity attributes include equipped modifiers; the item fallback also supports unbound stacks. */
    public static WeaponStats inspect(CompanionPlayer self) {
        ItemStack weapon = self.getMainHandItem();
        double[] modifiers = itemModifiers(weapon);
        double damage = self.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = self.getAttributeValue(Attributes.ATTACK_SPEED);
        double reach = self.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        if (damage <= 0) damage = 1.0 + modifiers[0];
        if (speed <= 0) speed = 4.0 + modifiers[1];
        if (reach <= 0) reach = 3.0 + modifiers[2];
        return new WeaponStats(damage, speed, Math.max(0.5, reach));
    }

    /** Pure item inspection for custom equipment and focused tests. */
    public static WeaponStats fromItem(ItemStack stack, double baseDamage, double baseSpeed, double baseReach) {
        double[] modifiers = itemModifiers(stack);
        return new WeaponStats(baseDamage + modifiers[0], baseSpeed + modifiers[1], baseReach + modifiers[2]);
    }

    private static double[] itemModifiers(ItemStack stack) {
        double[] values = new double[3];
        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return values;
        modifiers.forEach(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)) values[0] += modifier.amount();
            if (attribute.is(Attributes.ATTACK_SPEED)) values[1] += modifier.amount();
            if (attribute.is(Attributes.ENTITY_INTERACTION_RANGE)) values[2] += modifier.amount();
        });
        return values;
    }

    public static boolean cooldownReady(float attackStrengthScale) {
        return attackStrengthScale >= 1.0F;
    }

    /** Combat attacks use the approved 0.90 counter-strike threshold, not the legacy full-bar gate. */
    public static boolean attackCooldownReady(float attackStrengthScale) {
        return attackStrengthScale + 1.0E-6 >= CombatShieldPolicy.COUNTER_COOLDOWN;
    }

    public static double attackReach(double reach) {
        return Math.max(0.5, reach - 0.15);
    }

    public static boolean inAttackRange(double distance, double reach) {
        return distance <= attackReach(reach);
    }

    public static double attackDistance(CompanionPlayer self, LivingEntity target) {
        return self == null || target == null ? Double.NaN : CombatMovementPlanner.distance3D(self.position(), target.position());
    }

    /** Swimming is allowed; only active food consumption suppresses a melee attack. */
    public static boolean isConsumingFood(CompanionPlayer self) {
        return self != null && self.isUsingItem() && self.getUseItem().get(DataComponents.FOOD) != null;
    }

    public static boolean meleeAllowed(boolean consumingFood) {
        return !consumingFood;
    }

    public static boolean shieldStrikeInRange(double distance, boolean shield, boolean ready) {
        return shield && ready && distance <= SHIELD_STRIKE_RANGE;
    }

    /** Signed shortest angular error to the target's eyes, in degrees. */
    public static float yawDelta(CompanionPlayer self, LivingEntity target) {
        if (self == null || target == null) return Float.NaN;
        double dx = target.getEyePosition().x - self.getEyePosition().x;
        double dz = target.getEyePosition().z - self.getEyePosition().z;
        return yawDelta(self.getYRot(), dx, dz);
    }

    public static float yawDelta(float currentYaw, double dx, double dz) {
        float desired = (float) Math.toDegrees(Math.atan2(-dx, dz));
        return Mth.wrapDegrees(desired - currentYaw);
    }

    /** Attacks use the same exposed-hitbox rays as the combat movement planner. */
    public static boolean facingAndLineOfSight(CompanionPlayer self, LivingEntity target) {
        return self != null && target != null && target.isAlive() && Math.abs(yawDelta(self, target)) <= 35.0F
                && CombatHitboxAim.hasLineOfSight(self, target);
    }

    /** Pure attack gate: no hurt, proximity, knockback or stuck-node suppression is hidden here. */
    public static boolean attackAllowed(float ownStrength, boolean validTarget, double distance, double reach,
                                        float yawError, boolean lineOfSight, boolean consumingFood) {
        return validTarget && attackCooldownReady(ownStrength) && meleeAllowed(consumingFood)
                && Float.isFinite(yawError) && Math.abs(yawError) <= 35.0F
                && lineOfSight && inAttackRange(distance, reach);
    }

    /** Attack at 0.90 cooldown with facing/LOS and the universal reach window. */
    public static boolean canAttack(CompanionPlayer self, LivingEntity target) {
        if (self == null || target == null || target == self || !target.isAlive() || self.isDying()) return false;
        return attackAllowed(self.getAttackStrengthScale(0.5F), true, attackDistance(self, target), inspect(self).reach(),
                yawDelta(self, target), CombatHitboxAim.hasLineOfSight(self, target), isConsumingFood(self));
    }

    public static boolean criticalFall(float fallDistance, boolean onGround) {
        return !onGround && Float.isFinite(fallDistance) && fallDistance > 0.08F;
    }

    public static boolean shouldStartShieldUse(boolean usingItem, boolean request,
                                               boolean handAvailable, boolean consumingFood) {
        return request && handAvailable && !consumingFood && !usingItem;
    }

    public static boolean criticalOpening(CompanionPlayer self) {
        return self != null && criticalFall(self.fallDistance, self.onGround());
    }

    public static boolean attackReady(LivingEntity attacker) {
        if (attacker == null || !attacker.isAlive()) return false;
        if (attacker instanceof Player player) return attackReady(true, player.getAttackStrengthScale(0.5F), player.getAttackAnim(0.0F));
        return attackReady(false, 0.0F, attacker.getAttackAnim(0.0F));
    }

    public static boolean attackReady(boolean realPlayer, float cooldown, float animation) {
        return realPlayer ? cooldown >= 1.0F : animation <= 0.0F;
    }

    public static boolean incomingAttack(LivingEntity attacker) {
        return attacker != null && attacker.isAlive() && attacker.getAttackAnim(0.0F) > 0.0F;
    }

    public static boolean shouldHoldShield(int holdTicks, boolean cancelled, boolean requested) {
        return !cancelled && (holdTicks < SHIELD_MIN_HOLD_TICKS || requested);
    }

    public static InteractionHand shieldHand(CompanionPlayer self) {
        if (self.getOffhandItem().getItem() instanceof ShieldItem) return InteractionHand.OFF_HAND;
        if (self.getMainHandItem().getItem() instanceof ShieldItem) return InteractionHand.MAIN_HAND;
        return null;
    }

    public static boolean shouldPreRaise(CompanionPlayer self, LivingEntity attacker) {
        if (self == null || attacker == null || !attacker.isAlive() || shieldHand(self) == null) return false;
        boolean enemySignal = CombatMobTacticsPolicy.preRaiseSignal(attacker, self.position());
        boolean playerReady = attacker instanceof Player && attackReady(attacker);
        return CombatShieldPolicy.shouldPreRaise(self.getAttackStrengthScale(0.5F), attackDistance(self, attacker), enemySignal, playerReady);
    }

    public static boolean shouldRaiseShield(CompanionPlayer self, LivingEntity attacker) {
        return shouldPreRaise(self, attacker);
    }

    /** A ready-to-not-ready transition opens the roughly one-second counter window. */
    public static int nextCounterTicks(boolean wasReady, boolean ready, int current) {
        return wasReady && !ready ? SHIELD_COOLDOWN_TICKS : Math.max(0, current);
    }

    /** Track the attacker transition while the policy owns warmup and counter-strike lowering. */
    public void tick(CompanionPlayer self, LivingEntity attacker) {
        tick(self, attacker, false);
    }

    public void tick(CompanionPlayer self, LivingEntity attacker, boolean counterStrike) {
        if (self == null) return;
        CompanionBlackboard board = self.getBlackboard();
        boolean passive = board.state == CompanionBlackboard.Attitude.PASSIVE || board.playerState == CompanionBlackboard.Attitude.PASSIVE;
        if (passive || attacker == null || !attacker.isAlive() || shieldRaised && !self.isUsingItem()) {
            resetTracking(self);
            return;
        }
        boolean ready = attackReady(attacker); UUID id = attacker.getUUID();
        if (!id.equals(trackedAttacker)) {
            trackedAttacker = id; trackedReady = ready; counterTicks = 0; shieldPolicy.reset(); lowerShield(self);
            shieldRaised = false;
        } else {
            counterTicks = nextCounterTicks(trackedReady, ready, counterTicks); trackedReady = ready;
        }
        if (counterTicks > 0) counterTicks--;
        float ownStrength = self.getAttackStrengthScale(0.5F);
        boolean preRaise = shouldPreRaise(self, attacker);
        boolean aligned = CombatShieldPolicy.isAligned(self.getLookAngle(), attacker.getEyePosition().subtract(self.getEyePosition()));
        boolean incoming = CombatShieldPolicy.isEnemyWindup(attacker, self.position()), hurt = self.hurtTime > 0;
        boolean otherItem = self.isUsingItem() && !isShieldRaised(self), cancelled = isConsumingFood(self) || otherItem;
        boolean blocked = incoming && !hurt && self.isBlocking(), request = shieldPolicy.tickSession(id, preRaise, aligned, ownStrength, counterStrike, incoming, hurt, blocked, cancelled);
        InteractionHand hand = shieldHand(self);
        if (request && hand != null && !otherItem) {
            if (shouldStartShieldUse(self.isUsingItem(), request, hand != null, isConsumingFood(self))) {
                self.startUsingItem(hand);
            }
            shieldRaised = isShieldRaised(self);
            shieldHoldTicks = shieldPolicy.sessionHoldTicks();
            return;
        }
        shieldRaised = shieldPolicy.isSessionActive() && isShieldRaised(self);
        shieldHoldTicks = shieldPolicy.sessionHoldTicks();
        if (!shieldRaised) lowerShield(self);
    }

    private void resetTracking(CompanionPlayer self) {
        trackedAttacker = null; trackedReady = false; counterTicks = 0; shieldHoldTicks = 0; shieldRaised = false; shieldPolicy.reset(); lowerShield(self);
    }

    public boolean counterWindow() {
        return counterTicks > 0;
    }

    public int shieldHoldTicks() {
        return shieldHoldTicks;
    }

    /** An incoming hit may cancel the hold immediately; the next tick will not re-raise it. */
    public static void cancelShieldHold(CompanionPlayer self) {
        if (self != null) lowerShield(self);
    }

    private static boolean isShieldRaised(CompanionPlayer self) {
        return self.isUsingItem() && self.getUseItem().getItem() instanceof ShieldItem;
    }

    private static void lowerShield(CompanionPlayer self) {
        if (self != null && isShieldRaised(self)) self.stopUsingItem();
    }
}
