package com.lulan.shincolle.ai;

import com.lulan.shincolle.entity.IShipNavigator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Open door goal.
 * Ported from EntityAIShipOpenDoor (setMutexBits: 0)
 * <p>
 * Triggers while the ship is blocked horizontally and has a path. Every fence gate and
 * wooden door inside the ship's body-sized box around the current path point, the next
 * path points and the ship itself is opened, kept open for {@link #OPEN_TICKS} ticks and
 * then closed again when {@code closeDoor} is set. Iron doors are left alone like legacy.
 */
public class ShipOpenDoorGoal extends Goal {

    private static final int OPEN_TICKS = 30;
    private static final int SOUND_GATE_OPEN = 1008;
    private static final int SOUND_GATE_CLOSE = 1014;

    private final Mob entity;
    private final boolean closeDoor;
    private final List<BlockPos> doors = new ArrayList<>();
    private int delay;

    public ShipOpenDoorGoal(IShipNavigator host, boolean closeDoor) {
        this.entity = (Mob) host;
        this.closeDoor = closeDoor;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
    }

    @Override
    public boolean canUse() {
        if (!this.entity.horizontalCollision) {
            return false;
        }
        Path path = this.entity.getNavigation().getPath();
        if (path == null || path.isDone()) {
            return false;
        }

        this.doors.clear();
        double width = this.entity.getBbWidth() + 1F;
        double distSq = width * width;
        int end = Math.min(path.getNextNodeIndex() + 2, path.getNodeCount());
        for (int i = 0; i < end; ++i) {
            Node node = path.getNode(i);
            BlockPos pos = node.asBlockPos();
            if (this.entity.distanceToSqr(Vec3.atCenterOf(pos)) <= distSq) {
                this.collectDoors(pos);
            }
        }
        this.collectDoors(this.entity.blockPosition());
        return !this.doors.isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        // legacy also stopped once the ship passed the door, but that test only ran after
        // the delay had expired, so the open time is simply the fixed delay
        return this.closeDoor && this.delay > 0;
    }

    @Override
    public void start() {
        this.delay = OPEN_TICKS;
        this.setDoorOpen(true);
    }

    @Override
    public void stop() {
        if (this.closeDoor && !this.doors.isEmpty()) {
            this.setDoorOpen(false);
        }
        this.doors.clear();
    }

    @Override
    public void tick() {
        --this.delay;
    }

    /** Collect gates and (above the feet row) wooden doors in the body-sized box around pos. */
    private void collectDoors(BlockPos pos) {
        Level level = this.entity.level();
        int range = Mth.floor(this.entity.getBbWidth() + 1F);
        int minY = pos.getY();
        int maxY = minY + Mth.floor(this.entity.getBbHeight() + 1F);

        for (int ix = pos.getX() - range; ix <= pos.getX() + range; ix++) {
            for (int iz = pos.getZ() - range; iz <= pos.getZ() + range; iz++) {
                for (int iy = minY; iy <= maxY; iy++) {
                    BlockPos checkPos = new BlockPos(ix, iy, iz);
                    BlockState state = level.getBlockState(checkPos);
                    boolean isGate = state.getBlock() instanceof FenceGateBlock;
                    boolean isWoodDoor = iy != minY && state.getBlock() instanceof DoorBlock
                            && state.is(BlockTags.WOODEN_DOORS);
                    if ((isGate || isWoodDoor) && !this.doors.contains(checkPos)) {
                        this.doors.add(checkPos);
                    }
                }
            }
        }
    }

    private void setDoorOpen(boolean open) {
        Level level = this.entity.level();
        for (BlockPos pos : this.doors) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door) {
                // toggle through the lower half, the upper half follows by shape update
                BlockPos lowerPos = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
                door.setOpen(this.entity, level, level.getBlockState(lowerPos), lowerPos, open);
            } else if (state.getBlock() instanceof FenceGateBlock) {
                this.toggleGate(level, pos, state, open);
            }
        }
    }

    private void toggleGate(Level level, BlockPos pos, BlockState state, boolean open) {
        if (state.getValue(FenceGateBlock.OPEN)) {
            if (!open) {
                level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, false), 10);
                level.levelEvent(null, SOUND_GATE_CLOSE, pos, 0);
            }
        } else if (open) {
            // swing the gate away from the ship, like a player opening it
            Direction facing = Direction.fromYRot(this.entity.getYRot());
            if (state.getValue(FenceGateBlock.FACING) == facing.getOpposite()) {
                state = state.setValue(FenceGateBlock.FACING, facing);
            }
            level.setBlock(pos, state.setValue(FenceGateBlock.OPEN, true), 10);
            level.levelEvent(null, SOUND_GATE_OPEN, pos, 0);
        }
    }
}
