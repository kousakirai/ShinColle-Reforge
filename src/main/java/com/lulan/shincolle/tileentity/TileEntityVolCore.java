package com.lulan.shincolle.tileentity;

import com.lulan.shincolle.client.gui.inventory.ContainerVolCore;
import com.lulan.shincolle.entity.BasicEntityAirplane;
import com.lulan.shincolle.entity.BasicEntityMount;
import com.lulan.shincolle.entity.BasicEntityShip;
import com.lulan.shincolle.entity.BasicEntityShipHostile;
import com.lulan.shincolle.network.ModNetworking;
import com.lulan.shincolle.network.S2CSpawnParticle;
import com.lulan.shincolle.reference.ID;
import com.lulan.shincolle.utility.BlockHelper;
import com.lulan.shincolle.utility.EntityHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.PacketDistributor;
import com.lulan.shincolle.handler.ConfigHandler;
import com.lulan.shincolle.init.ModBlockEntities;
import com.lulan.shincolle.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Block entity for the Volcano Structure Core block.
 * Consumes fuel to provide AOE healing/buff effects to nearby ships.
 * <p>
 * Slot layout (9 slots): All fuel input slots
 */
public class TileEntityVolCore extends BasicTileInventory implements MenuProvider, ITileFurnace {

    public static final int SLOT_COUNT = 9;
    /**
     * AOE effect range (blocks)
     */
    // Config values loaded from ConfigHandler
    private static int POWER_MAX;
    private static int CONSUMED_SPEED;
    private static int FUEL_VALUE;

    static {
        reloadConfig();
    }

    /**
     * Whether the block is able to operate (has fuel)
     */
    private boolean canWork = false;
    /**
     * Whether the activation button is pressed
     */
    private boolean btnActive = false;
    /**
     * Remaining fuel power in storage
     */
    private int remainedPower = 0;
    /**
     * Sync timer
     */
    private int syncTime = 0;

    public TileEntityVolCore(BlockPos pos, BlockState state) {
        this(ModBlockEntities.VOL_CORE.get(), pos, state);
    }

    public TileEntityVolCore(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, SLOT_COUNT);
    }

    public static void reloadConfig() {
        double[] cfg = ConfigHandler.tileVolCore;
        POWER_MAX = (int) cfg[0];
        CONSUMED_SPEED = (int) cfg[1];
        FUEL_VALUE = (int) cfg[2];
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileEntityVolCore tile) {
        tile.tickServer();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.shincolle.vol_core");
    }

    // ==================== ITileFurnace ====================

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        return new ContainerVolCore(containerId, playerInv, this);
    }

    @Override
    public int getPowerConsumed() {
        return 0;
    }

    @Override
    public void setPowerConsumed(int v) {
    }

    @Override
    public int getPowerGoal() {
        return 0;
    }

    @Override
    public void setPowerGoal(int v) {
    }

    @Override
    public int getPowerRemained() {
        return remainedPower;
    }

    @Override
    public void setPowerRemained(int value) {
        this.remainedPower = value;
    }

    @Override
    public int getPowerMax() {
        return POWER_MAX;
    }

    @Override
    public void setPowerMax(int v) {
    }

    // ==================== State ====================

    @Override
    public float getFuelMagni() {
        return FUEL_VALUE;
    }

    public boolean isWorking() {
        return canWork && btnActive;
    }

    public boolean isBtnActive() {
        return btnActive;
    }

    public void setBtnActive(boolean active) {
        this.btnActive = active;
        setChanged();
    }

    // ==================== Fuel ====================

    /**
     * Get fuel bar scale for GUI rendering
     */
    public int getPowerRemainingScaled(int pixels) {
        if (POWER_MAX <= 0)
            return 0;
        return remainedPower * pixels / POWER_MAX;
    }

    // ==================== AOE Effects ====================

    /**
     * Consume fuel items from inventory, adding to power storage
     */
    private void decrItemFuel() {
        if (remainedPower >= POWER_MAX)
            return;

        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.is(ModItems.GRUDGE.get())) {
                if (remainedPower + FUEL_VALUE <= POWER_MAX) {
                    stack.shrink(1);
                    remainedPower += FUEL_VALUE;
                    if (stack.isEmpty()) {
                        inventory.setStackInSlot(i, ItemStack.EMPTY);
                    }
                    setChanged();
                }
                break;
            }
        }
    }

    // ==================== Tick Logic ====================

    /**
     * Apply healing effects to nearby ships
     */
    /**
     * Legacy Vol Core effect (6 block range). Next to liquid it heals out-of-combat ships
     * that are in liquid; otherwise it burns every non-ship creature nearby and does
     * nothing at all while any ship is in range.
     */
    private void volcoreFunction() {
        if (level == null)
            return;

        double dx = worldPosition.getX() + 0.5D;
        double dy = worldPosition.getY() + 0.5D;
        double dz = worldPosition.getZ() + 0.5D;
        AABB box = new AABB(dx - 6D, dy - 6D, dz - 6D, dx + 6D, dy + 6D, dz + 6D);

        if (BlockHelper.checkBlockNearbyIsLiquid(level, worldPosition.getX(), worldPosition.getY(),
                worldPosition.getZ(), 1)) {
            for (BasicEntityShip ship : level.getEntitiesOfClass(BasicEntityShip.class, box)) {
                if (ship.tickCount - ship.getCombatTick() > 128 && EntityHelper.checkEntityIsInLiquid(ship)) {
                    if (ship.getHealth() < ship.getMaxHealth()) {
                        ship.heal(ship.getMaxHealth() * 0.01F + 4F);
                    }
                    if (ship.getMorale() < (int) (ID.Morale.L_Excited * 1.8F)) {
                        ship.addMorale(80);
                    }
                }
            }
        } else {
            for (LivingEntity ent : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (ent instanceof BasicEntityShip || ent instanceof BasicEntityMount
                        || ent instanceof BasicEntityAirplane || ent instanceof BasicEntityShipHostile) {
                    return;
                }

                ent.setSecondsOnFire(2);
                ent.hurt(level.damageSources().inFire(), 4F);

                int emotes = switch (level.random.nextInt(5)) {
                    case 0 -> 12; // omg
                    case 1 -> 28; // -o-
                    case 2 -> 0; // drop
                    default -> 2; // panic
                };
                ModNetworking.sendToNear(new S2CSpawnParticle(ent, 36, ent.getBbHeight() * 0.75F, 0, emotes),
                        new PacketDistributor.TargetPoint(ent.getX(), ent.getY(), ent.getZ(), 48D,
                                level.dimension()));
            }
        }
    }

    /** Every 256 ticks while working, ships near the core react (legacy emote set). */
    private void applyWorkingEmotes() {
        if (level == null)
            return;

        int emotes = switch (level.random.nextInt(5)) {
            case 0 -> 2; // panic
            case 1 -> 30; // pif
            case 2 -> 10; // spin
            default -> 27; // -w-
        };
        EntityHelper.applyShipEmotesAOE(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 2.5D,
                worldPosition.getZ() + 0.5D, 6D, emotes);
    }

    private void tickServer() {
        boolean sendUpdate = false;
        syncTime++;

        if ((syncTime & 15) == 0) {
            boolean hadFuel = canWork;
            canWork = remainedPower >= CONSUMED_SPEED;

            if (hadFuel != canWork) {
                sendUpdate = true;
            }

            if (isWorking()) {
                remainedPower -= CONSUMED_SPEED;
            }

            if ((syncTime & 31) == 0) {
                decrItemFuel();

                if (isWorking()) {
                    volcoreFunction();
                }

                if ((syncTime & 255) == 0 && isWorking()) {
                    applyWorkingEmotes();
                }
            }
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
        tag.putBoolean("CanWork", canWork);
        tag.putBoolean("BtnActive", btnActive);
        tag.putInt("RemainedPower", remainedPower);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        canWork = tag.getBoolean("CanWork");
        btnActive = tag.getBoolean("BtnActive");
        remainedPower = tag.getInt("RemainedPower");
    }

    // ==================== Client-Server Sync ====================

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        if (pkt.getTag() != null) {
            load(pkt.getTag());
        }
    }
}
