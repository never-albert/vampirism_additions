package com.never_albert.vampirismadditions.blockentity;

import com.never_albert.vampirismadditions.block.BloodMirrorBlock;
import com.never_albert.vampirismadditions.heritage.HeritageMembership;
import com.never_albert.vampirismadditions.heritage.HeritageWorldData;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * BlockEntity for Blood Mirror (NeoForge 1.21.1).
 * Stores owner UUID/name and linked destination (pos + dimension).
 * Only the owner and vampires belonging to the same Heritage can pass through.
 */
public class BloodMirrorBlockEntity extends BlockEntity {
    @Nullable
    private UUID ownerUuid;
    private String ownerName = "";
    @Nullable
    private BlockPos linkedPos;
    @Nullable
    private ResourceKey<Level> linkedDim;

    public BloodMirrorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BLOOD_MIRROR.get(), pos, state);
    }

    public void setOwner(UUID uuid, String name) {
        this.ownerUuid = uuid;
        this.ownerName = name != null ? name : "";
        setChanged();
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public String getOwnerName() {
        return this.ownerName;
    }

    public boolean isOwner(ServerPlayer player) {
        return this.ownerUuid == null || this.ownerUuid.equals(player.getUUID());
    }

    public boolean canUse(ServerPlayer player) {
        if (this.ownerUuid == null || this.ownerUuid.equals(player.getUUID())) {
            return true;
        }
        HeritageWorldData data = HeritageWorldData.getData(player.server);
        Optional<HeritageMembership> ownerHeritage = data.getMembership(this.ownerUuid);
        Optional<HeritageMembership> playerHeritage = data.getMembership(player.getUUID());
        return ownerHeritage.isPresent()
            && playerHeritage.isPresent()
            && ownerHeritage.get().heritageId().equals(playerHeritage.get().heritageId());
    }

    public boolean isLinked() {
        return this.linkedPos != null && this.linkedDim != null;
    }

    @Nullable
    public BlockPos getLinkedPos() {
        return this.linkedPos;
    }

    @Nullable
    public ResourceKey<Level> getLinkedDim() {
        return this.linkedDim;
    }

    public void setLink(@Nullable BlockPos targetPos, @Nullable ResourceKey<Level> targetDim) {
        this.linkedPos = targetPos;
        this.linkedDim = targetDim;
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BloodMirrorBlock.updateLinkedState(this.level, this.worldPosition, isLinked());
        }
    }

    public void clearLink() {
        setLink(null, null);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.ownerUuid != null) {
            tag.putUUID("OwnerUuid", this.ownerUuid);
        }
        if (!this.ownerName.isEmpty()) {
            tag.putString("OwnerName", this.ownerName);
        }
        if (this.linkedPos != null && this.linkedDim != null) {
            tag.putInt("LinkX", this.linkedPos.getX());
            tag.putInt("LinkY", this.linkedPos.getY());
            tag.putInt("LinkZ", this.linkedPos.getZ());
            tag.putString("LinkDim", this.linkedDim.location().toString());
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.ownerUuid = tag.hasUUID("OwnerUuid") ? tag.getUUID("OwnerUuid") : null;
        this.ownerName = tag.getString("OwnerName");
        if (tag.contains("LinkX") && tag.contains("LinkDim")) {
            this.linkedPos = new BlockPos(tag.getInt("LinkX"), tag.getInt("LinkY"), tag.getInt("LinkZ"));
            ResourceLocation dimLoc = ResourceLocation.tryParse(tag.getString("LinkDim"));
            this.linkedDim = dimLoc != null ? ResourceKey.create(Registries.DIMENSION, dimLoc) : null;
        } else {
            this.linkedPos = null;
            this.linkedDim = null;
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
