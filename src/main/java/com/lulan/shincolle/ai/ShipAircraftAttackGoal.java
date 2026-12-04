package com.lulan.shincolle.ai;

import com.lulan.shincolle.entity.BasicEntityAirplane;
import com.lulan.shincolle.handler.ConfigHandler;
import com.lulan.shincolle.utility.BlockHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Aircraft entity attack goal (for airplane entities themselves).
 * Ported from EntityAIShipAircraftAttack (setMutexBits: 3)
 */
public class ShipAircraftAttackGoal extends Goal {

    private final BasicEntityAirplane host;
    private LivingEntity target;
    private int atkDelay;
    private int maxDelay;
    private float attackRange;
    private float rangeSq;
    private double[] randPos = new double[3];

    public ShipAircraftAttackGoal(BasicEntityAirplane host) {
        this.host = host;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    // ターゲットが存在する間は canUse() が常に true を返すようにする
// ShipAircraftAttackGoal.canUse()
    @Override
    public boolean canUse() {
        if (!this.host.canFindTarget()) return false;

        LivingEntity target = this.host.getTarget();
        // legacy: a freshly launched aircraft waits 20 ticks before engaging
        if (this.host.tickCount > 20 && target != null && target.isAlive() &&
                ((this.host.useAmmoLight() && this.host.hasAmmoLight()) ||
                        (this.host.useAmmoHeavy() && this.host.hasAmmoHeavy()))) {
            this.target = target;
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        this.atkDelay = 0;
        this.maxDelay = (int) (ConfigHandler.baseAttackSpeed[4] / Math.max(this.host.getAttrs().getAttackSpeed(), 0.01F))
                + ConfigHandler.fixedAttackDelay[4];
        // legacy: range depends only on the heavy-ammo flag
        this.attackRange = this.host.useAmmoHeavy() ? 16.0F : 6.0F;
        this.rangeSq = this.attackRange * this.attackRange;

        // init movement target position
        if (this.target != null) {
            this.randPos[0] = this.target.getX();
            this.randPos[1] = this.target.getY();
            this.randPos[2] = this.target.getZ();
        }
    }

    // canContinueToUse() はターゲットがいる間は true を維持
    @Override
    public boolean canContinueToUse() {
        if (!this.host.canFindTarget()) return false;
        // legacy shouldContinueExecuting: restart condition, or keep going while still moving
        return this.canUse()
                || (this.target != null && this.target.isAlive() && !this.host.getNavigation().isDone());
    }

    @Override
    public void stop() {
        this.target = null;

        // legacy resetTask: keep moving immediately, do not stop in the air
        double[] pos = this.host.useAmmoHeavy()
                ? BlockHelper.findRandomPosition(this.host, this.host, 12D, 4D, 2)
                : BlockHelper.findRandomPosition(this.host, this.host, 4.5D, 1.5D, 2);

        if (pos != null) {
            this.randPos = pos;
            this.host.getNavigation().moveTo(pos[0], pos[1], pos[2], 1D);
        }
    }

    @Override
    public void tick() {
        if (this.target == null) return;

        boolean onSight = this.host.getSensing().hasLineOfSight(this.target);
        // legacy aims 2 blocks above the target's feet
        double dx = this.target.getX() - this.host.getX();
        double dy = this.target.getY() + 2.0D - this.host.getY();
        double dz = this.target.getZ() - this.host.getZ();
        double distSq = dx * dx + dy * dy + dz * dz;

        // 16tickごとにのみナビゲーション更新
        if ((this.host.tickCount & 15) == 0) {
            boolean useHeavyAmmo = this.host.useAmmoHeavy() && this.host.hasAmmoHeavy();
            double[] nextPosition = useHeavyAmmo
                    ? BlockHelper.findRandomPosition(this.host, this.target, 12D, 4D, 2)
                    : BlockHelper.findRandomPosition(this.host, this.target, 4.5D, 1.5D, 2);
            if (nextPosition != null) {
                this.randPos = nextPosition;
                this.host.getNavigation().moveTo(
                        nextPosition[0], nextPosition[1], nextPosition[2],
                        distSq > this.rangeSq ? 1D : 0.4D);
            }
        }

        this.atkDelay--;

        if (this.atkDelay <= 0 && onSight && distSq < this.rangeSq) {
            if (this.host.useAmmoLight() && this.host.hasAmmoLight()) {
                this.host.attackEntityWithAmmo(this.target);
                this.atkDelay = this.maxDelay;
            }
            if (this.host.useAmmoHeavy() && this.host.hasAmmoHeavy()) {
                this.host.attackEntityWithHeavyAmmo(this.target);
                this.atkDelay = this.maxDelay;
            }
        }
    }
}
