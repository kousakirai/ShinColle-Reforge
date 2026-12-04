package com.lulan.shincolle.tileentity;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * Lava-only fuel tank of the shipyards (legacy: 2000 mB, fill only from outside,
 * drained internally by the furnace logic, 1k lava = 20k fuel value).
 */
public class LavaFuelTank extends FluidTank {
    public static final int CAPACITY = 2000;
    /** legacy: consume 40 mB per refuel step when at least 800 power fits */
    public static final int STEP_AMOUNT = 40;
    public static final int STEP_POWER_NEEDED = 800;

    private final Runnable onChanged;
    private final LazyOptional<IFluidHandler> handler = LazyOptional.of(() -> this);

    public LavaFuelTank(Runnable onChanged) {
        super(CAPACITY, fs -> fs.getFluid() == Fluids.LAVA);
        this.onChanged = onChanged;
    }

    @Override
    protected void onContentsChanged() {
        onChanged.run();
    }

    /** external drain is disabled (legacy setCanDrain(false)) */
    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return FluidStack.EMPTY;
    }

    /** drain used by the furnace logic; returns the amount actually consumed */
    public int consume(int amount) {
        int have = Math.min(amount, getFluidAmount());
        if (have <= 0) {
            return 0;
        }
        this.fluid.shrink(have);
        onContentsChanged();
        return have;
    }

    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return cap == ForgeCapabilities.FLUID_HANDLER ? handler.cast() : LazyOptional.empty();
    }

    public void invalidate() {
        handler.invalidate();
    }

    public void save(CompoundTag tag) {
        CompoundTag t = new CompoundTag();
        writeToNBT(t);
        tag.put("LavaTank", t);
    }

    public void read(CompoundTag tag) {
        if (tag.contains("LavaTank")) {
            readFromNBT(tag.getCompound("LavaTank"));
        }
    }
}
