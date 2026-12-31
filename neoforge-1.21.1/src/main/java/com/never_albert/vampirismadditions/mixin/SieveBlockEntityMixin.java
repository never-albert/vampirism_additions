package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.item.FabricFilterItem;
import com.never_albert.vampirismadditions.util.IBloodGrinderFilter;
import de.teamlapen.lib.lib.util.FluidTankWithListener;
import de.teamlapen.vampirism.blockentity.SieveBlockEntity;
import de.teamlapen.vampirism.blocks.SieveBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds Vampirism 26.1.2 Fabric Filter requirement & wear to Vampirism's Blood Sieve (NeoForge 1.21.1).
 */
@Mixin(value = SieveBlockEntity.class, remap = false)
public abstract class SieveBlockEntityMixin implements IBloodGrinderFilter {
    @Shadow @Final private FluidTankWithListener tank;

    @Unique
    private static final String TAG_FILTER = "va_fabric_filter";

    @Unique
    private ItemStack vampirismAdditions$filterStack = ItemStack.EMPTY;

    @Unique
    private int vampirismAdditions$preTickAmount = 0;

    @Override
    public ItemStack vampirismAdditions$getFilter() {
        return this.vampirismAdditions$filterStack;
    }

    @Override
    public void vampirismAdditions$setFilter(ItemStack stack) {
        this.vampirismAdditions$filterStack = stack == null ? ItemStack.EMPTY : stack;
        SieveBlockEntity self = (SieveBlockEntity) (Object) this;
        Level lvl = self.getLevel();
        if (lvl != null && !lvl.isClientSide) {
            BlockState state = lvl.getBlockState(self.getBlockPos());
            boolean hasFilter = vampirismAdditions$hasActiveFilter();
            if (state.hasProperty(SieveBlock.PROPERTY_ACTIVE) && state.getValue(SieveBlock.PROPERTY_ACTIVE) != hasFilter) {
                lvl.setBlock(self.getBlockPos(), state.setValue(SieveBlock.PROPERTY_ACTIVE, hasFilter), 3);
            }
        }
        self.setChanged();
    }

    @Unique
    private boolean vampirismAdditions$hasActiveFilter() {
        return !this.vampirismAdditions$filterStack.isEmpty()
            && this.vampirismAdditions$filterStack.getItem() instanceof FabricFilterItem
            && this.vampirismAdditions$filterStack.getDamageValue() < this.vampirismAdditions$filterStack.getMaxDamage();
    }

    @Inject(method = "saveAdditional(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V", at = @At("TAIL"))
    private void vampirismAdditions$saveFilter(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!this.vampirismAdditions$filterStack.isEmpty()) {
            tag.put(TAG_FILTER, this.vampirismAdditions$filterStack.save(registries));
        }
    }

    @Inject(method = "loadAdditional(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V", at = @At("TAIL"))
    private void vampirismAdditions$loadFilter(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        this.vampirismAdditions$filterStack = tag.contains(TAG_FILTER)
            ? ItemStack.parseOptional(registries, tag.getCompound(TAG_FILTER))
            : ItemStack.EMPTY;
    }

    @Inject(method = "setActive", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$controlActiveByFilter(boolean active, BlockState state, CallbackInfo ci) {
        if (active != this.vampirismAdditions$hasActiveFilter()) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void vampirismAdditions$requireFilterHead(Level level, BlockPos pos, BlockState state, SieveBlockEntity be, CallbackInfo ci) {
        SieveBlockEntityMixin self = (SieveBlockEntityMixin) (Object) be;
        boolean hasFilter = self.vampirismAdditions$hasActiveFilter();
        if (!level.isClientSide && state.hasProperty(SieveBlock.PROPERTY_ACTIVE) && state.getValue(SieveBlock.PROPERTY_ACTIVE) != hasFilter) {
            level.setBlock(pos, state.setValue(SieveBlock.PROPERTY_ACTIVE, hasFilter), 3);
        }
        if (!hasFilter) {
            ci.cancel();
            return;
        }
        self.vampirismAdditions$preTickAmount = self.tank.getFluidAmount();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private static void vampirismAdditions$damageFilterReturn(Level level, BlockPos pos, BlockState state, SieveBlockEntity be, CallbackInfo ci) {
        SieveBlockEntityMixin self = (SieveBlockEntityMixin) (Object) be;
        int filtered = self.vampirismAdditions$preTickAmount - self.tank.getFluidAmount();
        if (filtered > 0 && self.vampirismAdditions$hasActiveFilter()) {
            int nextDmg = self.vampirismAdditions$filterStack.getDamageValue() + filtered;
            if (nextDmg >= self.vampirismAdditions$filterStack.getMaxDamage()) {
                self.vampirismAdditions$setFilter(ItemStack.EMPTY);
            } else {
                self.vampirismAdditions$filterStack.setDamageValue(nextDmg);
                be.setChanged();
            }
        }
    }
}
