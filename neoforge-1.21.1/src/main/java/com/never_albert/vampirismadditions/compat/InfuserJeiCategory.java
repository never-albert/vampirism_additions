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
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 InfuserRecipeCategory for JEI (NeoForge 1.21.1).
 */
public class InfuserJeiCategory implements IRecipeCategory<RecipeHolder<InfuserRecipe>> {
    public static final RecipeType<RecipeHolder<InfuserRecipe>> RECIPE_TYPE =
        RecipeType.createRecipeHolderType(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "infuser"));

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

    @Override public @NotNull RecipeType<RecipeHolder<InfuserRecipe>> getRecipeType() { return RECIPE_TYPE; }
    @Override public @NotNull Component getTitle() { return this.title; }
    @Override public int getWidth() { return this.background.getWidth(); }
    @Override public int getHeight() { return this.background.getHeight(); }
    @Override public @NotNull IDrawable getIcon() { return this.icon; }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull RecipeHolder<InfuserRecipe> holder, @NotNull IFocusGroup focuses) {
        InfuserRecipe r = holder.value();
        builder.addSlot(RecipeIngredientRole.INPUT, 97 - 6, 42 - 15).addIngredients(r.item());
        var s1 = builder.addSlot(RecipeIngredientRole.INPUT, 7 - 6, 16 - 15);
        r.ingredient1().ifPresent(s1::addIngredients);
        var s2 = builder.addSlot(RecipeIngredientRole.INPUT, 29 - 6, 16 - 15);
        r.ingredient2().ifPresent(s2::addIngredients);
        var s3 = builder.addSlot(RecipeIngredientRole.INPUT, 51 - 6, 16 - 15);
        r.ingredient3().ifPresent(s3::addIngredients);
        var s4 = builder.addSlot(RecipeIngredientRole.INPUT, 73 - 6, 16 - 15);
        r.ingredient4().ifPresent(s4::addIngredients);

        var outSlot = builder.addSlot(RecipeIngredientRole.OUTPUT, 150 - 6, 41 - 15);
        if (r.result().isPresent()) {
            outSlot.addItemStack(r.result().get());
        } else {
            // Purity upgrade recipe for a sword: determine target level from ingredient1
            int targetPurity = 1;
            if (r.ingredient1().isPresent() && r.ingredient1().get().getItems().length > 0) {
                int lv = PureLevel.getLevel(r.ingredient1().get().getItems()[0]);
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
    public void draw(@NotNull RecipeHolder<InfuserRecipe> recipe, @NotNull IRecipeSlotsView view, @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        this.background.draw(graphics);
        this.arrow.draw(graphics, 117 - 6, 41 - 15);
    }
}
