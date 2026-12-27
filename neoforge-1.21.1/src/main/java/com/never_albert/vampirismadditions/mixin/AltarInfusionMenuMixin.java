package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.core.ModTags;
import de.teamlapen.vampirism.entity.player.vampire.VampireLeveling;
import de.teamlapen.vampirism.inventory.AltarInfusionMenu;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = AltarInfusionMenu.class, remap = false)
public abstract class AltarInfusionMenuMixin extends ItemCombinerMenu {
    protected AltarInfusionMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        super(type, containerId, playerInventory, access);
    }

    @Inject(method = "getRequirement", at = @At("RETURN"), cancellable = true)
    private void vampirismAdditions$hideLevel15WithoutCloak(CallbackInfoReturnable<Optional<VampireLeveling.AltarInfusionRequirements>> cir) {
        Optional<VampireLeveling.AltarInfusionRequirements> req = cir.getReturnValue();
        if (req.isPresent() && req.get().targetLevel() == 15) {
            net.minecraft.world.item.ItemStack chest = this.player.getItemBySlot(EquipmentSlot.CHEST);
            if (!chest.is(ModTags.Items.VAMPIRE_CLOAK)
                && !(chest.getItem() instanceof com.never_albert.vampirismadditions.item.ColoredVampireCloakItem)) {
                cir.setReturnValue(Optional.empty());
            }
        }
    }
}
