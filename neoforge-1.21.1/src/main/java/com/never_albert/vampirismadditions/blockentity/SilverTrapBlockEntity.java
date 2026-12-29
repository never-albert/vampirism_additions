package com.never_albert.vampirismadditions.blockentity;

import com.never_albert.vampirismadditions.block.SilverTrapBlock;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Tracks trapped entity and hold duration for SilverTrapBlock (NeoForge 1.21.1).
 */
public class SilverTrapBlockEntity extends BlockEntity {
    @Nullable
    private UUID trappedEntityId;
    private int holdTicks;
    private long nextTriggerAllowedTick;

    public SilverTrapBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SILVER_TRAP.get(), pos, state);
    }

    public boolean canTrigger(long gameTime) {
        return gameTime >= this.nextTriggerAllowedTick;
    }

    public boolean isHolding() {
        return this.holdTicks > 0 && this.trappedEntityId != null;
    }

    public void startHold(UUID entityId, int ticks) {
        this.trappedEntityId = entityId;
        this.holdTicks = ticks;
        setChanged();
    }

    public void resetAndGrace(long allowAfterTick) {
        this.trappedEntityId = null;
        this.holdTicks = 0;
        this.nextTriggerAllowedTick = allowAfterTick;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SilverTrapBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!state.getValue(SilverTrapBlock.TRIGGERED) || be.holdTicks <= 0 || be.trappedEntityId == null) {
            return;
        }
        Entity entity = serverLevel.getEntity(be.trappedEntityId);
        if (!(entity instanceof LivingEntity living) || !living.isAlive()
            || living.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 9.0D) {
            be.trappedEntityId = null;
            be.holdTicks = 0;
            be.setChanged();
            return;
        }

        SilverTrapBlock.groundAndClampTarget(living, pos);
        if (be.holdTicks % 10 == 0) {
            serverLevel.sendParticles(ParticleTypes.CRIT,
                pos.getX() + 0.5D, pos.getY() + 0.35D, pos.getZ() + 0.5D,
                3, 0.2D, 0.15D, 0.2D, 0.02D);
        }
        be.holdTicks--;
        if (be.holdTicks <= 0) {
            be.trappedEntityId = null;
            be.setChanged();
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.trappedEntityId != null) {
            tag.putUUID("TrappedEntity", this.trappedEntityId);
        }
        tag.putInt("HoldTicks", this.holdTicks);
        tag.putLong("NextTriggerTick", this.nextTriggerAllowedTick);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.trappedEntityId = tag.hasUUID("TrappedEntity") ? tag.getUUID("TrappedEntity") : null;
        this.holdTicks = tag.getInt("HoldTicks");
        this.nextTriggerAllowedTick = tag.getLong("NextTriggerTick");
    }
}
