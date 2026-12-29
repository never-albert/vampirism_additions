package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.util.IUltimateBrewingCapabilities;
import de.teamlapen.vampirism.api.items.ExtendedPotionMix;
import de.teamlapen.vampirism.api.items.IExtendedBrewingRecipeRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ExtendedPotionMix.class, remap = false)
public abstract class ExtendedPotionMixMixin {
    @Shadow
    @Final
    public LazyOptional<Ingredient> reagent2;

    @Shadow
    @Final
    public int reagent2Count;

    @Inject(method = "canBrew", at = @At("RETURN"), cancellable = true, remap = false)
    private void vampirismAdditions$requireUltimateBrewerForSovereignBlood(
        IExtendedBrewingRecipeRegistry.IExtendedBrewingCapabilities cap,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (!cir.getReturnValue() || this.reagent2Count <= 0 || this.reagent2 == null) return;
        Ingredient ing = this.reagent2.orElse(Ingredient.EMPTY);
        if (ing.isEmpty()) return;
        boolean usesSovereignBlood = false;
        for (ItemStack item : ing.getItems()) {
            if (item.is(ModItems.SOVEREIGN_BLOOD.get())) {
                usesSovereignBlood = true;
                break;
            }
        }
        if (usesSovereignBlood) {
            if (!(cap instanceof IUltimateBrewingCapabilities u && u.vampirismAdditions$hasUltimateBrewing())) {
                cir.setReturnValue(false);
            }
        }
    }
}
