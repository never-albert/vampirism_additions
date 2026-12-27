package com.never_albert.vampirismadditions.blockentity;

import com.never_albert.vampirismadditions.block.BloodAltarBlock;
import com.never_albert.vampirismadditions.item.LeechSwordItem;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Port of Vampirism 1.7.10 TileEntityBloodAltar1 (NeoForge 1.21.1).
 * Holds a Leech Sword, drains 1 blood every 5 seconds, and projects a red beacon beam
 * granting nearby vampires Speed, Blood Saturation, and Sunscreen.
 */
public class BloodAltarBlockEntity extends BlockEntity {
    public static final int AURA_RADIUS = 25;

    private boolean occupied = false;
    private int bloodAmount = 0;

    public BloodAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BLOOD_ALTAR.get(), pos, state);
    }

    public boolean isOccupied() {
        return occupied;
    }

    public int getBloodAmount() {
        return bloodAmount;
    }

    public boolean isActive() {
        return occupied && bloodAmount > 0;
    }

    public void insertSword(ItemStack stack) {
        this.occupied = true;
        this.bloodAmount = LeechSwordItem.getBlood(stack);
        syncState();
    }

    public ItemStack extractSword() {
        ItemStack sword = new ItemStack(ModItems.LEECH_SWORD.get());
        LeechSwordItem.setBlood(sword, this.bloodAmount);
        this.occupied = false;
        this.bloodAmount = 0;
        syncState();
        return sword;
    }

    public void dropSword() {
        if (!this.occupied || this.level == null || this.level.isClientSide) return;
        ItemStack sword = extractSword();
        ItemEntity drop = new ItemEntity(
            this.level,
            this.worldPosition.getX() + 0.5D,
            this.worldPosition.getY() + 1.0D,
            this.worldPosition.getZ() + 0.5D,
            sword
        );
        this.level.addFreshEntity(drop);
    }

    private void syncState() {
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = getBlockState();
            if (state.getBlock() instanceof BloodAltarBlock) {
                BlockState updated = state
                    .setValue(BloodAltarBlock.OCCUPIED, this.occupied)
                    .setValue(BloodAltarBlock.ACTIVE, this.isActive());
                if (updated != state) {
                    this.level.setBlock(this.worldPosition, updated, 3);
                }
            }
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BloodAltarBlockEntity be) {
        if (level.getGameTime() % 100L != 0L) return;
        if (!be.occupied || be.bloodAmount <= 0) return;

        be.bloodAmount--;
        if (be.bloodAmount <= 0) {
            be.bloodAmount = 0;
            be.syncState();
        } else {
            be.setChanged();
        }

        AABB area = new AABB(pos).inflate(AURA_RADIUS).expandTowards(0.0D, level.getHeight(), 0.0D);
        List<Player> players = level.getEntitiesOfClass(Player.class, area);
        for (Player player : players) {
            boolean isVampire = VampirePlayer.getOpt(player).map(v -> v.getLevel() > 0).orElse(false);
            if (isVampire) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, true, false));
                player.addEffect(new MobEffectInstance(ModEffects.SATURATION, 120, 1, true, false));
                player.addEffect(new MobEffectInstance(ModEffects.SUNSCREEN, 120, 0, true, false));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Occupied", occupied);
        tag.putInt("Blood", bloodAmount);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.occupied = tag.getBoolean("Occupied");
        this.bloodAmount = tag.getInt("Blood");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
