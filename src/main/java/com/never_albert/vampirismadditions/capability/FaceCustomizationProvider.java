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

public class FaceCustomizationProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation KEY =
        new ResourceLocation(VampirismAdditions.MOD_ID, "face_customization");

    public static final Capability<FaceCustomizationData> FACE_CUSTOMIZATION =
        CapabilityManager.get(new CapabilityToken<>() {});

    private final FaceCustomizationData data = new FaceCustomizationData();
    private final LazyOptional<FaceCustomizationData> optional = LazyOptional.of(() -> data);

    public void invalidate() {
        optional.invalidate();
    }

    public static LazyOptional<FaceCustomizationData> get(Player player) {
        return player.getCapability(FACE_CUSTOMIZATION);
    }

    public static FaceCustomizationData getOrDefault(Player player) {
        return get(player).orElseGet(FaceCustomizationData::new);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == FACE_CUSTOMIZATION ? optional.cast() : LazyOptional.empty();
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
