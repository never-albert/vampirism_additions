package com.never_albert.vampirismadditions.recipe;

import com.google.gson.JsonObject;
import com.never_albert.vampirismadditions.item.PureLevel;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import de.teamlapen.vampirism.items.VampirismVampireSwordItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/**
 * 1:1 backport of Vampirism 26.1.2 InfuserRecipe (Forge 1.20.1).
 */
public class InfuserRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final String group;
    private final @Nullable Ingredient ingredient1;
    private final @Nullable Ingredient ingredient2;
    private final @Nullable Ingredient ingredient3;
    private final @Nullable Ingredient ingredient4;
    private final Ingredient item;
    private final ItemStack result1;
    private final ItemStack result2;
    private final ItemStack result3;
    private final ItemStack result;
    private final int cookingTime;

    public InfuserRecipe(
        ResourceLocation id, String group,
        @Nullable Ingredient ingredient1, @Nullable Ingredient ingredient2,
        @Nullable Ingredient ingredient3, @Nullable Ingredient ingredient4,
        Ingredient item,
        ItemStack result1, ItemStack result2, ItemStack result3, ItemStack result,
        int cookingTime
    ) {
        this.id = id;
        this.group = group;
        this.ingredient1 = ingredient1;
        this.ingredient2 = ingredient2;
        this.ingredient3 = ingredient3;
        this.ingredient4 = ingredient4;
        this.item = item;
        this.result1 = result1;
        this.result2 = result2;
        this.result3 = result3;
        this.result = result;
        this.cookingTime = cookingTime;
    }

    public Ingredient item() { return item; }
    public @Nullable Ingredient ingredient1() { return ingredient1; }
    public @Nullable Ingredient ingredient2() { return ingredient2; }
    public @Nullable Ingredient ingredient3() { return ingredient3; }
    public @Nullable Ingredient ingredient4() { return ingredient4; }
    public ItemStack result() { return result.copy(); }
    public ItemStack result1() { return result1.copy(); }
    public ItemStack result2() { return result2.copy(); }
    public ItemStack result3() { return result3.copy(); }
    public int cookingTime() { return cookingTime; }

    @Override
    public boolean matches(@NotNull Container container, @NotNull Level level) {
        ItemStack i1 = container.getItem(0);
        ItemStack i2 = container.getItem(1);
        ItemStack i3 = container.getItem(2);
        ItemStack i4 = container.getItem(3);
        ItemStack inp = container.getItem(4);
        boolean baseMatch = this.item.test(inp)
            && ((this.ingredient1 == null && i1.isEmpty()) || (this.ingredient1 != null && this.ingredient1.test(i1)))
            && ((this.ingredient2 == null && i2.isEmpty()) || (this.ingredient2 != null && this.ingredient2.test(i2)))
            && ((this.ingredient3 == null && i3.isEmpty()) || (this.ingredient3 != null && this.ingredient3.test(i3)))
            && ((this.ingredient4 == null && i4.isEmpty()) || (this.ingredient4 != null && this.ingredient4.test(i4)));
        if (!baseMatch) return false;
        // If this is a purity upgrade recipe (empty explicit result), require target blood level > current sword purity
        if (this.result.isEmpty()) {
            int bloodLevel = Stream.of(i1, i2, i3, i4).filter(s -> !s.isEmpty()).mapToInt(PureLevel::getLevel).filter(l -> l >= 0).min().orElse(-1);
            int curLevel = PureLevel.getLevel(inp);
            return bloodLevel > curLevel;
        }
        return true;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull Container container, @NotNull RegistryAccess registries) {
        int pureLevel = Stream.of(container.getItem(0), container.getItem(1), container.getItem(2), container.getItem(3))
            .filter(s -> !s.isEmpty())
            .mapToInt(PureLevel::getLevel)
            .filter(l -> l >= 0)
            .min()
            .orElse(-1);
        ItemStack out;
        if (!this.result.isEmpty()) {
            out = this.result.copy();
        } else {
            out = container.getItem(4).copy();
            out.setCount(1);
        }
        if (out.getItem() instanceof VampirismVampireSwordItem sword) {
            sword.setCharged(out, 1.0F);
        }
        if (pureLevel >= 0) {
            PureLevel.pureBlood(out, pureLevel);
        }
        return out;
    }

    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public @NotNull ItemStack getResultItem(@NotNull RegistryAccess registries) { return this.result.copy(); }
    @Override public @NotNull ResourceLocation getId() { return this.id; }
    @Override public @NotNull String getGroup() { return this.group; }
    @Override public @NotNull RecipeSerializer<?> getSerializer() { return ModRecipes.INFUSER.get(); }
    @Override public @NotNull RecipeType<?> getType() { return ModRecipes.INFUSER_TYPE.get(); }

    public static final class Serializer implements RecipeSerializer<InfuserRecipe> {
        @Override
        public @NotNull InfuserRecipe fromJson(@NotNull ResourceLocation id, @NotNull JsonObject json) {
            String group = GsonHelper.getAsString(json, "group", "");
            Ingredient i1 = json.has("ingredient1") ? Ingredient.fromJson(json.get("ingredient1")) : null;
            Ingredient i2 = json.has("ingredient2") ? Ingredient.fromJson(json.get("ingredient2")) : null;
            Ingredient i3 = json.has("ingredient3") ? Ingredient.fromJson(json.get("ingredient3")) : null;
            Ingredient i4 = json.has("ingredient4") ? Ingredient.fromJson(json.get("ingredient4")) : null;
            Ingredient item = Ingredient.fromJson(json.get("item"));
            ItemStack r1 = json.has("result1") ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result1")) : ItemStack.EMPTY;
            ItemStack r2 = json.has("result2") ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result2")) : ItemStack.EMPTY;
            ItemStack r3 = json.has("result3") ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result3")) : ItemStack.EMPTY;
            ItemStack res = json.has("result") ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")) : ItemStack.EMPTY;
            int time = GsonHelper.getAsInt(json, "cookingtime", 200);
            return new InfuserRecipe(id, group, i1, i2, i3, i4, item, r1, r2, r3, res, time);
        }

        @Override
        public @Nullable InfuserRecipe fromNetwork(@NotNull ResourceLocation id, @NotNull FriendlyByteBuf buf) {
            String group = buf.readUtf();
            Ingredient i1 = buf.readBoolean() ? Ingredient.fromNetwork(buf) : null;
            Ingredient i2 = buf.readBoolean() ? Ingredient.fromNetwork(buf) : null;
            Ingredient i3 = buf.readBoolean() ? Ingredient.fromNetwork(buf) : null;
            Ingredient i4 = buf.readBoolean() ? Ingredient.fromNetwork(buf) : null;
            Ingredient item = Ingredient.fromNetwork(buf);
            ItemStack r1 = buf.readItem();
            ItemStack r2 = buf.readItem();
            ItemStack r3 = buf.readItem();
            ItemStack res = buf.readItem();
            int time = buf.readVarInt();
            return new InfuserRecipe(id, group, i1, i2, i3, i4, item, r1, r2, r3, res, time);
        }

        @Override
        public void toNetwork(@NotNull FriendlyByteBuf buf, @NotNull InfuserRecipe r) {
            buf.writeUtf(r.group);
            writeOptIng(buf, r.ingredient1);
            writeOptIng(buf, r.ingredient2);
            writeOptIng(buf, r.ingredient3);
            writeOptIng(buf, r.ingredient4);
            r.item.toNetwork(buf);
            buf.writeItem(r.result1);
            buf.writeItem(r.result2);
            buf.writeItem(r.result3);
            buf.writeItem(r.result);
            buf.writeVarInt(r.cookingTime);
        }

        private void writeOptIng(FriendlyByteBuf buf, @Nullable Ingredient ing) {
            buf.writeBoolean(ing != null);
            if (ing != null) ing.toNetwork(buf);
        }
    }
}
