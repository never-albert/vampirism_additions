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

public class BatWingsProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "bat_wings");
    public static final Capability<BatWingsData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private final BatWingsData data = new BatWingsData();
    private final LazyOptional<BatWingsData> optional = LazyOptional.of(() -> data);

    public static LazyOptional<BatWingsData> get(Player player) {
        return player.getCapability(CAPABILITY);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return CAPABILITY.orEmpty(cap, optional);
    }

    @Override
    public CompoundTag serializeNBT() {
        return data.saveNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        data.loadNBT(nbt);
    }

    public void invalidate() {
        optional.invalidate();
    }
}
