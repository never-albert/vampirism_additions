package com.never_albert.vampirismadditions.capability;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class KingProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation KEY =
        new ResourceLocation(VampirismAdditions.MOD_ID, "king_data");

    public static final Capability<KingData> KING_DATA =
        CapabilityManager.get(new CapabilityToken<>() {});

    private final KingData data = new KingData();
    private final LazyOptional<KingData> optional = LazyOptional.of(() -> data);

    public void invalidate() {
        optional.invalidate();
    }

    public static LazyOptional<KingData> get(Player player) {
        return player.getCapability(KING_DATA);
    }

    public static KingData getOrDefault(Player player) {
        return get(player).orElseGet(KingData::new);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == KING_DATA ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return data.save();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        data.load(nbt);
    }
}
