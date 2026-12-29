package com.never_albert.vampirismadditions.blockentity;

import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.rift.BloodRiftManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * BlockEntity for Sealed Chest spawned by Blood Rift events (NeoForge 1.21.1).
 */
public class SealedChestBlockEntity extends BaseContainerBlockEntity {
    public static final int SIZE = 27;
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    @Nullable
    private UUID riftId;

    public SealedChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SEALED_CHEST.get(), pos, state);
    }

    public void initForRift(UUID riftId) {
        this.riftId = riftId;
        this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        this.items.set(13, new ItemStack(ModItems.CRIMSON_SHARD.get()));
        setChanged();
    }

    @Nullable
    public UUID getRiftId() {
        return this.riftId;
    }

    public boolean containsCrimsonShard() {
        for (ItemStack s : this.items) {
            if (s.is(ModItems.CRIMSON_SHARD.get())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected @NotNull NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(@NotNull NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (this.level instanceof ServerLevel serverLevel && this.riftId != null && !containsCrimsonShard()) {
            BloodRiftManager.markShardClaimed(serverLevel, this.riftId);
        }
    }

    @Override
    public void stopOpen(@NotNull Player player) {
        super.stopOpen(player);
        if (this.level instanceof ServerLevel serverLevel && this.riftId != null && this.isEmpty()) {
            BloodRiftManager.markShardClaimed(serverLevel, this.riftId);
            serverLevel.setBlock(this.worldPosition, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("block.vampirism_additions.sealed_chest");
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory) {
        return ChestMenu.threeRows(id, playerInventory, this);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        if (this.riftId != null) {
            tag.putUUID("RiftId", this.riftId);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.riftId = tag.hasUUID("RiftId") ? tag.getUUID("RiftId") : null;
    }
}
