package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.heritage.HeritageLectern;
import com.never_albert.vampirismadditions.heritage.HeritageLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LecternBlock.class)
public class LecternBlockMixin {

    @Inject(method = "openScreen", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$openHeritageBook(Level level, BlockPos pos, Player player, CallbackInfo ci) {
        if (HeritageLectern.tryOpen(level, pos, player)) {
            ci.cancel();
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$rejectUnnamedHeritageBook(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (!state.getValue(LecternBlock.HAS_BOOK) && HeritageLectern.shouldRejectPlacement(stack)) {
            cir.setReturnValue(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
        }
    }

    @Inject(method = "placeBook", at = @At("TAIL"))
    private static void vampirismAdditions$rememberResearcher(@Nullable LivingEntity sourceEntity, Level level, BlockPos pos, BlockState state, ItemStack book, CallbackInfo ci) {
        if (level.getBlockEntity(pos) instanceof LecternBlockEntity lectern) {
            HeritageLibrary.onBookPlacedBy(lectern, sourceEntity);
        }
    }
}
