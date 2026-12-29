package com.never_albert.vampirismadditions.blockentity;

import com.never_albert.vampirismadditions.block.BloodInfuserBlock;
import com.never_albert.vampirismadditions.menu.InfuserMenu;
import com.never_albert.vampirismadditions.menu.InfuserSlots;
import com.never_albert.vampirismadditions.recipe.InfuserRecipe;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 InfuserBlockEntity (NeoForge 1.21.1).
 */
public class InfuserBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, InfuserSlots {
    private static final int[] SLOTS_FOR_UP = new int[]{SLOT_INGREDIENT_1, SLOT_INGREDIENT_2, SLOT_INGREDIENT_3, SLOT_INGREDIENT_4, SLOT_INPUT};
    private static final int[] SLOTS_FOR_DOWN = new int[]{SLOT_RESULT, SLOT_OUTPUT_1, SLOT_OUTPUT_2, SLOT_OUTPUT_3};
    public static final int COOKING_TIMER = 0;
    public static final int TOTAL_COOKING_TIMER = 1;

    protected int cookingTimer;
    protected int totalCookingTime;
    protected NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
    protected final RecipeManager.CachedCheck<InfuserRecipe.InfuserRecipeInput, InfuserRecipe> quickCheck;

    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case COOKING_TIMER -> InfuserBlockEntity.this.cookingTimer;
                case TOTAL_COOKING_TIMER -> InfuserBlockEntity.this.totalCookingTime;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case COOKING_TIMER -> InfuserBlockEntity.this.cookingTimer = value;
                case TOTAL_COOKING_TIMER -> InfuserBlockEntity.this.totalCookingTime = value;
            }
        }

        @Override
        public int getCount() { return 2; }
    };

    public InfuserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BLOOD_INFUSER.get(), pos, state);
        this.quickCheck = RecipeManager.createCheck(ModRecipes.INFUSER_TYPE.get());
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("container.vampirism_additions.blood_infuser");
    }

    @Override
    protected @NotNull NonNullList<ItemStack> getItems() { return this.items; }

    @Override
    protected void setItems(@NotNull NonNullList<ItemStack> items) { this.items = items; }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory) {
        return new InfuserMenu(containerId, inventory, this, this.dataAccess);
    }

    @Override
    public int getContainerSize() { return this.items.size(); }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.cookingTimer = tag.getInt("cooking_time_spend");
        this.totalCookingTime = tag.getInt("cooking_total_time");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("cooking_time_spend", this.cookingTimer);
        tag.putInt("cooking_total_time", this.totalCookingTime);
        ContainerHelper.saveAllItems(tag, this.items, registries);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, InfuserBlockEntity be) {
        boolean wasActive = state.getValue(BloodInfuserBlock.ACTIVE);
        boolean changed = false;

        ItemStack i1 = be.getItem(SLOT_INGREDIENT_1);
        ItemStack i2 = be.getItem(SLOT_INGREDIENT_2);
        ItemStack i3 = be.getItem(SLOT_INGREDIENT_3);
        ItemStack i4 = be.getItem(SLOT_INGREDIENT_4);
        ItemStack inp = be.getItem(SLOT_INPUT);

        if ((!i1.isEmpty() || !i2.isEmpty() || !i3.isEmpty() || !i4.isEmpty()) && !inp.isEmpty()) {
            var recipeInput = new InfuserRecipe.InfuserRecipeInput(i1, i2, i3, i4, inp);
            RecipeHolder<InfuserRecipe> holder = be.quickCheck.getRecipeFor(recipeInput, level).orElse(null);

            if (canBurn(level.registryAccess(), holder, recipeInput, be.items)) {
                int expectedTime = holder.value().cookingTime();
                if (be.totalCookingTime != expectedTime) {
                    be.totalCookingTime = expectedTime;
                }
                be.cookingTimer++;
                if (be.cookingTimer >= be.totalCookingTime) {
                    be.cookingTimer = 0;
                    burn(level.registryAccess(), holder, recipeInput, be.items);
                    be.totalCookingTime = getTotalCookTime(level, be);
                    changed = true;
                }
            } else {
                be.cookingTimer = 0;
            }
        } else if (be.cookingTimer > 0) {
            be.cookingTimer = 0;
        }

        boolean nowActive = be.cookingTimer > 0;
        if (wasActive != nowActive) {
            changed = true;
            state = state.setValue(BloodInfuserBlock.ACTIVE, nowActive);
            level.setBlock(pos, state, 3);
        }
        if (changed) {
            setChanged(level, pos, state);
        }
    }

    private static boolean canFit(ItemStack slot, ItemStack toAdd) {
        if (toAdd.isEmpty()) return true;
        if (slot.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(slot, toAdd)
            && slot.getCount() + toAdd.getCount() <= Math.min(slot.getMaxStackSize(), 64);
    }

    private static void mergeInto(NonNullList<ItemStack> items, int slotIdx, ItemStack toAdd) {
        if (toAdd.isEmpty()) return;
        ItemStack cur = items.get(slotIdx);
        if (cur.isEmpty()) {
            items.set(slotIdx, toAdd);
        } else if (ItemStack.isSameItemSameComponents(cur, toAdd)) {
            cur.grow(toAdd.getCount());
        }
    }

    private static boolean canBurn(RegistryAccess access, @Nullable RecipeHolder<InfuserRecipe> holder, InfuserRecipe.InfuserRecipeInput input, NonNullList<ItemStack> items) {
        if (holder == null) return false;
        InfuserRecipe recipe = holder.value();
        ItemStack result = recipe.assemble(input, access);
        if (result.isEmpty()) return false;
        return canFit(items.get(SLOT_RESULT), result)
            && canFit(items.get(SLOT_OUTPUT_1), recipe.result1())
            && canFit(items.get(SLOT_OUTPUT_2), recipe.result2())
            && canFit(items.get(SLOT_OUTPUT_3), recipe.result3());
    }

    private static void burn(RegistryAccess access, @Nullable RecipeHolder<InfuserRecipe> holder, InfuserRecipe.InfuserRecipeInput input, NonNullList<ItemStack> items) {
        if (!canBurn(access, holder, input, items) || holder == null) return;
        InfuserRecipe recipe = holder.value();
        ItemStack result = recipe.assemble(input, access);
        mergeInto(items, SLOT_RESULT, result);
        mergeInto(items, SLOT_OUTPUT_1, recipe.result1());
        mergeInto(items, SLOT_OUTPUT_2, recipe.result2());
        mergeInto(items, SLOT_OUTPUT_3, recipe.result3());

        if (!items.get(SLOT_INPUT).isEmpty()) items.get(SLOT_INPUT).shrink(1);
        if (!items.get(SLOT_INGREDIENT_1).isEmpty()) items.get(SLOT_INGREDIENT_1).shrink(1);
        if (!items.get(SLOT_INGREDIENT_2).isEmpty()) items.get(SLOT_INGREDIENT_2).shrink(1);
        if (!items.get(SLOT_INGREDIENT_3).isEmpty()) items.get(SLOT_INGREDIENT_3).shrink(1);
        if (!items.get(SLOT_INGREDIENT_4).isEmpty()) items.get(SLOT_INGREDIENT_4).shrink(1);
    }

    private static int getTotalCookTime(Level level, InfuserBlockEntity be) {
        var input = new InfuserRecipe.InfuserRecipeInput(
            be.getItem(SLOT_INGREDIENT_1), be.getItem(SLOT_INGREDIENT_2),
            be.getItem(SLOT_INGREDIENT_3), be.getItem(SLOT_INGREDIENT_4),
            be.getItem(SLOT_INPUT));
        return be.quickCheck.getRecipeFor(input, level).map(h -> h.value().cookingTime()).orElse(200);
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return switch (side) {
            case UP -> SLOTS_FOR_UP;
            case DOWN -> SLOTS_FOR_DOWN;
            default -> new int[0];
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, @NotNull ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(index, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, @NotNull ItemStack stack, @NotNull Direction direction) {
        return index >= SLOT_OUTPUT_1 && index <= SLOT_RESULT;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        ItemStack prev = this.items.get(slot);
        boolean same = !stack.isEmpty() && ItemStack.isSameItemSameComponents(prev, stack);
        this.items.set(slot, stack);
        stack.limitSize(this.getMaxStackSize(stack));
        if (slot <= SLOT_INPUT && !same && this.level instanceof ServerLevel sl) {
            this.totalCookingTime = getTotalCookTime(sl, this);
            this.cookingTimer = 0;
            this.setChanged();
        }
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return slot >= SLOT_INGREDIENT_1 && slot <= SLOT_INPUT;
    }
}
