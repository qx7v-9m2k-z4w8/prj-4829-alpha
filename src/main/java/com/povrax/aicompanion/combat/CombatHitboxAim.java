package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Chooses visible points on a target hitbox without relying only on its eyes. */
public final class CombatHitboxAim {
    private static final double EPSILON = 1.0E-7;
    private static final double ANKLE_HEIGHT = CombatMobTacticsPolicy.ENDERMAN_ANKLE_OFFSET;

    private CombatHitboxAim() {
    }

    public static Vec3 aimPoint(CompanionPlayer self, LivingEntity target) {
        if (self == null || target == null) return self == null ? Vec3.ZERO : self.getEyePosition();
        AABB box = hitbox(target);
        Vec3 eye = self.getEyePosition();
        if (target instanceof EnderMan) {
            Vec3 selected = selectDirectAimPoint(eye, ankleCandidates(box), point -> visible(self, eye, point));
            return selected == null ? new Vec3(box.getCenter().x, box.minY + ANKLE_HEIGHT, box.getCenter().z) : selected;
        }
        return selectAimPoint(eye, box, aimCandidates(box), point -> visible(self, eye, point));
    }

    /** True when at least one reachable AABB grid ray is clear. */
    public static boolean hasLineOfSight(CompanionPlayer self, LivingEntity target) {
        if (self == null || target == null) return false;
        AABB box = hitbox(target);
        Vec3 eye = self.getEyePosition();
        double reach = reach(self);
        for (Vec3 candidate : candidates(target)) {
            Vec3 point = target instanceof EnderMan ? candidate : rayBox(eye, candidate, box);
            if (point == null || eye.distanceTo(point) > reach) continue;
            if (visible(self, eye, point)) return true;
        }
        return false;
    }

    /** True only when every candidate ray is blocked, regardless of reach. */
    public static boolean fullyOccluded(CompanionPlayer self, LivingEntity target) {
        if (self == null || target == null) return false;
        AABB box = hitbox(target);
        Vec3 eye = self.getEyePosition();
        for (Vec3 candidate : candidates(target)) {
            Vec3 point = target instanceof EnderMan ? candidate : rayBox(eye, candidate, box);
            if (point != null && visible(self, eye, point)) return false;
        }
        return true;
    }

    private static double reach(CompanionPlayer self) {
        double reach = self.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE);
        return Double.isFinite(reach) && reach > 0.0 ? reach : 3.0;
    }

    private static List<Vec3> candidates(LivingEntity target) {
        AABB box = hitbox(target);
        return target instanceof EnderMan ? ankleCandidates(box) : aimCandidates(box);
    }

    static Vec3 selectAimPoint(Vec3 eye, AABB box, Predicate<Vec3> visibility) {
        return selectAimPoint(eye, box, aimCandidates(box), visibility);
    }

    static Vec3 selectAimPoint(Vec3 eye, AABB box, List<Vec3> candidates, Predicate<Vec3> visibility) {
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Vec3 candidate : candidates) {
            Vec3 point = rayBox(eye, candidate, box);
            if (point == null || !visibility.test(point)) continue;
            double distance = eye.distanceToSqr(point);
            if (distance < bestDistance) {
                best = point;
                bestDistance = distance;
            }
        }
        return best == null ? box.getCenter() : best;
    }

    private static Vec3 selectDirectAimPoint(Vec3 eye, List<Vec3> candidates, Predicate<Vec3> visibility) {
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Vec3 candidate : candidates) {
            if (!visibility.test(candidate)) continue;
            double distance = eye.distanceToSqr(candidate);
            if (distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    public static AABB hitbox(LivingEntity target) {
        return target.isSwimming() || target.hasPose(Pose.SWIMMING)
                ? swimmingHitbox(target.position()) : target.getBoundingBox();
    }

    public static AABB swimmingHitbox(Vec3 position) {
        return EntityDimensions.scalable(0.6F, 0.6F).makeBoundingBox(position);
    }

    /** Feet, chest, head and side grid points cover exposed hitbox openings. */
    static List<Vec3> aimCandidates(AABB box) {
        List<Vec3> result = new ArrayList<>();
        double x = (box.minX + box.maxX) * 0.5, z = (box.minZ + box.maxZ) * 0.5;
        double height = box.maxY - box.minY;
        double feet = box.minY + 0.05, lower = box.minY + height * 0.25;
        double middle = box.minY + height * 0.5, upper = box.minY + height * 0.75;
        double top = box.maxY - 0.05;
        result.add(new Vec3(x, feet, z));
        result.add(new Vec3(x, lower, z));
        result.add(new Vec3(x, middle, z));
        result.add(new Vec3(x, upper, z));
        result.add(new Vec3(x, top, z));
        for (double y : new double[]{lower, middle, upper}) {
            result.add(new Vec3(box.minX + 0.05, y, z));
            result.add(new Vec3(box.maxX - 0.05, y, z));
            result.add(new Vec3(x, y, box.minZ + 0.05));
            result.add(new Vec3(x, y, box.maxZ - 0.05));
        }
        for (double y : new double[]{lower, upper}) {
            for (double cornerX : new double[]{box.minX + 0.05, box.maxX - 0.05}) {
                for (double cornerZ : new double[]{box.minZ + 0.05, box.maxZ - 0.05}) {
                    result.add(new Vec3(cornerX, y, cornerZ));
                }
            }
        }
        return result;
    }

    /** Endermen are always aimed at ankle height, including the fallback point. */
    static List<Vec3> ankleCandidates(AABB box) {
        double y = box.minY + ANKLE_HEIGHT, x = box.getCenter().x, z = box.getCenter().z;
        List<Vec3> result = new ArrayList<>();
        result.add(new Vec3(x, y, z));
        result.add(new Vec3(box.minX + 0.05, y, z));
        result.add(new Vec3(box.maxX - 0.05, y, z));
        result.add(new Vec3(x, y, box.minZ + 0.05));
        result.add(new Vec3(x, y, box.maxZ - 0.05));
        return result;
    }

    private static boolean visible(CompanionPlayer self, Vec3 eye, Vec3 point) {
        HitResult hit = self.level().clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, self));
        return hit.getType() == HitResult.Type.MISS
                || eye.distanceToSqr(hit.getLocation()) >= eye.distanceToSqr(point) - EPSILON;
    }

    /** Slab intersection returns the first point where the aim ray enters the AABB. */
    static Vec3 rayBox(Vec3 from, Vec3 to, AABB box) {
        if (from == null || to == null || box == null) return null;
        double[] starts = {from.x, from.y, from.z};
        double[] deltas = {to.x - from.x, to.y - from.y, to.z - from.z};
        double[] minima = {box.minX, box.minY, box.minZ};
        double[] maxima = {box.maxX, box.maxY, box.maxZ};
        double near = 0.0, far = 1.0;
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(deltas[axis]) < EPSILON) {
                if (starts[axis] < minima[axis] || starts[axis] > maxima[axis]) return null;
                continue;
            }
            double first = (minima[axis] - starts[axis]) / deltas[axis];
            double second = (maxima[axis] - starts[axis]) / deltas[axis];
            if (first > second) {
                double swap = first;
                first = second;
                second = swap;
            }
            near = Math.max(near, first);
            far = Math.min(far, second);
            if (near > far) return null;
        }
        return new Vec3(from.x + deltas[0] * near, from.y + deltas[1] * near, from.z + deltas[2] * near);
    }
}
