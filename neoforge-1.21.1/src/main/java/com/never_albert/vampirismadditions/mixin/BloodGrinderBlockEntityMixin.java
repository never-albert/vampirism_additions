package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.item.FabricFilterItem;
import com.never_albert.vampirismadditions.util.IBloodGrinderFilter;
import de.teamlapen.vampirism.blockentity.BloodGrinderBlockEntity;
import de.teamlapen.vampirism.core.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds Fabric Filter support to Vampirism's Blood Grinder (NeoForge 1.21.1):
 * When a Fabric Filter is installed, the grinder runs 2x faster and outputs filtered clean Blood
 * directly instead of Impure Blood, wearing the filter by 100 durability per grind (48 uses total).
 */
@Mixin(value = BloodGrinderBlockEntity.class, remap = false)
public abstract class BloodGrinderBlockEntityMixin implements IBloodGrinderFilter {
    @Shadow
    private int cooldownProcess;

    @Unique
    private static final String TAG_FILTER = "va_fabric_filter";

    @Unique
    private ItemStack vampirismAdditions$filterStack = ItemStack.EMPTY;

    @Override
    public ItemStack vampirismAdditions$getFilter() {
        return this.vampirismAdditions$filterStack;
    }

    @Override
    public void vampirismAdditions$setFilter(ItemStack stack) {
        this.vampirismAdditions$filterStack = stack == null ? ItemStack.EMPTY : stack;
        ((BloodGrinderBlockEntity) (Object) this).setChanged();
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
        if (tag.contains(TAG_FILTER)) {
            this.vampirismAdditions$filterStack = ItemStack.parseOptional(registries, tag.getCompound(TAG_FILTER));
        } else {
            this.vampirismAdditions$filterStack = ItemStack.EMPTY;
        }
    }

    @Inject(
        method = "serverTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lde/teamlapen/vampirism/blockentity/BloodGrinderBlockEntity;)V",
        at = @At("HEAD")
    )
    private static void vampirismAdditions$accelerateWithFilter(Level level, BlockPos pos, BlockState state, BloodGrinderBlockEntity be, CallbackInfo ci) {
        BloodGrinderBlockEntityMixin self = (BloodGrinderBlockEntityMixin) (Object) be;
        if (self.vampirismAdditions$hasActiveFilter() && self.cooldownProcess > 1) {
            self.cooldownProcess--;
        }
    }

    @ModifyArg(
        method = "updateProcess()V",
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/fluids/FluidStack;<init>(Lnet/minecraft/world/level/material/Fluid;I)V"),
        index = 0
    )
    private Fluid vampirismAdditions$useCleanBloodWhenFiltered(Fluid original) {
        if (this.vampirismAdditions$hasActiveFilter() && original == ModFluids.IMPURE_BLOOD.get()) {
            return ModFluids.BLOOD.get();
        }
        return original;
    }

    @Inject(
        method = "lambda$updateProcess$1",
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I", ordinal = 1)
    )
    private void vampirismAdditions$damageFilterOnGrind(FluidStack stack, de.teamlapen.vampirism.api.datamaps.IItemBlood blood, int slot, net.neoforged.neoforge.fluids.capability.IFluidHandler handler, CallbackInfo ci) {
        if (!this.vampirismAdditions$hasActiveFilter()) return;
        int nextDmg = this.vampirismAdditions$filterStack.getDamageValue() + FabricFilterItem.WEAR_PER_GRIND;
        if (nextDmg >= this.vampirismAdditions$filterStack.getMaxDamage()) {
            this.vampirismAdditions$filterStack = ItemStack.EMPTY;
        } else {
            this.vampirismAdditions$filterStack.setDamageValue(nextDmg);
        }
        BloodGrinderBlockEntity self = (BloodGrinderBlockEntity) (Object) this;
        self.setChanged();
        if (self.getLevel() instanceof ServerLevel sl) {
            BlockPos pos = self.getBlockPos();
            sl.sendParticles(new DustParticleOptions(new Vector3f(0.68F, 0.03F, 0.09F), 1.0F),
                pos.getX() + 0.5D, pos.getY() - 0.08D, pos.getZ() + 0.5D, 5, 0.14D, 0.04D, 0.14D, 0.01D);
        }
    }
}
