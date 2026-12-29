package com.never_albert.vampirismadditions.menu;

import com.never_albert.vampirismadditions.blockentity.InfuserBlockEntity;
import com.never_albert.vampirismadditions.item.PureLevel;
import com.never_albert.vampirismadditions.registry.ModMenus;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 InfuserMenu (NeoForge 1.21.1).
 */
public class InfuserMenu extends AbstractContainerMenu implements InfuserSlots {
    private final Container container;
    private final ContainerData data;

    public InfuserMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(9), new SimpleContainerData(2));
    }

    public InfuserMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModMenus.INFUSER_MENU.get(), containerId);
        checkContainerSize(container, 9);
        checkContainerDataCount(data, 2);
        this.container = container;
        this.data = data;

        // 4 top blood ingredient slots + 1 center item input slot (exact 26.1.2 coords)
        this.addSlot(new Slot(container, SLOT_INGREDIENT_1, 7, 16));
        this.addSlot(new Slot(container, SLOT_INGREDIENT_2, 29, 16));
        this.addSlot(new Slot(container, SLOT_INGREDIENT_3, 51, 16));
        this.addSlot(new Slot(container, SLOT_INGREDIENT_4, 73, 16));
        this.addSlot(new Slot(container, SLOT_INPUT, 97, 42));

        // 3 bottom byproduct slots + 1 main result slot (exact 26.1.2 coords)
        this.addSlot(new ResultSlot(container, SLOT_OUTPUT_1, 18, 68));
        this.addSlot(new ResultSlot(container, SLOT_OUTPUT_2, 40, 68));
        this.addSlot(new ResultSlot(container, SLOT_OUTPUT_3, 62, 68));
        this.addSlot(new ResultSlot(container, SLOT_RESULT, 150, 41));

        // Player inventory (exact 26.1.2 coords: x=8, y=99)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 99 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 157));
        }
        this.addDataSlots(data);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index >= SLOT_INGREDIENT_1 && index <= SLOT_RESULT) {
                if (!this.moveItemStackTo(stack, SLOT_RESULT + 1, SLOT_RESULT + 37, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                boolean isBloodIng = PureLevel.getLevel(stack) >= 0 && !(stack.getItem() instanceof com.never_albert.vampirismadditions.item.MaterialVampireSwordItem) && !(stack.getItem() instanceof com.never_albert.vampirismadditions.item.PureLevelItem);
                if (isBloodIng) {
                    if (!this.moveItemStackTo(stack, SLOT_INGREDIENT_1, SLOT_INGREDIENT_4 + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    if (!this.moveItemStackTo(stack, SLOT_INPUT, SLOT_INPUT + 1, false)) {
                        if (index >= SLOT_RESULT + 1 && index < SLOT_RESULT + 28) {
                            if (!this.moveItemStackTo(stack, SLOT_RESULT + 28, SLOT_RESULT + 37, false)) return ItemStack.EMPTY;
                        } else if (index >= SLOT_RESULT + 28 && index < SLOT_RESULT + 37) {
                            if (!this.moveItemStackTo(stack, SLOT_RESULT + 1, SLOT_RESULT + 28, false)) return ItemStack.EMPTY;
                        }
                    }
                }
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, stack);
        }
        return copy;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.container.stillValid(player);
    }

    public float getBurnProgress() {
        int cur = this.data.get(InfuserBlockEntity.COOKING_TIMER);
        int total = this.data.get(InfuserBlockEntity.TOTAL_COOKING_TIMER);
        return total != 0 && cur != 0 ? Mth.clamp((float) cur / (float) total, 0.0F, 1.0F) : 0.0F;
    }

    private static final class ResultSlot extends Slot {
        private ResultSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) { return false; }
    }
}
