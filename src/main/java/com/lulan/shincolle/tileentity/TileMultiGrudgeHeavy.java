package com.lulan.shincolle.tileentity;

import com.lulan.shincolle.client.gui.inventory.ContainerLargeShipyard;
import com.lulan.shincolle.crafting.LargeRecipes;
import com.lulan.shincolle.handler.ConfigHandler;
import com.lulan.shincolle.init.ModBlockEntities;
import com.lulan.shincolle.crafting.ShipCalc;
import com.lulan.shincolle.init.ModItems;
import com.lulan.shincolle.item.ShipSpawnEgg;
import com.lulan.shincolle.item.IShipResourceItem;
import com.lulan.shincolle.utility.LogHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;

/**
 * Block entity for Grudge Heavy multiblock structure (Large Shipyard).
 * Handles large ship/equipment building with 4 material types stored as counts.
 * <p>
 * Slot layout (10 slots):
 * 0: Output
 * 1: Fuel
 * 2-9: Material input
 * <p>
 * Material storage: Tracks 4 material stock counts internally (grudge,
 * abyssium, ammo, polymetal)
 */
public class TileMultiGrudgeHeavy extends BasicTileInventory implements MenuProvider, ITileLiquidFurnace {

    private final LavaFuelTank lavaTank = new LavaFuelTank(this::setChanged);

    @Override
    public int getFluidFuelAmount() {
        return lavaTank.getFluidAmount();
    }

    @Override
    public int consumeFluidFuel(int amount) {
        return lavaTank.consume(amount);
    }

    @Override
    public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(
            net.minecraftforge.common.capabilities.Capability<T> cap, net.minecraft.core.Direction side) {
        net.minecraftforge.common.util.LazyOptional<T> tank = lavaTank.getCapability(cap, side);
        return tank.isPresent() ? tank : super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lavaTank.invalidate();
    }

    /** legacy decrLiquidFuel: 40 mB lava = 800 fuel value, scaled by fuel magnification */
    private void decrLiquidFuel() {
        if (getPowerMax() - getPowerRemained() >= LavaFuelTank.STEP_POWER_NEEDED
                && lavaTank.getFluidAmount() >= LavaFuelTank.STEP_AMOUNT) {
            int amount = lavaTank.consume(LavaFuelTank.STEP_AMOUNT) * 20;
            setPowerRemained(getPowerRemained() + (int) (amount * getFuelMagni()));
        }
    }

    public static final int SLOTS_NUM = 10;
    public static final int SLOT_OUTPUT = 0;
    public static final int SLOT_FUEL = 1;
    private static final int POWER_INSTANT = 57600;
    private static final int MAX_STOCK = 1000000;
    // Config values
    private static int POWER_MAX;
    private static int BUILD_SPEED;
    private static float FUEL_MAGN;

    static {
        reloadConfig();
    }

    /**
     * Build type: 0=none, 1=ship, 2=equip, 3=ship_loop, 4=equip_loop
     */
    private int buildType = 0;
    /**
     * Inventory mode: 0=recycle/add materials, 1=release/extract materials
     */
    private int invMode = 0;
    /**
     * Material selection for output (0-3)
     */
    private int selectMat = 0;
    /**
     * Core block position for multiblock structure
     */
    private BlockPos corePos = BlockPos.ZERO;
    /**
     * Whether this tile has a valid core position
     */
    private boolean hasCorePos = false;
    /**
     * Power consumed in current build cycle
     */
    private int powerConsumed = 0;
    /**
     * Remaining fuel power in storage
     */
    private int powerRemained = 0;
    /**
     * Power goal for current build
     */
    private int powerGoal = 0;
    /**
     * Whether currently active
     */
    private boolean isActive = false;
    /**
     * Sync timer
     */
    private int syncTime = 0;
    /**
     * Material stock counts: [grudge, abyssium, ammo, polymetal]
     */
    private int[] matsStock = new int[4];
    /**
     * Material build requirements: [grudge, abyssium, ammo, polymetal]
     */
    private int[] matsBuild = new int[4];

    public TileMultiGrudgeHeavy(BlockPos pos, BlockState state) {
        this(ModBlockEntities.GRUDGE_HEAVY_MULTI.get(), pos, state);
    }

    public TileMultiGrudgeHeavy(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, SLOTS_NUM);
    }

    public static void reloadConfig() {
        double[] cfg = ConfigHandler.tileShipyardLarge;
        POWER_MAX = (int) cfg[0];
        BUILD_SPEED = (int) cfg[1];
        FUEL_MAGN = (float) cfg[2];
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileMultiGrudgeHeavy tile) {
        tile.tickServer();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.shincolle.large_shipyard");
    }

    // ==================== ITileFurnace ====================

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        return new ContainerLargeShipyard(containerId, playerInv, this);
    }

    @Override
    public int getPowerConsumed() {
        return powerConsumed;
    }

    @Override
    public void setPowerConsumed(int v) {
        this.powerConsumed = v;
    }

    @Override
    public int getPowerGoal() {
        return powerGoal;
    }

    @Override
    public void setPowerGoal(int v) {
        this.powerGoal = v;
    }

    @Override
    public int getPowerRemained() {
        return powerRemained;
    }

    @Override
    public void setPowerRemained(int v) {
        this.powerRemained = v;
    }

    @Override
    public int getPowerMax() {
        return POWER_MAX;
    }

    @Override
    public void setPowerMax(int v) {
    }

    // ==================== Material Management ====================

    @Override
    public float getFuelMagni() {
        return FUEL_MAGN;
    }

    public int getBuildType() {
        return buildType;
    }

    public void setBuildType(int type) {
        this.buildType = type;
        setChanged();
    }

    public int getInvMode() {
        return invMode;
    }

    public void setInvMode(int mode) {
        this.invMode = mode;
        setChanged();
    }

    public int getSelectMat() {
        return selectMat;
    }

    public void setSelectMat(int mat) {
        this.selectMat = mat;
        setChanged();
    }

    public int getMatStock(int index) {
        return index >= 0 && index < 4 ? matsStock[index] : 0;
    }

    public void setMatStock(int index, int value) {
        if (index >= 0 && index < 4) {
            matsStock[index] = value;
            setChanged();
        }
    }

    public int getMatBuild(int index) {
        return index >= 0 && index < 4 ? matsBuild[index] : 0;
    }

    // ==================== Multiblock ====================

    public void setMatBuild(int index, int value) {
        if (index >= 0 && index < 4) {
            matsBuild[index] = value;
        }
    }

    public BlockPos getCorePos() {
        return corePos;
    }

    public void setCorePos(BlockPos pos) {
        this.corePos = pos;
        this.hasCorePos = true;
        setChanged();
    }

    public boolean hasCorePos() {
        return hasCorePos;
    }

    public void resetCorePos() {
        this.corePos = BlockPos.ZERO;
        this.hasCorePos = false;
        setChanged();
    }

    // ==================== Build Logic ====================

    @Override
    public AABB getRenderBoundingBox() {
        // [PORT] 1.10.2 -> 1.20.1: keep large-shipyard model visible when the core
        // block is just outside frustum by expanding BE render bounds to structure
        // size.
        BlockPos pos = this.getBlockPos();
        return new AABB(pos.offset(-2, -3, -2), pos.offset(3, 3, 3));
    }

    public boolean isBuilding() {
        return hasRemainedPower() && canBuild();
    }

    public boolean hasRemainedPower() {
        return powerRemained >= BUILD_SPEED;
    }

    public boolean canBuild() {
        if (buildType == 0)
            return false;
        ItemStack output = inventory.getStackInSlot(SLOT_OUTPUT);
        return output.isEmpty() && powerGoal > 0;
    }

    public int getPowerRemainingScaled(int pixels) {
        if (POWER_MAX <= 0)
            return 0;
        return powerRemained * pixels / POWER_MAX;
    }

    public int getBuildProgressScaled(int pixels) {
        if (powerGoal <= 0)
            return 0;
        return powerConsumed * pixels / powerGoal;
    }

    public String getBuildTimeString() {
        if (powerGoal <= 0 || BUILD_SPEED <= 0)
            return "0:00";
        int remainTicks = (powerGoal - powerConsumed) / BUILD_SPEED;
        int seconds = remainTicks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    /**
     * Consume solid fuel from fuel slot, converting to power.
     * Accepts Grudge items (with fixed 2400 base burn value) and any vanilla
     * furnace fuel (coal, logs, lava buckets, blaze rods, etc.) via ForgeHooks.
     */
    private void decrItemFuel() {
        if (powerRemained >= POWER_MAX)
            return;

        // legacy: scan every non-output slot, consume at most one fuel item per tick
        for (int slot = SLOT_OUTPUT + 1; slot < SLOTS_NUM; slot++) {
            ItemStack fuelStack = inventory.getStackInSlot(slot);
            if (fuelStack.isEmpty())
                continue;

            int fuelValue = 0;

            // Grudge in the fuel slot burns at a fixed value (other slots keep it as stock material)
            if (fuelStack.is(ModItems.GRUDGE.get())) {
                if (slot != SLOT_FUEL)
                    continue;
                fuelValue = (int) (2400 * FUEL_MAGN);
            } else {
                // Any vanilla/modded furnace fuel
                int burnTime = ForgeHooks.getBurnTime(fuelStack, null);
                if (burnTime > 0) {
                    fuelValue = (int) (burnTime * FUEL_MAGN);
                }
            }

            if (fuelValue > 0 && powerRemained + fuelValue <= POWER_MAX) {
                // container items (e.g., lava bucket -> empty bucket) cannot be consumed from a stack
                ItemStack containerStack = fuelStack.getCraftingRemainingItem();
                if (!containerStack.isEmpty() && fuelStack.getCount() > 1) {
                    continue;
                }

                fuelStack.shrink(1);
                powerRemained += fuelValue;

                if (fuelStack.isEmpty()) {
                    inventory.setStackInSlot(slot, containerStack.isEmpty() ? ItemStack.EMPTY : containerStack.copy());
                }
                setChanged();
                break;
            }
        }
    }

    /**
     * Recycle input items into material stock
     */
    private void recycleInputSlots() {
        for (int i = SLOT_OUTPUT + 1; i < SLOTS_NUM; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.isEmpty())
                continue;

            // ship egg: recycle into its kaitai materials (legacy addMaterialStock)
            if (stack.getItem() instanceof ShipSpawnEgg) {
                boolean canAdd = true;
                for (int j = 0; j < 4; j++) {
                    if (matsStock[j] > MAX_STOCK) {
                        canAdd = false;
                        break;
                    }
                }
                if (!canAdd) continue;

                int[] total = new int[4];
                for (ItemStack kaitai : ShipCalc.getKaitaiItems(ShipSpawnEgg.getShipClass(stack))) {
                    if (kaitai == null || kaitai.isEmpty()
                            || !(kaitai.getItem() instanceof IShipResourceItem kaitaiRes)) {
                        total = null;
                        break;
                    }
                    int[] addMats = kaitaiRes.getResourceValue(0);
                    for (int k = 0; k < 4; k++) {
                        total[k] += addMats[k] * kaitai.getCount() * (ConfigHandler.easyMode() ? 10 : 1);
                    }
                }
                if (total == null) continue;

                for (int k = 0; k < 4; k++) {
                    matsStock[k] += total[k];
                }
                stack.shrink(1);
                setChanged();
                return; // legacy: one item per tick
            }

            // Use IShipResourceItem interface (matches original addMaterialStock)
            if (stack.getItem() instanceof IShipResourceItem resource) {
                // check max stock
                boolean canAdd = true;
                for (int j = 0; j < 4; j++) {
                    if (matsStock[j] > MAX_STOCK) {
                        canAdd = false;
                        break;
                    }
                }
                if (!canAdd) continue;

                int[] addMats = resource.getResourceValue(0);
                if (ConfigHandler.easyMode()) {
                    for (int k = 0; k < 4; k++) addMats[k] *= 10;
                }
                for (int k = 0; k < 4; k++) {
                    matsStock[k] += addMats[k];
                }
                stack.shrink(1);
                setChanged();
                return; // legacy: one item per tick
            }
        }
    }

    /**
     * Release mode (legacy invMode 1): output one block/container (9 units, 90 in
     * easy mode) or one single item (1 unit, 10 in easy mode) per tick of the selected material.
     */
    private void releaseSelectedMaterial() {
        int mat = Math.max(0, Math.min(selectMat, 3));
        int compressNum = ConfigHandler.easyMode() ? 90 : 9;
        int normalNum = ConfigHandler.easyMode() ? 10 : 1;
        if (matsStock[mat] >= compressNum) {
            if (outputMaterialToSlot(mat, true)) {
                matsStock[mat] -= compressNum;
                setChanged();
            }
        } else if (matsStock[mat] >= normalNum) {
            if (outputMaterialToSlot(mat, false)) {
                matsStock[mat] -= normalNum;
                setChanged();
            }
        }
    }

    private boolean outputMaterialToSlot(int mat, boolean compress) {
        net.minecraft.world.item.Item item;
        if (compress) {
            item = switch (mat) {
                case 0 -> ModItems.GRUDGE_BLOCK_ITEM.get();
                case 1 -> ModItems.ABYSSIUM_BLOCK_ITEM.get();
                case 2 -> ModItems.AMMO_1.get();
                default -> ModItems.POLYMETAL_BLOCK_ITEM.get();
            };
        } else {
            item = switch (mat) {
                case 0 -> ModItems.GRUDGE.get();
                case 1 -> ModItems.ABYSS_METAL.get();
                case 2 -> ModItems.AMMO.get();
                default -> ModItems.POLYMETAL_NODULE.get();
            };
        }
        for (int i = SLOT_OUTPUT + 1; i < SLOTS_NUM; i++) {
            ItemStack cur = inventory.getStackInSlot(i);
            if (cur.isEmpty()) {
                inventory.setStackInSlot(i, new ItemStack(item));
                return true;
            }
            if (cur.is(item) && cur.getCount() < cur.getMaxStackSize()) {
                cur.grow(1);
                return true;
            }
        }
        return false;
    }

    // ==================== Tick Logic ====================

    private void buildComplete() {
        boolean buildShip = (buildType == 1 || buildType == 3);
        assert level != null;
        ItemStack result = LargeRecipes.calculateResult(
                matsBuild[0], matsBuild[1], matsBuild[2], matsBuild[3],
                buildShip, level.random);

        if (!result.isEmpty()) {
            inventory.setStackInSlot(SLOT_OUTPUT, result);
            LogHelper.debug("LARGE SHIPYARD: build complete, result=" + result);
        }

        // Build materials were moved from stock into the build bin when the player
        // added them (legacy), so nothing is deducted here.
        powerConsumed = 0;
        powerGoal = 0;

        if (buildType == 1 || buildType == 2) {
            // Single build: reset build type and requirements
            buildType = 0;
            matsBuild = new int[4];
        } else if (buildType == 3 || buildType == 4) {
            // Loop build (legacy setRepeatBuild): take the next cycle's materials from stock
            boolean canLoop = true;
            for (int i = 0; i < 4; i++) {
                if (matsStock[i] < matsBuild[i]) {
                    canLoop = false;
                    break;
                }
            }
            if (canLoop) {
                for (int i = 0; i < 4; i++) {
                    matsStock[i] -= matsBuild[i];
                }
            } else {
                // Insufficient materials for next loop cycle, stop building
                buildType = 0;
                matsBuild = new int[4];
            }
        }

        setChanged();
    }

    private void tickServer() {
        boolean sendUpdate = false;
        syncTime++;

        if (buildType != 0 && LargeRecipes.isValidInput(matsBuild[0], matsBuild[1], matsBuild[2], matsBuild[3])) {
            int totalMats = matsBuild[0] + matsBuild[1] + matsBuild[2] + matsBuild[3];
            powerGoal = LargeRecipes.calculateFuelCost(totalMats);
        } else if (buildType == 0) {
            powerGoal = 0;
        }

        decrItemFuel();
        decrLiquidFuel();

        if (invMode == 0) {
            recycleInputSlots();
        } else {
            releaseSelectedMaterial();
        }

        if (isBuilding()) {
            for (int i = SLOT_OUTPUT + 1; i < SLOTS_NUM; i++) {
                ItemStack instant = inventory.getStackInSlot(i);
                if (!instant.isEmpty() && instant.is(ModItems.INSTANT_CON_MAT.get())) {
                    instant.shrink(1);
                    if (instant.isEmpty()) {
                        inventory.setStackInSlot(i, ItemStack.EMPTY);
                    }
                    powerConsumed += POWER_INSTANT;
                    setChanged();
                    break;
                }
            }

            if (powerRemained >= BUILD_SPEED) {
                powerRemained -= BUILD_SPEED;
                powerConsumed += BUILD_SPEED;
            }

            if (powerGoal > 0 && powerConsumed >= powerGoal) {
                buildComplete();
                sendUpdate = true;
            }
        } else if (!canBuild()) {
            powerConsumed = 0;
        }

        boolean nowActive = isBuilding();
        if (isActive != nowActive) {
            isActive = nowActive;
            sendUpdate = true;
        }

        if (sendUpdate || syncTime > 12000) {
            syncTime = 0;
            setChanged();
        }
    }

    // ==================== NBT ====================

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("BuildType", buildType);
        tag.putInt("InvMode", invMode);
        tag.putInt("SelectMat", selectMat);
        tag.putInt("PowerConsumed", powerConsumed);
        tag.putInt("PowerRemained", powerRemained);
        tag.putInt("PowerGoal", powerGoal);
        tag.putBoolean("Active", isActive);
        lavaTank.save(tag);
        tag.putIntArray("MatsStock", matsStock);
        tag.putIntArray("MatsBuild", matsBuild);
        tag.putBoolean("BuildMatsMoved", true);
        if (hasCorePos) {
            tag.putInt("CoreX", corePos.getX());
            tag.putInt("CoreY", corePos.getY());
            tag.putInt("CoreZ", corePos.getZ());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buildType = tag.getInt("BuildType");
        invMode = tag.getInt("InvMode");
        selectMat = tag.getInt("SelectMat");
        powerConsumed = tag.getInt("PowerConsumed");
        powerRemained = tag.getInt("PowerRemained");
        powerGoal = tag.getInt("PowerGoal");
        isActive = tag.getBoolean("Active");
        lavaTank.read(tag);
        if (tag.contains("MatsStock")) {
            int[] arr = tag.getIntArray("MatsStock");
            if (arr.length == 4)
                matsStock = arr;
        }
        if (tag.contains("MatsBuild")) {
            int[] arr = tag.getIntArray("MatsBuild");
            if (arr.length == 4)
                matsBuild = arr;
        }
        if (!tag.getBoolean("BuildMatsMoved")) {
            // older saves kept build materials inside the stock too; move them out now
            for (int i = 0; i < 4; i++) {
                int take = Math.min(matsBuild[i], matsStock[i]);
                matsBuild[i] = take;
                matsStock[i] -= take;
            }
        }
        if (tag.contains("CoreX")) {
            corePos = new BlockPos(tag.getInt("CoreX"), tag.getInt("CoreY"), tag.getInt("CoreZ"));
            hasCorePos = true;
        }
    }
}
