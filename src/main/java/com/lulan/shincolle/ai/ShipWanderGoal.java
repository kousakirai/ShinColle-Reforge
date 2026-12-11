package com.lulan.shincolle.ai;

import com.lulan.shincolle.entity.BasicEntityMount;
import com.lulan.shincolle.entity.BasicEntityShip;
import com.lulan.shincolle.entity.IShipAttackBase;
import com.lulan.shincolle.reference.ID;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Random wander goal.
 * Ported from EntityAIShipWander (setMutexBits: 7)
 * <p>
 * Used by ships and, like legacy, by their mounts (the mount looks at the host ship's
 * fishing hook).
 */
public class ShipWanderGoal extends Goal {

    private final IShipAttackBase host;
    private final PathfinderMob mob;
    private final int rangeXZ;
    private final int rangeY;
    private final double speed;
    private double targetX, targetY, targetZ;

    public ShipWanderGoal(IShipAttackBase host, int rangeXZ, int rangeY, double speed) {
        this.host = host;
        this.mob = (PathfinderMob) host;
        this.rangeXZ = rangeXZ;
        this.rangeY = rangeY;
        this.speed = speed;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        boolean sitting = this.host instanceof BasicEntityShip ship
                ? ship.isOrderedToSit() : this.host.getIsSitting();
        if (sitting)
            return false;
        if (this.mob.isPassenger())
            return false;
        if (this.host.getStateMinor(ID.M.CraneState) > 0 || hasFishHook())
            return false;
        if (this.mob.getRandom().nextInt(180) != 0)
            return false;

        Vec3 target = DefaultRandomPos.getPos(this.mob, this.rangeXZ, this.rangeY);
        if (target == null)
            return false;

        this.targetX = target.x;
        this.targetY = target.y;
        this.targetZ = target.z;
        return true;
    }

    private boolean hasFishHook() {
        if (this.host instanceof BasicEntityShip ship) {
            return ship.fishHook != null;
        }
        if (this.host instanceof BasicEntityMount mount) {
            return mount.getHostEntity() instanceof BasicEntityShip hostShip && hostShip.fishHook != null;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone();
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(targetX, targetY, targetZ, speed);
    }
}
