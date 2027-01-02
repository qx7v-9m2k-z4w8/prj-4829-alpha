package com.povrax.aicompanion.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;

/** Owns the visible sit/stand/follow pose and the temporary combat stand latch. */
public final class CompanionStance {
    private CompanionStance() {
    }

    public static void sitState(CompanionBlackboard board) {
        board.sitting = true;
        board.standingHold = false;
        board.combatStand = false;
    }

    public static void standState(CompanionBlackboard board) {
        board.sitting = false;
        board.standingHold = true;
        board.combatStand = false;
    }

    public static void followState(CompanionBlackboard board) {
        board.sitting = false;
        board.standingHold = false;
        board.combatStand = false;
        board.busyWithCombat = false;
        board.combatTarget = null;
    }

    public static void sit(CompanionPlayer self) {
        CompanionBlackboard board = self.getBlackboard();
        sitState(board);
        self.stopCompanionMotion();
        apply(self, Pose.SITTING);
    }

    public static void stand(CompanionPlayer self) {
        CompanionBlackboard board = self.getBlackboard();
        standState(board);
        self.stopCompanionMotion();
        apply(self, Pose.STANDING);
    }

    public static void follow(CompanionPlayer self) {
        CompanionBlackboard board = self.getBlackboard();
        followState(board);
        if (board.followTarget == null && self.getOwner() != null && self.getServer() != null) {
            ServerPlayer owner = self.getServer().getPlayerList().getPlayer(self.getOwner());
            if (owner != null) board.followTarget = owner;
        }
        if (self.hasPose(Pose.SITTING)) apply(self, Pose.STANDING);
    }

    /** A sitting companion stands only while a valid target is actually being fought. */
    public static void combat(CompanionBlackboard board, CompanionPlayer self, LivingEntity target) {
        if (target == null || !target.isAlive() || target.isRemoved()) {
            endCombat(board, self);
            return;
        }
        board.combatTarget = target;
        board.busyWithCombat = true;
        if (board.sitting) {
            board.combatStand = true;
            self.setSwimming(false);
            apply(self, Pose.STANDING);
        }
    }

    /** Restore the latched sitting pose as soon as combat ends. */
    public static void endCombat(CompanionBlackboard board, CompanionPlayer self) {
        board.busyWithCombat = false;
        board.combatStand = false;
        if (board.combatTarget != null && board.combatTarget == board.forcedAttackTarget) {
            board.forcedAttackTarget = null;
            board.forcedAttackViewer = null;
        }
        board.combatTarget = null;
        if (board.sitting) {
            self.stopCompanionMotion();
            apply(self, Pose.SITTING);
        } else if (board.standingHold) {
            apply(self, Pose.STANDING);
        }
    }

    /** Keep the pose stable even when FollowModule is suspended for combat. */
    public static void sync(CompanionBlackboard board, CompanionPlayer self) {
        if (board.combatStand && board.busyWithCombat) apply(self, Pose.STANDING);
        else if (board.sitting) apply(self, Pose.SITTING);
        else if (board.standingHold) apply(self, Pose.STANDING);
    }

    private static void apply(CompanionPlayer self, Pose pose) {
        if (!self.hasPose(pose)) self.setPose(pose);
        if (pose == Pose.SITTING || pose == Pose.STANDING) {
            self.setSwimming(false);
            self.setJumping(false);
            self.setSprinting(false);
        }
    }
}
