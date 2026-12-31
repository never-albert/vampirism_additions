package com.never_albert.vampirismadditions.compat;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.item.PureLevel;
import com.never_albert.vampirismadditions.recipe.InfuserRecipe;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 InfuserRecipeCategory for JEI (Forge 1.20.1).
 */
public class InfuserJeiCategory implements IRecipeCategory<InfuserRecipe> {
    public static final RecipeType<InfuserRecipe> RECIPE_TYPE =
        RecipeType.create(VampirismAdditions.MOD_ID, "infuser", InfuserRecipe.class);

    private static final ResourceLocation BACKGROUND =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/gui/container/infuser.png");

    private final Component title;
    private final IDrawable icon;
    private final IDrawable background;
    private final IDrawableAnimated arrow;

    public InfuserJeiCategory(IGuiHelper helper) {
        this.title = ModBlocks.BLOOD_INFUSER.get().getName();
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.BLOOD_INFUSER.get()));
        this.background = helper.drawableBuilder(BACKGROUND, 6, 15, 165, 70).setTextureSize(256, 256).build();
        this.arrow = helper.createAnimatedRecipeArrow(200);
    }

    @Override public @NotNull RecipeType<InfuserRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public @NotNull Component getTitle() { return this.title; }
    @Override public @NotNull IDrawable getBackground() { return this.background; }
    @Override public @NotNull IDrawable getIcon() { return this.icon; }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull InfuserRecipe r, @NotNull IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 97 - 6, 42 - 15).addIngredients(r.item());
        var s1 = builder.addSlot(RecipeIngredientRole.INPUT, 7 - 6, 16 - 15);
        if (r.ingredient1() != null) s1.addIngredients(r.ingredient1());
        var s2 = builder.addSlot(RecipeIngredientRole.INPUT, 29 - 6, 16 - 15);
        if (r.ingredient2() != null) s2.addIngredients(r.ingredient2());
        var s3 = builder.addSlot(RecipeIngredientRole.INPUT, 51 - 6, 16 - 15);
        if (r.ingredient3() != null) s3.addIngredients(r.ingredient3());
        var s4 = builder.addSlot(RecipeIngredientRole.INPUT, 73 - 6, 16 - 15);
        if (r.ingredient4() != null) s4.addIngredients(r.ingredient4());

        var outSlot = builder.addSlot(RecipeIngredientRole.OUTPUT, 150 - 6, 41 - 15);
        ItemStack explicitResult = r.result();
        if (!explicitResult.isEmpty()) {
            outSlot.addItemStack(explicitResult);
        } else {
            int targetPurity = 1;
            if (r.ingredient1() != null && r.ingredient1().getItems().length > 0) {
                int lv = PureLevel.getLevel(r.ingredient1().getItems()[0]);
                if (lv >= 0) targetPurity = lv;
            }
            List<ItemStack> outputs = new ArrayList<>();
            for (ItemStack base : r.item().getItems()) {
                outputs.add(PureLevel.pureBlood(base.copy(), targetPurity));
            }
            outSlot.addItemStacks(outputs);
        }

        if (!r.result1().isEmpty()) builder.addSlot(RecipeIngredientRole.OUTPUT, 18 - 6, 68 - 15).addItemStack(r.result1());
        if (!r.result2().isEmpty()) builder.addSlot(RecipeIngredientRole.OUTPUT, 40 - 6, 68 - 15).addItemStack(r.result2());
        if (!r.result3().isEmpty()) builder.addSlot(RecipeIngredientRole.OUTPUT, 62 - 6, 68 - 15).addItemStack(r.result3());
    }

    @Override
    public void draw(@NotNull InfuserRecipe recipe, @NotNull IRecipeSlotsView view, @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        this.arrow.draw(graphics, 117 - 6, 41 - 15);
    }
}
