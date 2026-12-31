package com.never_albert.vampirismadditions.blockentity;

import com.never_albert.vampirismadditions.block.BloodSieveBlock;
import com.never_albert.vampirismadditions.item.FabricFilterItem;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import de.teamlapen.vampirism.core.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Backport of Vampirism 26.1.2 Blood Sieve BlockEntity (Forge 1.20.1).
 */
public class BloodSieveBlockEntity extends BlockEntity {
    public static final int CAPACITY = FluidType.BUCKET_VOLUME;
    public static final int FILTER_DELAY = 4;
    public static final int PULL_DELAY = 4;

    private static final String KEY_INPUT_FLUID = "InputFluid";
    private static final String KEY_OUTPUT_FLUID = "OutputFluid";
    private static final String KEY_FILTER_STACK = "FilterStack";
    private static final String KEY_PULL_COOLDOWN = "PullCooldown";
    private static final String KEY_FILTER_COOLDOWN = "FilterCooldown";

    private final FluidTank inputTank = new FluidTank(CAPACITY, stack -> stack.getFluid() == ModFluids.IMPURE_BLOOD.get()) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private final FluidTank outputTank = new FluidTank(CAPACITY, stack -> stack.getFluid() == ModFluids.BLOOD.get()) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final LazyOptional<IFluidHandler> inputCap = LazyOptional.of(() -> inputTank);
    private final LazyOptional<IFluidHandler> outputCap = LazyOptional.of(() -> outputTank);

    private ItemStack filterStack = ItemStack.EMPTY;
    private int filterCooldownTime = -1;
    private int pullCooldownTime = -1;

    public BloodSieveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BLOOD_SIEVE.get(), pos, state);
    }

    public ItemStack getFilterStack() {
        return this.filterStack;
    }

    public void setFilterStack(ItemStack stack) {
        this.filterStack = stack == null ? ItemStack.EMPTY : stack;
        updateFilterState();
        setChanged();
    }

    public boolean hasActiveFilter() {
        return !this.filterStack.isEmpty()
            && this.filterStack.getItem() instanceof FabricFilterItem
            && this.filterStack.getDamageValue() < this.filterStack.getMaxDamage();
    }

    private void updateFilterState() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.level.getBlockState(this.worldPosition);
            boolean active = hasActiveFilter();
            if (state.hasProperty(BloodSieveBlock.HAS_FILTER) && state.getValue(BloodSieveBlock.HAS_FILTER) != active) {
                this.level.setBlock(this.worldPosition, state.setValue(BloodSieveBlock.HAS_FILTER, active), 3);
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put(KEY_INPUT_FLUID, this.inputTank.writeToNBT(new CompoundTag()));
        tag.put(KEY_OUTPUT_FLUID, this.outputTank.writeToNBT(new CompoundTag()));
        if (!this.filterStack.isEmpty()) {
            tag.put(KEY_FILTER_STACK, this.filterStack.save(new CompoundTag()));
        }
        tag.putInt(KEY_FILTER_COOLDOWN, this.filterCooldownTime);
        tag.putInt(KEY_PULL_COOLDOWN, this.pullCooldownTime);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.inputTank.readFromNBT(tag.getCompound(KEY_INPUT_FLUID));
        this.outputTank.readFromNBT(tag.getCompound(KEY_OUTPUT_FLUID));
        this.filterStack = tag.contains(KEY_FILTER_STACK) ? ItemStack.of(tag.getCompound(KEY_FILTER_STACK)) : ItemStack.EMPTY;
        this.filterCooldownTime = tag.getInt(KEY_FILTER_COOLDOWN);
        this.pullCooldownTime = tag.getInt(KEY_PULL_COOLDOWN);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            if (side == Direction.DOWN) {
                return this.outputCap.cast();
            }
            return this.inputCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.inputCap.invalidate();
        this.outputCap.invalidate();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BloodSieveBlockEntity be) {
        tryPullingAndPushing(level, pos, be);
        filterBlood(level, pos, be);
    }

    private static void tryPullingAndPushing(Level level, BlockPos pos, BloodSieveBlockEntity be) {
        if (be.pullCooldownTime > 0) {
            be.pullCooldownTime--;
            return;
        }
        boolean changed = false;

        // Pull Impure Blood from above
        BlockEntity above = level.getBlockEntity(pos.above());
        if (above != null) {
            int space = be.inputTank.getSpace();
            if (space > 0) {
                IFluidHandler src = above.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElse(null);
                if (src != null) {
                    FluidStack sim = src.drain(new FluidStack(ModFluids.IMPURE_BLOOD.get(), Math.min(100, space)), IFluidHandler.FluidAction.SIMULATE);
                    if (!sim.isEmpty() && sim.getFluid() == ModFluids.IMPURE_BLOOD.get()) {
                        int filled = be.inputTank.fill(sim, IFluidHandler.FluidAction.EXECUTE);
                        if (filled > 0) {
                            src.drain(new FluidStack(ModFluids.IMPURE_BLOOD.get(), filled), IFluidHandler.FluidAction.EXECUTE);
                            changed = true;
                        }
                    }
                }
            }
        }

        // Push clean Blood below
        BlockEntity below = level.getBlockEntity(pos.below());
        if (below != null && !be.outputTank.isEmpty()) {
            IFluidHandler dst = below.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElse(null);
            if (dst != null) {
                FluidStack avail = be.outputTank.drain(100, IFluidHandler.FluidAction.SIMULATE);
                if (!avail.isEmpty()) {
                    int filled = dst.fill(avail, IFluidHandler.FluidAction.EXECUTE);
                    if (filled > 0) {
                        be.outputTank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
                        changed = true;
                    }
                }
            }
        }

        be.pullCooldownTime = PULL_DELAY;
        if (changed) {
            be.setChanged();
        }
    }

    private static void filterBlood(Level level, BlockPos pos, BloodSieveBlockEntity be) {
        if (be.filterCooldownTime > 0) {
            be.filterCooldownTime--;
            return;
        }
        if (be.hasActiveFilter() && !be.inputTank.isEmpty()) {
            int maxMove = Math.min(50, Math.min(be.inputTank.getFluidAmount(), be.outputTank.getSpace()));
            if (maxMove > 0) {
                FluidStack drained = be.inputTank.drain(maxMove, IFluidHandler.FluidAction.EXECUTE);
                int amount = drained.getAmount();
                if (amount > 0) {
                    int inserted = be.outputTank.fill(new FluidStack(ModFluids.BLOOD.get(), amount), IFluidHandler.FluidAction.EXECUTE);
                    if (inserted > 0) {
                        int nextDmg = be.filterStack.getDamageValue() + inserted;
                        if (nextDmg >= be.filterStack.getMaxDamage()) {
                            be.filterStack = ItemStack.EMPTY;
                            be.updateFilterState();
                        } else {
                            be.filterStack.setDamageValue(nextDmg);
                        }
                        be.setChanged();
                        if (level instanceof ServerLevel sl) {
                            sl.sendParticles(new DustParticleOptions(new Vector3f(0.68F, 0.03F, 0.09F), 1.0F),
                                pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D, 3, 0.12D, 0.04D, 0.12D, 0.01D);
                        }
                    }
                }
            }
        }
        be.filterCooldownTime = FILTER_DELAY;
    }
}
