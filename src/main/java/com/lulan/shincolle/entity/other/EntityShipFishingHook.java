package com.lulan.shincolle.entity.other;

import com.lulan.shincolle.entity.BasicEntityShip;
import com.lulan.shincolle.handler.ConfigHandler;
import com.lulan.shincolle.utility.ParticleHelper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Ship fishing hook entity (decorative bobber for the ship fishing task).
 * <p>
 * Ported from legacy EntityShipFishingHook: the hook only marks that the ship
 * is fishing. Timing, loot, exp and emotes are owned by
 * {@code TaskHelper.onUpdateFishing}. The hook removes itself when its lifetime
 * ends, the host dies / loses the rod / is more than 32 blocks away, and always
 * clears {@code BasicEntityShip.fishHook} when removed.
 */
public class EntityShipFishingHook extends Entity {

    private static final EntityDataAccessor<Integer> DATA_HOST_ID =
            SynchedEntityData.defineId(EntityShipFishingHook.class, EntityDataSerializers.INT);

    private LivingEntity host;

    public EntityShipFishingHook(EntityType<? extends EntityShipFishingHook> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_HOST_ID, -1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
    }

    public void setHost(LivingEntity host) {
        this.host = host;
        this.entityData.set(DATA_HOST_ID, host == null ? -1 : host.getId());
    }

    /** Host ship (resolved from the synced entity id on the client). */
    public LivingEntity getHost() {
        if (this.host == null || this.host.isRemoved()) {
            int id = this.entityData.get(DATA_HOST_ID);
            if (id >= 0 && this.level().getEntity(id) instanceof LivingEntity living) {
                this.host = living;
            }
        }
        return this.host;
    }

    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return true;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.tickCount > ConfigHandler.tickFishing[0] + ConfigHandler.tickFishing[1]) {
            this.discard();
            return;
        }

        if (!this.level().isClientSide()) {
            if (this.host == null || this.host.isRemoved() || !this.host.isAlive()
                    || !hasRod(this.host) || this.distanceToSqr(this.host) > 1024D) {
                this.discard();
                return;
            }

            if (this.tickCount == 4) {
                this.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.25F,
                        1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
            }
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));

            if (this.tickCount == 4
                    || ((this.tickCount & 63) == 0 && this.random.nextFloat() < 0.35F)) {
                ParticleHelper.spawnAttackParticleAt(this.getX(), this.getY() - 0.1D, this.getZ(),
                        1.5D, 0.25D, 1.5D, (byte) 48);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.host instanceof BasicEntityShip ship && ship.fishHook == this) {
            ship.fishHook = null;
        }
    }

    private static boolean hasRod(LivingEntity host) {
        if (host instanceof BasicEntityShip ship
                && ship.getCapaShipInventory().getStackInSlot(22).getItem() == Items.FISHING_ROD) {
            return true;
        }
        ItemStack main = host.getMainHandItem();
        return main.getItem() == Items.FISHING_ROD || host.getOffhandItem().getItem() == Items.FISHING_ROD;
    }
}
