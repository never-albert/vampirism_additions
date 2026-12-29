package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.block.BloodMirrorBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * BlockItem for Blood Mirror (NeoForge 1.21.1).
 * Can store a bound mirror position so placing a second mirror automatically links the pair.
 */
public class BloodMirrorItem extends BlockItem {
    private static final String TAG_LINK_X = "BoundMirrorX";
    private static final String TAG_LINK_Y = "BoundMirrorY";
    private static final String TAG_LINK_Z = "BoundMirrorZ";
    private static final String TAG_LINK_DIM = "BoundMirrorDim";

    public BloodMirrorItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static void setBoundTarget(ItemStack stack, BlockPos pos, ResourceKey<Level> dim) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt(TAG_LINK_X, pos.getX());
            tag.putInt(TAG_LINK_Y, pos.getY());
            tag.putInt(TAG_LINK_Z, pos.getZ());
            tag.putString(TAG_LINK_DIM, dim.location().toString());
        });
    }

    public static void clearBoundTarget(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.remove(TAG_LINK_X);
            tag.remove(TAG_LINK_Y);
            tag.remove(TAG_LINK_Z);
            tag.remove(TAG_LINK_DIM);
        });
    }

    @Nullable
    public static BloodMirrorBlock.MirrorRef getBoundTarget(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        CompoundTag tag = cd.copyTag();
        if (!tag.contains(TAG_LINK_X) || !tag.contains(TAG_LINK_DIM)) return null;
        ResourceLocation dimLoc = ResourceLocation.tryParse(tag.getString(TAG_LINK_DIM));
        if (dimLoc == null) return null;
        return new BloodMirrorBlock.MirrorRef(
            new BlockPos(tag.getInt(TAG_LINK_X), tag.getInt(TAG_LINK_Y), tag.getInt(TAG_LINK_Z)),
            ResourceKey.create(Registries.DIMENSION, dimLoc)
        );
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return getBoundTarget(stack) != null || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        BloodMirrorBlock.MirrorRef ref = getBoundTarget(stack);
        if (ref != null) {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_mirror.bound",
                ref.pos().getX(), ref.pos().getY(), ref.pos().getZ(), ref.dim().location().getPath())
                .withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_mirror.hint")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }
}
